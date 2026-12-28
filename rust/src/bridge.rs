//! Native bridge between the Fabric host and the original Horizon mod logic.
//!
//! The mod runs natively in-process with the SDK's `wasm-guest` transport enabled. Every
//! API call the mod makes is encoded by the SDK and handed to the Java host through JNI.
//! Fabric hook events enter through the generic `hook` entry point below.

use std::panic::{AssertUnwindSafe, catch_unwind};
use std::sync::OnceLock;

use jni::JNIEnv;
use jni::objects::{GlobalRef, JClass, JString, JValue};
use jni::sys::{jint, jstring};
use jni::objects::JByteArray;
use jni::JavaVM;
use mod_api::wire::guest::{Guest, set_transport};
use mod_api::{
    AttackEntityEvent, BlockPos, DamageContainer, DataPackFilesEvent, EntityJoinLevelEvent,
    EntityLeaveLevelEvent, EntityPlaceEvent, EntityTravelToDimensionEvent, Flow, Hooks, HostSide,
    HurtSource, ItemDrop, LeaveReason, LivingDamagePostEvent, LivingDamagePreEvent, LivingDeathEvent,
    LivingDropsEvent, LivingExperienceDropEvent, LivingHealEvent, LivingIncomingDamageEvent,
    LivingKnockbackEvent, MobSpawnedEvent, Placement, PlayerLoggedInEvent, RegisterCommandsEvent,
    RegisterConfigsEvent, RunModCommandEvent, ServerStoppingEvent, ServerTickEvent, ServerTickPhase,
    CommandInvocation, CommandSource, Config, ConfigKind, ConfigLoadingEvent,
    ConfigReloadingEvent, ConfigUnloadingEvent, Authority, WorldEpoch, TickId,
    Victim, KnockbackEntry, PermissionLevel, EntityRef, DimensionKey,
};
use mod_api::__private::{__bridge_item_key, __bridge_config_file, __bridge_lifecycle_context};
use serde_json::{Value, json};

static VM: OnceLock<JavaVM> = OnceLock::new();
static BRIDGE_CLASS: OnceLock<GlobalRef> = OnceLock::new();
static HOOKS: OnceLock<Box<dyn Hooks>> = OnceLock::new();
static INIT: OnceLock<()> = OnceLock::new();

const BRIDGE_CLASS_NAME: &str = "com/goodday360/justanotherbosses/NativeBridge";

fn epoch() -> WorldEpoch {
    WorldEpoch::new(1)
}

fn ensure_transport() {
    set_transport(Some(std::rc::Rc::new(java_host_call)));
}

fn java_host_call(id: u32, input: &[u8]) -> Vec<u8> {
    let Some(vm) = VM.get() else { return Vec::new(); };
    let Some(class) = BRIDGE_CLASS.get() else { return Vec::new(); };
    let Ok(mut env) = vm.get_env() else { return Vec::new(); };
    let result = (|| -> jni::errors::Result<Vec<u8>> {
        let arr = env.byte_array_from_slice(input)?;
        let arr_obj: &jni::objects::JObject = arr.as_ref();
        let ret = env.call_static_method(
            class,
            "hostCall",
            "(I[B)[B",
            &[JValue::Int(id as i32), JValue::Object(arr_obj)],
        )?;
        let obj = ret.l()?;
        let bytes = unsafe { JByteArray::from_raw(obj.into_raw()) };
        let len = env.get_array_length(&bytes)?;
        let mut buf = vec![0i8; len.max(0) as usize];
        env.get_byte_array_region(&bytes, 0, &mut buf)?;
        Ok(buf.into_iter().map(|b| b as u8).collect())
    })();
    match result {
        Ok(v) => v,
        Err(e) => {
            eprintln!("just_another_bosses bridge: host call {id} failed: {e}");
            Vec::new()
        }
    }
}

