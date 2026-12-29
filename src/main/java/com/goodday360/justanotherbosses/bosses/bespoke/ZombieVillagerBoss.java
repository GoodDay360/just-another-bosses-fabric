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
import com.goodday360.justanotherbosses.core.Magic;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import com.goodday360.justanotherbosses.core.WornArmor;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The Greedy Villager: exact port of {@code rust/src/bosses/zombie_villager/**}. */
public final class ZombieVillagerBoss implements BossBrain {
	private static final String NAME = "zombie_villager";
	private static final double REACH = 28.0;
	private static final int FIRST_COOLDOWN = 12;
	private static final int LOCK = 7;
	private static final int GOOD = 0x35E06A;
	private static final int BAD = 0x3A5F1F;
	private static final Look AIM = BespokeFx.dust(0x4E9A3D, 1.3f);
	private static final Look LOCKED = BespokeFx.dust(0xE6FFD0, 1.6f);
	private static final Look PUFF_LOOK = BespokeFx.dust(0x6E9E44, 1.3f);
	private static final Look CLOUD_LOOK = BespokeFx.dust(0x5E8C3A, 1.5f);
	private static final double PICK_RADIUS = 1.35;
	private static final double SONG_TICKS = 134.5 * 20.0;
	private static final double FLIGHT = 10.0;

	private static final List<Phases.PhaseSpec> PHASE_SPECS = List.of(
		new Phases.PhaseSpec("phase_1", "The Greedy Villager", "green", 100.0, null,
			"The rot is gone, and the villager finally rests.",
			"", "", "dark_green", 1.44,
			"I kept my emerald, and I am still waiting for a customer."));

	private static final Note[] ARRIVE_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.villager.ambient", 0.55f, 4.0f),
		BespokeFx.hit(0, "block.gravel.break", 0.6f, 2.5f),
		BespokeFx.roll(3, "entity.zombie.step", 0.6f, 2.5f, 3, 5, 0.05f),
		BespokeFx.hit(10, "block.amethyst_block.chime", 0.6f, 3.0f));
	private static final Note[] TURN_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.villager.hurt", 0.5f, 4.0f),
		BespokeFx.roll(0, "block.brewing_stand.brew", 0.55f, 3.0f, 3, 7, 0.06f),
		BespokeFx.roll(4, "entity.villager.trade", 0.6f, 3.0f, 3, 8, -0.04f),
		BespokeFx.hit(36, "entity.villager.ambient", 0.5f, 4.0f));
	private static final Note[] DEATH_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.villager.death", 0.55f, 4.0f),
		BespokeFx.hit(0, "block.gravel.break", 0.55f, 3.0f),
		BespokeFx.roll(4, "block.sand.break", 0.6f, 2.0f, 3, 5, -0.03f),
		BespokeFx.hit(14, "block.amethyst_block.chime", 0.6f, 2.5f));
	private static final Note[] TOSS_CUE = BespokeFx.score(
		BespokeFx.hit(0, "entity.villager.ambient", 0.6f, 3.5f),
		BespokeFx.hit(0, "entity.snowball.throw", 0.8f, 2.5f),
		BespokeFx.hit(8, "entity.villager.trade", 0.7f, 3.0f));
	private static final Note[] TOSS_THROW = BespokeFx.score(
		BespokeFx.hit(0, "entity.snowball.throw", 0.9f, 2.5f),
		BespokeFx.roll(1, "entity.experience_orb.pickup", 1.1f, 1.8f, 3, 1, 0.1f));
	private static final Note[] BARGAIN_CUE = BespokeFx.score(
		BespokeFx.hit(0, "entity.villager.ambient", 0.55f, 3.5f),
		BespokeFx.hit(0, "block.brewing_stand.brew", 0.6f, 3.0f),
		BespokeFx.roll(4, "block.soul_sand.break", 0.65f, 2.0f, 3, 3, 0.05f));
	private static final Note[] BARGAIN_CLOSE = BespokeFx.score(
		BespokeFx.hit(0, "entity.witch.throw", 0.6f, 3.5f),
		BespokeFx.hit(0, "entity.villager.hurt", 0.7f, 3.0f),
		BespokeFx.roll(2, "particle.soul_escape", 0.6f, 2.5f, 3, 2, 0.1f));
	private static final Note[] FEAST_CUE = BespokeFx.score(
		BespokeFx.hit(0, "entity.villager.ambient", 0.55f, 4.2f),
		BespokeFx.roll(0, "block.brewing_stand.brew", 0.55f, 3.0f, 5, 4, 0.07f),
		BespokeFx.hit(12, "item.goat_horn.sound.4", 0.5f, 4.0f));
	private static final Note[] FEAST_DRAIN = BespokeFx.score(
		BespokeFx.hit(0, "entity.villager.hurt", 0.6f, 3.8f),
		BespokeFx.roll(0, "block.soul_sand.break", 0.55f, 3.2f, 5, 3, 0.05f),
		BespokeFx.hit(3, "item.goat_horn.sound.4", 0.5f, 4.5f));
	private static final Note[] FEAST_FED = BespokeFx.score(
		BespokeFx.hit(0, "entity.experience_orb.pickup", 0.6f, 0.9f),
		BespokeFx.hit(1, "block.brewing_stand.brew", 0.5f, 1.4f));
	private static final Note[] PLAGUE_CUE = BespokeFx.score(
		BespokeFx.hit(0, "entity.villager.ambient", 0.55f, 3.5f),
		BespokeFx.hit(0, "block.brewing_stand.brew", 0.65f, 3.0f),
		BespokeFx.roll(4, "entity.villager.hurt", 0.65f, 2.5f, 2, 5, -0.04f));
	private static final Note[] PLAGUE_BREATH = BespokeFx.score(
		BespokeFx.hit(0, "entity.villager.ambient", 0.5f, 3.5f),
		BespokeFx.hit(0, "entity.witch.throw", 0.6f, 2.5f),
		BespokeFx.roll(2, "particle.soul_escape", 0.6f, 2.2f, 3, 4, 0.06f));

	private static final int STATE_IDLE = 0;
	private static final int STATE_RECOVERING = 1;
	private static final int STATE_ATTACKING = 2;
	private static final int STATE_RISING = 3;
	private static final int STATE_DEAD = 4;

	private final Rng rng;
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final BespokeUtil.Bar bar = new BespokeUtil.Bar("The Greedy Villager", BossEvent.BossBarColor.GREEN);
	private final BespokeFx.Cadence cadence = new BespokeFx.Cadence();
	private final WornArmor worn = new WornArmor();
	private final List<Trade> pendingTrades = new ArrayList<>();
	private final List<Live> live = new ArrayList<>();
	private final List<Placed> plan = new ArrayList<>();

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
	private int riseTick;
	private boolean paused;
	private boolean enraged;
	private boolean songOn;
	private double songTicks;
	private double nextBeat;
	private boolean beatNow;
	private long beats;
	private int listenIn;
	private float volume = 5f;
	private double bpm = 157.0;
	private final List<Integer> listeners = new ArrayList<>();
	private int frame;
	private int buildCd;
	private int appleCd;
	private UUID lastTarget;
	private Integer lastMove;
	private Move attack;
	private Phases.Phase cachedPhase;
	private int cacheIn;
	private float fraction = 1f;

	private interface Move {
		boolean tick(BossContext cx, Rng rng);

		default void cleanUp(BossContext cx) {
		}
	}

	private interface ValidCheck {
		boolean valid();
	}

	private record Trade(Vec3 at, boolean good, int left, int total) {
	}

	private static final class Live {
		final Vec3 at;
		final boolean good;
		int left;
		final int total;
		Prop prop;

		Live(Vec3 at, boolean good, int left, int total, Prop prop) {
			this.at = at;
			this.good = good;
			this.left = left;
			this.total = total;
			this.prop = prop;
		}
	}

	private record Placed(String dimension, BlockPos pos, BlockState old, BlockState state) {
	}

	private record Spot(Vec3 at, boolean good) {
	}

	public ZombieVillagerBoss(LivingEntity entity) {
		this.rng = new Rng(entity.getId());
	}

	private Phases.Phase currentPhase() {
		cacheIn--;
		if (cachedPhase != null && cacheIn > 0) return cachedPhase;
		cachedPhase = PHASE_SPECS.get(0).load(NAME);
		cacheIn = 20;
		return cachedPhase;
	}

	private double bulk(BossContext cx) {
		return Math.max(0.6, Math.min(4.0, cx.entity().getBbHeight() / 1.95));
	}

	private double phaseMax(BossContext cx) {
		int players = Math.max(1, BespokeUtil.aliveFighters(cx, REACH));
		double total = BespokeUtil.healthScaleTotal(cfg, 22.0, false, false, 20.0, players, REACH);
		return Math.max(20.0, total);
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

	private void applyAttributes(BossContext cx, LivingEntity e) {
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, cfg.d("boss", "melee_damage", 11.0));
		BespokeUtil.setAttr(e, Attributes.KNOCKBACK_RESISTANCE, cfg.d("boss", "knockback_resistance", 0.2));
		double[] hide = BespokeUtil.bossHide(NAME, cfg.d("boss", "base_armor", 6.0),
			cfg.d("boss", "base_toughness", 2.0));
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
		e.setItemSlot(EquipmentSlot.OFFHAND, BespokeUtil.named(Items.EMERALD, "Emerald Talisman", false));
		e.setItemSlot(EquipmentSlot.MAINHAND, BespokeUtil.named(Items.EMERALD, "The Greedy Emerald", false));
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
		if (saved != null) phase = 0;
		else {
			phase = 0;
			Phases.markPhase(e, 0);
			dress(e);
			Phases.Phase def = currentPhase();
			BossUtil.say(cx.level(), e.position(), def.speaker("The Greedy Villager"), def.riseLine, def.textColor, REACH);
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
		} else {
			state = STATE_IDLE;
			if (saved == null) enter(cx);
		}
		mob.setPersistenceRequired();
	}

	private void enter(BossContext cx) {
		startSong(cx);
		Vec3 at = cx.position();
		if (at == null) return;
		Vec3 ground = BespokeFx.up(at, 0.06);
		double radius = Magic.radius(NAME);
		BespokeFx.stage(cx.level(), new BespokeMagic.MagicCircle(ground, NAME, 110).sized(radius));
		BespokeFx.stage(cx.level(), new BespokeMagic.Sigil(ground, NAME, 110, radius));
		double k = bulk(cx);
		Vec3 center = BespokeFx.up(at, 1.2 * k);
		BespokeFx.stage(cx.level(), KitCore.scoreEffect(center, ARRIVE_SCORE));
		BespokeFx.draw(cx.level(), AIM, BespokeFx.ring(BespokeFx.up(at, 0.12), 1.8 * k, 20, 0.0));
		BespokeFx.puff(cx.level(), Look.of("minecraft:witch").spread(0.5, 0.7, 0.5).speed(0.05).count(14),
			center);
	}

	// ---- targeting ----

	private LivingEntity resolve(BossContext cx, UUID id) {
		if (id == null) return null;
		for (var p : cx.level().players()) if (p.getUUID().equals(id)) return p;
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
		if (t instanceof net.minecraft.world.entity.player.Player p && p.isAlive()) return;
		pickTarget(cx, REACH, null);
	}

	// ---- song / trades ----

	private double beatTicks() {
		return 20.0 * 60.0 / Math.max(30.0, Math.min(400.0, bpm));
	}

	private List<Integer> nearPlayers(BossContext cx) {
		List<Integer> out = new ArrayList<>();
		Vec3 at = cx.position();
		if (at == null) return out;
		double range = volume * 16.0 + 8.0;
		for (ServerPlayer p : cx.level().players()) {
			if (p.position().distanceTo(at) <= range) out.add(p.getId());
		}
		return out;
	}

	private void playDisc(BossContext cx) {
		Vec3 at = cx.position();
		if (at == null) return;
		BossUtil.sound(cx.level(), "minecraft:music_disc.lava_chicken", at, SoundSource.RECORDS, volume, 1.0f);
	}

	private void startSong(BossContext cx) {
		songOn = true;
		songTicks = 0.0;
		beats = 0;
		nextBeat = beatTicks();
		listeners.clear();
		listeners.addAll(nearPlayers(cx));
		playDisc(cx);
	}

	private void stopSong(BossContext cx) {
		songOn = false;
		for (int id : new ArrayList<>(listeners)) {
			for (ServerPlayer p : cx.level().players()) {
				if (p.getId() == id) {
					BossUtil.runCommandAs(p, "stopsound @s record minecraft:music_disc.lava_chicken", 2);
					break;
				}
			}
		}
		listeners.clear();
	}

	private void onBeat(BossContext cx) {
		Vec3 at = cx.position();
		if (at == null) return;
		boolean bar = beats % 4 == 0;
		double k = bulk(cx);
		List<Vec3> ring = BespokeFx.ring(BespokeFx.up(at, 0.12), (bar ? 2.0 : 1.25) * k, bar ? 20 : 10,
			beats * 0.45);
		BespokeFx.draw(cx.level(), AIM, ring);
		if (bar) {
			BespokeMagic.draw(cx.level(), BespokeFx.up(at, 0.06), NAME, Magic.radius(NAME) * 0.85, 14, 40);
		}
		BespokeFx.puff(cx.level(), Look.of("minecraft:lava").spread(0.45, 0.2, 0.45).speed(0.02)
			.count(bar ? 6 : 2), BespokeFx.up(at, 0.2));
		BespokeFx.sound(cx.level(), "block.lava.pop", at, bar ? 1.0f : 0.55f, bar ? 0.72f : 1.15f);
	}

	private void tickSong(BossContext cx) {
		listenIn--;
		if (listenIn <= 0) {
			listenIn = 20;
			boolean enabled = cfg.b("lava_chicken", "enabled", true);
			volume = (float) Math.max(0.0, Math.min(16.0, cfg.d("lava_chicken", "volume", 5.0)));
			bpm = Math.max(30.0, Math.min(400.0, cfg.d("lava_chicken", "bpm", 157.0)));
			listeners.clear();
			listeners.addAll(nearPlayers(cx));
			if (!enabled) {
				if (songOn) {
					songTicks = 0.0;
					nextBeat = 0.0;
				}
				songOn = false;
			} else if (!songOn && !listeners.isEmpty()) {
				startSong(cx);
			}
		}
		if (!songOn) return;
		songTicks += 1.0;
		if (songTicks >= SONG_TICKS) {
			songTicks -= SONG_TICKS;
			playDisc(cx);
		}
		double step = beatTicks();
		if (nextBeat > songTicks + step) nextBeat = songTicks + step;
		while (songTicks >= nextBeat) {
			nextBeat += step;
			beats++;
			beatNow = true;
			onBeat(cx);
		}
		if (frame % 10 == 0) {
			cx.entity().addEffect(new MobEffectInstance(MobEffects.SPEED, 30, 4, true, false, false));
		}
	}

	private void layOut(BossContext cx, double k) {
		List<Trade> pending = new ArrayList<>(pendingTrades);
		pendingTrades.clear();
		for (Trade t : pending) {
			Pose pose = Pose.sized((float) (0.85 * k)).turned(BespokeFx.quat(0.0f, 1.0f, 0.0f, frame * 0.08f));
			Style style = Style.glowing(t.good() ? GOOD : BAD).glide(2);
			Prop prop = KitCore.Prop.spawnAt(cx.level(), "item:minecraft:emerald", t.at(), 0.0f, 0.0f, pose, style);
			BespokeFx.puff(cx.level(), BespokeFx.dust(t.good() ? GOOD : BAD, 1.2f).spread(0.3, 0.3, 0.3).count(6),
				t.at());
			if (t.good()) {
				BespokeFx.sound(cx.level(), "block.amethyst_block.chime", t.at(), 1.4f, 1.15f);
			} else {
				BespokeFx.sound(cx.level(), "entity.villager.trade", t.at(), 1.5f, 0.55f);
			}
			live.add(new Live(t.at(), t.good(), t.left(), t.total(), prop));
		}
	}

	private void buy(BossContext cx, LivingEntity buyer, Vec3 at, boolean good) {
		ServerLevel level = cx.level();
		Vec3 chest = BespokeFx.up(at, 0.9);
		int regen = (int) Math.round(cfg.d("the_bad_trade", "good_regen_seconds", 3.0) * 20.0);
		int hex = (int) Math.round(cfg.d("the_bad_trade", "bad_hex_seconds", 5.0) * 20.0);
		float heal = (float) cfg.d("the_bad_trade", "bad_heal", 0.5);
		if (good) {
			if (buyer != null) {
				buyer.removeEffect(MobEffects.POISON);
				buyer.removeEffect(MobEffects.WITHER);
				buyer.removeEffect(MobEffects.SLOWNESS);
				buyer.removeEffect(MobEffects.HUNGER);
				buyer.addEffect(new MobEffectInstance(MobEffects.INSTANT_HEALTH, 1, 0, false, true, true));
				buyer.addEffect(new MobEffectInstance(MobEffects.REGENERATION, Math.max(1, regen), 0, false, true, true));
			}
			BespokeFx.puff(level, Look.of("minecraft:totem_of_undying").spread(0.4, 0.6, 0.4).speed(0.06).count(14),
				chest);
			BespokeFx.puff(level, BespokeFx.dust(GOOD, 1.3f).spread(0.4, 0.6, 0.4).count(10), chest);
			BespokeFx.sound(level, "entity.villager.celebrate", at, 1.6f, 1.1f);
			BespokeFx.sound(level, "entity.experience_orb.pickup", at, 1.4f, 1.0f);
		} else {
			if (buyer != null) {
				buyer.addEffect(new MobEffectInstance(MobEffects.POISON, Math.max(1, hex), 0, false, true, true));
				buyer.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Math.max(1, hex), 0, false, true, true));
			}
			if (heal > 0f) cx.entity().heal(heal);
			BespokeFx.puff(level, Look.of("minecraft:witch").spread(0.4, 0.6, 0.4).speed(0.06).count(16), chest);
			BespokeFx.puff(level, Look.of("minecraft:soul").spread(0.35, 0.5, 0.35).speed(0.05).count(10), chest);
			BespokeFx.sound(level, "entity.villager.trade", at, 1.6f, 0.55f);
			BespokeFx.sound(level, "block.brewing_stand.brew", at, 1.4f, 0.7f);
		}
	}

	private void removeLive(BossContext cx) {
		for (Live l : live) {
			if (l.prop != null) l.prop.removeAt(cx.level());
		}
		live.clear();
	}

	// ---- brain pick/tick ----

	private int pickWeighted(Rng rng, boolean hasLive, boolean canBuild, boolean canApple) {
		int[] idx = {0, 1, 2, 3, 4, 5, 6};
		double[] w = {hasLive ? 0.6 : 1.6, 1.0, 1.05, 0.85, 1.15, canBuild ? 1.05 : 0.0,
			canApple ? 1.25 : 0.0};
		if (lastMove != null) {
			for (int i = 0; i < idx.length; i++) if (idx[i] == lastMove) w[i] *= 0.35;
		}
		double total = 0;
		for (double x : w) total += x;
		double roll = rng.unit() * total;
		for (int i = 0; i < idx.length; i++) {
			if (w[i] <= 0.0) continue;
			roll -= w[i];
			if (roll < 0) return idx[i];
		}
		return 6;
	}

	private Move pick(BossContext cx, Rng rng) {
		if (!beatNow) return null;
		LivingEntity target = pickTarget(cx, REACH, lastTarget);
		if (target == null) return null;
		lastTarget = target.getUUID();
		float frac = cx.healthFraction();
		boolean low = frac <= 0.5f;
		boolean canBuild = buildCd <= 0;
		boolean canApple = appleCd <= 0 && frac <= 0.85f;
		int choice = pickWeighted(rng, !live.isEmpty(), canBuild, canApple);
		Move attack = switch (choice) {
			case 0 -> new TossMove(cx, rng, target.getUUID(), low);
			case 1 -> new BargainMove(cx, rng, target.getUUID());
			case 2 -> new FeastMove(cx, rng, target.getUUID());
			case 3 -> new PlagueMove(cx, rng, target.getUUID());
			case 4 -> new PearlMove(cx, rng, target.getUUID(), 2);
			case 5 -> new BuildMove(cx, rng, target.getUUID(), rng.unit() < 0.5);
			case 6 -> new AppleMove(cx, rng);
			default -> null;
		};
		if (attack instanceof ValidCheck vc && !vc.valid()) return null;
		if (attack != null) {
			lastMove = choice;
			if (choice == 5) buildCd = 200;
			if (choice == 6) appleCd = 300;
		}
		return attack;
	}

	private void brainTick(BossContext cx, Rng rng) {
		frame++;
		if (buildCd > 0) buildCd--;
		if (appleCd > 0) appleCd--;
		beatNow = false;
		tickSong(cx);
		double k = bulk(cx);
		layOut(cx, k);
		float frac = cx.healthFraction();
		if (!enraged && frac <= 0.5f) {
			enraged = true;
			Vec3 at = cx.position();
			if (at != null) {
				double kk = bulk(cx);
				Vec3 center = BespokeFx.up(at, 1.2 * kk);
				BespokeFx.stage(cx.level(), KitCore.scoreEffect(center, TURN_SCORE));
				BespokeFx.puff(cx.level(), Look.of("minecraft:witch").spread(0.8, 1.0, 0.8).speed(0.06).count(24),
					center);
			}
		}
		if (live.isEmpty()) return;
		List<ServerPlayer> fighters = cx.fighters(REACH);
		int regen = (int) Math.round(cfg.d("the_bad_trade", "good_regen_seconds", 3.0) * 20.0);
		int hex = (int) Math.round(cfg.d("the_bad_trade", "bad_hex_seconds", 5.0) * 20.0);
		int i = 0;
		while (i < live.size()) {
			Live l = live.get(i);
			Vec3 at = l.at;
			boolean good = l.good;
			int left = l.left;
			int total = l.total;
			if (frame % 2 == 0) {
				if (l.prop != null) {
					double bob = Math.sin(frame * 0.18 + i) * 0.09;
					l.prop.glideAt(cx.level(), BespokeFx.up(at, bob));
				}
				double frac2 = Math.max(0.25, Math.min(1.0, left / (double) Math.max(1, total)));
				BespokeFx.draw(cx.level(), BespokeFx.dust(good ? GOOD : BAD, 1.1f),
					BespokeFx.ring(BespokeFx.up(at, -0.42), 1.05 * frac2, 14, frame * 0.05));
				String spark = good ? "minecraft:totem_of_undying" : "minecraft:witch";
				BespokeFx.puff(cx.level(), Look.of(spark).spread(0.2, 0.25, 0.2).speed(0.02).count(1),
					BespokeFx.up(at, 0.5));
			}
			ServerPlayer buyer = null;
			for (ServerPlayer p : fighters) {
				Vec3 pos = p.position();
				if (BespokeFx.flatDist(pos, at) <= PICK_RADIUS && Math.abs(pos.y - at.y) <= 2.0) {
					buyer = p;
					break;
				}
			}
			if (buyer != null) {
				live.remove(i);
				if (l.prop != null) l.prop.removeAt(cx.level());
				buy(cx, buyer, at, good);
				continue;
			}
			if (left <= 1) {
				live.remove(i);
				if (l.prop != null) l.prop.removeAt(cx.level());
				BespokeFx.puff(cx.level(), Look.of("minecraft:poof").spread(0.2, 0.25, 0.2).count(5),
					BespokeFx.up(at, 0.2));
				continue;
			}
			l.left--;
			i++;
		}
	}

	private double brainRate(float health) {
		return health > 0.5f ? 1.9 : 2.6;
	}

	private int holdTicks() {
		if (!songOn) return 2;
		double v = Math.ceil(nextBeat - songTicks);
		return (int) Math.max(1.0, Math.min(12.0, v));
	}

	// ---- boss tick ----

	@Override
	public void tick(BossContext cx) {
		cfg.tick();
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
		Phases.guard(e.getId(), false);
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
			BespokeRise.playRise(cx, riseTick, VOICE(), NAME, def);
			if (riseTick + 1 >= BespokeRise.RISE_TICKS) {
				pause(mob, false);
				state = STATE_IDLE;
				cooldown = FIRST_COOLDOWN;
				e.setPermanentlyInvulnerable(false);
				Phases.applySize(e, def);
				enter(cx);
			} else riseTick++;
			return;
		}
		aggravate(cx);
		worn.tick(cx, new WornArmor.Settings(cfg.d("boss", "armor_below_health", 0.5),
			cfg.d("boss", "armor", 12.0), cfg.d("boss", "armor_toughness", 6.0)));
		brainTick(cx, rng);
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
				stateLeft = Math.max(1, (int) Math.round(cfg.d("boss", "recovery_seconds", 0.4) * 20.0));
			}
		} else if (state == STATE_RECOVERING) {
			pause(mob, true);
			if (stateLeft > 1) stateLeft--;
			else {
				pause(mob, false);
				cooldown = cadence.next(rng, cfg, brainRate(fraction) * 1.2);
				state = STATE_IDLE;
			}
		} else if (state == STATE_IDLE) {
			pause(mob, false);
			if (cooldown > 1) {
				cooldown--;
			} else if (BespokeUtil.victims(cx, REACH, true).isEmpty()) {
				cooldown = 20;
			} else {
				Move next = pick(cx, rng);
				if (next != null) {
					attack = next;
					attackTicks = 0;
					pause(mob, true);
					state = STATE_ATTACKING;
				} else {
					cooldown = Math.max(1, holdTicks());
				}
			}
		}
	}

	private static String VOICE() {
		return "minecraft:entity.villager.ambient";
	}

	private void updateBar(BossContext cx, Phases.Phase def) {
		LivingEntity e = cx.entity();
		bar.show(cx, e.getHealth(), e.getMaxHealth(), def.name,
			def.barColor == null ? BossEvent.BossBarColor.GREEN : def.barColor,
			state != STATE_RISING && def.barColor != null);
	}

	// ---- shared geometry ----

	private static void danger(BossContext cx, List<Vec3> pts, boolean locked) {
		BespokeFx.draw(cx.level(), locked ? LOCKED : AIM, pts);
	}

	private static List<Vec3> discPoints(Vec3 center, double radius) {
		Vec3 ground = BespokeFx.up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(BespokeFx.ring(ground, radius, 26, 0.0));
		pts.addAll(BespokeFx.ring(ground, radius * 0.55, 14, 0.0));
		return pts;
	}

	private List<LivingEntity> discHit(BossContext cx, Vec3 center, double radius, double height, float damage,
			boolean soul, double push, double lift) {
		List<LivingEntity> struck = new ArrayList<>();
		for (LivingEntity e : BespokeFx.within(cx, center, radius, height)) {
			if (BespokeFx.land(cx, e, center, damage, soul, push, lift)) {
				struck.add(e);
				hitSparks(cx, e.position());
			}
		}
		return struck;
	}

	private static void hitSparks(BossContext cx, Vec3 at) {
		Vec3 mid = BespokeFx.up(at, 0.9);
		BespokeFx.puff(cx.level(), Look.of("minecraft:witch").spread(0.3, 0.4, 0.3).speed(0.04).count(5), mid);
		BespokeFx.puff(cx.level(), Look.of("minecraft:soul").spread(0.25, 0.35, 0.25).speed(0.04).count(4), mid);
	}

	private Vec3 groundUnder(BossContext cx, Vec3 target) {
		Vec3 g = BossUtil.groundBelow(cx.level(), BespokeFx.up(target, 0.6), 2.0, 8.0);
		return g != null ? g : target;
	}

	// ---- Moves ----

	private final class TossMove implements Move, ValidCheck {
		final double k;
		final boolean enraged;
		final UUID focus;
		final Voices sound = new Voices();
		final double spread;
		final int tradeTicks;
		Vec3 hand;
		final List<Prop> props = new ArrayList<>();
		int stage; // 0 wind, 1 fly, 2 leave
		int left;
		List<Spot> spots;
		int tick;
		int flyT;
		int leave;
		boolean valid = true;

		TossMove(BossContext cx, Rng rng, UUID focus, boolean enraged) {
			this.focus = focus;
			this.enraged = enraged;
			this.spread = cfg.d("emerald_toss", "spread", 2.0);
			this.tradeTicks = (int) Math.round(cfg.d("emerald_toss", "trade_seconds", 4.0) * 20.0);
			Vec3 me = cx.position();
			Vec3 aim = aimAt(cx, focus, REACH);
			if (me == null || aim == null) {
				valid = false;
				this.k = 1;
				return;
			}
			this.k = bulk(cx);
			this.hand = BespokeFx.up(me, 1.5 * k);
			this.left = Math.max(LOCK + 2, BespokeFx.windup(rng, 13, 5, 0.2));
			this.spots = layout(cx, aim, rng);
			sound.play(hand, TOSS_CUE);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		List<Spot> layout(BossContext cx, Vec3 aim, Rng rng) {
			int count = Math.max(1, enraged ? cfg.i("emerald_toss", "emeralds_enraged", 4)
				: cfg.i("emerald_toss", "emeralds", 3));
			double share = enraged ? cfg.d("emerald_toss", "good_share_enraged", 0.35)
				: cfg.d("emerald_toss", "good_share", 0.5);
			int goodCount = (int) Math.round(count * share);
			if (count >= 2) goodCount = Math.max(1, Math.min(count - 1, goodCount));
			else goodCount = Math.min(count, goodCount);
			List<Boolean> flags = new ArrayList<>();
			for (int i = 0; i < count; i++) flags.add(i < goodCount);
			for (int i = count - 1; i >= 1; i--) {
				int j = (int) (rng.unit() * (i + 1));
				int jj = Math.min(i, j);
				boolean tmp = flags.get(i);
				flags.set(i, flags.get(jj));
				flags.set(jj, tmp);
			}
			Vec3 ground = groundUnder(cx, aim);
			List<Spot> spots = new ArrayList<>();
			double phase = rng.unit() * Math.PI * 2.0;
			for (int i = 0; i < count; i++) {
				Vec3 at;
				if (i == 0) at = ground;
				else {
					double a = phase + i / (double) Math.max(1, count - 1) * Math.PI * 2.0;
					double r = spread * k;
					double x = ground.x + Math.cos(a) * r;
					double z = ground.z + Math.sin(a) * r;
					Vec3 g = BossUtil.groundBelow(cx.level(), new Vec3(x, ground.y + 1.5, z), 3.0, 8.0);
					at = g != null ? g : new Vec3(x, ground.y, z);
				}
				spots.add(new Spot(at, flags.get(i)));
			}
			return spots;
		}

		void drawSpots(BossContext cx, List<Spot> list, int left, int tk) {
			for (int i = 0; i < list.size(); i++) {
				Spot sp = list.get(i);
				Vec3 ground = BespokeFx.up(sp.at(), 0.12);
				List<Vec3> pts = new ArrayList<>(BespokeFx.ring(ground, PICK_RADIUS, 16, tk * 0.1 + i));
				pts.addAll(BespokeFx.ring(ground, 0.35, 8, -tk * 0.14));
				if (left <= LOCK) {
					BespokeFx.draw(cx.level(), BespokeFx.dust(sp.good() ? GOOD : BAD, 1.2f), pts);
				} else {
					BespokeFx.draw(cx.level(), BespokeFx.dust(sp.good() ? GOOD : BAD, 0.8f), pts);
				}
			}
		}

		void removeProps(BossContext cx) {
			for (Prop p : props) p.removeAt(cx.level());
			props.clear();
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			tick++;
			Vec3 me = cx.position();
			if (me == null) return true;
			double k = this.k;
			hand = BespokeFx.up(me, 1.5 * k);
			if (stage == 0) {
				boolean locked = left <= LOCK;
				if (!locked && spots != null && !spots.isEmpty()) {
					Vec3 aim = aimAt(cx, focus, REACH * 1.5);
					if (aim != null) {
						Vec3 ground = groundUnder(cx, aim);
						Vec3 first = spots.get(0).at();
						double dx = ground.x - first.x, dz = ground.z - first.z;
						List<Spot> shifted = new ArrayList<>();
						for (Spot sp : spots) {
							double x = sp.at().x + dx, z = sp.at().z + dz;
							Vec3 g = BossUtil.groundBelow(level, new Vec3(x, sp.at().y + 1.5, z), 3.0, 8.0);
							shifted.add(new Spot(g != null ? g : new Vec3(x, ground.y, z), sp.good()));
						}
						spots = shifted;
					}
				}
				if (spots != null) drawSpots(cx, spots, left, tick);
				if (!props.isEmpty()) props.get(0).glideAt(level, BespokeFx.up(me, 1.5 * k));
				if (left == LOCK) {
					Pose pose = Pose.sized((float) (0.7 * k));
					Prop p = KitCore.Prop.spawnAt(level, "item:minecraft:emerald", hand, 0.0f, 0.0f, pose,
						Style.glowing(GOOD).glide(2));
					if (p != null) props.add(p);
				}
				if (left <= 1) {
					List<Spot> list = new ArrayList<>();
					if (spots != null) {
						for (Spot sp : spots) {
							if (BespokeFx.flatDist(sp.at(), hand) > 0.3) list.add(sp);
						}
					}
					removeProps(cx);
					for (Spot sp : list) {
						Pose pose = Pose.sized((float) (0.8 * k));
						Style style = Style.glowing(sp.good() ? GOOD : BAD).glide(2);
						Prop p = KitCore.Prop.spawnAt(level, "item:minecraft:emerald", hand, 0.0f, 0.0f, pose,
							style);
						if (p != null) props.add(p);
					}
					sound.play(hand, TOSS_THROW);
					stage = 1;
					flyT = 0;
					spots = list;
				} else {
					left--;
				}
				sound.tick(level);
				return false;
			}
			if (stage == 1) {
				double p = Math.min(1.0, (flyT + 1) / FLIGHT);
				for (int i = 0; i < spots.size(); i++) {
					Spot sp = spots.get(i);
					Vec3 from = hand;
					Vec3 pos = from.add(BespokeFx.up(sp.at(), 0.9).subtract(from).scale(p));
					pos = pos.add(0.0, Math.sin(p * Math.PI) * 1.4, 0.0);
					if (i < props.size()) props.get(i).glideAt(level, pos);
					if (tick % 2 == 0) {
						BespokeFx.puff(level, Look.of("minecraft:enchant").spread(0.1, 0.1, 0.1).count(1), pos);
					}
				}
				if (flyT + 1 >= FLIGHT) {
					removeProps(cx);
					int ticks = (int) Math.round(cfg.d("emerald_toss", "trade_seconds", 4.0) * 20.0);
					for (Spot sp : spots) {
						pendingTrades.add(new Trade(BespokeFx.up(sp.at(), 0.55), sp.good(), ticks, ticks));
					}
					stage = 2;
					leave = 6;
				} else {
					flyT++;
				}
				sound.tick(level);
				return false;
			}
			sound.tick(level);
			if (leave <= 1) return true;
			leave--;
			return false;
		}

		@Override
		public void cleanUp(BossContext cx) {
			removeProps(cx);
		}
	}

	private final class BargainMove implements Move, ValidCheck {
		final double k;
		final double radius;
		final float damage;
		final int hexTicks;
		final UUID focus;
		final Voices sound = new Voices();
		Vec3 spot;
		Prop prop;
		int stage; // 0 wind, 1 leave
		int left;
		int leave;
		int tick;
		boolean valid = true;

		BargainMove(BossContext cx, Rng rng, UUID focus) {
			this.focus = focus;
			this.damage = (float) cfg.d("rot_bargain", "damage", 9.0);
			double r = cfg.d("rot_bargain", "radius", 2.6);
			this.hexTicks = (int) Math.round(cfg.d("rot_bargain", "hex_seconds", 4.0) * 20.0);
			Vec3 me = cx.position();
			Vec3 aim = aimAt(cx, focus, REACH);
			if (me == null || aim == null) {
				valid = false;
				this.k = 1;
				this.radius = r;
				this.spot = Vec3.ZERO;
				return;
			}
			this.k = bulk(cx);
			this.radius = r * k;
			this.spot = groundUnder(cx, aim);
			this.left = Math.max(LOCK + 2, BespokeFx.windup(rng, 20, 6, 0.25));
			Pose pose = Pose.sized((float) (0.9 * k)).turned(BespokeFx.quat(0.0f, 1.0f, 0.0f, 0.4f));
			this.prop = KitCore.Prop.spawnAt(cx.level(), "item:minecraft:emerald", BespokeFx.up(spot, 1.4), 0.0f,
				0.0f, pose, Style.glowing(BAD).glide(3));
			sound.play(BespokeFx.up(me, 1.4 * k), BARGAIN_CUE);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			tick++;
			if (stage == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = aimAt(cx, focus, REACH * 1.5);
					if (aim != null) spot = groundUnder(cx, aim);
				}
				danger(cx, discPoints(spot, radius), locked);
				if (prop != null) {
					double bob = Math.sin(tick * 0.2) * 0.08;
					prop.glideAt(level, BespokeFx.up(spot, 1.4 + bob), tick * 4.0f, 0.0f, true);
					if (locked && left == LOCK) {
						prop.poseAt(level, Pose.sized((float) (1.15 * k))
							.turned(BespokeFx.quat(0.3f, 1.0f, 0.2f, 0.7f)), 6);
					}
				}
				if (left == LOCK) {
					BespokeFx.puff(level, BespokeFx.dust(0xE6FFD0, 1.4f).spread(0.4, 0.6, 0.4).count(4),
						BespokeFx.up(spot, 1.2));
					BespokeFx.sound(level, "block.respawn_anchor.charge", BespokeFx.up(spot, 0.6), 1.6f, 0.6f);
				}
				if (left <= 1) {
					List<LivingEntity> struck = discHit(cx, spot, radius, 2.6 * k, damage, true, 0.6, 0.3);
					for (LivingEntity v : struck) {
						v.addEffect(new MobEffectInstance(MobEffects.POISON, hexTicks, 0, false, true, true));
						v.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, hexTicks, 0, false, true, true));
					}
					Vec3 center = BespokeFx.up(spot, 1.0);
					BespokeFx.flash(level, center, 0xB6E89A);
					BespokeFx.puff(level, Look.of("minecraft:witch").spread(radius * 0.5, 0.7, radius * 0.5)
						.speed(0.08).count(22), center);
					BespokeFx.puff(level, Look.of("minecraft:soul").spread(radius * 0.4, 0.5, radius * 0.4)
						.speed(0.05).count(12), center);
					sound.play(center, BARGAIN_CLOSE);
					if (prop != null) {
						prop.removeAt(level);
						prop = null;
					}
					stage = 1;
					leave = 10;
				} else {
					left--;
				}
				sound.tick(level);
				return false;
			}
			if (leave <= 1) {
				if (prop != null) {
					prop.removeAt(level);
					prop = null;
				}
				sound.tick(level);
				return true;
			}
			leave--;
			sound.tick(level);
			return false;
		}

		@Override
		public void cleanUp(BossContext cx) {
			if (prop != null) {
				prop.removeAt(cx.level());
				prop = null;
			}
		}
	}

	private final class FeastMove implements Move, ValidCheck {
		final double k;
		final double radius;
		final float damage;
		final float healPer;
		final float maxHeal;
		final Voices voices = new Voices();
		Vec3 center;
		int left;
		boolean locked;
		boolean done;
		int tail = 8;
		boolean valid = true;

		FeastMove(BossContext cx, Rng rng, UUID focus) {
			float dmg = (float) cfg.d("rot_feast", "damage", 9.0);
			float hp = (float) cfg.d("rot_feast", "heal_per_victim", 3.0);
			float mh = (float) cfg.d("rot_feast", "max_heal", 8.0);
			Vec3 me = cx.position();
			if (me == null || aimAt(cx, null, 48.0) == null) {
				valid = false;
				this.k = 1;
				this.radius = 1;
				this.damage = dmg;
				this.healPer = hp;
				this.maxHeal = mh;
				this.center = Vec3.ZERO;
				return;
			}
			this.k = bulk(cx);
			this.damage = dmg;
			this.healPer = hp;
			this.maxHeal = mh;
			this.radius = cfg.d("rot_feast", "radius", 3.6) * k;
			this.center = groundUnder(cx, me);
			this.left = Math.max(LOCK + 2, BespokeFx.windup(rng, cfg.i("rot_feast", "wind_up_ticks", 16),
				cfg.i("rot_feast", "wind_up_jitter", 5), 0.2));
			voices.play(BespokeFx.up(center, 0.6 * k), FEAST_CUE);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		void drain(BossContext cx) {
			List<LivingEntity> struck = discHit(cx, center, radius, 2.8 * k, damage, true, 0.25, 0.1);
			float caught = struck.size();
			if (caught > 0 && healPer > 0 && maxHeal > 0) {
				float heal = Math.min(healPer * caught, maxHeal);
				cx.entity().heal(heal);
				voices.play(BespokeFx.up(center, 1.0 * k), FEAST_FED);
			}
			BespokeFx.stage(cx.level(), new KitCore.Shockwave(center, radius + 1.5, 10, AIM));
			BespokeFx.puff(cx.level(), Look.of("minecraft:witch").spread(radius * 0.5, 0.6, radius * 0.5)
				.speed(0.08).count(22), BespokeFx.up(center, 0.8 * k));
			BespokeFx.puff(cx.level(), Look.of("minecraft:soul").spread(radius * 0.4, 0.5, radius * 0.4)
				.speed(0.06).count(14), BespokeFx.up(center, 1.0 * k));
			voices.play(BespokeFx.up(center, 0.6 * k), FEAST_DRAIN);
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			if (done) {
				tail--;
				voices.tick(cx.level());
				return tail <= 0;
			}
			Vec3 me = cx.position();
			if (me != null) center = groundUnder(cx, me);
			boolean nowLocked = left <= LOCK;
			List<Vec3> pts = new ArrayList<>(discPoints(center, radius));
			double x = Math.max(0.0, Math.min(1.0, 1.0 - Math.max(0, left) / (LOCK + 8.0)));
			pts.addAll(BespokeFx.ring(BespokeFx.up(center, 0.16), radius * (0.45 + 0.55 * x), 28, 0.0));
			danger(cx, pts, nowLocked);
			if (!locked && nowLocked) {
				locked = true;
				BespokeFx.sound(cx.level(), "entity.villager.ambient", BespokeFx.up(center, 0.8), 2.2f, 0.8f);
			}
			if (left % 4 == 0) {
				BespokeFx.puff(cx.level(), Look.of("minecraft:witch").spread(radius * 0.6, 0.15, radius * 0.6)
					.speed(0.03).count(3), BespokeFx.up(center, 0.3));
			}
			left--;
			if (left <= 0) {
				drain(cx);
				done = true;
				tail = 8;
			}
			voices.tick(cx.level());
			return false;
		}
	}

	private final class PlagueMove implements Move, ValidCheck {
		final double k;
		final double radius;
		final float damage;
		final int cloudTicks;
		final int pulseTicks;
		final UUID focus;
		final Voices sound = new Voices();
		Vec3 spot;
		int stage; // 0 wind, 1 cloud
		int left;
		int cloudLeft;
		int tick;
		boolean valid = true;

		PlagueMove(BossContext cx, Rng rng, UUID focus) {
			this.focus = focus;
			this.damage = (float) cfg.d("plague_cloud", "damage", 6.0);
			double r = cfg.d("plague_cloud", "radius", 2.8);
			this.cloudTicks = (int) (cfg.d("plague_cloud", "cloud_seconds", 2.6) * 20.0);
			this.pulseTicks = (int) cfg.d("plague_cloud", "pulse_ticks", 12.0);
			Vec3 me = cx.position();
			Vec3 aim = aimAt(cx, focus, REACH);
			if (me == null || aim == null) {
				valid = false;
				this.k = 1;
				this.radius = r;
				this.spot = Vec3.ZERO;
				return;
			}
			this.k = bulk(cx);
			this.radius = r * k;
			this.spot = groundUnder(cx, aim);
			int wind = Math.max(LOCK + 2, BespokeFx.windup(rng, 15, 5, 0.2));
			this.left = wind;
			sound.play(BespokeFx.up(me, 1.2 * k), PLAGUE_CUE);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			tick++;
			if (stage == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = aimAt(cx, focus, REACH * 1.5);
					if (aim != null) spot = groundUnder(cx, aim);
				}
				danger(cx, discPoints(spot, radius), locked);
				if (left == LOCK) {
					BespokeFx.sound(level, "entity.villager.hurt", BespokeFx.up(spot, 0.8), 1.8f, 0.7f);
				}
				if (left <= 1) {
					BespokeFx.puff(level, Look.of("minecraft:witch").spread(radius * 0.5, 0.5, radius * 0.5)
						.speed(0.05).count(18), BespokeFx.up(spot, 0.6));
					sound.play(BespokeFx.up(spot, 0.8), PLAGUE_BREATH);
					stage = 1;
					cloudLeft = Math.max(4, cloudTicks);
				} else {
					left--;
				}
				sound.tick(level);
				return false;
			}
			Vec3 ground = BespokeFx.up(spot, 0.14);
			List<Vec3> pts = new ArrayList<>(BespokeFx.ring(ground, radius, 30, 0.0));
			pts.addAll(BespokeFx.ring(ground, radius * 0.62, 20, tick * 0.1));
			pts.addAll(BespokeFx.ring(ground, radius * 0.28, 12, -tick * 0.16));
			BespokeFx.draw(level, CLOUD_LOOK, pts);
			if (tick % 2 == 0) {
				BespokeFx.puff(level, Look.of("minecraft:witch").spread(radius * 0.45, 0.35, radius * 0.45)
					.speed(0.02).count(4), BespokeFx.up(spot, 0.5));
				BespokeFx.puff(level, PUFF_LOOK.spread(radius * 0.5, 0.2, radius * 0.5).count(2),
					BespokeFx.up(spot, 0.2));
			}
			int pulse = Math.max(4, pulseTicks);
			int phase = (Math.max(4, cloudTicks) - cloudLeft) % pulse;
			if (phase == 0) {
				List<LivingEntity> struck = discHit(cx, spot, radius, 2.4 * k, damage, true, 0.0, 0.0);
				if (!struck.isEmpty()) {
					BespokeFx.puff(level, Look.of("minecraft:soul").spread(radius * 0.4, 0.4, radius * 0.4)
						.speed(0.05).count(8), BespokeFx.up(spot, 0.8));
				}
			}
			if (cloudLeft <= 1) {
				BespokeFx.puff(level, Look.of("minecraft:poof").spread(radius * 0.5, 0.4, radius * 0.5).speed(0.04)
					.count(10), BespokeFx.up(spot, 0.5));
				sound.tick(level);
				return true;
			}
			cloudLeft--;
			sound.tick(level);
			return false;
		}
	}

	private final class PearlMove implements Move, ValidCheck {
		Vec3 from;
		Vec3 to;
		Prop prop;
		int hopsLeft;
		int flight;
		final UUID aim;
		final double k;
		boolean valid = true;

		PearlMove(BossContext cx, Rng rng, UUID focus, int hops) {
			this.aim = focus;
			Vec3 me = cx.position();
			Vec3 dest = me == null ? null : pearlLanding(cx, rng, focus);
			if (me == null || dest == null) {
				valid = false;
				this.k = 1;
				this.from = Vec3.ZERO;
				this.to = Vec3.ZERO;
				return;
			}
			this.k = bulk(cx);
			Vec3 hand = BespokeFx.up(me, 1.35 * k);
			Pose pose = Pose.sized(0.85f).turned(BespokeFx.quat(0.0f, 1.0f, 0.0f, (float) (rng.unit() * 6.0)));
			this.prop = KitCore.Prop.spawnAt(cx.level(), "item:minecraft:ender_pearl", hand, 0.0f, 0.0f, pose,
				Style.glowing(0x3FE0C0).glide(2));
			BespokeFx.sound(cx.level(), "entity.ender_pearl.throw", hand, 2.6f, 1.0f);
			BespokeFx.puff(cx.level(), BespokeFx.dust(0xA8FFE0, 1.2f).spread(0.25, 0.25, 0.25).count(8), hand);
			this.from = hand;
			this.to = dest;
			this.hopsLeft = Math.max(1, hops);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		Vec3 pearlLanding(BossContext cx, Rng rng, UUID focus) {
			Vec3 me = cx.position();
			Vec3 aimAt = aimAt(cx, focus, REACH);
			Vec3 aim = aimAt != null ? aimAt : me;
			for (int i = 0; i < 8; i++) {
				double a = rng.unit() * Math.PI * 2.0;
				double r = rng.range(5.0, 9.0);
				Vec3 spot = new Vec3(aim.x + Math.cos(a) * r, aim.y + 1.0, aim.z + Math.sin(a) * r);
				if (BespokeFx.flatDist(spot, me) < 2.5) continue;
				Vec3 g = BossUtil.groundBelow(cx.level(), spot, 3.0, 8.0);
				if (g != null) return g;
			}
			return BossUtil.groundBelow(cx.level(), new Vec3(aim.x, aim.y + 1.0, aim.z), 3.0, 8.0);
		}

		Vec3 arc(double k) {
			Vec3 mid = new Vec3((from.x + to.x) * 0.5, Math.max(from.y, to.y) + 2.6, (from.z + to.z) * 0.5);
			Vec3 a = from.add(mid.subtract(from).scale(k));
			Vec3 b = mid.add(to.subtract(mid).scale(k));
			return a.add(b.subtract(a).scale(k));
		}

		void land(BossContext cx) {
			if (prop != null) {
				prop.removeAt(cx.level());
				prop = null;
			}
			BespokeFx.puff(cx.level(), Look.of("minecraft:reverse_portal").spread(0.5, 0.8, 0.5).speed(0.08)
				.count(14), from);
			cx.entity().teleportTo(to.x, to.y, to.z);
			BespokeFx.sound(cx.level(), "entity.enderman.teleport", to, 2.4f, 1.25f);
			BespokeFx.puff(cx.level(), Look.of("minecraft:portal").spread(0.5, 0.9, 0.5).speed(0.1).count(18),
				BespokeFx.up(to, 1.0));
			BespokeFx.puff(cx.level(), BespokeFx.dust(0x3FE0C0, 1.4f).spread(0.4, 0.6, 0.4).count(12),
				BespokeFx.up(to, 1.0));
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			flight++;
			double k = Math.max(0.0, Math.min(1.0, flight / FLIGHT));
			Vec3 here = arc(k);
			if (prop != null) prop.glideAt(cx.level(), here, flight * 55.0f, 0.0f, true);
			if (flight % 2 == 0) {
				BespokeFx.puff(cx.level(), BespokeFx.dust(0x3FE0C0, 1.1f).spread(0.12, 0.12, 0.12).speed(0.02)
					.count(1), here);
			}
			if (flight >= FLIGHT) {
				land(cx);
				hopsLeft--;
				if (hopsLeft > 0) {
					Vec3 dest = pearlLanding(cx, rng, aim);
					Vec3 pos = cx.position();
					if (dest != null && pos != null) {
						Vec3 hand = BespokeFx.up(pos, 1.4);
						Pose pose = Pose.sized(0.85f);
						prop = KitCore.Prop.spawnAt(cx.level(), "item:minecraft:ender_pearl", hand, 0.0f, 0.0f,
							pose, Style.glowing(0x3FE0C0).glide(2));
						BespokeFx.sound(cx.level(), "entity.ender_pearl.throw", hand, 2.4f, 1.1f);
						from = hand;
						to = dest;
						flight = 0;
						return false;
					}
				}
				return true;
			}
			return false;
		}

		@Override
		public void cleanUp(BossContext cx) {
			if (prop != null) {
				prop.removeAt(cx.level());
				prop = null;
			}
		}
	}

	private final class BuildMove implements Move, ValidCheck {
		static final int TOWER = 3;
		final UUID focus;
		final boolean tower;
		final List<BlockPos> wallCells = new ArrayList<>();
		int stage; // tower=0/wall layout, 1 settle
		int placed;
		int wait;
		int next;
		int settleLeft;
		boolean valid = true;

		BuildMove(BossContext cx, Rng rng, UUID focus, boolean tower) {
			this.tower = tower;
			this.focus = focus;
			Vec3 me = cx.position();
			if (me == null) {
				valid = false;
				return;
			}
			if (tower) {
				this.placed = 0;
				this.wait = 4;
				return;
			}
			Vec3 aim = aimAt(cx, focus, REACH);
			if (aim == null) aim = me;
			double dx = aim.x - me.x, dz = aim.z - me.z;
			double len = Math.sqrt(dx * dx + dz * dz);
			double[] dir = len < 1e-6 ? new double[] {1.0, 0.0} : new double[] {dx / len, dz / len};
			double[] perp = {-dir[1], dir[0]};
			int bx = (int) Math.floor(me.x + dir[0] * 2.6);
			int by = (int) Math.floor(me.y + 0.05);
			int bz = (int) Math.floor(me.z + dir[1] * 2.6);
			for (int row = 0; row < 2; row++) {
				for (int col = -1; col <= 1; col++) {
					wallCells.add(new BlockPos(bx + (int) Math.round(perp[0] * col), by + row,
						bz + (int) Math.round(perp[1] * col)));
				}
			}
			this.wait = 2;
		}

		@Override
		public boolean valid() {
			return valid;
		}

		boolean place(BossContext cx, BlockPos pos, boolean skipBodies) {
			BlockState old = cx.level().getBlockState(pos);
			if (!old.canBeReplaced()) return false;
			if (skipBodies) {
				for (var p : cx.fighters(REACH)) {
					Vec3 at = p.position();
					double half = 0.4;
					if (pos.getX() + 1.0 > at.x - half && pos.getX() < at.x + half
							&& pos.getZ() + 1.0 > at.z - half && pos.getZ() < at.z + half
							&& pos.getY() + 1.0 > at.y && pos.getY() < at.y + 1.8) {
						return true;
					}
				}
			}
			BlockState newState = Blocks.OAK_PLANKS.defaultBlockState();
			if (!cx.level().setBlock(pos, newState, 3)) return false;
			plan.add(new Placed(BossUtil.dimensionId(cx.level()), pos, old, newState));
			Vec3 at = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
			BespokeFx.sound(cx.level(), "block.wood.place", at, 1.6f, 1.0f);
			BespokeFx.puff(cx.level(), Look.block("minecraft:oak_planks").spread(0.35, 0.35, 0.35).speed(0.06).count(5),
				at);
			return true;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			if (tower) {
				if (stage == 1) {
					if (settleLeft <= 1) return true;
					settleLeft--;
					return false;
				}
				if (placed >= TOWER) {
					stage = 1;
					settleLeft = 6;
					return false;
				}
				if (wait > 1) {
					wait--;
					return false;
				}
				Vec3 at = cx.position();
				if (at == null) return true;
				BlockPos cell = new BlockPos((int) Math.floor(at.x), (int) Math.floor(at.y),
					(int) Math.floor(at.z));
				if (place(cx, cell, false)) {
					cx.entity().teleportTo(at.x, at.y + 1.0, at.z);
					BespokeFx.puff(cx.level(), Look.block("minecraft:oak_planks").spread(0.3, 0.2, 0.3).speed(0.04)
						.count(4), BespokeFx.up(at, 0.1));
					placed++;
					wait = 5;
				} else {
					stage = 1;
					settleLeft = 4;
				}
				return false;
			}
			if (stage == 1) {
				if (settleLeft <= 1) return true;
				settleLeft--;
				return false;
			}
			if (next >= wallCells.size()) {
				stage = 1;
				settleLeft = 6;
				return false;
			}
			if (wait > 1) {
				wait--;
				return false;
			}
			while (next < wallCells.size()) {
				BlockPos pos = wallCells.get(next);
				next++;
				if (place(cx, pos, true)) break;
			}
			wait = 3;
			return false;
		}
	}

	private final class AppleMove implements Move, ValidCheck {
		final float startHealth;
		final double k;
		Prop prop;
		int tick;
		boolean done;
		boolean valid = true;

		AppleMove(BossContext cx, Rng rng) {
			Vec3 at = cx.position();
			if (at == null) {
				valid = false;
				this.startHealth = 1;
				this.k = 1;
				return;
			}
			this.k = bulk(cx);
			Vec3 hand = BespokeFx.up(at, 1.45 * k);
			this.prop = KitCore.Prop.spawnAt(cx.level(), "item:minecraft:golden_apple", hand, 0.0f, 0.0f,
				Pose.sized((float) (0.75 * k)), Style.glowing(0xFFD860).glide(3));
			BespokeFx.sound(cx.level(), "entity.villager.trade", hand, 1.8f, 1.2f);
			this.startHealth = cx.entity().getHealth();
		}

		@Override
		public boolean valid() {
			return valid;
		}

		Vec3 hand(BossContext cx) {
			Vec3 at = cx.position();
			if (at == null) at = Vec3.ZERO;
			return BespokeFx.up(at, 1.45 * k);
		}

		void removeProp(BossContext cx) {
			if (prop != null) {
				prop.removeAt(cx.level());
				prop = null;
			}
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			tick++;
			if (done) return true;
			LivingEntity e = cx.entity();
			float health = e.getHealth();
			if (health < startHealth) {
				done = true;
				removeProp(cx);
				Vec3 at = hand(cx);
				BespokeFx.sound(cx.level(), "entity.villager.hurt", at, 2.0f, 1.0f);
				BespokeFx.puff(cx.level(), Look.of("minecraft:poof").spread(0.4, 0.4, 0.4).count(8), at);
				return false;
			}
			Vec3 at = hand(cx);
			if (prop != null) {
				double bob = Math.sin(tick * 0.5) * 0.04;
				prop.glideAt(cx.level(), BespokeFx.up(at, bob), tick * 12.0f, 0.0f, true);
			}
			if (tick <= 26 && tick % 6 == 0) {
				BespokeFx.sound(cx.level(), "entity.generic.eat", at, 1.4f, 1.0f);
				BespokeFx.puff(cx.level(), Look.of("minecraft:totem_of_undying").spread(0.25, 0.3, 0.25).speed(0.04)
					.count(3), at);
			}
			if (tick >= 26) {
				removeProp(cx);
				float before = e.getHealth();
				e.heal(6.0f);
				if (e.getHealth() > before) {
					e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 220, 1, true, true, true));
					e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1, true, true, true));
				}
				BespokeFx.sound(cx.level(), "entity.player.burp", at, 1.8f, 0.9f);
				BespokeFx.sound(cx.level(), "entity.villager.celebrate", at, 2.0f, 1.1f);
				BespokeFx.puff(cx.level(), Look.of("minecraft:totem_of_undying").spread(0.6, 0.9, 0.6).speed(0.08)
					.count(20), at);
				BespokeFx.puff(cx.level(), BespokeFx.dust(0xFFF0C0, 1.5f).spread(0.6, 0.9, 0.6).count(14), at);
				done = true;
				return false;
			}
			return false;
		}

		@Override
		public void cleanUp(BossContext cx) {
			removeProp(cx);
		}
	}

	// ---- death / cleanup ----

	private void restorePlan(BossContext cx) {
		List<Placed> taken = new ArrayList<>(plan);
		plan.clear();
		for (Placed p : taken) {
			ServerLevel level = BossUtil.levelByDimension(cx.server(), p.dimension());
			if (level == null) continue;
			if (level.getBlockState(p.pos()).equals(p.state())) {
				level.setBlock(p.pos(), p.old(), 3);
			}
		}
		pendingTrades.clear();
	}

	private void die(BossContext cx, boolean rises) {
		if (dead) return;
		if (attack != null) {
			attack.cleanUp(cx);
			attack = null;
		}
		LivingEntity e = cx.entity();
		listeners.clear();
		listeners.addAll(nearPlayers(cx));
		stopSong(cx);
		Vec3 at = cx.position();
		if (at != null) {
			Vec3 center = BespokeFx.up(at, 1.0);
			BespokeFx.stage(cx.level(), KitCore.scoreEffect(center, DEATH_SCORE));
			BespokeFx.puff(cx.level(), Look.of("minecraft:soul").spread(0.6, 0.8, 0.6).speed(0.06).count(20),
				center);
			BespokeFx.draw(cx.level(), LOCKED, BespokeFx.ring(BespokeFx.up(at, 0.15), 2.2, 22, 0.0));
		}
		removeLive(cx);
		stopSong(cx);
		removeLive(cx);
		pendingTrades.clear();
		restorePlan(cx);
		if (e instanceof Mob m) pause(m, false);
		bar.removeAll();
		worn.clear(e);
		dead = true;
		state = STATE_DEAD;
		Phases.Phase def = currentPhase();
		BossUtil.say(cx.level(), e.position(), def.speaker("The Greedy Villager"), def.deathLine, def.textColor, REACH);
		BespokeDeathFx.startVariantDeath(cx.level(), e.position(), "minecraft:emerald", 0x50A060,
			"minecraft:entity.villager.death");
	}

	@Override
	public void onDeath(BossContext cx, net.minecraft.world.damagesource.DamageSource source) {
		if (dead) return;
		String type = BossUtil.damageTypeId(source);
		boolean hard = "minecraft:generic_kill".equals(type) || "minecraft:out_of_world".equals(type);
		die(cx, false);
	}

	@Override
	public boolean isFinalPhase(BossContext cx) {
		return true;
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
		stopSong(cx);
		removeLive(cx);
		pendingTrades.clear();
		restorePlan(cx);
		LivingEntity e = cx.entity();
		if (e instanceof Mob m) pause(m, false);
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
