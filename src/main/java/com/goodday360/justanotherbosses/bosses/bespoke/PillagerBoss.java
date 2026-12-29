package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.api.BossBrain;
import com.goodday360.justanotherbosses.api.BossContext;
import com.goodday360.justanotherbosses.bosses.bespoke.BespokeFx.Voices;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Look;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Note;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Pose;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Prop;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Style;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import com.goodday360.justanotherbosses.core.WornArmor;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Raid Captain / The Raid Unending: exact port of {@code rust/src/bosses/pillager/**}. */
public final class PillagerBoss implements BossBrain {
	private static final String NAME = "pillager";
	private static final double REACH = 44.0;
	private static final String VOICE = "minecraft:event.raid.horn";
	private static final int FIRST_COOLDOWN = 35;
	private static final int LOCK = 7;
	private static final int AIM = 0xC23B3B;
	private static final int LOCKED = 0xFFD26A;
	private static final Look AIM_LOOK = BespokeFx.dust(AIM, 1.4f);
	private static final Look LOCKED_LOOK = BespokeFx.dust(LOCKED, 1.8f);

	private static final List<Phases.PhaseSpec> PHASE_SPECS = List.of(
		new Phases.PhaseSpec("phase_1", "The Raid Captain", "red", 35.0, null,
			"The captain falls, and the horn has not stopped.",
			"", "", "dark_red", 1.64,
			"You have walked into a raid that never ended."),
		new Phases.PhaseSpec("phase_2", "The Raid Unending", "yellow", 65.0, 7.0,
			"The raid is over, and the horn will call no one else.",
			"The Rift Opens", "The Raid Unending", "dark_red", 1.64,
			"The Rift answers the horn, and the raid does not end."));

	private static final Note[] ARRIVE_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.pillager.ambient", 0.5f, 4.5f),
		BespokeFx.hit(0, "event.raid.horn", 0.55f, 4.0f),
		BespokeFx.hit(6, "item.mace.smash_ground", 0.55f, 4.0f),
		BespokeFx.roll(8, "block.wood.break", 0.6f, 3.0f, 4, 4, 0.06f),
		BespokeFx.hit(18, "item.goat_horn.sound.1", 0.5f, 4.0f));
	private static final Note[] DEATH_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.pillager.death", 0.5f, 5.0f),
		BespokeFx.hit(0, "event.raid.horn", 0.7f, 4.0f),
		BespokeFx.roll(2, "block.wood.break", 0.55f, 4.0f, 5, 3, -0.03f),
		BespokeFx.hit(20, "item.goat_horn.sound.6", 0.6f, 4.0f));
	private static final Note[] BLOW_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "item.goat_horn.sound.5", 0.5f, 5.0f),
		BespokeFx.hit(0, "entity.pillager.ambient", 0.55f, 4.0f),
		BespokeFx.roll(2, "event.raid.horn", 0.6f, 3.0f, 2, 8, 0.04f),
		BespokeFx.hit(14, "item.goat_horn.sound.0", 0.55f, 4.5f));
	private static final Note[] ANSWER_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "event.raid.horn", 0.5f, 5.0f),
		BespokeFx.hit(0, "entity.pillager.celebrate", 0.6f, 4.0f),
		BespokeFx.roll(2, "entity.pillager.ambient", 0.6f, 3.5f, 3, 4, 0.06f),
		BespokeFx.hit(10, "item.goat_horn.sound.4", 0.55f, 4.5f));
	private static final Note[] BROKEN_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "item.goat_horn.sound.0", 1.8f, 3.5f),
		BespokeFx.hit(1, "block.wood.break", 0.7f, 3.5f),
		BespokeFx.hit(2, "block.fire.extinguish", 0.55f, 4.0f),
		BespokeFx.roll(4, "entity.pillager.hurt", 0.7f, 3.0f, 2, 6, -0.05f));
	private static final Note[] MARK_CALL = BespokeFx.score(
		BespokeFx.hit(0, "entity.pillager.ambient", 0.55f, 4.0f),
		BespokeFx.hit(0, "item.crossbow.loading_start", 0.5f, 3.5f),
		BespokeFx.roll(4, "block.wood.step", 0.8f, 2.5f, 4, 5, 0.08f),
		BespokeFx.hit(16, "item.goat_horn.sound.1", 0.55f, 3.5f));
	private static final Note[] MARK_CLACK = BespokeFx.score(
		BespokeFx.hit(0, "item.crossbow.loading_end", 0.5f, 4.0f),
		BespokeFx.hit(1, "block.iron_trapdoor.close", 0.6f, 3.0f));
	private static final Note[] MARK_STAB = BespokeFx.score(
		BespokeFx.hit(0, "entity.arrow.shoot", 0.5f, 5.0f),
		BespokeFx.hit(0, "entity.player.attack.strong", 0.6f, 4.0f),
		BespokeFx.hit(1, "block.wood.break", 0.5f, 4.0f),
		BespokeFx.hit(2, "entity.arrow.hit", 0.5f, 4.5f));
	private static final Note[] VOLLEY_DRAW = BespokeFx.score(
		BespokeFx.hit(0, "item.crossbow.loading_middle", 0.5f, 4.0f),
		BespokeFx.hit(0, "entity.pillager.ambient", 0.6f, 3.5f),
		BespokeFx.roll(4, "item.crossbow.loading_middle", 0.5f, 3.0f, 2, 6, 0.1f),
		BespokeFx.hit(12, "item.goat_horn.sound.4", 0.55f, 3.5f));
	private static final Note[] VOLLEY_LOOSE = BespokeFx.score(
		BespokeFx.hit(0, "item.crossbow.shoot", 0.5f, 5.0f),
		BespokeFx.hit(1, "entity.arrow.shoot", 0.6f, 4.0f),
		BespokeFx.roll(3, "entity.arrow.shoot", 0.55f, 3.5f, 3, 2, 0.08f));
	private static final Note[] VOLLEY_FALL = BespokeFx.score(
		BespokeFx.hit(0, "entity.arrow.hit", 0.5f, 3.5f),
		BespokeFx.hit(0, "block.wood.break", 0.65f, 2.5f),
		BespokeFx.hit(1, "entity.pillager.ambient", 0.8f, 1.6f));
	private static final Note[] BARRAGE_DRAW = BespokeFx.score(
		BespokeFx.hit(0, "entity.pillager.celebrate", 0.6f, 4.0f),
		BespokeFx.roll(0, "item.crossbow.loading_middle", 0.5f, 3.5f, 3, 5, 0.08f),
		BespokeFx.hit(10, "item.goat_horn.sound.0", 0.55f, 3.5f));
	private static final Note[] BARRAGE_BOLT = BespokeFx.score(
		BespokeFx.hit(0, "item.crossbow.shoot", 0.5f, 4.5f),
		BespokeFx.hit(0, "entity.arrow.shoot", 0.55f, 4.0f),
		BespokeFx.hit(1, "block.wood.hit", 0.7f, 2.5f));
	private static final Note[] KEG_THROW = BespokeFx.score(
		BespokeFx.hit(0, "entity.pillager.celebrate", 0.65f, 4.0f),
		BespokeFx.hit(0, "item.firecharge.use", 0.55f, 3.5f),
		BespokeFx.roll(4, "block.fire.ambient", 0.7f, 2.5f, 5, 4, 0.05f),
		BespokeFx.hit(12, "item.goat_horn.sound.3", 0.55f, 3.5f));
	private static final Note[] KEG_BOOM = BespokeFx.score(
		BespokeFx.hit(0, "entity.generic.explode", 0.6f, 5.0f),
		BespokeFx.roll(0, "block.fire.ambient", 0.55f, 4.0f, 6, 3, 0.06f),
		BespokeFx.roll(2, "block.lava.pop", 0.65f, 3.0f, 4, 4, -0.05f));
	private static final Note[] KEG_BURN = BespokeFx.score(
		BespokeFx.roll(0, "block.fire.ambient", 0.6f, 2.5f, 6, 8, -0.04f),
		BespokeFx.hit(0, "block.fire.extinguish", 0.75f, 2.5f));
	private static final Note[] SMOKE_THROW = BespokeFx.score(
		BespokeFx.hit(0, "block.fire.extinguish", 0.6f, 4.0f),
		BespokeFx.hit(0, "item.firecharge.use", 0.65f, 3.5f),
		BespokeFx.roll(3, "block.powder_snow.step", 0.9f, 2.5f, 4, 3, 0.1f),
		BespokeFx.hit(8, "entity.enderman.teleport", 0.6f, 4.0f));
	private static final Note[] SMOKE_PUFF = BespokeFx.score(
		BespokeFx.hit(0, "entity.enderman.teleport", 0.55f, 4.5f),
		BespokeFx.hit(1, "block.fire.extinguish", 0.5f, 4.0f),
		BespokeFx.roll(2, "block.powder_snow.break", 0.8f, 2.5f, 4, 3, 0.06f));
	private static final Note[] SMOKE_FEINT = BespokeFx.score(
		BespokeFx.hit(0, "item.crossbow.loading_end", 0.6f, 3.5f),
		BespokeFx.hit(6, "item.crossbow.shoot", 0.55f, 4.0f),
		BespokeFx.hit(7, "entity.arrow.shoot", 0.6f, 3.5f));
	private static final Note[] WIND_TURN = BespokeFx.score(
		BespokeFx.hit(0, "entity.pillager.hurt", 0.5f, 5.0f),
		BespokeFx.hit(0, "item.goat_horn.sound.5", 0.5f, 5.0f),
		BespokeFx.roll(3, "event.raid.horn", 0.6f, 3.5f, 2, 10, 0.04f),
		BespokeFx.roll(8, "item.mace.smash_ground", 0.55f, 3.0f, 5, 6, 0.03f),
		BespokeFx.hit(26, "item.goat_horn.sound.7", 0.5f, 5.0f),
		BespokeFx.hit(28, "entity.generic.explode", 0.6f, 4.0f));
	private static final Note[] WIND_CRACK = BespokeFx.score(
		BespokeFx.hit(0, "entity.pillager.celebrate", 0.5f, 4.5f),
		BespokeFx.roll(0, "entity.arrow.shoot", 0.55f, 4.0f, 4, 2, 0.08f),
		BespokeFx.hit(2, "block.wood.break", 0.6f, 4.0f));

	private static final int STATE_IDLE = 0;
	private static final int STATE_RECOVERING = 1;
	private static final int STATE_ATTACKING = 2;
	private static final int STATE_RISING = 3;
	private static final int STATE_DEAD = 4;

	private final Rng rng;
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final BespokeUtil.Bar bar = new BespokeUtil.Bar("The Raid Captain", BossEvent.BossBarColor.RED);
	private final BespokeFx.Cadence cadence = new BespokeFx.Cadence();
	private final WornArmor worn = new WornArmor();
	private final Set<Integer> spawned = new HashSet<>();
	private final List<Integer> adds = new ArrayList<>();
	private final List<Prop> pieces = new ArrayList<>();

	private int phase;
	private boolean loaded;
	private boolean dead;
	private int state = STATE_IDLE;
	private int stateLeft;
	private int cooldown = FIRST_COOLDOWN;
	private int attackTicks;
	private int settingsIn;
	private int sizeIn;
	private int aggroIn;
	private boolean paused;
	private boolean enraged;
	private boolean secondWind;
	private int hornIn;
	private int brainTick;
	private double spin;
	private KitCore.Playing introSound;
	private UUID lastTarget;
	private Move attack;
	private Phases.Phase cachedPhase;
	private int cacheIn;
	private float fraction = 1f;
	private int riseTick;

	private interface Move {
		boolean tick(BossContext cx, Rng rng);

		default void cleanUp(BossContext cx) {
		}
	}

	private interface ValidCheck {
		boolean valid();
	}

	public PillagerBoss(LivingEntity entity) {
		this.rng = new Rng(entity.getId());
	}

	private Phases.Phase currentPhase() {
		cacheIn--;
		if (cachedPhase != null && cacheIn > 0) return cachedPhase;
		cachedPhase = PHASE_SPECS.get(Math.min(phase, PHASE_SPECS.size() - 1)).load(NAME);
		cacheIn = 20;
		return cachedPhase;
	}

	private double phaseMax(BossContext cx) {
		int players = Math.max(1, BespokeUtil.aliveFighters(cx, REACH));
		double total = BespokeUtil.healthScaleTotal(cfg, 21.0, false, false, 24.0, players, REACH);
		return Math.max(20.0, total * (phase == 0 ? 0.35 : 0.65));
	}

	private void refreshHealth(BossContext cx, boolean reset) {
		LivingEntity e = cx.entity();
		double oldMax = Math.max(1.0, e.getMaxHealth());
		float frac = reset ? 1.0f : (float) Math.min(1.0, e.getHealth() / oldMax);
		double max = phaseMax(cx);
		BespokeUtil.setMaxHealth(e, max);
		if (reset) e.setHealth((float) max);
		else e.setHealth((float) Math.min(max, Math.max(1.0, max * frac)));
	}

	private void pause(Mob mob, boolean p) {
		if (mob == null || paused == p) return;
		paused = p;
		mob.setNoAi(p);
	}

	private boolean lastPhase() {
		return phase + 1 >= PHASE_SPECS.size();
	}

	private void configTick(BossContext cx) {
		cfg.tick();
	}

	// ---- attributes / gear ----

	private static double[] vanillaArmor(String id) {
		return switch (id) {
			case "minecraft:leather_helmet", "minecraft:leather_boots" -> new double[] {1, 0};
			case "minecraft:leather_chestplate" -> new double[] {3, 0};
			case "minecraft:leather_leggings" -> new double[] {2, 0};
			case "minecraft:chainmail_helmet", "minecraft:chainmail_boots" -> new double[] {2, 0};
			case "minecraft:chainmail_chestplate" -> new double[] {5, 0};
			case "minecraft:chainmail_leggings" -> new double[] {4, 0};
			case "minecraft:iron_helmet", "minecraft:iron_boots" -> new double[] {2, 0};
			case "minecraft:iron_chestplate" -> new double[] {6, 0};
			case "minecraft:iron_leggings" -> new double[] {5, 0};
			case "minecraft:golden_helmet", "minecraft:golden_boots" -> new double[] {2, 0};
			case "minecraft:golden_chestplate" -> new double[] {5, 0};
			case "minecraft:golden_leggings" -> new double[] {3, 0};
			case "minecraft:diamond_helmet", "minecraft:diamond_boots" -> new double[] {3, 2};
			case "minecraft:diamond_chestplate" -> new double[] {8, 2};
			case "minecraft:diamond_leggings" -> new double[] {6, 2};
			case "minecraft:netherite_helmet", "minecraft:netherite_boots" -> new double[] {3, 3};
			case "minecraft:netherite_chestplate" -> new double[] {8, 3};
			case "minecraft:netherite_leggings" -> new double[] {6, 3};
			case "minecraft:turtle_helmet" -> new double[] {2, 0};
			default -> new double[] {0, 0};
		};
	}

	private double[] wornGear(LivingEntity e) {
		double armor = 0, tough = 0;
		for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
			EquipmentSlot.FEET}) {
			ItemStack stack = e.getItemBySlot(slot);
			if (stack.isEmpty()) continue;
			var key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
			String itemId = key == null ? "" : key.toString();
			double[] a = vanillaArmor(itemId);
			armor += a[0];
			tough += a[1];
		}
		return new double[] {armor, tough};
	}

	private void applyAttributes(BossContext cx, LivingEntity e) {
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, cfg.d("boss", "melee_damage", 11.0));
		BespokeUtil.setAttr(e, Attributes.KNOCKBACK_RESISTANCE, cfg.d("boss", "knockback_resistance", 0.4));
		double[] gear = wornGear(e);
		double baseArmor = cfg.d("boss", "base_armor", 11.0);
		double baseTough = cfg.d("boss", "base_toughness", 4.0);
		double[] hide = BespokeUtil.bossHide(NAME, Math.max(0.0, baseArmor - gear[0]),
			Math.max(0.0, baseTough - gear[1]));
		BespokeUtil.setAttr(e, Attributes.ARMOR, hide[0]);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, hide[1]);
		e.removeEffect(MobEffects.FIRE_RESISTANCE);
	}

	private void noDrop(BossContext cx, LivingEntity e) {
		CompoundTag nbt = new CompoundTag();
		ListTag armor = new ListTag();
		for (int i = 0; i < 4; i++) armor.add(FloatTag.valueOf(0.0f));
		ListTag hands = new ListTag();
		for (int i = 0; i < 2; i++) hands.add(FloatTag.valueOf(0.0f));
		nbt.put("ArmorDropChances", armor);
		nbt.put("HandDropChances", hands);
		Fx.mergeEntityNbt(cx.server(), e, nbt);
	}

	private void dress(LivingEntity e) {
		e.setItemSlot(EquipmentSlot.HEAD, BespokeUtil.named(Items.LEATHER_HELMET, "Red Hood", true));
		e.setItemSlot(EquipmentSlot.CHEST, BespokeUtil.named(Items.LEATHER_CHESTPLATE, "Raider's Coat", true));
		e.setItemSlot(EquipmentSlot.FEET, BespokeUtil.named(Items.LEATHER_BOOTS, "Raider's Boots", true));
		e.setItemSlot(EquipmentSlot.MAINHAND, BespokeUtil.named(Items.CROSSBOW, "The Long Toll", true));
		ItemStack quiver = new ItemStack(Items.ARROW, 16);
		e.setItemSlot(EquipmentSlot.OFFHAND, quiver);
	}

	private void load(BossContext cx, Mob mob) {
		loaded = true;
		LivingEntity e = cx.entity();
		boolean risingNow = Phases.takeRising(e);
		Fx.mergeEntityNbt(cx.server(), e, Fx.persistent());
		noDrop(cx, e);
		mob.setNoAi(false);
		paused = false;
		Integer saved = Phases.savedPhase(e);
		if (saved != null) phase = Math.min(saved, PHASE_SPECS.size() - 1);
		else {
			phase = 0;
			Phases.markPhase(e, 0);
			dress(e);
			Phases.Phase def = currentPhase();
			BossUtil.say(cx.level(), e.position(), def.speaker("The Raid Captain"), def.riseLine, def.textColor, REACH);
		}
		if (risingNow) dress(e);
		applyAttributes(cx, e);
		cacheIn = 0;
		Phases.Phase def = currentPhase();
		Phases.applyName(e, def);
		Phases.applySize(e, def);
		refreshHealth(cx, true);
		if (risingNow) {
			state = STATE_RISING;
			riseTick = 0;
			pause(mob, true);
		} else if (saved == null) {
			enter(cx, e);
		}
		mob.setPersistenceRequired();
		if (!risingNow) state = STATE_IDLE;
	}

	private void enter(BossContext cx, LivingEntity e) {
		introSound = new KitCore.Playing(ARRIVE_SCORE);
		Vec3 at = cx.position();
		if (at == null) return;
		Vec3 ground = ground(cx, at);
		BespokeFx.stage(cx.level(), new KitCore.Shockwave(ground, 7.0, 14, BespokeFx.dust(AIM, 1.5f))
			.trail(Look.of("minecraft:poof")));
		BespokeFx.stage(cx.level(), new KitCore.Column(ground, 8.0, 0.7, 8, 10,
			BespokeFx.dust(LOCKED, 1.3f).spread(0.2, 0.4, 0.2).count(3)));
		BespokeFx.stage(cx.level(), new KitCore.Rain(ground, 6.0, 6.0, 4, 40,
			Look.of("minecraft:large_smoke").count(2)));
		BespokeFx.blast(cx.level(), e, BespokeFx.up(ground, 1.0), 3.0f, "minecraft:explosion",
			"minecraft:entity.generic.explode",
			new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:large_smoke", 2});
	}

	// ---- targeting ----

	private LivingEntity resolve(BossContext cx, UUID id) {
		if (id == null) return null;
		for (Player p : cx.level().players()) if (p.getUUID().equals(id)) return p;
		LivingEntity target = cx.target();
		if (target != null && target.getUUID().equals(id)) return target;
		return null;
	}

	private Vec3 aimAt(BossContext cx, UUID focus, double reach) {
		Vec3 from = cx.position();
		LivingEntity f = resolve(cx, focus);
		if (f != null && f.isAlive() && f.position().distanceTo(from) <= reach) return f.position();
		LivingEntity best = null;
		double bestD = Double.MAX_VALUE;
		for (var p : cx.fighters(reach)) {
			double d = p.position().distanceTo(from);
			if (d < bestD) {
				bestD = d;
				best = p;
			}
		}
		if (best != null) return best.position();
		LivingEntity t = cx.target();
		if (t != null && t.isAlive() && !BespokeUtil.isAlly(cx.entity(), t)
				&& t.position().distanceTo(from) <= reach) return t.position();
		return null;
	}

	private LivingEntity pickTarget(BossContext cx, double reach, UUID last) {
		Vec3 from = cx.position();
		List<LivingEntity> options = new ArrayList<>();
		for (var p : cx.fighters(reach)) if (p.isAlive()) options.add(p);
		LivingEntity t = cx.target();
		if (t != null && t.isAlive() && !options.contains(t) && !BespokeUtil.isAlly(cx.entity(), t)
				&& t.distanceToSqr(from) <= reach * reach) options.add(t);
		if (options.isEmpty()) return null;
		double[] weights = new double[options.size()];
		double total = 0;
		for (int i = 0; i < options.size(); i++) {
			double d = options.get(i).position().distanceTo(from);
			double near = 1.0 / (1.0 + d / 12.0);
			if (last != null && options.get(i).getUUID().equals(last) && options.size() > 1) near *= 0.35;
			weights[i] = near;
			total += near;
		}
		if (total <= 0) return null;
		double pick = rng.unit() * total;
		LivingEntity chosen = options.get(options.size() - 1);
		for (int i = 0; i < options.size(); i++) {
			pick -= weights[i];
			if (pick < 0) {
				chosen = options.get(i);
				break;
			}
		}
		if (cx.entity() instanceof Mob m) m.setTarget(chosen);
		return chosen;
	}

	private void aggravate(BossContext cx) {
		aggroIn--;
		if (aggroIn > 0) return;
		aggroIn = 20;
		LivingEntity t = cx.target();
		if (t instanceof Player p && p.isAlive() && !p.isCreative() && !p.isSpectator()) return;
		pickTarget(cx, REACH, null);
	}

	// ---- shared geometry ----

	private static void paletteDraw(BossContext cx, List<Vec3> pts, int left) {
		BespokeFx.draw(cx.level(), left <= LOCK ? LOCKED_LOOK : AIM_LOOK, pts);
	}

	private static Vec3 ground(BossContext cx, Vec3 at) {
		Vec3 g = BossUtil.groundBelow(cx.level(), BespokeFx.up(at, 1.0), 3.0, 8.0);
		return g != null ? g : at;
	}

	private static Vec3 landingAim(BossContext cx, Vec3 target) {
		Vec3 g = BossUtil.groundBelow(cx.level(), BespokeFx.up(target, 0.5), 2.0, 6.0);
		return g != null ? g : target;
	}

	private static double laneCover(BossContext cx, Vec3 from, double[] dir, double max, double height) {
		double d = 0.5;
		while (d <= max) {
			Vec3 p = BespokeFx.ahead(from, dir, d);
			AABB body = new AABB(p.x - 0.15, p.y + 0.25, p.z - 0.15, p.x + 0.15, p.y + height, p.z + 0.15);
			if (BossUtil.hasCollisions(cx.level(), body)) {
				return Math.max(0.5, Math.min(max, d - 0.5));
			}
			d += 0.5;
		}
		return max;
	}

	private static List<Vec3> lanePoints(Vec3 from, double[] dir, double length, double half) {
		Vec3 up = BespokeFx.up(from, 0.12);
		List<Vec3> pts = new ArrayList<>(BespokeFx.strip(up, dir, length, half, 18, 3));
		double d = 0.9;
		while (d < length) {
			pts.add(BespokeFx.up(BespokeFx.ahead(from, dir, d), 0.12));
			d += 1.5;
		}
		return pts;
	}

	private static List<Vec3> reticle(Vec3 at, double radius, int left, int total) {
		Vec3 ground = BespokeFx.up(at, 0.12);
		int n = Math.max(12, Math.min(44, (int) (radius * 7.0)));
		List<Vec3> pts = new ArrayList<>(BespokeFx.ring(ground, radius, n, 0.0));
		double grow = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
		double inner = Math.max(0.25, radius * grow);
		pts.addAll(BespokeFx.ring(ground, inner, (int) (n * grow) + 4, left * 0.12));
		Vec3 ax = BespokeFx.ahead(at, new double[] {1.0, 0.0}, -radius);
		Vec3 bx = BespokeFx.ahead(at, new double[] {1.0, 0.0}, radius);
		for (Vec3 p : BespokeFx.line(ax, bx, 7)) pts.add(BespokeFx.up(p, 0.12));
		Vec3 az = BespokeFx.ahead(at, new double[] {0.0, 1.0}, -radius);
		Vec3 bz = BespokeFx.ahead(at, new double[] {0.0, 1.0}, radius);
		for (Vec3 p : BespokeFx.line(az, bz, 7)) pts.add(BespokeFx.up(p, 0.12));
		return pts;
	}

	private static Pose arrowPose(float scale) {
		return Pose.sized(scale).turned(BespokeFx.quat(0.0f, 0.0f, 1.0f, (float) (-Math.PI / 4)));
	}

	private static List<Vec3> markPoints(Vec3 at, double radius, int left, int total) {
		Vec3 ground = BespokeFx.up(at, 0.12);
		int n = Math.max(10, Math.min(56, (int) (radius * 7.0)));
		List<Vec3> pts = new ArrayList<>(BespokeFx.ring(ground, radius, n, 0.0));
		double grow = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
		double inner = Math.max(0.25, radius * grow);
		pts.addAll(BespokeFx.ring(ground, inner, (int) ((double) n * grow) + 4, left * 0.15));
		return pts;
	}

	private static List<Vec3> nearPoints(BossContext cx, Vec3 at, double radius, double height) {
		List<Vec3> out = new ArrayList<>();
		for (LivingEntity e : BespokeFx.within(cx, at, radius, height)) out.add(e.position());
		return out;
	}

	private static List<LivingEntity> near(BossContext cx, Vec3 at, double radius) {
		return BespokeFx.within(cx, at, radius, 3.0);
	}

	private static boolean openAt(BossContext cx, Vec3 at, double height) {
		AABB body = new AABB(at.x - 0.3, at.y + 0.1, at.z - 0.3, at.x + 0.3, at.y + height, at.z + 0.3);
		return !BossUtil.hasCollisions(cx.level(), body);
	}

	private static double[] flatDirFrom(Vec3 from, Vec3 to) {
		return BespokeFx.flatDir(from, to);
	}

	// ---- brain tick/pick ----

	private void brainTick(BossContext cx, Rng rng, int phase) {
		brainTick++;
		if (hornIn > 0) hornIn--;
		pruneAdds(cx);
		if (!enraged && phase > 0) {
			enraged = true;
			secondWind = true;
		}
		ensurePieces(cx);
		spin += enraged ? 0.22 : 0.12;
		if (brainTick % 2 == 0) placePieces(cx);
		if (introSound != null) {
			Vec3 eyes = cx.eyePosition();
			if (eyes != null && !introSound.tick(cx.level(), eyes)) introSound = null;
		}
		if (brainTick % 3 == 0) {
			Vec3 at = cx.position();
			Vec3 eyes = cx.eyePosition();
			if (at != null && eyes != null) {
				BespokeFx.puff(cx.level(), Look.of("minecraft:smoke").spread(0.5, 0.8, 0.5).speed(0.02).count(2), eyes);
				BespokeFx.puff(cx.level(), BespokeFx.dust(AIM, 1.1f).spread(0.8, 0.08, 0.8).count(3),
					BespokeFx.up(at, 0.15));
			}
		}
		if (enraged && brainTick % 5 == 0) {
			Vec3 eyes = cx.eyePosition();
			if (eyes != null) {
				BespokeFx.puff(cx.level(), BespokeFx.dust(LOCKED, 1.3f).spread(0.6, 0.9, 0.6).count(4), eyes);
			}
		}
	}

	private void ensurePieces(BossContext cx) {
		if (!pieces.isEmpty() || brainTick % 20 != 0) return;
		Vec3 eyes = cx.eyePosition();
		if (eyes == null) return;
		for (int i = 0; i < 3; i++) {
			Pose pose = arrowPose(1.7f)
				.turned(BespokeFx.quat(0.0f, 0.0f, 1.0f, 0.5f))
				.turned(BespokeFx.quat(0.0f, 1.0f, 0.0f, i * 2.1f));
			Prop prop = KitCore.Prop.spawnAt(cx.level(), "item:minecraft:arrow", eyes, 0.0f, 0.0f, pose,
				Style.glowing(AIM).glide(3));
			if (prop != null) pieces.add(prop);
		}
	}

	private void placePieces(BossContext cx) {
		Vec3 eyes = cx.eyePosition();
		if (eyes == null) return;
		LivingEntity e = cx.entity();
		double width = e.getBbWidth();
		double height = e.getBbHeight();
		double radius = width * 0.85;
		double lift = height * 0.66;
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			double a = spin + i / (double) n * Math.PI * 2.0;
			double bob = Math.sin(brainTick * 0.13 + i * 1.5) * 0.1;
			Vec3 at = new Vec3(eyes.x + radius * Math.cos(a), eyes.y + lift + bob, eyes.z + radius * Math.sin(a));
			pieces.get(i).glideAt(cx.level(), at, (float) Math.toDegrees(a) + 90.0f, 0.0f, true);
		}
	}

	private boolean aliveId(BossContext cx, int id) {
		Entity e = cx.level().getEntity(id);
		return e instanceof LivingEntity le && le.isAlive();
	}

	private void pruneAdds(BossContext cx) {
		adds.removeIf(id -> !aliveId(cx, id));
	}

	private int aliveAdds(BossContext cx) {
		int n = 0;
		for (int id : adds) if (aliveId(cx, id)) n++;
		return n;
	}

	private int hornCooldownTicks() {
		return (int) Math.round(cfg.d("horn_call", "cooldown_seconds", 16.0) * 20.0);
	}

	private Move startMove(int choice, BossContext cx, Rng rng, UUID target, boolean low) {
		Move m = switch (choice) {
			case 0 -> new VolleyMove(cx, rng, target, low);
			case 1 -> new MarkMove(cx, rng, target, low);
			case 2 -> new BarrageMove(cx, rng, target, low);
			case 3 -> new KegMove(cx, rng, target, low);
			case 4 -> new SmokeMove(cx, rng, target, low);
			case 5 -> new HornMove(cx, rng, low);
			default -> null;
		};
		if (m instanceof ValidCheck vc && !vc.valid()) return null;
		return m;
	}

	private Move pick(BossContext cx, Rng rng, int phase) {
		if (secondWind) {
			Move w = new SecondWindMove(cx);
			if (!(w instanceof ValidCheck vc) || vc.valid()) {
				secondWind = false;
				return w;
			}
		}
		LivingEntity target = pickTarget(cx, REACH, lastTarget);
		if (target == null) return null;
		lastTarget = target.getUUID();
		boolean low = phase > 0;
		double roll = rng.unit();
		int choice;
		if (phase == 0) {
			choice = roll < 0.36 ? 0 : (roll < 0.72 ? 1 : 5);
		} else if (!low) {
			choice = roll < 0.28 ? 0 : roll < 0.50 ? 1 : roll < 0.75 ? 2 : roll < 0.88 ? 4 : 5;
		} else {
			choice = roll < 0.18 ? 0 : roll < 0.36 ? 1 : roll < 0.56 ? 2 : roll < 0.73 ? 3
				: roll < 0.85 ? 4 : 5;
		}
		int maxAdds = cfg.i("horn_call", "max_adds", 4);
		maxAdds = Math.max(0, Math.min(12, maxAdds));
		boolean hornReady = hornIn <= 0 && aliveAdds(cx) < maxAdds;
		if (choice == 5 && !hornReady) {
			choice = low ? 3 : (phase == 0 ? 1 : 2);
		}
		if (choice == 3 && !low) choice = 2;
		Move attack = startMove(choice, cx, rng, lastTarget, low);
		if (attack != null) {
			if (choice == 5) hornIn = hornCooldownTicks();
			return attack;
		}
		for (int fallback : new int[] {2, 0, 1, 4}) {
			if (fallback == choice) continue;
			attack = startMove(fallback, cx, rng, lastTarget, low);
			if (attack != null) return attack;
		}
		return null;
	}

	private double brainRate(int phase, float health) {
		if (phase == 0) return 0.75;
		if (health > 0.5) return 1.0;
		return 1.35;
	}

	// ---- boss tick ----

	@Override
	public void tick(BossContext cx) {
		configTick(cx);
		LivingEntity e = cx.entity();
		if (!(e instanceof Mob mob)) return;
		if (!loaded) load(cx, mob);
		if (dead) return;
		if (e.getHealth() <= 0f) {
			die(cx, false);
			return;
		}
		Phases.Phase def = currentPhase();
		boolean rising = state == STATE_RISING;
		Phases.guard(e.getId(), !lastPhase() && !rising);
		updateBar(cx, def);
		if (--settingsIn <= 0) {
			settingsIn = 20;
			applyAttributes(cx, e);
		}
		if (--sizeIn <= 0) {
			sizeIn = 20;
			Phases.applyName(e, def);
			Phases.applySize(e, def);
			refreshHealth(cx, false);
		}
		if (rising) {
			e.setPermanentlyInvulnerable(true);
			BespokeRise.playRise(cx, riseTick, VOICE, NAME, def);
			if (riseTick + 1 >= BespokeRise.RISE_TICKS) {
				pause(mob, false);
				state = STATE_IDLE;
				cooldown = FIRST_COOLDOWN;
				e.setPermanentlyInvulnerable(false);
				Phases.applySize(e, def);
				enter(cx, e);
			} else {
				riseTick++;
			}
			return;
		}
		worn.tick(cx, new WornArmor.Settings(cfg.d("boss", "armor_below_health", 0.5),
			cfg.d("boss", "armor", 12.0), cfg.d("boss", "armor_toughness", 6.0)));
		aggravate(cx);
		brainTick(cx, rng, phase);
		fraction = cx.healthFraction();

		if (state == STATE_ATTACKING) {
			pause(mob, true);
			attackTicks++;
			boolean stuck = attackTicks > 1200;
			boolean done = attack != null && attack.tick(cx, rng);
			if (stuck || done) {
				if (attack != null) attack.cleanUp(cx);
				attack = null;
				attackTicks = 0;
				pause(mob, false);
				state = STATE_RECOVERING;
				stateLeft = Math.max(1, (int) Math.round(cfg.d("boss", "recovery_seconds", 1.25) * 20.0));
			}
		} else if (state == STATE_RECOVERING) {
			pause(mob, true);
			if (stateLeft > 1) {
				stateLeft--;
			} else {
				pause(mob, false);
				double rate = brainRate(phase, fraction) * 1.2;
				cooldown = cadence.next(rng, cfg, rate);
				state = STATE_IDLE;
			}
		} else if (state == STATE_IDLE) {
			pause(mob, false);
			if (cooldown > 1) {
				cooldown--;
			} else if (BespokeUtil.victims(cx, REACH, true).isEmpty()) {
				cooldown = 20;
			} else {
				Move next = pick(cx, rng, phase);
				if (next != null) {
					attack = next;
					attackTicks = 0;
					pause(mob, true);
					state = STATE_ATTACKING;
				} else {
					cooldown = 20;
				}
			}
		}
	}

	private void updateBar(BossContext cx, Phases.Phase def) {
		LivingEntity e = cx.entity();
		bar.show(cx, e.getHealth(), e.getMaxHealth(), def.name,
			def.barColor == null ? BossEvent.BossBarColor.RED : def.barColor,
			state != STATE_RISING && def.barColor != null);
	}

	// ---- summon raider ----

	private Mob summonRaider(BossContext cx, Vec3 at, boolean glow, String name) {
		Entity entity = Fx.summonHelper(cx.level(), "minecraft:pillager", at);
		if (!(entity instanceof Mob mob)) return null;
		mob.setPersistenceRequired();
		if (glow) mob.setGlowingTag(true);
		if (name != null) {
			mob.setCustomName(Component.literal(name).withStyle(ChatFormatting.GOLD));
			mob.setCustomNameVisible(true);
		}
		spawned.add(mob.getId());
		return mob;
	}

	private void discardSpawned(BossContext cx) {
		for (int id : new ArrayList<>(spawned)) {
			Entity e = cx.level().getEntity(id);
			if (e != null) Fx.discardHelper(cx.level(), e);
		}
		spawned.clear();
		adds.clear();
	}

	// ---- Moves ----

	// ---- Raider's Mark ----

	private final class MarkMove implements Move, ValidCheck {
		final double radius;
		final double range;
		final float damage;
		final UUID focus;
		final Voices voices = new Voices();
		Vec3 at;
		int left;
		int total;
		int hold;
		boolean stopped;
		boolean tracking = true;
		boolean second;
		final boolean doSecond;
		Prop javelin;
		int after;
		int tick;
		boolean valid = true;

		MarkMove(BossContext cx, Rng rng, UUID focus, boolean enraged) {
			this.focus = focus;
			range = cfg.d("raiders_mark", "range", 36.0);
			Vec3 target = aimAt(cx, focus, range);
			if (target == null) {
				valid = false;
				at = Vec3.ZERO;
				radius = 3.2;
				damage = 15;
				doSecond = enraged;
				return;
			}
			at = ground(cx, target);
			radius = cfg.d("raiders_mark", "radius", 3.2);
			damage = (float) cfg.d("raiders_mark", "damage", 15.0);
			int aimTicks = BespokeFx.windup(rng, 22, 6, 0.0);
			hold = rng.unit() < cfg.d("raiders_mark", "hold_chance", 0.45) ? 10 + (int) (rng.unit() * 8.0) : 0;
			left = aimTicks + hold + LOCK;
			total = left;
			doSecond = enraged;
			voices.play(cx.eyePosition(), MARK_CALL);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		void stab(BossContext cx, Rng rng) {
			Vec3 from = BespokeFx.up(at, 10.0);
			for (LivingEntity e : near(cx, at, radius)) {
				BespokeFx.land(cx, e, from, damage, false, 0.7, 0.3);
			}
			BespokeFx.blast(cx.level(), cx.entity(), BespokeFx.up(at, 1.0), 4.2f, "minecraft:explosion",
				"minecraft:entity.arrow.hit",
				new Object[] {"minecraft:poof", 3}, new Object[] {"minecraft:large_smoke", 2});
			BespokeFx.stage(cx.level(), new KitCore.Shockwave(at, radius + 2.0, 9, BespokeFx.dust(AIM, 1.4f))
				.trail(Look.of("minecraft:poof")));
			BespokeFx.stage(cx.level(), new KitCore.Column(at, 6.0, 0.7, 5, 8,
				BespokeFx.dust(LOCKED, 1.4f).spread(0.3, 0.3, 0.3).count(2)));
			BespokeFx.puff(cx.level(), BespokeFx.dust(AIM, 1.8f).spread(0.8, 0.3, 0.8).speed(0.2).count(18),
				BespokeFx.up(at, 0.5));
			KitCore.Debris.burstAt(cx.level(), "minecraft:coarse_dirt", at, 5, 0.55, 0.3f, rng);
			voices.play(at, MARK_STAB);
			if (javelin != null) {
				Prop p = javelin;
				javelin = null;
				List<int[]> keys = List.of(new int[] {18}, new int[] {8});
				List<Pose> poses = List.of(arrowPose(4.5f), arrowPose(0.01f));
				BespokeFx.stage(cx.level(), new KitCore.Keyframed(p, keys, poses, 0));
			}
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			tick++;
			ServerLevel level = cx.level();
			if (after > 0) {
				after--;
				voices.tick(level);
				if (after == 0) return true;
				return false;
			}
			if (left > 0) {
				int stopAt = hold + LOCK;
				if (tracking && left > stopAt) {
					Vec3 target = aimAt(cx, focus, range);
					if (target != null) at = ground(cx, target);
				}
				if (!stopped && left == stopAt) {
					stopped = true;
					tracking = false;
					voices.play(at, MARK_CLACK);
				}
				paletteDraw(cx, reticle(at, radius, left, total), left);
				if (left <= LOCK && left % 3 == 0) {
					List<Vec3> inner = BespokeFx.ring(BespokeFx.up(at, 0.14), radius * 0.4, 10, left * 0.5);
					BespokeFx.draw(level, Look.of("minecraft:crit"), inner);
				}
				if (left == 5 && javelin == null) {
					Vec3 high = BespokeFx.up(at, 16.0);
					javelin = KitCore.Prop.spawnAt(level, "item:minecraft:arrow", high, 0.0f, 90.0f, arrowPose(4.5f),
						Style.glowing(LOCKED).glide(4));
					BespokeFx.sound(level, "entity.arrow.shoot", high, 3.0f, 0.6f);
				}
				if (left <= 4 && javelin != null) {
					double k = 1.0 - left / 4.0;
					Vec3 from = BespokeFx.up(at, 16.0);
					Vec3 to = BespokeFx.up(at, 0.9);
					Vec3 pos = from.add(to.subtract(from).scale(k));
					javelin.glideAt(level, pos, 0.0f, 90.0f, true);
				}
				left--;
				if (left == 0) {
					stab(cx, rng);
					if (doSecond && !second) {
						second = true;
						left = BespokeFx.windup(rng, 10, 4, 0.0) + LOCK;
						total = left;
						hold = 0;
						stopped = false;
						tracking = true;
						Vec3 target = aimAt(cx, focus, range);
						if (target != null) at = ground(cx, target);
						voices.play(at, MARK_CLACK);
					} else {
						after = 4;
					}
				}
			}
			voices.tick(level);
			if (left <= 0 && after == 0) return true;
			return false;
		}

		@Override
		public void cleanUp(BossContext cx) {
			if (javelin != null) {
				javelin.removeAt(cx.level());
				javelin = null;
			}
		}
	}

	// ---- Raider Volley ----

	private static final class VMark {
		Vec3 at;
		double radius;
		int left;
		final int total;

		VMark(Vec3 at, double radius, int ticks) {
			this.at = at;
			this.radius = radius;
			this.left = Math.max(1, ticks);
			this.total = Math.max(1, ticks);
		}
	}

	private final class VolleyMove implements Move, ValidCheck {
		final double damage;
		final double radius;
		final double range;
		final VoiceHolder voices = new VoiceHolder();
		final List<VMark> marks = new ArrayList<>();
		final List<Object[]> toPlace = new ArrayList<>(); // {Vec3 at, Integer delay}
		final List<Falling> falling = new ArrayList<>();
		final UUID focus;
		int placeIn;
		int wavesLeft;
		int waveSize;
		int tick;
		boolean valid = true;

		VolleyMove(BossContext cx, Rng rng, UUID focus, boolean enraged) {
			this.focus = focus;
			range = cfg.d("volley", "range", 36.0);
			Vec3 target = aimAt(cx, focus, range);
			if (target == null) {
				valid = false;
				damage = 10;
				radius = 2.5;
				return;
			}
			waveSize = Math.max(1, Math.min(12, enraged ? cfg.i("volley", "marks_low", 6)
				: cfg.i("volley", "marks", 4)));
			damage = cfg.d("volley", "damage", 10.0);
			radius = cfg.d("volley", "radius", 2.5);
			wavesLeft = enraged ? 2 : 1;
			queueWave(target, rng);
			voices.play(cx.eyePosition(), VOLLEY_DRAW);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		void queueWave(Vec3 target, Rng rng) {
			Vec3 centre = target;
			int n = waveSize;
			List<Object[]> spots = new ArrayList<>();
			spots.add(new Object[] {centre, 0});
			for (int i = 1; i < n; i++) {
				double a = i * 2.3 + rng.unit() * 0.4;
				double r = 2.1 + i * 0.35;
				spots.add(new Object[] {new Vec3(centre.x + r * Math.cos(a), centre.y, centre.z + r * Math.sin(a)),
					i * 3});
			}
			for (int i = spots.size() - 1; i >= 0; i--) toPlace.add(spots.get(i));
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			tick++;
			placeIn--;
			if (placeIn <= 0 && !toPlace.isEmpty()) {
				Object[] popped = toPlace.remove(toPlace.size() - 1);
				Vec3 at = (Vec3) popped[0];
				int delay = (Integer) popped[1];
				Vec3 g = ground(cx, at);
				int wind = BespokeFx.windup(rng, 17, 5, 0.2) + LOCK + delay;
				marks.add(new VMark(g, radius, wind));
				BespokeFx.sound(level, "item.crossbow.loading_start", BespokeFx.up(g, 0.4), 1.8f, 0.5f);
				placeIn = 4;
			}
			for (VMark mark : marks) {
				if (mark.left == 5) {
					Vec3 high = BespokeFx.up(mark.at, 15.0);
					Prop prop = KitCore.Prop.spawnAt(level, "item:minecraft:arrow", high, 0.0f, 90.0f,
						arrowPose(2.0f), Style.glowing(LOCKED).glide(4));
					falling.add(new Falling(prop, mark.at));
				}
			}
			for (Falling f : falling) {
				f.t++;
				if (f.t == 1 && f.prop != null) {
					f.prop.glideAt(level, BespokeFx.up(f.at, 0.9), 0.0f, 90.0f, true);
				}
				if (f.t < 4) {
					BespokeFx.puff(level, BespokeFx.dust(LOCKED, 1.0f).spread(0.05, 0.5, 0.05).count(2),
						BespokeFx.up(f.at, 15.0 - 3.6 * f.t));
				}
			}
			List<VMark> landed = new ArrayList<>();
			for (VMark mark : marks) {
				paletteDraw(cx, markPoints(mark.at, mark.radius, mark.left, mark.total), mark.left);
				mark.left--;
				if (mark.left <= 0) landed.add(mark);
			}
			marks.removeAll(landed);
			for (VMark mark : landed) {
				Vec3 from = BespokeFx.up(mark.at, 10.0);
				for (LivingEntity e : near(cx, mark.at, mark.radius)) {
					BespokeFx.land(cx, e, from, (float) damage, false, 0.3, 0.15);
				}
				BespokeFx.puff(level, BespokeFx.dust(AIM, 1.6f).spread(0.6, 0.15, 0.6).speed(0.15).count(10),
					mark.at);
				BespokeFx.puff(level, Look.block("minecraft:coarse_dirt").spread(0.5, 0.1, 0.5).speed(0.2).count(10),
					mark.at);
				BespokeFx.stage(level, new KitCore.Shockwave(mark.at, 2.2, 5,
					Look.of("minecraft:poof").count(2)));
				voices.play(mark.at, VOLLEY_FALL);
				int idx = -1;
				for (int i = 0; i < falling.size(); i++) {
					if (BespokeFx.flatDist(falling.get(i).at, mark.at) < 0.01) {
						idx = i;
						break;
					}
				}
				if (idx >= 0) {
					Falling f = falling.remove(idx);
					if (f.prop != null) {
						BespokeFx.stageLater(level, 0, new KitCore.Keyframed(f.prop,
							List.of(new int[] {12}, new int[] {6}),
							List.of(arrowPose(2.0f), arrowPose(0.01f)), 0));
					}
				}
			}
			if (toPlace.isEmpty() && marks.isEmpty() && falling.isEmpty() && wavesLeft > 1) {
				wavesLeft--;
				Vec3 target = aimAt(cx, focus, range);
				if (target != null) {
					waveSize = waveSize / 2 + 2;
					queueWave(target, rng);
					voices.play(cx.eyePosition(), VOLLEY_LOOSE);
					placeIn = 6;
				}
			}
			voices.tick(level);
			return toPlace.isEmpty() && marks.isEmpty() && falling.isEmpty() && wavesLeft <= 1;
		}

		@Override
		public void cleanUp(BossContext cx) {
			for (Falling f : falling) {
				if (f.prop != null) f.prop.removeAt(cx.level());
			}
			falling.clear();
		}
	}

	private static final class Falling {
		Prop prop;
		final Vec3 at;
		int t;

		Falling(Prop prop, Vec3 at) {
			this.prop = prop;
			this.at = at;
		}
	}

	/** Noise-compatible wrapper around BespokeFx.Voices (so moves can use voices.play). */
	private static final class VoiceHolder {
		final Voices v = new Voices();

		void play(Vec3 at, Note... score) {
			v.play(at, score);
		}

		void play(Note[] score, Vec3 at) {
			v.play(at, score);
		}

		void tick(ServerLevel level) {
			v.tick(level);
		}
	}

	// ---- Barrage ----

	private static final class Pending {
		int startIn;
		final boolean heavy;

		Pending(int startIn, boolean heavy) {
			this.startIn = startIn;
			this.heavy = heavy;
		}
	}

	private static final class Shot {
		Vec3 from;
		double[] dir;
		double length;
		final double half;
		final float damage;
		int left;
		final boolean heavy;
		final UUID focus;
		final double range;
		boolean fired;

		Shot(Vec3 from, double[] dir, double length, double half, float damage, int left, boolean heavy, UUID focus,
				double range) {
			this.from = from;
			this.dir = dir;
			this.length = length;
			this.half = half;
			this.damage = damage;
			this.left = left;
			this.heavy = heavy;
			this.focus = focus;
			this.range = range;
		}
	}

	private static final class BoltFly {
		Prop prop;
		final Vec3 from;
		final double[] dir;
		final double length;
		double at;
		final boolean heavy;

		BoltFly(Prop prop, Vec3 from, double[] dir, double length, boolean heavy) {
			this.prop = prop;
			this.from = from;
			this.dir = dir;
			this.length = length;
			this.heavy = heavy;
		}
	}

	private final class BarrageMove implements Move, ValidCheck {
		final List<Pending> pending = new ArrayList<>();
		final List<Shot> active = new ArrayList<>();
		final List<BoltFly> flying = new ArrayList<>();
		final VoiceHolder voices = new VoiceHolder();
		final UUID focus;
		final double range;
		final double baseHalf;
		final float damage;
		int tick;
		boolean valid = true;

		BarrageMove(BossContext cx, Rng rng, UUID focus, boolean enraged) {
			this.focus = focus;
			range = cfg.d("barrage", "range", 34.0);
			if (aimAt(cx, focus, range) == null) {
				valid = false;
				baseHalf = 0.6;
				damage = 8;
				return;
			}
			int bolts = Math.max(1, Math.min(14, enraged ? cfg.i("barrage", "bolts_low", 8)
				: cfg.i("barrage", "bolts", 6)));
			int interval = (int) Math.round(cfg.d("barrage", "bolt_seconds", 0.3) * 20.0);
			int heavies = enraged ? 2 : 1;
			for (int i = 0; i < bolts; i++) {
				boolean heavy = i >= Math.max(0, bolts - heavies);
				int start = 2 + i * Math.max(4, interval) + (heavy ? 5 : 0);
				pending.add(new Pending(start, heavy));
			}
			baseHalf = cfg.d("barrage", "width", 1.2) * 0.5;
			damage = (float) cfg.d("barrage", "damage", 8.0);
			voices.play(cx.eyePosition(), BARRAGE_DRAW);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			tick++;
			for (Pending p : pending) p.startIn--;
			List<Pending> ready = new ArrayList<>();
			List<Pending> kept = new ArrayList<>();
			for (Pending p : pending) {
				if (p.startIn <= 0) ready.add(p);
				else kept.add(p);
			}
			pending.clear();
			pending.addAll(kept);
			for (Pending p : ready) {
				Vec3 me = cx.position();
				if (me == null) continue;
				Vec3 from = ground(cx, me);
				Vec3 target = aimAt(cx, focus, range);
				if (target == null) continue;
				double[] dir = flatDirFrom(from, target);
				double half = p.heavy ? baseHalf * 1.9 : baseHalf;
				double length = laneCover(cx, from, dir, range, 2.4);
				int wind = p.heavy ? BespokeFx.windup(rng, 10, 3, 0.2) + 5
					: BespokeFx.windup(rng, 5, 2, 0.15) + 5;
				active.add(new Shot(from, dir, length, half, p.heavy ? damage * 1.5f : damage, wind, p.heavy, focus,
					range));
			}
			for (int i = 0; i < active.size(); i++) {
				Shot shot = active.get(i);
				if (shot.left > 0) {
					if (shot.left > 5) {
						Vec3 target = aimAt(cx, shot.focus, shot.range);
						if (target != null) {
							shot.dir = flatDirFrom(shot.from, target);
							shot.length = laneCover(cx, shot.from, shot.dir, shot.range, 2.4);
						}
						Vec3 me = cx.position();
						if (me != null) shot.from = ground(cx, me);
					}
					List<Vec3> pts = lanePoints(shot.from, shot.dir, shot.length, shot.half);
					BespokeFx.draw(level, shot.left <= 5 ? BespokeFx.dust(LOCKED, 1.9f) : BespokeFx.dust(AIM, 1.5f),
						pts);
					int left = shot.left;
					shot.left--;
					if (left == 5 && shot.heavy) {
						BespokeFx.sound(level, "item.crossbow.loading_end", BespokeFx.up(shot.from, 1.2), 2.5f, 0.6f);
					}
					if (shot.left == 0) {
						shot.fired = true;
						double push = shot.heavy ? 0.9 : 0.3;
						double lift = shot.heavy ? 0.35 : 0.15;
						laneStrike(cx, shot.from, shot.dir, shot.length, shot.half, 2.6, shot.damage, push, lift);
						Vec3 start = BespokeFx.up(shot.from, 1.0);
						Prop prop = KitCore.Prop.spawnAt(level, "item:minecraft:arrow", start,
							BespokeFx.yawOf(shot.dir), 90.0f,
							arrowPose(shot.heavy ? 2.6f : 1.6f), Style.glowing(LOCKED).glide(1));
						flying.add(new BoltFly(prop, shot.from, shot.dir, shot.length, shot.heavy));
						BespokeFx.sound(level, shot.heavy ? "item.crossbow.shoot" : "entity.arrow.shoot", start,
							shot.heavy ? 4.0f : 2.5f, shot.heavy ? 0.6f : 1.1f);
						voices.play(start, BARRAGE_BOLT);
						if (shot.heavy) {
							BespokeFx.puff(level, BespokeFx.dust(AIM, 2.0f).spread(0.4, 0.2, 0.4).count(10), start);
						}
					}
				}
			}
			for (BoltFly f : flying) {
				f.at += f.heavy ? 3.2 : 4.2;
				if (f.prop != null) {
					double k = Math.min(1.0, f.at / Math.max(0.5, f.length));
					Vec3 at = BespokeFx.ahead(f.from, f.dir, f.length * k);
					f.prop.glideAt(level, BespokeFx.up(at, 1.0), BespokeFx.yawOf(f.dir), 90.0f, true);
				}
				if (f.at >= f.length) {
					if (f.prop != null) {
						f.prop.removeAt(level);
						f.prop = null;
					}
					Vec3 at = BespokeFx.up(BespokeFx.ahead(f.from, f.dir, f.length), 1.0);
					BespokeFx.puff(level, Look.of("minecraft:poof").spread(0.3, 0.3, 0.3).count(6), at);
				}
			}
			flying.removeIf(f -> f.prop == null);
			active.removeIf(s -> s.fired);
			voices.tick(level);
			return pending.isEmpty() && active.isEmpty() && flying.isEmpty();
		}

		@Override
		public void cleanUp(BossContext cx) {
			for (BoltFly f : flying) {
				if (f.prop != null) f.prop.removeAt(cx.level());
			}
			flying.clear();
		}
	}

	private void laneStrike(BossContext cx, Vec3 from, double[] dir, double length, double half, double height,
			float damage, double push, double lift) {
		Vec3 mid = BespokeFx.ahead(from, dir, length / 2.0);
		for (LivingEntity e : BespokeFx.within(cx, mid, length / 2.0 + half, height)) {
			Vec3 at = e.position();
			if (!BespokeFx.onLane(from, dir, length, half, at) || at.y < from.y - 1.0 || at.y > from.y + height) {
				continue;
			}
			BespokeFx.land(cx, e, from, damage, false, push, lift);
		}
	}

	// ---- Powder Keg ----

	private final class Bomb {
		int delay;
		boolean started;
		final Vec3 land;
		final Vec3 start;
		final double radius;
		VMark mark;
		Prop keg;
		boolean landed;
		boolean exploded;
		final int fuse;
		int burnLeft;
		int burnIn;
		int burnTick;
		final VoiceHolder voices = new VoiceHolder();

		Bomb(int delay, Vec3 land, Vec3 start, double radius, int fuse) {
			this.delay = delay;
			this.land = land;
			this.start = start;
			this.radius = radius;
			this.fuse = fuse;
		}
	}

	private final class KegMove implements Move, ValidCheck {
		final List<Bomb> bombs = new ArrayList<>();
		final float damage;
		final float burnDamage;
		final int burnSeconds;
		int tick;
		boolean valid = true;

		KegMove(BossContext cx, Rng rng, UUID focus, boolean enraged) {
			double range = cfg.d("firebomb", "range", 30.0);
			double radius = cfg.d("firebomb", "radius", 5.0);
			int fuse = (int) Math.round(cfg.d("firebomb", "fuse_seconds", 1.0) * 20.0);
			Vec3 first = aimAt(cx, focus, range);
			Vec3 me = cx.eyePosition();
			damage = (float) cfg.d("firebomb", "damage", 9.0);
			burnDamage = (float) cfg.d("firebomb", "burn_damage", 3.0);
			burnSeconds = (int) Math.round(cfg.d("firebomb", "burn_seconds", 3.5) * 20.0);
			if (first == null || me == null) {
				valid = false;
				return;
			}
			List<Vec3> spots = new ArrayList<>();
			spots.add(ground(cx, first));
			if (enraged) {
				Vec3 other = null;
				for (var p : cx.fighters(range)) {
					if (BespokeFx.flatDist(p.position(), first) > radius * 1.5) {
						other = p.position();
						break;
					}
				}
				if (other != null) spots.add(ground(cx, other));
			}
			VoiceHolder throwVoices = new VoiceHolder();
			throwVoices.play(me, KEG_THROW);
			// Rust stores one `voices` for the move used only for the throw cue; ticked in Bomb voices? It's
			// never ticked (each bomb has its own voices; the throw score is stored on PowderKeg? Actually voices
			// local in start, never ticked). Keep local to match.
			for (int i = 0; i < spots.size(); i++) {
				bombs.add(new Bomb(i * 10, spots.get(i), me, radius, fuse));
			}
		}

		@Override
		public boolean valid() {
			return valid;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			tick++;
			int burnEvery = 14;
			for (int i = 0; i < bombs.size(); i++) {
				Bomb b = bombs.get(i);
				if (!b.started) {
					if (b.delay > 0) {
						b.delay--;
						if (b.delay > 0) continue;
					}
					b.started = true;
					int totalTicks = 12 + b.fuse + LOCK;
					b.mark = new VMark(b.land, b.radius, totalTicks);
					b.keg = KitCore.Prop.spawnAt(level, "block:minecraft:tnt", b.start, 0.0f, 0.0f,
						Pose.blockCentred(0.62f, 0.62f, 0.62f), Style.glowing(AIM).glide(2));
				}
				if (b.mark != null) {
					VMark m = b.mark;
					paletteDraw(cx, markPoints(m.at, m.radius, m.left, m.total), m.left);
					int oldLeft = m.left;
					boolean landed = oldLeft <= 1;
					if (!landed) m.left = oldLeft - 1;
					int total = 12 + b.fuse + LOCK;
					int elapsed = total - b.mark.left;
					if (elapsed <= 12) {
						double k = Math.max(0.0, Math.min(1.0, elapsed / 12.0));
						Vec3 target = BespokeFx.up(b.land, 0.35);
						Vec3 at = b.start.add(target.subtract(b.start).scale(k));
						at = at.add(0, Math.sin(k * Math.PI) * 4.0, 0);
						if (b.keg != null) {
							b.keg.glideAt(level, at);
							if (tick % 2 == 0) {
								b.keg.poseAt(level, Pose.blockCentred(0.62f, 0.62f, 0.62f)
									.turned(BespokeFx.quat(0.0f, 1.0f, 0.0f, tick * 0.4f)), 6);
							}
						}
						if (tick % 2 == 0) {
							BespokeFx.puff(level, Look.of("minecraft:smoke").spread(0.15, 0.15, 0.15).count(2), at);
						}
					} else {
						if (!b.landed) {
							b.landed = true;
							BespokeFx.sound(level, "block.wood.place", BespokeFx.up(b.land, 0.3), 2.0f, 0.6f);
						}
						if (b.keg != null) b.keg.glideAt(level, BespokeFx.up(b.land, 0.35));
						if (tick % 3 == 0) {
							BespokeFx.puff(level, Look.of("minecraft:flame").spread(0.1, 0.1, 0.1).count(2),
								BespokeFx.up(b.land, 0.8));
							BespokeFx.puff(level, BespokeFx.dust(LOCKED, 1.2f).spread(0.2, 0.2, 0.2).count(4),
								BespokeFx.up(b.land, 0.85));
						}
						if ((tick + i) % 12 == 0) {
							BespokeFx.sound(level, "block.tnt.primed", BespokeFx.up(b.land, 0.4), 1.6f, 1.3f);
						}
					}
					if (landed) b.mark = null;
					if (landed && !b.exploded) {
						b.exploded = true;
						Vec3 at = b.land;
						double radius = b.radius;
						hitDisc(cx, at, radius, 4.0, at, damage, true, 0.9, 0.5, 0.55f);
						if (b.keg != null) {
							b.keg.removeAt(level);
							b.keg = null;
						}
						BespokeFx.blast(level, cx.entity(), BespokeFx.up(at, 1.0), 5.5f, "minecraft:explosion_emitter",
							"minecraft:entity.generic.explode",
							new Object[] {"minecraft:flame", 4}, new Object[] {"minecraft:large_smoke", 3},
							new Object[] {"minecraft:lava", 1});
						BespokeFx.stage(level, new KitCore.Shockwave(at, radius + 2.0, 11,
							Look.of("minecraft:flame").count(2)).trail(Look.of("minecraft:lava")));
						BespokeFx.stage(level, new KitCore.Column(at, 9.0, radius * 0.5, 6, 12,
							Look.of("minecraft:flame").spread(0.6, 0.4, 0.6).count(2)));
						BespokeFx.puff(level, Look.of("minecraft:large_smoke").spread(radius * 0.5, 0.8, radius * 0.5)
							.count(18), BespokeFx.up(at, 1.0));
						KitCore.Debris.burstAt(level, "minecraft:coarse_dirt", at, 6, 0.6, 0.32f, rng);
						b.voices.play(at, KEG_BOOM);
						b.burnLeft = burnSeconds;
						b.burnIn = burnEvery;
						b.burnTick = 0;
					}
				}
				if (b.exploded && b.burnLeft > 0) {
					int left = b.burnLeft;
					double total = Math.max(1, burnSeconds);
					double shrink = 0.7 + 0.3 * (left / total);
					double radius = b.radius * shrink;
					Vec3 at = b.land;
					if (b.burnTick % 3 == 0) {
						List<Vec3> pts = BespokeFx.ring(BespokeFx.up(at, 0.14), radius, 22, b.burnTick * 0.1);
						paletteDraw(cx, pts, 1);
						List<Vec3> inner = BespokeFx.ring(BespokeFx.up(at, 0.18), radius * 0.55, 12,
							-b.burnTick * 0.15);
						BespokeFx.draw(level, Look.of("minecraft:small_flame"), inner);
					}
					if (b.burnTick % 2 == 0) {
						double a = Math.abs(Math.sin(b.burnTick * 1.7)) * radius * 0.7;
						double c = Math.abs(Math.cos(b.burnTick * 2.3)) * radius * 0.7;
						BespokeFx.puff(level, Look.of("minecraft:lava").spread(0.2, 0.05, 0.2).count(1),
							new Vec3(at.x + a, at.y + 0.2, at.z + c));
					}
					b.burnIn--;
					if (b.burnIn <= 0) {
						b.burnIn = burnEvery;
						hitDisc(cx, at, radius, 3.0, at, burnDamage, true, 0.0, 0.1, 1.0f);
						BespokeFx.puff(level, Look.of("minecraft:flame").spread(radius * 0.5, 0.3, radius * 0.5)
							.count(8), BespokeFx.up(at, 0.4));
					}
					b.burnTick++;
					b.burnLeft--;
					if (b.burnLeft == 0) b.voices.play(at, KEG_BURN);
				}
				b.voices.tick(level);
			}
			for (Bomb b : bombs) {
				if (!b.exploded || b.burnLeft > 0) return false;
			}
			return true;
		}

		@Override
		public void cleanUp(BossContext cx) {
			for (Bomb b : bombs) {
				if (b.keg != null) {
					b.keg.removeAt(cx.level());
					b.keg = null;
				}
			}
		}
	}

	// ---- Smoke Step ----

	private final class SmokeMove implements Move, ValidCheck {
		final Vec3 to;
		final int total;
		final boolean decoy;
		final VoiceHolder voices = new VoiceHolder();
		int left;
		boolean stepped;
		int tail = 4;
		boolean valid = true;

		SmokeMove(BossContext cx, Rng rng, UUID target, boolean enraged) {
			double distance = cfg.d("smoke_step", "distance", 9.0);
			left = Math.max(2, (int) Math.round(cfg.d("smoke_step", "seconds", 0.5) * 20.0));
			total = left;
			Vec3 me = cx.position();
			Vec3 aimAt = aimAt(cx, target, REACH);
			Vec3 dest = null;
			if (me != null && aimAt != null) dest = smokeLanding(cx, me, aimAt, distance);
			if (dest == null) {
				valid = false;
				to = Vec3.ZERO;
				decoy = enraged;
				return;
			}
			to = dest;
			decoy = enraged;
			voices.play(cx.eyePosition() != null ? cx.eyePosition() : me, SMOKE_THROW);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		Vec3 smokeLanding(BossContext cx, Vec3 me, Vec3 target, double distance) {
			double[] toward = BespokeFx.flatDir(me, target);
			double[][] dirs = {toward, BespokeFx.turn(toward, 0.9), BespokeFx.turn(toward, -0.9),
				BespokeFx.turn(toward, 2.2), BespokeFx.turn(toward, -2.2)};
			for (double[] dir : dirs) {
				Vec3 flat = BespokeFx.ahead(target, dir, distance);
				Vec3 at = BossUtil.groundBelow(cx.level(), new Vec3(flat.x, flat.y + 2.0, flat.z), 4.0, 10.0);
				if (at != null && openAt(cx, at, 2.6)) return at;
			}
			return null;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			if (left > 0) {
				left--;
				Vec3 me = cx.position();
				if (left % 2 == 0 && me != null) {
					double k = 1.0 - left / (double) Math.max(1, total);
					List<Vec3> pts = BespokeFx.ring(BespokeFx.up(ground(cx, me), 0.2), 0.8 + 1.4 * k, 10,
						left * 0.2);
					BespokeFx.draw(level, BespokeFx.dust(AIM, 1.2f), pts);
					BespokeFx.puff(level, Look.of("minecraft:large_smoke")
						.spread(0.6 + 0.8 * k, 0.4, 0.6 + 0.8 * k).count(3), BespokeFx.up(me, 0.6));
				}
				return false;
			}
			if (!stepped) {
				stepped = true;
				Vec3 from = cx.position();
				if (from == null) return true;
				BespokeFx.stage(level, new KitCore.Rain(BespokeFx.up(from, 0.6), 1.8, 1.5, 8, 24,
					Look.of("minecraft:large_smoke").spread(0.05, 0.05, 0.05).count(2).speed(0.015)));
				BespokeFx.puff(level, Look.of("minecraft:large_smoke").spread(1.0, 1.0, 1.0).count(26),
					BespokeFx.up(from, 0.9));
				BespokeFx.puff(level, BespokeFx.dust(AIM, 1.6f).spread(0.9, 0.9, 0.9).count(14),
					BespokeFx.up(from, 0.9));
				voices.play(from, SMOKE_PUFF);
				if (decoy) {
					Vec3 target = aimAt(cx, null, REACH);
					if (target == null) target = from;
					float yaw = BespokeFx.yawOf(BespokeFx.flatDir(from, target));
					Pose raised = Pose.sized(1.8f).turned(BespokeFx.quat(0.0f, 0.0f, 1.0f, -0.25f));
					Prop prop = KitCore.Prop.spawnAt(level, "item:minecraft:crossbow", BespokeFx.up(from, 1.3), yaw,
						0.0f, raised, Style.glowing(AIM).glide(1));
					if (prop != null) {
						Pose next = raised.turned(BespokeFx.quat(0.0f, 1.0f, 0.0f, 0.12f));
						BespokeFx.stage(level, new KitCore.Keyframed(prop,
							List.of(new int[] {8}, new int[] {14}),
							List.of(next, Pose.sized(0.01f)), 0));
					}
					BespokeFx.stage(level, KitCore.scoreEffect(BespokeFx.up(from, 1.2), SMOKE_FEINT));
				}
				cx.entity().teleportTo(to.x, to.y, to.z);
				Vec3 me = cx.position();
				if (me != null) {
					BespokeFx.puff(level, Look.of("minecraft:large_smoke").spread(0.9, 1.0, 0.9).count(22),
						BespokeFx.up(me, 0.9));
					BespokeFx.puff(level, BespokeFx.dust(AIM, 1.4f).spread(0.7, 0.8, 0.7).count(10),
						BespokeFx.up(me, 0.9));
					BespokeFx.sound(level, "entity.enderman.teleport", BespokeFx.up(me, 1.2), 2.2f, 0.7f);
				}
			}
			voices.tick(level);
			tail--;
			return tail <= 0;
		}
	}

	// ---- Horn Call ----

	private final class HornMove implements Move, ValidCheck {
		Vec3 center;
		int left;
		int total;
		int stage; // 0 blow, 1 channel, 2 after, 3 done
		Prop horn;
		List<Integer> bearers = new ArrayList<>();
		final boolean low;
		final VoiceHolder voices = new VoiceHolder();
		int soundIn;
		int after;
		int tick;
		boolean valid = true;

		HornMove(BossContext cx, Rng rng, boolean enraged) {
			Vec3 pos = cx.position();
			Vec3 eyes = cx.eyePosition();
			low = enraged;
			if (pos == null || eyes == null) {
				valid = false;
				center = Vec3.ZERO;
				return;
			}
			center = ground(cx, pos);
			horn = KitCore.Prop.spawnAt(cx.level(), "item:minecraft:goat_horn", BespokeFx.up(eyes, 0.2), 0.0f, 0.0f,
				Pose.sized(2.6f), Style.glowing(LOCKED).glide(2));
			voices.play(eyes, BLOW_SCORE);
			left = 22;
			total = 22;
		}

		@Override
		public boolean valid() {
			return valid;
		}

		List<Integer> aliveBearers(BossContext cx) {
			List<Integer> out = new ArrayList<>();
			for (int id : bearers) if (aliveId(cx, id)) out.add(id);
			return out;
		}

		void pauseBearer(BossContext cx, int id, boolean paused) {
			Entity e = cx.level().getEntity(id);
			if (e instanceof Mob m) m.setNoAi(paused);
		}

		void unpauseAll(BossContext cx) {
			for (int id : new ArrayList<>(bearers)) pauseBearer(cx, id, false);
		}

		void spawnBearers(BossContext cx, Rng rng) {
			int count = low ? cfg.i("horn_call", "bearers_low", 2) : cfg.i("horn_call", "bearers_high", 1);
			count = Math.max(0, Math.min(low ? 4 : 3, count));
			Vec3 me = cx.position();
			if (me == null) me = center;
			Vec3 aim = aimAt(cx, null, REACH);
			double[] toward = aim != null ? BespokeFx.flatDir(me, aim) : new double[] {0.0, 1.0};
			double[] side = {-toward[1], toward[0]};
			for (int i = 0; i < count; i++) {
				double sign = i % 2 == 0 ? 1.0 : -1.0;
				double shift = sign * (2.0 + (i / 2) * 1.2);
				double sx = me.x + side[0] * shift + toward[0] * 0.6;
				double sy = me.y;
				double sz = me.z + side[1] * shift + toward[1] * 0.6;
				Vec3 at = BossUtil.groundBelow(cx.level(), new Vec3(sx, sy + 2.0, sz), 3.0, 6.0);
				if (at == null) continue;
				Mob id = summonRaider(cx, at, true, "Horn Bearer");
				if (id == null) continue;
				id.setItemSlot(EquipmentSlot.MAINHAND, BespokeUtil.named(Items.GOAT_HORN, "Raid Horn", true));
				pauseBearer(cx, id.getId(), true);
				bearers.add(id.getId());
				adds.add(id.getId());
				BespokeFx.puff(cx.level(), Look.of("minecraft:large_smoke").spread(0.6, 0.9, 0.6).count(18),
					BespokeFx.up(at, 0.9));
				BespokeFx.puff(cx.level(), BespokeFx.dust(LOCKED, 1.8f).spread(0.5, 0.8, 0.5).count(12),
					BespokeFx.up(at, 1.0));
				BespokeFx.sound(cx.level(), "item.goat_horn.sound.5", BespokeFx.up(at, 1.2), 3.0f, 0.55f);
				BespokeFx.stage(cx.level(), new KitCore.Shockwave(at, 2.6, 8, BespokeFx.dust(AIM, 1.3f))
					.trail(Look.of("minecraft:poof")));
			}
		}

		void complete(BossContext cx, Rng rng) {
			int each = Math.max(1, Math.min(5, cfg.i("reinforcements", "count", 2)));
			int cap = Math.max(0, Math.min(12, cfg.i("horn_call", "max_adds", 4)));
			List<Integer> alive = aliveBearers(cx);
			int room = Math.max(0, cap - aliveAdds(cx));
			for (int bearer : alive) {
				Entity be = cx.level().getEntity(bearer);
				if (be == null) continue;
				Vec3 at = be.position();
				for (int i = 0; i < each; i++) {
					if (room == 0) break;
					double a = i / (double) Math.max(1, each) * Math.PI * 2.0 + rng.unit() * 0.6;
					double sx = at.x + 1.9 * Math.cos(a), sz = at.z + 1.9 * Math.sin(a);
					Vec3 groundPos = BossUtil.groundBelow(cx.level(), new Vec3(sx, at.y + 2.0, sz), 3.0, 6.0);
					if (groundPos == null) continue;
					Mob id = summonRaider(cx, groundPos, false, null);
					if (id == null) continue;
					adds.add(id.getId());
					room--;
					BespokeFx.puff(cx.level(), Look.of("minecraft:large_smoke").spread(0.5, 0.8, 0.5).count(14),
						BespokeFx.up(groundPos, 0.9));
					BespokeFx.puff(cx.level(), BespokeFx.dust(AIM, 1.5f).spread(0.4, 0.7, 0.4).count(8),
						BespokeFx.up(groundPos, 0.9));
				}
			}
			BespokeFx.sound(cx.level(), "event.raid.horn", BespokeFx.up(center, 1.2), 4.5f, 0.5f);
			voices.play(BespokeFx.up(center, 1.0), ANSWER_SCORE);
			BespokeFx.stage(cx.level(), new KitCore.Shockwave(center, 6.5, 12, BespokeFx.dust(LOCKED, 1.5f))
				.trail(Look.of("minecraft:poof")));
			BespokeFx.stage(cx.level(), new KitCore.Column(center, 7.0, 0.7, 6, 10,
				BespokeFx.dust(AIM, 1.4f).spread(0.2, 0.3, 0.2).count(2)));
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			tick++;
			if (stage == 0) {
				Vec3 pos = cx.position();
				if (pos != null) center = ground(cx, pos);
				Vec3 eyes = cx.eyePosition();
				if (eyes != null) {
					if (horn != null) {
						double lift = Math.sin(1.0 - left / (double) total) * 0.18;
						Vec3 at = new Vec3(eyes.x + 0.55, eyes.y + 0.1 + lift, eyes.z + 0.15);
						horn.glideAt(level, at, -20.0f, -18.0f, true);
					}
					double k = 1.0 - left / (double) Math.max(1, total);
					List<Vec3> pts = BespokeFx.ring(BespokeFx.up(center, 0.2), 1.4 + 3.0 * k, 20, left * 0.16);
					BespokeFx.draw(level, LOCKED_LOOK, pts);
					if (tick % 3 == 0) {
						BespokeFx.puff(level, BespokeFx.dust(LOCKED, 1.3f).spread(0.8 + k, 0.5, 0.8 + k).count(5),
							BespokeFx.up(center, 1.2 + k));
					}
				}
				left--;
				if (left == 0) {
					if (horn != null) {
						horn.removeAt(level);
						horn = null;
					}
					spawnBearers(cx, rng);
					int base = (int) Math.round(cfg.d("horn_call", "channel_seconds", 2.6) * 20.0);
					int jittered = (int) Math.round(base * rng.range(0.85, 1.15));
					left = Math.max(20, jittered);
					total = left;
					soundIn = 0;
					stage = 1;
					if (bearers.isEmpty()) {
						stage = 2;
						after = 6;
					}
				}
			} else if (stage == 1) {
				List<Integer> alive = aliveBearers(cx);
				bearers = alive;
				if (alive.isEmpty()) {
					unpauseAll(cx);
					voices.play(BespokeFx.up(center, 1.0), BROKEN_SCORE);
					BespokeFx.puff(level, Look.of("minecraft:large_smoke").spread(1.2, 1.0, 1.2).count(18),
						BespokeFx.up(center, 1.0));
					stage = 2;
					after = 6;
				} else {
					double k = Math.max(0.0, Math.min(1.0, left / (double) Math.max(1, total)));
					for (int id : alive) {
						Entity en = level.getEntity(id);
						if (en == null) continue;
						Vec3 at = en.position();
						List<Vec3> pts = BespokeFx.ring(BespokeFx.up(at, 0.16), 0.7 + 2.1 * k, 18, left * 0.12);
						BespokeFx.draw(level, BespokeFx.dust(LOCKED, 1.6f), pts);
						if (tick % 2 == 0) {
							BespokeFx.draw(level, BespokeFx.dust(AIM, 1.2f),
								BespokeFx.ring(BespokeFx.up(at, 0.16), 0.5, 8, -left * 0.2));
						}
					}
					soundIn--;
					if (soundIn <= 0) {
						soundIn = 12;
						float pitch = (float) (0.55 + 0.55 * (1.0 - k));
						Entity first = level.getEntity(alive.get(0));
						if (first != null) {
							BespokeFx.sound(level, "item.goat_horn.sound.3", BespokeFx.up(first.position(), 1.2), 2.6f,
								pitch);
							if (tick % 4 == 0) {
								BespokeFx.sound(level, "entity.pillager.celebrate", BespokeFx.up(first.position(), 1.0),
									2.0f, pitch * 0.8f);
							}
						}
					}
					left--;
					if (left <= 0) {
						unpauseAll(cx);
						complete(cx, rng);
						stage = 2;
						after = 10;
					}
				}
			} else if (stage == 2) {
				after--;
				if (after <= 0 && horn == null) {
					voices.tick(level);
					unpauseAll(cx);
					bearers.clear();
					return true;
				}
			}
			voices.tick(level);
			return false;
		}

		@Override
		public void cleanUp(BossContext cx) {
			if (horn != null) {
				horn.removeAt(cx.level());
				horn = null;
			}
			for (int id : bearers) pauseBearer(cx, id, false);
		}
	}

	// ---- Second Wind ----

	private final class SecondWindMove implements Move, ValidCheck {
		Vec3 at;
		int t;
		final VoiceHolder voices = new VoiceHolder();
		boolean valid = true;

		SecondWindMove(BossContext cx) {
			Vec3 pos = cx.position();
			if (pos == null) {
				valid = false;
				at = Vec3.ZERO;
				return;
			}
			at = ground(cx, pos);
			voices.play(BespokeFx.up(at, 1.2), WIND_TURN);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			t++;
			Vec3 pos = cx.position();
			if (pos != null) at = ground(cx, pos);
			if (t == 1) {
				BespokeFx.stage(level, new KitCore.Vortex(BespokeFx.up(at, 0.2), 7.0, 4.0, 26, 6, true,
					BespokeFx.dust(AIM, 1.4f).count(2)));
			}
			if (t < 26 && t % 3 == 0) {
				double k = t / 26.0;
				List<Vec3> pts = BespokeFx.ring(BespokeFx.up(at, 0.2), 6.5 * (1.0 - k) + 0.6, 20, t * 0.2);
				BespokeFx.draw(level, BespokeFx.dust(LOCKED, 1.6f), pts);
				BespokeFx.puff(level, BespokeFx.dust(AIM, 1.2f).spread(1.2, 0.4, 1.2).count(5),
					BespokeFx.up(at, 1.0));
			}
			if (t == 27) {
				BespokeFx.stage(level, new KitCore.Shockwave(at, 8.0, 12, BespokeFx.dust(LOCKED, 1.6f))
					.trail(Look.of("minecraft:poof")));
				BespokeFx.blast(level, cx.entity(), BespokeFx.up(at, 1.0), 4.0f, "minecraft:explosion",
					"minecraft:entity.generic.explode",
					new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:large_smoke", 2});
				voices.play(BespokeFx.up(at, 1.0), WIND_CRACK);
				BespokeFx.sound(level, "item.mace.smash_ground", BespokeFx.up(at, 0.5), 3.5f, 0.55f);
				for (int i = 0; i < 6; i++) {
					double a = i / 6.0 * Math.PI * 2.0;
					double[] dir = {Math.cos(a), Math.sin(a)};
					Vec3 from = BespokeFx.up(at, 1.2);
					BespokeFx.stage(level, new KitCore.Beam(from, BespokeFx.ahead(from, dir, 5.0), 5,
						BespokeFx.dust(AIM, 1.5f), 2.5));
				}
			}
			voices.tick(level);
			return t >= 46;
		}
	}

	// ---- shared hit helper ----

	private boolean hitDisc(BossContext cx, Vec3 center, double radius, double height, Vec3 from, float damage,
			boolean soul, double push, double lift, float edge) {
		boolean any = false;
		for (LivingEntity e : BespokeFx.within(cx, center, radius, height)) {
			double d = BespokeFx.flatDist(e.position(), center);
			float k = (float) (1.0 - (1.0 - edge) * (d / Math.max(0.01, radius)));
			if (BespokeFx.land(cx, e, from, damage * k, soul, push, lift)) any = true;
		}
		return any;
	}

	// ---- death / cleanup ----

	private void pillagerDeath(BossContext cx, LivingEntity e) {
		Vec3 at = cx.position();
		if (at == null) return;
		Vec3 ground = ground(cx, at);
		Rng drng = new Rng(brainTick + 11);
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			Prop prop = pieces.get(i);
			Vec3 from = prop.positionAt(cx.level());
			if (from != null) {
				double a = i / (double) n * Math.PI * 2.0;
				Vec3 v = new Vec3(Math.cos(a) * 0.1, 0.25, Math.sin(a) * 0.1);
				KitCore.Debris.fling(new BespokeHost(cx), "minecraft:red_wool", from, v, ground.y, 0.2f, drng);
			}
			prop.removeAt(cx.level());
		}
		pieces.clear();
		BespokeFx.stage(cx.level(), KitCore.scoreEffect(BespokeFx.up(ground, 1.0), DEATH_SCORE));
		BespokeFx.stage(cx.level(), new KitCore.Shockwave(ground, 7.0, 14, BespokeFx.dust(AIM, 1.4f))
			.trail(Look.of("minecraft:poof")));
		BespokeFx.stage(cx.level(), new KitCore.Column(ground, 12.0, 0.6, 10, 16,
			Look.of("minecraft:large_smoke").spread(0.25, 0.4, 0.25).count(2)));
		BespokeFx.stage(cx.level(), new KitCore.Rain(ground, 7.0, 8.0, 5, 60,
			Look.of("minecraft:large_smoke").count(2)));
		BespokeFx.blast(cx.level(), null, BespokeFx.up(ground, 1.0), 3.0f, "minecraft:explosion",
			"minecraft:entity.generic.explode",
			new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:large_smoke", 2});
	}

	private void cleanBrain(BossContext cx) {
		for (Prop p : pieces) p.removeAt(cx.level());
		pieces.clear();
		discardSpawned(cx);
	}

	private void die(BossContext cx, boolean rises) {
		if (dead) return;
		if (attack != null) {
			attack.cleanUp(cx);
			attack = null;
		}
		LivingEntity e = cx.entity();
		pillagerDeath(cx, e);
		cleanBrain(cx);
		pause(e instanceof Mob m ? m : null, false);
		bar.removeAll();
		worn.clear(e);
		dead = true;
		state = STATE_DEAD;
		Phases.Phase def = currentPhase();
		BossUtil.say(cx.level(), e.position(), def.speaker("The Raid Captain"), def.deathLine, def.textColor, REACH);
		BespokeDeathFx.startVariantDeath(cx.level(), e.position(), "minecraft:crossbow", 0x9B2D2D,
			"minecraft:entity.pillager.death");
		int next = phase + 1;
		if (rises && next < PHASE_SPECS.size()) {
			Phases.takeFair(e.getId());
			Phases.Phase nextDef = PHASE_SPECS.get(next).load(NAME);
			int delay = (int) Math.round(nextDef.delay * rng.range(0.8, 1.2));
			Phases.Rise rise = new Phases.Rise(BossUtil.dimensionId(cx.level()), "minecraft:pillager", e.position(),
				next, delay);
			rise.title = nextDef.riseTitle;
			rise.subtitle = nextDef.riseSubtitle;
			rise.color = nextDef.textColor;
			rise.reach = REACH;
			rise.speaker = nextDef.speaker("The Raid Captain");
			rise.line = nextDef.riseLine;
			rise.prelude = new BespokePreludes.RaidUnending();
			Phases.schedule(rise);
		}
	}

	@Override
	public void onDeath(BossContext cx, net.minecraft.world.damagesource.DamageSource source) {
		if (dead) return;
		String type = BossUtil.damageTypeId(source);
		boolean hard = "minecraft:generic_kill".equals(type) || "minecraft:out_of_world".equals(type);
		die(cx, !lastPhase() && !hard);
	}

	@Override
	public boolean isFinalPhase(BossContext cx) {
		return lastPhase();
	}

	@Override
	public boolean shields(BossContext cx) {
		return state == STATE_RISING;
	}

	@Override
	public void cleanUp(BossContext cx) {
		if (attack != null) {
			attack.cleanUp(cx);
			attack = null;
		}
		cleanBrain(cx);
		LivingEntity e = cx.entity();
		pause(e instanceof Mob m ? m : null, false);
		bar.removeAll();
		worn.clear(e);
		Phases.guard(e.getId(), false);
		Phases.clearSize(e);
		e.setPermanentlyInvulnerable(false);
		e.removeEffect(MobEffects.FIRE_RESISTANCE);
		e.removeEffect(MobEffects.SPEED);
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, 3.0);
		BespokeUtil.setAttr(e, Attributes.ARMOR, 0.0);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, 0.0);
		BespokeUtil.setAttr(e, Attributes.KNOCKBACK_RESISTANCE, 0.0);
	}
}