fn hooks() -> &'static dyn Hooks {
    &**HOOKS.get_or_init(|| crate::hooks())
}

fn init_inner() {
    let _ = mod_api::__private::initialize();
    ensure_transport();
    let mut guest = Guest;
    let cx = mod_api::RegistrationContext::new();
    hooks().register(&mut guest, &cx);
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_goodday360_justanotherbosses_NativeBridge_init(
    mut env: JNIEnv,
    _class: JClass,
) {
    if INIT.get().is_some() {
        return;
    }
    let _ = catch_unwind(AssertUnwindSafe(|| {
        let vm = env.get_java_vm().expect("java vm");
        let class = env.find_class(BRIDGE_CLASS_NAME).expect("bridge class");
        let global = env.new_global_ref(class).expect("global class ref");
        let _ = VM.set(vm);
        let _ = BRIDGE_CLASS.set(global);
        init_inner();
        let _ = INIT.set(());
    }));
}

fn s(v: &Value, key: &str) -> String {
    v.get(key).and_then(Value::as_str).unwrap_or("").to_owned()
}

fn u(v: &Value, key: &str) -> u32 {
    v.get(key).and_then(Value::as_u64).unwrap_or(0) as u32
}

fn i(v: &Value, key: &str) -> i32 {
    v.get(key).and_then(Value::as_i64).unwrap_or(0) as i32
}

fn b(v: &Value, key: &str) -> bool {
    v.get(key).and_then(Value::as_bool).unwrap_or(false)
}

fn f32v(v: &Value, key: &str) -> f32 {
    v.get(key).and_then(Value::as_f64).unwrap_or(0.0) as f32
}

fn arr3f64(v: &Value, key: &str) -> [f64; 3] {
    let a = v.get(key).and_then(Value::as_array);
    let g = |n: usize| a.and_then(|a| a.get(n)).and_then(Value::as_f64).unwrap_or(0.0);
    [g(0), g(1), g(2)]
}

fn arr3i32(v: &Value, key: &str) -> [i32; 3] {
    let a = v.get(key).and_then(Value::as_array);
    let g = |n: usize| a.and_then(|a| a.get(n)).and_then(Value::as_i64).unwrap_or(0) as i32;
    [g(0), g(1), g(2)]
}

fn hex_u128(v: &Value, key: &str) -> u128 {
    let text = s(v, key);
    let text = text.strip_prefix("0x").unwrap_or(&text);
    u128::from_str_radix(text, 16).unwrap_or(0)
}

struct JsonSource {
    damage_type: String,
    causing: i32,
    direct: i32,
    position: Option<[f64; 3]>,
}

impl JsonSource {
    fn parse(v: &Value, key: &str) -> Option<Self> {
        let o = v.get(key)?;
        Some(Self {
            damage_type: s(o, "damage_type"),
            causing: i(o, "causing"),
            direct: i(o, "direct"),
            position: o.get("position").and_then(Value::as_array).map(|a| {
                let g = |n: usize| a.get(n).and_then(Value::as_f64).unwrap_or(0.0);
                [g(0), g(1), g(2)]
            }),
        })
    }
}

fn hook_inner(id: i32, text: &str) -> Value {
    let v: Value = serde_json::from_str(text).unwrap_or(Value::Null);
    let mut guest = Guest;
    match id {
        1 => {
            // server_tick
            let authority = match i(&v, "authority") {
                1 => Authority::IntegratedServer,
                2 => Authority::DedicatedServer,
                _ => Authority::DedicatedServer,
            };
            let ctx = __bridge_lifecycle_context(
                authority,
                epoch(),
                TickId::new(v.get("tick").and_then(Value::as_u64).unwrap_or(0)),
            );
            let mut event = ServerTickEvent {
                context: &ctx,
                phase: ServerTickPhase::ServerTickEnd { world_running: b(&v, "world_running") },
            };
            hooks().server_tick(&mut guest, &mut event);
            json!({})
        }
        2 => {
            // entity_join_level
            let dimension = s(&v, "dimension");
            let kind = s(&v, "kind");
            let pos = arr3f64(&v, "pos");
            let mut event = EntityJoinLevelEvent {
                dimension: &dimension,
                entity: u(&v, "entity"),
                kind: &kind,
                pos,
                loaded_from_disk: b(&v, "loaded_from_disk"),
                cancelled: false,
            };
            let flow = hooks().entity_join_level(&mut guest, &mut event);
            json!({ "cancel": matches!(flow, Flow::Cancel) })
        }
        3 => {
            // entity_leave_level
            let dimension = s(&v, "dimension");
            let kind = s(&v, "kind");
            let reason = match i(&v, "reason") {
                0 => LeaveReason::Killed,
                1 => LeaveReason::Discarded,
                2 => LeaveReason::UnloadedToChunk,
                3 => LeaveReason::UnloadedWithPlayer,
                _ => LeaveReason::ChangedDimension,
            };
            let mut event = EntityLeaveLevelEvent {
                dimension: &dimension,
                entity: u(&v, "entity"),
                kind: &kind,
                reason,
                stack: None,
            };
            hooks().entity_leave_level(&mut guest, &mut event);
            json!({})
        }
        4 => {
            // entity_travel_to_dimension
            let dimension = s(&v, "dimension");
            let cause = s(&v, "cause");
            let mut event = EntityTravelToDimensionEvent {
                entity: EntityRef::new(epoch(), u(&v, "entity")),
                dimension: &dimension,
                cause: &cause,
                cancelled: false,
            };
            let flow = hooks().entity_travel_to_dimension(&mut guest, &mut event);
            json!({ "cancel": matches!(flow, Flow::Cancel) })
        }
        5 => {
            // player_logged_in
            let name = s(&v, "name");
            let mut event = PlayerLoggedInEvent {
                player: hex_u128(&v, "uuid"),
                name: &name,
            };
            hooks().player_logged_in(&mut guest, &mut event);
            json!({})
        }
        6 => {
            // data_pack_files
            let mut files: Vec<(String, Vec<u8>)> = Vec::new();
            let mut event = DataPackFilesEvent { files: &mut files };
            hooks().data_pack_files(&mut guest, &mut event);
            let out: Vec<Value> = files
                .into_iter()
                .map(|(path, data)| json!({"path": path, "text": String::from_utf8_lossy(&data)}))
                .collect();
            json!({ "files": out })
        }
        7 => {
            // menu_clicked
            let mut event = mod_api::MenuClickedEvent {
                uuid: hex_u128(&v, "uuid"),
                window: i(&v, "window"),
                slot: i(&v, "slot"),
                button: i(&v, "button"),
                mode: i(&v, "mode"),
            };
            hooks().menu_clicked(&mut guest, &mut event);
            json!({})
        }
        8 => {
            // menu_closed
            let mut event = mod_api::MenuClosedEvent {
                uuid: hex_u128(&v, "uuid"),
                window: i(&v, "window"),
            };
            hooks().menu_closed(&mut guest, &mut event);
            json!({})
        }
        9 => {
            // server_stopping
            hooks().server_stopping(&mut guest, &mut ServerStoppingEvent { dedicated: b(&v, "dedicated") });
            json!({})
        }
        10 => {
            // living_death
            let kind = s(&v, "kind");
            let src = JsonSource::parse(&v, "source").unwrap_or(JsonSource {
                damage_type: String::new(),
                causing: 0,
                direct: 0,
                position: None,
            });
            let source = HurtSource {
                damage_type: &src.damage_type,
                causing: src.causing,
                direct: src.direct,
                position: src.position,
            };
            let mut event = LivingDeathEvent {
                entity: u(&v, "entity"),
                kind: &kind,
                source: &source,
                weapon: None,
                cancelled: false,
            };
            let flow = hooks().living_death(&mut guest, &mut event);
            json!({ "cancel": matches!(flow, Flow::Cancel) })
        }
        11 => {
            // living_drops
            let kind = s(&v, "kind");
            let src = JsonSource::parse(&v, "source").unwrap_or(JsonSource {
                damage_type: String::new(),
                causing: 0,
                direct: 0,
                position: None,
            });
            let source = HurtSource {
                damage_type: &src.damage_type,
                causing: src.causing,
                direct: src.direct,
                position: src.position,
            };
            let mut drops: Vec<ItemDrop> = Vec::new();
            if let Some(list) = v.get("drops").and_then(Value::as_array) {
                for d in list {
                    let slot = u(d, "item");
                    let count = u(d, "count").max(1);
                    let stack = mod_api::ItemStack::new(__bridge_item_key(slot), count)
                        .unwrap_or_else(|| mod_api::ItemStack::of(__bridge_item_key(slot)));
                    drops.push(ItemDrop::new(stack, [0.0; 3], [0.0; 3], 0));
                }
            }
            let mut event = LivingDropsEvent {
                entity: u(&v, "entity"),
                kind: &kind,
                player: None,
                source: &source,
                recently_hit: false,
                drops: &mut drops,
                cancelled: false,
            };
            let flow = hooks().living_drops(&mut guest, &mut event);
            let counts: Vec<u32> = drops.iter().map(|d| d.stack.count()).collect();
            json!({ "cancel": matches!(flow, Flow::Cancel), "counts": counts })
        }
        12 => {
            // living_experience_drop
            let kind = s(&v, "kind");
            let original = i(&v, "original");
            let mut amount = i(&v, "amount");
            let mut event = LivingExperienceDropEvent {
                entity: u(&v, "entity"),
                kind: &kind,
                attacking_player: None,
                original,
                amount,
                cancelled: false,
            };
            let flow = hooks().living_experience_drop(&mut guest, &mut event);
            amount = event.amount;
            json!({ "cancel": matches!(flow, Flow::Cancel), "amount": amount })
        }
        13 => {
            // living_incoming_damage
            let kind = s(&v, "kind");
            let src = JsonSource::parse(&v, "source").unwrap_or(JsonSource {
                damage_type: String::new(),
                causing: 0,
                direct: 0,
                position: None,
            });
            let source = HurtSource {
                damage_type: &src.damage_type,
                causing: src.causing,
                direct: src.direct,
                position: src.position,
            };
            let victim = Victim { position: [0.0; 3], view: [0.0, 0.0, 1.0] };
            let mut container = DamageContainer::new(f32v(&v, "amount"));
            let mut event = LivingIncomingDamageEvent {
                entity: i(&v, "entity"),
                kind: &kind,
                source: &source,
                victim: &victim,
                weapon: None,
                container: &mut container,
                cancelled: false,
            };
            let flow = hooks().living_incoming_damage(&mut guest, &mut event);
            json!({ "cancel": matches!(flow, Flow::Cancel) })
        }
        14 => {
            // living_knockback
            let kind = s(&v, "kind");
            let src = JsonSource::parse(&v, "source").unwrap_or(JsonSource {
                damage_type: String::new(),
                causing: 0,
                direct: 0,
                position: None,
            });
            let source = HurtSource {
                damage_type: &src.damage_type,
                causing: src.causing,
                direct: src.direct,
                position: src.position,
            };
            let mut event = LivingKnockbackEvent {
                entity: i(&v, "entity"),
                kind: &kind,
                source: &source,
                attacker: 0,
                attacker_main: None,
                attacker_off: None,
                entry: KnockbackEntry::Full,
                strength: 0.0,
                x: 0.0,
                z: 0.0,
                cancelled: false,
            };
            let flow = hooks().living_knockback(&mut guest, &mut event);
            json!({ "cancel": matches!(flow, Flow::Cancel) })
        }
        15 => {
            // living_damage_pre
            let kind = s(&v, "kind");
            let src = JsonSource::parse(&v, "source").unwrap_or(JsonSource {
                damage_type: String::new(),
                causing: 0,
                direct: 0,
                position: None,
            });
            let source = HurtSource {
                damage_type: &src.damage_type,
                causing: src.causing,
                direct: src.direct,
                position: src.position,
            };
            let amount = f32v(&v, "amount");
            let mut container = DamageContainer::new(amount);
            let mut event = LivingDamagePreEvent {
                entity: i(&v, "entity"),
                kind: &kind,
                source: &source,
                container: &mut container,
            };
            hooks().living_damage_pre(&mut guest, &mut event);
            json!({ "new_damage": container.new_damage() })
        }
        16 => {
            // living_damage_post
            let kind = s(&v, "kind");
            let src = JsonSource::parse(&v, "source").unwrap_or(JsonSource {
                damage_type: String::new(),
                causing: 0,
                direct: 0,
                position: None,
            });
            let source = HurtSource {
                damage_type: &src.damage_type,
                causing: src.causing,
                direct: src.direct,
                position: src.position,
            };
            let container = DamageContainer::__bridge(f32v(&v, "health_damage"), f32v(&v, "health_damage"));
            let mut event = LivingDamagePostEvent {
                entity: i(&v, "entity"),
                kind: &kind,
                source: &source,
                container: &container,
            };
            hooks().living_damage_post(&mut guest, &mut event);
            json!({})
        }
        17 => {
            // entity_place
            let pos = arr3i32(&v, "pos");
            let state = mod_api::BlockState::__bridge(u(&v, "state_block"), u(&v, "state_ord") as u16);
            let against = mod_api::BlockState::__bridge(u(&v, "against_block"), u(&v, "against_ord") as u16);
            let placer = v.get("placer").and_then(Value::as_u64).map(|id| EntityRef::new(epoch(), id as u32));
            let mut event = EntityPlaceEvent {
                placer,
                pos: BlockPos { x: pos[0], y: pos[1], z: pos[2] },
                state,
                placed_against: against,
                placement: Placement::Single,
                cancelled: false,
            };
            let flow = hooks().entity_place(&mut guest, &mut event);
            json!({ "cancel": matches!(flow, Flow::Cancel) })
        }
        18 => {
            // attack_entity
            let dimension = s(&v, "dimension");
            let kind = s(&v, "kind");
            let pos = arr3f64(&v, "pos");
            let mut event = AttackEntityEvent {
                dimension: &dimension,
                entity: i(&v, "entity"),
                kind: &kind,
                pos,
                cancelled: false,
            };
            let flow = hooks().attack_entity(&mut guest, &mut event);
            json!({ "cancel": matches!(flow, Flow::Cancel) })
        }
        19 => {
            // living_heal
            let amount = f32v(&v, "amount");
            let living = Guest;
            let mut event = LivingHealEvent {
                entity: u(&v, "entity"),
                living: &living,
                amount,
                cancelled: false,
            };
            let flow = hooks().living_heal(&living, &mut event);
            json!({ "cancel": matches!(flow, Flow::Cancel), "amount": event.amount })
        }
        20 => {
            // mob_spawned
            let dimension = s(&v, "dimension");
            let kind = s(&v, "kind");
            let pos = arr3f64(&v, "pos");
            let mut event = MobSpawnedEvent {
                dimension: &dimension,
                kind: &kind,
                pos,
                natural: b(&v, "natural"),
            };
            hooks().mob_spawned(&mut guest, &mut event);
            json!({})
        }
        30 => {
            // register_configs
            let mut configs: Vec<Config> = Vec::new();
            let mut event = RegisterConfigsEvent { configs: &mut configs };
            hooks().register_configs(HostSide::Server(&mut guest), &mut event);
            let out: Vec<Value> = configs
                .into_iter()
                .map(|c| {
                    let kind = match c.kind {
                        ConfigKind::Client => 0,
                        ConfigKind::Common => 1,
                        ConfigKind::Server => 2,
                        _ => 2,
                    };
                    json!({
                        "mod_id": c.mod_id,
                        "kind": kind,
                        "file": c.file,
                        "default": c.default,
                    })
                })
                .collect();
            json!({ "configs": out })
        }
        31 => {
            // config_loading
            let file = __bridge_config_file(
                s(&v, "mod_id"),
                match i(&v, "kind") { 0 => ConfigKind::Client, 1 => ConfigKind::Common, _ => ConfigKind::Server },
                s(&v, "file"),
                s(&v, "text"),
            );
            let mut event = ConfigLoadingEvent { config: &file };
            hooks().config_loading(HostSide::Server(&mut guest), &mut event);
            json!({})
        }
        32 => {
            // config_reloading
            let file = __bridge_config_file(
                s(&v, "mod_id"),
                match i(&v, "kind") { 0 => ConfigKind::Client, 1 => ConfigKind::Common, _ => ConfigKind::Server },
                s(&v, "file"),
                s(&v, "text"),
            );
            let mut event = ConfigReloadingEvent { config: &file };
            hooks().config_reloading(HostSide::Server(&mut guest), &mut event);
            json!({})
        }
        33 => {
            // config_unloading
            let file = __bridge_config_file(
                s(&v, "mod_id"),
                match i(&v, "kind") { 0 => ConfigKind::Client, 1 => ConfigKind::Common, _ => ConfigKind::Server },
                s(&v, "file"),
                String::new(),
            );
            let mut event = ConfigUnloadingEvent { config: &file };
            hooks().config_unloading(&mut guest, &mut event);
            json!({})
        }
        34 => {
            // register_commands
            let mut commands: Vec<mod_api::Command> = Vec::new();
            let mut event = RegisterCommandsEvent { commands: &mut commands };
            hooks().register_commands(&mut guest, &mut event);
            let out: Vec<Value> = commands
                .iter()
                .map(|c| json!({"usage": c.usage, "level": c.level}))
                .collect();
            json!({ "commands": out })
        }
        35 => {
            // run_mod_command
            let uuid = hex_u128(&v, "uuid");
            let entity = u(&v, "entity");
            let permission = PermissionLevel::from_level(i(&v, "permission"));
            let ent = EntityRef::new(epoch(), entity);
            let player = mod_api::__private::game::player_ref(ent, uuid);
            let source = if entity != 0 && uuid != 0 {
                CommandSource::Player { player, permission }
            } else {
                CommandSource::Console { permission }
            };
            let mut invocation = CommandInvocation::new(
                vec![s(&v, "literal")],
                Vec::new(),
                DimensionKey::OVERWORLD,
                arr3f64(&v, "pos"),
            );
            if entity != 0 && uuid != 0 {
                invocation = invocation.with_player(player);
            }
            let mut event = RunModCommandEvent {
                source: &source,
                command: &invocation,
                cancelled: false,
            };
            let flow = hooks().run_mod_command(&mut guest, &mut event);
            json!({ "cancel": matches!(flow, Flow::Cancel) })
        }
        _ => json!({"__error": format!("unknown hook {id}")}),
    }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_goodday360_justanotherbosses_NativeBridge_hook(
    mut env: JNIEnv,
    _class: JClass,
    hook_id: jint,
    json: JString,
) -> jstring {
    ensure_transport();
    let text: String = match env.get_string(&json) {
        Ok(s) => s.into(),
        Err(_) => String::new(),
    };
    let outcome = catch_unwind(AssertUnwindSafe(|| hook_inner(hook_id, &text)));
    let result = match outcome {
        Ok(v) => v.to_string(),
        Err(_) => json!({"__error": format!("panic in hook {hook_id}")}).to_string(),
    };
    env.new_string(result)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}
