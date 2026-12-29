package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.api.BossBrain;
import com.goodday360.justanotherbosses.api.BossContext;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Note;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Playing;
import com.goodday360.justanotherbosses.core.Advancements;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.HealthTracker;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.PowerParticleOption;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Ender Dragon: The Last Flight: exact port of {@code rust/src/bosses/ender_dragon/**}. */
public final class EnderDragonBoss implements BossBrain {
	private static final String NAME = "ender_dragon";
	private static final String OWN_NAME = "Ender Dragon";
	private static final double REACH = 100.0;
	private static final String TAG_GREETED = "just_another_bosses.dragon_greeted";
	private static final String TAG_SKYFALL = "just_another_bosses.dragon_skyfall_done";
	private static final String TAG_YIELDED = "just_another_bosses.dragon_yielded";
	private static final int FIRST_COOLDOWN = 140;
	private static final float KEEP_ALIVE = 0.5f;

	private static final List<Phases.PhaseSpec> PHASE_SPECS = List.of(
		new Phases.PhaseSpec("phase_1", "Ender Dragon", "none", 20.0, null, "",
			"", "", "dark_purple", 1.0,
			"I have kept the Rift sealed since before your kind existed. If you would end that watch, prove you are strong enough."),
		new Phases.PhaseSpec("phase_2", "Ender Dragon", "none", 35.0, 0.0, "",
			"The Seal Strains", "Power leaks through.", "light_purple", 1.0,
			"The Corrupted stole pieces of the Rift's power. Now you will see what I have kept sealed."),
		new Phases.PhaseSpec("phase_3", "Ender Dragon", "none", 45.0, 0.0,
			"The Rift is open. The dead can rest now. Do not let anyone take what lies beyond.",
			"The Last Flight", "The end of my watch.", "light_purple", 1.0,
			"My strength is nearly gone, and the Rift is still sealed. Come, then. End this watch."));

	private static final Note[] WING_GALE_CUE = BespokeFx.score(
		BespokeFx.hit(0, "entity.ender_dragon.flap", 0.5f, 6.0f),
		BespokeFx.hit(4, "entity.breeze.wind_burst", 0.8f, 0.6f),
		BespokeFx.hit(4, "item.goat_horn.sound.4", 0.7f, 4.0f),
		BespokeFx.hit(12, "entity.ender_dragon.flap", 0.6f, 6.0f));
	private static final Note[] BREATH_CUE = BespokeFx.score(
		BespokeFx.hit(0, "entity.ender_dragon.shoot", 0.5f, 5.0f),
		BespokeFx.hit(5, "block.fire.ambient", 0.6f, 3.0f),
		BespokeFx.hit(14, "entity.ender_dragon.ambient", 0.6f, 5.0f));
	private static final Note[] TURNING_EYE_CUE = BespokeFx.score(
		BespokeFx.hit(0, "block.beacon.activate", 0.7f, 5.0f),
		BespokeFx.hit(8, "entity.warden.sonic_charge", 0.6f, 5.0f),
		BespokeFx.hit(20, "entity.warden.sonic_boom", 0.6f, 5.0f));
	private static final Note[] CRYSTAL_GUARD_CUE = BespokeFx.score(
		BespokeFx.hit(0, "block.beacon.activate", 0.7f, 5.0f),
		BespokeFx.hit(0, "block.respawn_anchor.charge", 0.6f, 5.0f),
		BespokeFx.hit(6, "block.amethyst_block.chime", 0.7f, 4.0f),
		BespokeFx.hit(18, "entity.ender_dragon.growl", 0.65f, 5.0f));
	private static final Note[] SKYFALL_CUE = BespokeFx.score(
		BespokeFx.hit(0, "item.goat_horn.sound.0", 0.6f, 6.0f),
		BespokeFx.hit(4, "entity.ender_dragon.growl", 0.5f, 7.0f),
		BespokeFx.hit(20, "entity.lightning_bolt.thunder", 0.5f, 7.0f),
		BespokeFx.hit(52, "entity.lightning_bolt.thunder", 0.45f, 8.0f));

	private static final int STATE_IDLE = 0;
	private static final int STATE_ATTACKING = 1;
	private static final int STATE_RECOVERING = 2;
	private static final int STATE_TRANSITION = 3;
	private static final int STATE_DEAD = 4;

	private static final int MOVE_WING_GALE = 0;
	private static final int MOVE_BREATH = 1;
	private static final int MOVE_TURNING_EYE = 2;
	private static final int MOVE_CRYSTAL_GUARD = 3;
	private static final int MOVE_SKYFALL = 4;

	private static final int LIGHT = 0xC7A8FF;
	private static final int VOID = 0x6B29B8;
	private static final PowerParticleOption DRAGON_BREATH =
		PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0f);
	private static final Vec3 PIVOT = new Vec3(0.0, 65.0, 0.0);
	private static final double CRYSTAL_RADIUS = 13.0;
	private static final double CRYSTAL_HEIGHT = 76.0;
	private static final int CRYSTAL_HEAL_EVERY = 10;

	private final Rng rng;
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final BespokeFx.Cadence cadence = new BespokeFx.Cadence();
	private final List<Integer> crystals = new ArrayList<>();

	private int state = STATE_IDLE;
	private int phase;
	private boolean loaded;
	private boolean greeted;
	private boolean yielded;
	private boolean skyfallDone;
	private int cooldown = FIRST_COOLDOWN;
	private int recoverLeft;
	private int crystalClock;
	private Integer lastMove;
	private Playing cue;
	private Move attack;
	private TransitionMove transition;
	private Phases.Phase cachedPhase;
	private int cachedPhaseIndex = -1;
	private int cacheIn;
	private int sizeIn;

	// Guard/damage hooks (preserved from the main integration).
	private boolean guardHeld;
	private float guardHealth = -1f;
	private float yieldMultiplier = 1f;
	private boolean pendingTransition;

	private interface Move {
		boolean tick(BossContext cx, Rng rng);

		default void cleanUp(BossContext cx) {
		}
	}

	public EnderDragonBoss(LivingEntity entity) {
		this.rng = new Rng(entity.getId());
	}

	// ---- config helpers ----

	private static double ranged(BespokeConfig cfg, String section, String key, double def, double lo, double hi) {
		double v = cfg.d(section, key, def);
		if (!Double.isFinite(v)) return def;
		return Math.max(lo, Math.min(hi, v));
	}

	private static int count(BespokeConfig cfg, String section, String key, int def, int lo, int hi) {
		double v = cfg.d(section, key, def);
		if (!Double.isFinite(v)) return def;
		int n = (int) Math.max(0.0, Math.floor(v + 0.5));
		return Math.max(lo, Math.min(hi, n));
	}

	private static int ticksRounded(BespokeConfig cfg, String section, String key, double def) {
		return (int) Math.round(ranged(cfg, section, key, def, 0.0, 600.0) * 20.0);
	}

	// ---- phase / health ----

	private Phases.Phase currentPhase() {
		cacheIn--;
		if (cachedPhase != null && cachedPhaseIndex == phase && cacheIn > 0) return cachedPhase;
		List<Phases.Phase> all = Phases.loadAll(PHASE_SPECS, NAME);
		cachedPhase = all.get(Math.min(phase, all.size() - 1));
		cachedPhaseIndex = phase;
		cacheIn = 20;
		return cachedPhase;
	}

	private double phaseShare() {
		return cachedPhase == null ? (phase == 0 ? 0.20 : phase == 1 ? 0.35 : 0.45) : cachedPhase.healthShare;
	}

	private double phaseMax(BossContext cx) {
		int players = Math.max(1, fighterEntities(cx, REACH).size());
		double total = BespokeUtil.healthScaleTotal(cfg, 6.0, false, false, 200.0, players, REACH);
		return Math.max(20.0, total * phaseShare());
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

	private void load(BossContext cx, Mob mob) {
		loaded = true;
		LivingEntity e = cx.entity();
		greeted = e.entityTags().contains(TAG_GREETED);
		yielded = e.entityTags().contains(TAG_YIELDED);
		skyfallDone = e.entityTags().contains(TAG_SKYFALL);
		Integer saved = Phases.savedPhase(e);
		if (saved != null) {
			phase = Math.min(PHASE_SPECS.size() - 1, saved);
		} else {
			phase = 0;
			Phases.markPhase(e, 0);
		}
		cachedPhase = null;
		cachedPhaseIndex = -1;
		cacheIn = 0;
		currentPhase();
		if (saved == null) {
			refreshHealth(cx, true);
		} else {
			refreshHealth(cx, false);
		}
		crystals.clear();
		crystalClock = 0;
		HealthTracker.update(e.getId(), 1.0f);
		state = STATE_IDLE;
		cooldown = FIRST_COOLDOWN;
		recoverLeft = 0;
		sizeIn = 0;
		lastMove = null;
		cue = null;
		attack = null;
		transition = null;
		pendingTransition = false;
		guardHeld = false;
		guardHealth = -1f;
		yieldMultiplier = 1f;
		mob.setPersistenceRequired();
		mob.setNoAi(false);
	}

	// ---- targeting (exact common/boss Ctx) ----

	private static boolean isAlly(LivingEntity boss, LivingEntity other) {
		if (other == null || other == boss) return true;
		if (Fx.isHelper(other) || other.entityTags().contains(BespokeUtil.HELPER_TAG)
				|| other.entityTags().contains(Fx.FX_TAG)) return true;
		return other.getType() == boss.getType();
	}

	private static boolean isAliveLiving(LivingEntity e) {
		return e != null && e.isAlive() && !e.isRemoved() && e.getHealth() > 0.0f;
	}

	private static boolean hits(BossContext cx, LivingEntity e) {
		if (e == null || isAlly(cx.entity(), e)) return false;
		if (!isAliveLiving(e)) return false;
		if (e instanceof Player) return true;
		return cx.target() == e;
	}

	private static List<LivingEntity> fighterEntities(BossContext cx, double reach) {
		List<LivingEntity> out = new ArrayList<>();
		Vec3 from = cx.position();
		if (from == null) return out;
		double r2 = reach * reach;
		for (ServerPlayer p : cx.level().players()) {
			if (p.isCreative() || p.isSpectator() || !isAliveLiving(p)) continue;
			if (p.position().distanceToSqr(from) <= r2) out.add(p);
		}
		return out;
	}

	private static List<Vec3> fighterPositions(BossContext cx, double reach) {
		List<Vec3> out = new ArrayList<>();
		for (LivingEntity e : fighterEntities(cx, reach)) out.add(e.position());
		return out;
	}

	private static Entity findEntityAny(BossContext cx, int id) {
		for (ServerPlayer p : cx.level().players()) if (p.getId() == id) return p;
		return cx.level().getEntity(id);
	}

	private static LivingEntity findLivingAny(BossContext cx, int id) {
		Entity e = findEntityAny(cx, id);
		return e instanceof LivingEntity le ? le : null;
	}

	private static Vec3 targetPosition(BossContext cx, double reach) {
		LivingEntity t = cx.target();
		if (t == null || isAlly(cx.entity(), t) || !isAliveLiving(t)) return null;
		Vec3 from = cx.position();
		if (from == null) return null;
		Vec3 at = t.position();
		return at.distanceTo(from) <= reach ? at : null;
	}

	private static Vec3 aimAt(BossContext cx, Integer focus, double reach) {
		Vec3 from = cx.position();
		if (from == null) return null;
		if (focus != null) {
			LivingEntity f = findLivingAny(cx, focus);
			if (f != null && isAliveLiving(f) && f.position().distanceTo(from) <= reach) return f.position();
		}
		LivingEntity best = null;
		double bestD = Double.MAX_VALUE;
		for (LivingEntity p : fighterEntities(cx, reach)) {
			double d = p.position().distanceTo(from);
			if (d < bestD) {
				bestD = d;
				best = p;
			}
		}
		if (best != null) return best.position();
		return targetPosition(cx, reach);
	}

	private LivingEntity pickTarget(BossContext cx, double reach) {
		Vec3 from = cx.position();
		if (from == null) return null;
		List<LivingEntity> options = fighterEntities(cx, reach);
		LivingEntity t = cx.target();
		if (t != null && !options.contains(t) && hits(cx, t) && t.position().distanceTo(from) <= reach) {
			options.add(t);
		}
		if (options.isEmpty()) return null;
		double total = 0.0;
		double[] weights = new double[options.size()];
		for (int i = 0; i < options.size(); i++) {
			double d = options.get(i).position().distanceTo(from);
			weights[i] = 1.0 / (1.0 + d / 12.0);
			total += weights[i];
		}
		if (total <= 0.0) return null;
		double pick = rng.unit() * total;
		int index = options.size() - 1;
		for (int i = 0; i < options.size(); i++) {
			pick -= weights[i];
			if (pick < 0.0) {
				index = i;
				break;
			}
		}
		LivingEntity chosen = options.get(index);
		if (cx.entity() instanceof Mob mob) mob.setTarget(chosen);
		return chosen;
	}

	// ---- damage / guard helpers ----

	private static boolean hurtPhysical(BossContext cx, LivingEntity target, float damage, Entity direct) {
		LivingEntity boss = cx.entity();
		DamageSource src = BossUtil.damageSource(cx.level(), "minecraft:mob_attack", boss,
			direct != null ? direct : boss);
		return target.hurtServer(cx.level(), src, damage);
	}

	private static boolean hurtSoul(BossContext cx, LivingEntity target, float damage) {
		return BossUtil.soul(cx.level(), target, damage, cx.entity());
	}

	private static EquipmentSlot guardSlot(LivingEntity entity, Vec3 from, boolean soul) {
		if (soul || entity == null || !entity.isBlocking()) return null;
		InteractionHand hand = entity.getUsedItemHand();
		EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
		Vec3 eye = entity.getEyePosition();
		Vec3 look = entity.getViewVector(1.0f);
		double tx = from.x - eye.x;
		double tz = from.z - eye.z;
		double len = Math.sqrt(tx * tx + tz * tz);
		if (len < 0.5 || look.x * tx + look.z * tz > 0.0 || look.y > 0.5) return slot;
		return null;
	}

	private static void blockHit(BossContext cx, LivingEntity entity, EquipmentSlot slot, float damage) {
		if (damage >= 3.0f) {
			int wear = 1 + (int) Math.floor(damage);
			if (wear > 0) entity.getUseItem().hurtAndBreak(wear, entity, slot);
		}
		BossUtil.sound(cx.level(), "minecraft:item.shield.block", entity.position(), 1.0f, 0.8f);
	}

	private static void pushEntity(LivingEntity e, double x, double y, double z) {
		if (e != null) e.push(x, y, z);
	}

	private static void explodePush(BossContext cx, Vec3 at, float radius, float knockback) {
		ServerLevel level = cx.level();
		ExplosionDamageCalculator calc = new ExplosionDamageCalculator() {
			@Override
			public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
				return false;
			}

			@Override
			public float getKnockbackMultiplier(Entity entity) {
				return knockback;
			}

			@Override
			public boolean shouldBlockExplode(Explosion explosion, net.minecraft.world.level.BlockGetter reader,
					BlockPos pos, net.minecraft.world.level.block.state.BlockState state, float power) {
				return false;
			}
		};
		try {
			level.explode(cx.entity(), null, calc, at.x, at.y, at.z, radius, false,
				Level.ExplosionInteraction.NONE);
		} catch (Throwable ignored) {
		}
	}

	// ---- End art / effects ----

	private static double segmentDistance(Vec3 p, Vec3 from, Vec3 to) {
		double dx = to.x - from.x;
		double dz = to.z - from.z;
		double len2 = dx * dx + dz * dz;
		double t = len2 <= 1e-6 ? 0.0
			: Math.max(0.0, Math.min(1.0, ((p.x - from.x) * dx + (p.z - from.z) * dz) / len2));
		double x = from.x + dx * t;
		double z = from.z + dz * t;
		return Math.sqrt(Math.pow(p.x - x, 2.0) + Math.pow(p.z - z, 2.0));
	}

	private static Vec3 ground(BossContext cx, Vec3 at) {
		Vec3 g = BossUtil.groundBelow(cx.level(), at, 5.0, 40.0);
		return g != null ? g : at;
	}

	private static Vec3 under(BossContext cx) {
		Vec3 at = cx.position();
		return at == null ? null : ground(cx, at);
	}

	private static void burst(ServerLevel level, ParticleOptions p, Vec3 at, double sx, double sy, double sz,
			double speed, int count) {
		level.sendParticles(p, at.x, at.y, at.z, count, sx, sy, sz, speed);
	}

	private static void dense(ServerLevel level, ParticleOptions p, List<Vec3> points, int count, double spread) {
		for (Vec3 at : points) level.sendParticles(p, at.x, at.y, at.z, count, spread, spread, spread, 0.0);
	}

	private static void points(ServerLevel level, ParticleOptions p, List<Vec3> points) {
		for (Vec3 at : points) level.sendParticles(p, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
	}

	private static void dust(ServerLevel level, Vec3 at, double sx, double sy, double sz, double speed,
			int count, int color, float scale) {
		DustParticleOptions p = new DustParticleOptions(color, scale);
		level.sendParticles(p, at.x, at.y, at.z, count, sx, sy, sz, speed);
	}

	private static void dustDense(ServerLevel level, List<Vec3> points, int count, double spread,
			int color, float scale) {
		DustParticleOptions p = new DustParticleOptions(color, scale);
		for (Vec3 at : points) level.sendParticles(p, at.x, at.y, at.z, count, spread, spread, spread, 0.0);
	}

	private static ListTag floatList(float... values) {
		ListTag list = new ListTag();
		for (float v : values) list.add(FloatTag.valueOf(v));
		return list;
	}

	private static ListTag tagList(String tag) {
		ListTag list = new ListTag();
		list.add(StringTag.valueOf(tag));
		return list;
	}

	private static CompoundTag itemDisplayNbt(String item, float scale, int glow, int teleportTicks) {
		CompoundTag nbt = new CompoundTag();
		CompoundTag stack = new CompoundTag();
		stack.putString("id", item);
		stack.putInt("count", 1);
		nbt.put("item", stack);
		CompoundTag transform = new CompoundTag();
		transform.put("left_rotation", floatList(0f, 0f, 0f, 1f));
		transform.put("right_rotation", floatList(0f, 0f, 0f, 1f));
		transform.put("translation", floatList(0f, 0f, 0f));
		transform.put("scale", floatList(scale, scale, scale));
		nbt.put("transformation", transform);
		nbt.putInt("teleport_duration", teleportTicks);
		CompoundTag brightness = new CompoundTag();
		brightness.putInt("sky", 15);
		brightness.putInt("block", 15);
		nbt.put("brightness", brightness);
		nbt.putBoolean("Glowing", true);
		nbt.putInt("glow_color_override", glow);
		nbt.putFloat("view_range", 2.0f);
		nbt.put("Tags", tagList(Fx.FX_TAG));
		return nbt;
	}

	private static int spawnDisplay(BossContext cx, String item, float scale, int glow, Vec3 at,
			int teleportTicks) {
		CompoundTag nbt = itemDisplayNbt(item, scale, glow, teleportTicks);
		Entity e = Fx.summonHelper(cx.level(), "minecraft:item_display", at, nbt);
		return e == null ? -1 : e.getId();
	}

	private static void placeDisplay(BossContext cx, int id, Vec3 at, float yaw, float pitch) {
		if (id < 0) return;
		Entity e = cx.level().getEntity(id);
		if (e == null) return;
		e.teleportTo(at.x, at.y, at.z);
		e.setYRot(yaw);
		e.setXRot(pitch);
	}

	private static void discardId(BossContext cx, int id) {
		if (id < 0) return;
		Entity e = cx.level().getEntity(id);
		if (e != null) Fx.discardHelper(cx.level(), e);
		else Fx.discardHelper(cx.server(), id);
	}

	private static void teleportBoss(LivingEntity e, Vec3 at, Float yaw, Float pitch) {
		e.teleportTo(at.x, at.y, at.z);
		if (yaw != null) {
			e.setYRot(yaw);
			e.setYHeadRot(yaw);
		}
		if (pitch != null) e.setXRot(pitch);
	}

	private static void zeroVelocity(LivingEntity e) {
		e.setDeltaMovement(0.0, 0.0, 0.0);
	}

	private static void setDragonPhase(LivingEntity e, EnderDragonPhase<?> phase) {
		if (e instanceof EnderDragon dragon) dragon.getPhaseManager().setPhase(phase);
	}

	private static void impact(BossContext cx, Vec3 at, boolean big) {
		ServerLevel level = cx.level();
		int count = big ? 50 : 24;
		burst(level, DRAGON_BREATH, BespokeFx.up(at, 0.5), 1.2, 0.4, 1.2, 0.08, count);
		burst(level, ParticleTypes.EXPLOSION, BespokeFx.up(at, 0.4), 0.6, 0.2, 0.6, 0.0, 2);
		List<Vec3> ring = KitCore.ring(BespokeFx.up(at, 0.15), big ? 5.0 : 3.0, 12, 0.0);
		dense(level, ParticleTypes.END_ROD, ring, 2, 0.12);
		dust(level, BespokeFx.up(at, 1.0), 1.5, 0.4, 1.5, 0.05, 20, VOID, 1.8f);
		BossUtil.sound(level, "minecraft:entity.ender_dragon.growl", at, big ? 4.0f : 2.0f, 0.6f);
		BossUtil.sound(level, "minecraft:entity.generic.explode", at, big ? 3.0f : 1.5f, 0.7f);
	}

	private static void markDisc(BossContext cx, Vec3 at, double radius, boolean armed, int t) {
		int n = (int) Math.max(12, Math.min(18, Math.round(radius * 5.0)));
		List<Vec3> pts = KitCore.ring(BespokeFx.up(at, 0.1), radius, n, t * 0.18);
		if (armed) dense(cx.level(), ParticleTypes.END_ROD, pts, 2, 0.12);
		else dustDense(cx.level(), pts, 2, 0.18, VOID, 1.3f);
	}

	private static void markBand(BossContext cx, Vec3 at, double inner, double outer, boolean armed, int t) {
		int n = (int) Math.max(12, Math.min(18, Math.round(outer * 5.0)));
		List<Vec3> pts = new ArrayList<>(KitCore.ring(BespokeFx.up(at, 0.1), outer, n, t * 0.18));
		pts.addAll(KitCore.ring(BespokeFx.up(at, 0.1), inner, Math.max(8, n / 2), -t * 0.18));
		if (armed) dense(cx.level(), ParticleTypes.END_ROD, pts, 2, 0.12);
		else dustDense(cx.level(), pts, 2, 0.18, VOID, 1.3f);
	}

	private static void markLane(BossContext cx, Vec3 from, Vec3 to, double halfWidth, boolean armed, int t) {
		double dx = to.x - from.x;
		double dz = to.z - from.z;
		double len = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
		double sx = -dz / len * halfWidth;
		double sz = dx / len * halfWidth;
		int n = (int) Math.max(4.0, Math.min(12.0, len * 0.25));
		List<Vec3> pts = new ArrayList<>(BespokeFx.line(new Vec3(from.x + sx, from.y, from.z + sz),
			new Vec3(to.x + sx, to.y, to.z + sz), n));
		pts.addAll(BespokeFx.line(new Vec3(from.x - sx, from.y, from.z - sz),
			new Vec3(to.x - sx, to.y, to.z - sz), n));
		if (armed) dense(cx.level(), ParticleTypes.END_ROD, pts, 2, 0.12);
		else dustDense(cx.level(), pts, 2, 0.15, VOID, 1.2f);
	}

	// ---- exact art hit helpers ----

	private static List<Integer> damageDisc(BossContext cx, Vec3 at, double radius, double height, boolean soul,
			float centre, float edge, Set<Integer> once) {
		List<Integer> hurt = new ArrayList<>();
		AABB box = new AABB(at.x - radius, at.y - 1.0, at.z - radius,
			at.x + radius, at.y + height, at.z + radius);
		for (Entity en : cx.level().getEntities((Entity) null, box, e -> e instanceof LivingEntity)) {
			LivingEntity e = (LivingEntity) en;
			if (!hits(cx, e) || !once.add(e.getId())) continue;
			Vec3 pos = e.position();
			double d = Math.sqrt(Math.pow(pos.x - at.x, 2.0) + Math.pow(pos.z - at.z, 2.0));
			if (d > radius) {
				once.remove(e.getId());
				continue;
			}
			float damage = (float) (centre + (edge - centre) * (d / Math.max(0.01, radius)));
			EquipmentSlot guard = guardSlot(e, at, soul);
			if (guard != null) {
				blockHit(cx, e, guard, damage);
				continue;
			}
			if (soul ? hurtSoul(cx, e, damage) : hurtPhysical(cx, e, damage, cx.entity())) hurt.add(e.getId());
		}
		return hurt;
	}

	private static List<Integer> damageBand(BossContext cx, Vec3 at, double inner, double outer, double height,
			boolean soul, float damage, Set<Integer> once) {
		List<Integer> hurt = new ArrayList<>();
		AABB box = new AABB(at.x - outer, at.y - 1.0, at.z - outer,
			at.x + outer, at.y + height, at.z + outer);
		for (Entity en : cx.level().getEntities((Entity) null, box, e -> e instanceof LivingEntity)) {
			LivingEntity e = (LivingEntity) en;
			if (!hits(cx, e) || !once.add(e.getId())) continue;
			Vec3 pos = e.position();
			double d = Math.sqrt(Math.pow(pos.x - at.x, 2.0) + Math.pow(pos.z - at.z, 2.0));
			if (d > outer || d < inner) {
				once.remove(e.getId());
				continue;
			}
			EquipmentSlot guard = guardSlot(e, at, soul);
			if (guard != null) {
				blockHit(cx, e, guard, damage);
				continue;
			}
			if (soul ? hurtSoul(cx, e, damage) : hurtPhysical(cx, e, damage, cx.entity())) hurt.add(e.getId());
		}
		return hurt;
	}

	private static List<Integer> damageLine(BossContext cx, Vec3 from, Vec3 to, double halfWidth, boolean soul,
			float damage, Set<Integer> once) {
		List<Integer> hurt = new ArrayList<>();
		double y = Math.min(from.y, to.y);
		AABB box = new AABB(Math.min(from.x, to.x) - halfWidth, y - 1.0,
			Math.min(from.z, to.z) - halfWidth,
			Math.max(from.x, to.x) + halfWidth, Math.max(from.y, to.y) + 6.0,
			Math.max(from.z, to.z) + halfWidth);
		for (Entity en : cx.level().getEntities((Entity) null, box, e -> e instanceof LivingEntity)) {
			LivingEntity e = (LivingEntity) en;
			if (!hits(cx, e) || !once.add(e.getId())) continue;
			Vec3 pos = e.position();
			if (segmentDistance(pos, from, to) > halfWidth) {
				once.remove(e.getId());
				continue;
			}
			Vec3 source = new Vec3(pos.x, y, pos.z);
			EquipmentSlot guard = guardSlot(e, source, soul);
			if (guard != null) {
				blockHit(cx, e, guard, damage);
				continue;
			}
			if (soul ? hurtSoul(cx, e, damage) : hurtPhysical(cx, e, damage, cx.entity())) hurt.add(e.getId());
		}
		return hurt;
	}

	private static void lightning(ServerLevel level, Vec3 at) {
		KitCore.lightningVisual(level, at);
	}

	// ---- boss tick ----

	@Override
	public void tick(BossContext cx) {
		cfg.tick();
		LivingEntity e = cx.entity();
		if (!(e instanceof Mob mob)) return;
		if (!loaded) load(cx, mob);
		if (state == STATE_DEAD) return;
		float health = e.getHealth();
		boolean last = phase + 1 >= PHASE_SPECS.size();
		if (health <= 0.0f) {
			if (last || !pendingTransition) {
				die(cx);
				return;
			}
			beginTransition(cx, health);
			return;
		}
		if (last) {
			guardHeld = false;
			guardHealth = -1f;
		} else {
			guardHeld = true;
			guardHealth = health;
		}
		greet(cx);
		if (!last && (health <= KEEP_ALIVE || pendingTransition) && state != STATE_TRANSITION) {
			beginTransition(cx, health);
		}
		if (state == STATE_TRANSITION && transition != null) {
			boolean done = transition.tick(cx);
			if (!done) return;
			int entering = transition.entering();
			transition = null;
			phase = entering;
			state = STATE_IDLE;
			cooldown = FIRST_COOLDOWN;
			afterTransition(cx);
		}
		if (state == STATE_DEAD || state == STATE_TRANSITION) return;

		Phases.Phase ph = currentPhase();
		sizeIn--;
		if (sizeIn <= 0) {
			sizeIn = 20;
			refreshHealth(cx, false);
		}
		crystalsTick(cx);
		if (cue != null) {
			Vec3 eyes = cx.eyePosition();
			if (eyes != null) cue.tick(cx.level(), eyes);
		}
		if (state == STATE_ATTACKING) {
			if (attack.tick(cx, rng)) {
				Move finished = attack;
				attack = null;
				cue = null;
				finished.cleanUp(cx);
				state = STATE_RECOVERING;
				recoverLeft = recovery();
			}
		} else if (state == STATE_RECOVERING) {
			if (recoverLeft <= 0) {
				state = STATE_IDLE;
				cooldown = cadenceNext();
			} else {
				recoverLeft--;
			}
		} else if (state == STATE_IDLE) {
			if (cooldown > 0) {
				cooldown--;
			} else {
				Move chosen = chooseAttack(cx);
				if (chosen != null) {
					attack = chosen;
					state = STATE_ATTACKING;
				} else {
					cooldown = 20;
				}
			}
		}
	}

	private int recovery() {
		double base = ranged(cfg, "boss", "recovery_seconds", 2.0, 0.0, 60.0) * 20.0;
		return Math.max(10, (int) Math.round(base * rng.range(0.6, 1.0)));
	}

	private int cadenceNext() {
		double percent = ranged(cfg, "boss", "phase_3_attack_rate", 50.0, 0.0, 1000.0);
		double rate = phase + 1 >= PHASE_SPECS.size() ? 1.0 + percent / 100.0 : 1.0;
		return cadence.next(rng, cfg, rate);
	}

	private void greet(BossContext cx) {
		if (greeted) return;
		if (phase > 0) {
			greeted = true;
			cx.entity().addTag(TAG_GREETED);
			return;
		}
		if (fighterEntities(cx, REACH).isEmpty()) return;
		greeted = true;
		cx.entity().addTag(TAG_GREETED);
		Phases.Phase phaseDef = currentPhase();
		BossUtil.say(cx.level(), cx.entity().position(), phaseDef.speaker(OWN_NAME), phaseDef.riseLine,
			phaseDef.textColor, REACH);
	}

	private void beginTransition(BossContext cx, float health) {
		if (state == STATE_TRANSITION) return;
		LivingEntity e = cx.entity();
		if (health <= 0.0f || pendingTransition) e.setHealth(KEEP_ALIVE);
		setInvulnerable(cx, true);
		clearCrystals(cx);
		int next = phase + 1;
		if (next >= PHASE_SPECS.size()) return;
		Phases.Phase nextPhase = PHASE_SPECS.get(next).load(NAME);
		int transitionTicks = ticksRounded(cfg, "boss", "transition_seconds", 8.0);
		int length = (int) (transitionTicks * rng.range(0.85, 1.15));
		if (attack != null) {
			attack.cleanUp(cx);
			attack = null;
		}
		cue = null;
		pendingTransition = false;
		recoverLeft = 0;
		transition = new TransitionMove(cx, next, nextPhase, length);
		state = STATE_TRANSITION;
	}

	private void afterTransition(BossContext cx) {
		LivingEntity e = cx.entity();
		Phases.markPhase(e, phase);
		cachedPhase = null;
		cachedPhaseIndex = -1;
		cacheIn = 0;
		currentPhase();
		if (phase + 1 >= PHASE_SPECS.size()) {
			guardHeld = false;
			guardHealth = -1f;
		}
		int count = phase == 1 ? count(cfg, "boss", "crystals_phase_2", 2, 0, 8)
			: phase == 2 ? count(cfg, "boss", "crystals_phase_3", 4, 0, 8) : 0;
		summonCrystals(cx, count);
		refreshHealth(cx, true);
		sizeIn = 0;
		setInvulnerable(cx, false);
	}

	private void setInvulnerable(BossContext cx, boolean value) {
		if (value) HealthTracker.setInvulnerable(cx.entity().getId());
		else HealthTracker.update(cx.entity().getId(), 1.0f);
	}

	// ---- crystals ----

	private void summonCrystals(BossContext cx, int amount) {
		ServerLevel level = cx.level();
		for (int i = 0; i < amount; i++) {
			double a = i / (double) Math.max(1, amount) * BespokeFx.TAU + rng.range(0.0, BespokeFx.TAU);
			Vec3 at = new Vec3(CRYSTAL_RADIUS * Math.cos(a), CRYSTAL_HEIGHT, CRYSTAL_RADIUS * Math.sin(a));
			CompoundTag nbt = new CompoundTag();
			nbt.put("Tags", tagList(Fx.FX_TAG));
			nbt.putByte("ShowBottom", (byte) 0);
			Entity en = Fx.summonHelper(level, "minecraft:end_crystal", at, nbt);
			if (en != null) {
				if (en instanceof EndCrystal crystal) crystal.setShowBottom(false);
				crystals.add(en.getId());
			}
			burst(level, ParticleTypes.END_ROD, at, 1.0, 1.0, 1.0, 0.1, 30);
			dust(level, at, 1.5, 1.5, 1.5, 0.05, 20, LIGHT, 1.4f);
			BossUtil.sound(level, "minecraft:block.respawn_anchor.charge", at, 2.0f, 1.2f);
		}
	}

	private void clearCrystals(BossContext cx) {
		for (int id : crystals) discardId(cx, id);
		crystals.clear();
		crystalClock = 0;
		cx.entity().removeEffect(MobEffects.RESISTANCE);
	}

	private void crystalsTick(BossContext cx) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		List<Integer> keep = new ArrayList<>();
		for (int id : crystals) {
			if (level.getEntity(id) != null) {
				keep.add(id);
			} else {
				Fx.discardHelper(cx.server(), id);
			}
		}
		crystals.clear();
		crystals.addAll(keep);
		if (crystals.isEmpty()) {
			e.removeEffect(MobEffects.RESISTANCE);
			return;
		}
		int amp = Math.max(0, Math.min(3, crystals.size() - 1));
		e.forceAddEffect(new MobEffectInstance(MobEffects.RESISTANCE, 30, amp, true, false, false), null);
		Vec3 eyes = cx.eyePosition();
		if (eyes == null) return;
		float alive = crystals.size();
		crystalClock++;
		if (crystalClock % 2 == 0) {
			for (int id : crystals) {
				Entity en = level.getEntity(id);
				if (en == null) continue;
				Vec3 from = BespokeFx.up(en.position(), 1.0);
				dense(level, ParticleTypes.END_ROD, BespokeFx.line(from, eyes, 10), 2, 0.1);
			}
		}
		if (crystalClock % CRYSTAL_HEAL_EVERY == 0) {
			float current = e.getHealth();
			float max = Math.max(1.0f, e.getMaxHealth());
			if (current < max) {
				float heal = (float) ranged(cfg, "boss", "crystal_heal_per_second", 2.0, 0.0, 100.0);
				float amount = heal * alive * CRYSTAL_HEAL_EVERY / 20.0f * (max / 200.0f);
				e.setHealth(Math.min(max, current + amount));
			}
		}
	}

	// ---- attack selection ----

	private boolean yieldDue(BossContext cx) {
		double below = ranged(cfg, "yield", "below_health", 0.5, 0.0, 1.0);
		return below > 0.0 && !yielded && cx.healthFraction() <= below;
	}

	private Move chooseAttack(BossContext cx) {
		if (phase + 1 >= PHASE_SPECS.size() && yieldDue(cx)) {
			yielded = true;
			cx.entity().addTag(TAG_YIELDED);
			return new YieldMove(cx);
		}
		float fraction = cx.healthFraction();
		double belowSkyfall = ranged(cfg, "skyfall", "below_health", 0.5, 0.0, 1.0);
		boolean guarded = !crystals.isEmpty();
		List<Integer> moves = new ArrayList<>();
		List<Double> weights = new ArrayList<>();
		offer(moves, weights, MOVE_WING_GALE, ranged(cfg, "wing_gale", "weight", 1.0, 0.0, 100.0));
		offer(moves, weights, MOVE_BREATH, ranged(cfg, "breath_of_the_end", "weight", 1.0, 0.0, 100.0));
		offer(moves, weights, MOVE_TURNING_EYE, ranged(cfg, "turning_eye", "weight", 1.0, 0.0, 100.0));
		if (guarded) {
			offer(moves, weights, MOVE_CRYSTAL_GUARD, ranged(cfg, "crystal_guard", "weight", 1.0, 0.0, 100.0));
		}
		if (phase + 1 >= PHASE_SPECS.size() && fraction <= belowSkyfall && !skyfallDone) {
			offer(moves, weights, MOVE_SKYFALL, ranged(cfg, "skyfall", "weight", 1.0, 0.0, 100.0));
		}
		if (moves.isEmpty()) return null;
		for (int i = 0; i < moves.size(); i++) {
			if (lastMove != null && moves.get(i).equals(lastMove)) weights.set(i, weights.get(i) * 0.4);
		}
		while (!moves.isEmpty()) {
			double total = 0.0;
			for (double w : weights) total += w;
			if (total <= 0.0) break;
			double roll = rng.range(0.0, total);
			int chosen = moves.size() - 1;
			for (int i = 0; i < moves.size(); i++) {
				if (roll < weights.get(i)) {
					chosen = i;
					break;
				}
				roll -= weights.get(i);
			}
			int choice = moves.get(chosen);
			double weight = weights.get(chosen);
			int lastIdx = moves.size() - 1;
			moves.set(chosen, moves.get(lastIdx));
			weights.set(chosen, weights.get(lastIdx));
			moves.remove(lastIdx);
			weights.remove(lastIdx);
			LivingEntity focusEnt = pickTarget(cx, REACH);
			Integer focus = focusEnt == null ? null : focusEnt.getId();
			List<Vec3> targets = fighterPositions(cx, REACH);
			Move started = startMove(cx, choice, focus, targets);
			if (started != null) {
				lastMove = choice;
				cue = new Playing(switch (choice) {
					case MOVE_WING_GALE -> WING_GALE_CUE;
					case MOVE_BREATH -> BREATH_CUE;
					case MOVE_TURNING_EYE -> TURNING_EYE_CUE;
					case MOVE_CRYSTAL_GUARD -> CRYSTAL_GUARD_CUE;
					default -> SKYFALL_CUE;
				});
				return started;
			}
		}
		return null;
	}

	private static void offer(List<Integer> moves, List<Double> weights, int move, double weight) {
		if (weight > 0.0) {
			moves.add(move);
			weights.add(weight);
		}
	}

	private Move startMove(BossContext cx, int move, Integer focus, List<Vec3> targets) {
		return switch (move) {
			case MOVE_WING_GALE -> startWingGale(cx);
			case MOVE_BREATH -> startBreath(cx, focus);
			case MOVE_TURNING_EYE -> startTurningEye(cx, focus);
			case MOVE_CRYSTAL_GUARD -> startCrystalGuard(cx, targets);
			case MOVE_SKYFALL -> {
				Move skyfall = startSkyfall(cx);
				if (skyfall != null) {
					skyfallDone = true;
					cx.entity().addTag(TAG_SKYFALL);
				}
				yield skyfall;
			}
			default -> null;
		};
	}

	// ---- death ----

	private void die(BossContext cx) {
		if (state == STATE_DEAD) return;
		state = STATE_DEAD;
		if (attack != null) {
			attack.cleanUp(cx);
			attack = null;
		}
		if (transition != null) {
			transition.cleanUp(cx);
			transition = null;
		}
		clearCrystals(cx);
		cue = null;
		setInvulnerable(cx, false);
		guardHeld = false;
		guardHealth = -1f;
		yieldMultiplier = 1f;
		pendingTransition = false;
		LivingEntity e = cx.entity();
		Phases.Phase ph = currentPhase();
		BossUtil.say(cx.level(), e.position(), ph.speaker(OWN_NAME), ph.deathLine, ph.textColor, REACH);
		startFinale(cx);
	}

	private static final class Finale {
		final String dimension;
		final Vec3 pivot;
		int tick;
		boolean spoke;

		Finale(String dimension, Vec3 pivot) {
			this.dimension = dimension;
			this.pivot = pivot;
		}

		boolean tick(ServerLevel level) {
			int t = tick;
			tick++;
			if (t % 2 == 0) {
				double rise = Math.min(1.0, t / 120.0);
				double height = 4.0 + 26.0 * rise;
				double a = t * 0.14;
				for (int k = 0; k < 3; k++) {
					double angle = a + k * BespokeFx.TAU / 3.0;
					Vec3 at = new Vec3(pivot.x + 2.4 * Math.cos(angle),
						pivot.y + height * (0.3 + 0.7 * rise),
						pivot.z + 2.4 * Math.sin(angle));
					burst(level, ParticleTypes.END_ROD, at, 0.1, 0.1, 0.1, 0.02, 2);
				}
				double radius = 2.0 + 34.0 * rise;
				List<Vec3> ring = KitCore.ring(new Vec3(pivot.x, pivot.y + 0.2, pivot.z),
					radius, 48, a * 0.3);
				dense(level, DRAGON_BREATH, ring, 2, 0.2);
			}
			if (t % 30 == 0 && t < 120) {
				BossUtil.sound(level, "minecraft:block.beacon.deactivate", pivot, 6.0f, 1.2f);
			}
			if (t >= 120 && !spoke) {
				spoke = true;
				List<Vec3> ring = KitCore.ring(new Vec3(pivot.x, pivot.y + 0.3, pivot.z), 42.0, 80, 0.0);
				dense(level, ParticleTypes.END_ROD, ring, 2, 0.2);
				burst(level, ParticleTypes.EXPLOSION, new Vec3(pivot.x, pivot.y + 2.0, pivot.z),
					1.0, 1.0, 1.0, 0.0, 30);
				BossUtil.sound(level, "minecraft:entity.lightning_bolt.thunder", pivot, 8.0f, 0.6f);
				BossUtil.sound(level, "minecraft:block.respawn_anchor.deplete", pivot, 6.0f, 0.8f);
			}
			return t < 170;
		}
	}

	private static final List<Finale> FINALES = new ArrayList<>();

	private void startFinale(BossContext cx) {
		ServerLevel level = cx.level();
		Vec3 pivot = ground(cx, PIVOT);
		burst(level, ParticleTypes.END_ROD, pivot, 3.0, 3.0, 3.0, 0.2, 80);
		burst(level, ParticleTypes.PORTAL, pivot, 2.0, 2.0, 2.0, 0.4, 60);
		BossUtil.sound(level, "minecraft:entity.ender_dragon.death", pivot, 8.0f, 0.8f);
		BossUtil.sound(level, "minecraft:item.goat_horn.sound.7", pivot, 8.0f, 0.5f);
		FINALES.add(new Finale(BossUtil.dimensionId(level), pivot));
	}

	static void tickFinales(ServerLevel level) {
		if (level == null || FINALES.isEmpty()) return;
		String dim = BossUtil.dimensionId(level);
		List<Finale> keep = new ArrayList<>();
		List<Finale> active = new ArrayList<>(FINALES);
		FINALES.clear();
		for (Finale f : active) {
			if (!f.dimension.equals(dim)) {
				keep.add(f);
				continue;
			}
			if (f.tick(level)) keep.add(f);
		}
		FINALES.addAll(keep);
	}

	static void clearFinales() {
		FINALES.clear();
	}

	// ---- transition ----

	private final class TransitionMove {
		final int entering;
		final int length;
		final List<Integer> crown = new ArrayList<>();
		final List<Integer> shards = new ArrayList<>();
		final float maxHealth;
		final float refillFrom;
		final String title, subtitle, line, speaker, color;
		final double reach;
		int tick;
		boolean titled, spoke;
		final ServerLevel level;

		TransitionMove(BossContext cx, int entering, Phases.Phase phase, int length) {
			this.entering = entering;
			this.length = length;
			this.level = cx.level();
			LivingEntity e = cx.entity();
			this.maxHealth = Math.max(1.0f, e.getMaxHealth());
			this.refillFrom = Math.max(0.5f, e.getHealth());
			this.title = phase.riseTitle;
			this.subtitle = phase.riseSubtitle;
			this.line = phase.riseLine;
			this.speaker = phase.name;
			this.color = phase.textColor;
			this.reach = REACH;
			Vec3 perch = new Vec3(0.0, 78.0, 0.0);
			teleportBoss(e, perch, 180.0f, 0.0f);
			zeroVelocity(e);
			setDragonPhase(e, EnderDragonPhase.HOVERING);
			BossUtil.sound(level, "minecraft:entity.ender_dragon.growl", perch, 5.0f, 0.7f);
			BossUtil.sound(level, "minecraft:item.goat_horn.sound.7", perch, 0.8f, 0.6f);
			BossUtil.sound(level, "minecraft:block.end_portal.spawn", perch, 0.7f, 0.8f);
			burst(level, DRAGON_BREATH, perch, 3.0, 3.0, 3.0, 0.15, 90);
			burst(level, ParticleTypes.PORTAL, perch, 2.0, 2.0, 2.0, 0.3, 120);
			for (int i = 0; i < 8; i++) {
				double a = i / 8.0 * BespokeFx.TAU;
				Vec3 at = new Vec3(10.0 * Math.cos(a), 78.0, 10.0 * Math.sin(a));
				crown.add(spawnDisplay(cx, "minecraft:end_rod", 2.2f, 0xC9B6FF, at, 2));
			}
			for (int i = 0; i < 4; i++) {
				double a = i / 4.0 * BespokeFx.TAU + 0.4;
				Vec3 at = new Vec3(14.0 * Math.cos(a), 66.0, 14.0 * Math.sin(a));
				shards.add(spawnDisplay(cx, "minecraft:end_crystal", 1.4f, 0x8A5CFF, at, 2));
			}
		}

		int entering() {
			return entering;
		}

		boolean tick(BossContext cx) {
			LivingEntity e = cx.entity();
			int t = tick++;
			Vec3 perch = new Vec3(0.0, 78.0, 0.0);
			Vec3 at = e.position();
			if (Math.abs(at.x - perch.x) + Math.abs(at.y - perch.y) + Math.abs(at.z - perch.z) > 2.0) {
				teleportBoss(e, perch, null, null);
			}
			zeroVelocity(e);
			if (e instanceof EnderDragon dragon) {
				var current = dragon.getPhaseManager().getCurrentPhase();
				if (current == null || current.getPhase() != EnderDragonPhase.HOVERING) {
					dragon.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);
				}
			}
			if (!titled && t >= 2) {
				titled = true;
				BossUtil.title(level, e.position(), reach, title, subtitle, color);
			}
			if (!spoke && t >= 26) {
				spoke = true;
				BossUtil.say(level, e.position(), speaker, line, color, reach);
			}
			double p = Math.max(0.0, Math.min(1.0, t / (double) length));
			double radius = 10.0 + (3.0 - 10.0) * p;
			double spin = t * 0.06;
			for (int i = 0; i < crown.size(); i++) {
				int id = crown.get(i);
				double a = spin + i / 8.0 * BespokeFx.TAU;
				Vec3 pos = new Vec3(perch.x + radius * Math.cos(a),
					perch.y + 1.5 * Math.sin(t * 0.09 + i),
					perch.z + radius * Math.sin(a));
				placeDisplay(cx, id, pos, (t * 11 % 360), 0.0f);
			}
			for (int i = 0; i < shards.size(); i++) {
				int id = shards.get(i);
				double a = -spin * 0.7 + i / 4.0 * BespokeFx.TAU;
				double r = 14.0 + p * 4.0;
				Vec3 pos = new Vec3(r * Math.cos(a), 66.0 + p * 10.0, r * Math.sin(a));
				placeDisplay(cx, id, pos, (t * 7 % 360), 0.0f);
			}
			dust(level, perch, 4.0, 2.0, 4.0, 0.05, 8, LIGHT, 1.6f);
			List<Vec3> arms = KitCore.ring(perch, radius, 12, spin);
			points(level, ParticleTypes.END_ROD, arms);
			if (t % 19 == 0) {
				double a = t * 1.7;
				Vec3 strike = new Vec3(26.0 * Math.cos(a), 70.0, 26.0 * Math.sin(a));
				lightning(level, strike);
				BossUtil.sound(level, "minecraft:entity.lightning_bolt.thunder", strike, 1.2f, 0.6f);
			}
			int refillStart = length - 34;
			if (t >= refillStart) {
				float f = (float) Math.max(0.0, Math.min(1.0, (t - refillStart + 1) / 34.0));
				float target = refillFrom + (maxHealth - refillFrom) * f;
				e.setHealth(target);
				burst(level, ParticleTypes.PORTAL, perch, 1.2, 1.0, 1.2, 0.15, 10);
				if (t % 3 == 0) {
					BossUtil.sound(level, "minecraft:block.beacon.power_select", perch, 1.5f, 0.7f);
				}
			}
			if (t < length) return false;
			e.setHealth(maxHealth);
			burst(level, ParticleTypes.EXPLOSION, perch, 2.0, 2.0, 2.0, 0.0, 4);
			burst(level, ParticleTypes.END_ROD, perch, 2.5, 2.5, 2.5, 0.4, 160);
			List<Vec3> ring = KitCore.ring(new Vec3(perch.x, perch.y - 6.0, perch.z), 6.0, 20, 0.0);
			dense(level, DRAGON_BREATH, ring, 2, 0.15);
			BossUtil.sound(level, "minecraft:entity.ender_dragon.growl", perch, 6.0f, 0.9f);
			BossUtil.sound(level, "minecraft:entity.generic.explode", perch, 4.0f, 0.7f);
			explodePush(cx, new Vec3(perch.x, perch.y - 10.0, perch.z), 9.0f, 1.2f);
			setDragonPhase(e, EnderDragonPhase.TAKEOFF);
			cleanUp(cx);
			return true;
		}

		void cleanUp(BossContext cx) {
			for (int id : crown) discardId(cx, id);
			crown.clear();
			for (int id : shards) discardId(cx, id);
			shards.clear();
		}
	}

	// =====================================================================
	// Abilities
	// =====================================================================

	// ---- Wing Gale / Downwash ----

	private static final int WING_LOCK = 9;
	private static final int WING_AFTER = 14;
	private static final int WING_FEATHERS = 10;
	private static final float WING_FEATHER_SCALE = 2.0f;
	private static final int WING_FEATHER_GLOW = 0xCFE4FF;

	private final class WingGaleMove implements Move {
		final int charge;
		final double inner, radius;
		final float damage, knockback;
		final Vec3 center;
		final List<Integer> feathers = new ArrayList<>();
		final Set<Integer> hit = new HashSet<>();
		int tick;
		boolean struck;

		WingGaleMove(BossContext cx) {
			charge = (int) (ranged(cfg, "downwash", "charge_seconds", 1.2, 0.0, 30.0) * 20.0);
			inner = ranged(cfg, "downwash", "inner", 4.0, 0.0, 20.0);
			radius = ranged(cfg, "downwash", "radius", 12.0, 2.0, 40.0);
			damage = (float) ranged(cfg, "downwash", "damage", 14.0, 0.0, 1000.0);
			knockback = (float) ranged(cfg, "downwash", "knockback", 1.5, 0.0, 8.0);
			center = under(cx);
			if (center == null) return;
			for (int i = 0; i < WING_FEATHERS; i++) {
				double a = i / (double) WING_FEATHERS * BespokeFx.TAU;
				Vec3 at = new Vec3(center.x + radius * 0.55 * Math.cos(a), center.y + 0.8,
					center.z + radius * 0.55 * Math.sin(a));
				int id = spawnDisplay(cx, "minecraft:feather", WING_FEATHER_SCALE, WING_FEATHER_GLOW, at, 2);
				if (id >= 0) feathers.add(id);
			}
			BossUtil.sound(cx.level(), "minecraft:entity.ender_dragon.flap", center, 3.0f, 0.7f);
		}

		private boolean valid() {
			return center != null;
		}

		private double[] featherAt(int i, int t) {
			int chargeMax = Math.max(1, charge);
			int n = Math.max(1, feathers.size());
			double a = i / (double) n * BespokeFx.TAU + t * 0.12;
			double after = Math.max(0.0, Math.min(1.0, Math.max(0, t - charge) / (double) WING_AFTER));
			double r;
			if (t < charge) r = radius * (1.0 - 0.45 * (t / (double) chargeMax));
			else r = radius * (0.55 + 0.75 * after);
			double height = 0.8 + 1.5 * after + 0.35 * Math.sin(t * 0.25 + i);
			return new double[] {center.x + r * Math.cos(a), center.y + height, center.z + r * Math.sin(a),
				t * 15 + i * 37};
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			int t = tick++;
			boolean armed = t >= charge - WING_LOCK;
			if (t % 2 == 0) markBand(cx, center, inner, radius, armed, t);
			for (int i = 0; i < feathers.size(); i++) {
				double[] f = featherAt(i, t);
				placeDisplay(cx, feathers.get(i), new Vec3(f[0], f[1], f[2]), (float) f[3], 0.0f);
			}
			if (t < charge) {
				double p = t / (double) Math.max(1, charge);
				List<Vec3> ring = KitCore.ring(BespokeFx.up(center, 0.2),
					radius * (1.0 - 0.5 * p), 14, -t * 0.15);
				dense(cx.level(), DRAGON_BREATH, ring, 2, 0.15);
			}
			if (!struck && t >= charge) {
				struck = true;
				explodePush(cx, BespokeFx.up(center, 0.5), (float) radius, knockback);
				damageBand(cx, center, inner, radius, 5.0, false, damage, hit);
				burst(cx.level(), DRAGON_BREATH, BespokeFx.up(center, 1.0),
					radius * 0.5, 1.0, radius * 0.5, 0.2, 140);
				dense(cx.level(), ParticleTypes.END_ROD,
					KitCore.ring(BespokeFx.up(center, 0.15), radius, 24, 0.0), 2, 0.15);
				BossUtil.sound(cx.level(), "minecraft:entity.ender_dragon.flap", center, 6.0f, 0.6f);
				BossUtil.sound(cx.level(), "minecraft:entity.breeze.wind_burst", center, 2.4f, 0.6f);
				BossUtil.sound(cx.level(), "minecraft:item.goat_horn.sound.2", center, 1.2f, 0.7f);
			}
			if (t >= charge + WING_AFTER) {
				for (int id : feathers) discardId(cx, id);
				feathers.clear();
				return true;
			}
			return false;
		}

		@Override
		public void cleanUp(BossContext cx) {
			for (int id : feathers) discardId(cx, id);
			feathers.clear();
		}
	}

	private Move startWingGale(BossContext cx) {
		WingGaleMove m = new WingGaleMove(cx);
		return m.valid() ? m : null;
	}

	// ---- Breath of the End ----

	private static final double BREATH_LOCK = 10;
	private static final int BREATH_INTERVAL = 20;

	private final class BreathMove implements Move {
		final int charge, duration;
		final double range, halfAngleDegrees, turn;
		final float damage;
		final Vec3 apex;
		double[] forward;
		final Integer focus;
		final int lens;
		final Set<Integer> hit = new HashSet<>();
		int tick;

		BreathMove(BossContext cx, Integer focus, Vec3 apex, double[] forward) {
			this.charge = (int) (ranged(cfg, "breath_of_the_end", "charge_seconds", 1.4, 0.0, 30.0) * 20.0);
			this.duration = (int) (ranged(cfg, "breath_of_the_end", "seconds", 3.0, 0.2, 30.0) * 20.0);
			this.range = ranged(cfg, "breath_of_the_end", "range", 26.0, 4.0, 60.0);
			this.halfAngleDegrees = ranged(cfg, "breath_of_the_end", "half_angle_degrees", 32.0, 5.0, 80.0);
			this.turn = Math.toRadians(ranged(cfg, "breath_of_the_end", "turn_degrees_per_second", 40.0, 0.0, 720.0)) / 20.0;
			this.damage = (float) ranged(cfg, "breath_of_the_end", "damage", 8.0, 0.0, 1000.0);
			this.apex = apex;
			this.forward = forward;
			this.focus = focus;
			this.lens = spawnDisplay(cx, "minecraft:amethyst_cluster", 2.4f, 0x9A6CFF,
				BespokeFx.up(apex, 2.6), 2);
			BossUtil.sound(cx.level(), "minecraft:entity.ender_dragon.growl", apex, 4.0f, 0.6f);
		}

		private double tan() {
			return Math.tan(Math.toRadians(halfAngleDegrees));
		}

		private Vec3 target(BossContext cx) {
			if (focus != null) {
				Entity en = findEntityAny(cx, focus);
				if (en != null) return en.position();
			}
			Vec3 best = null;
			double bestD = Double.MAX_VALUE;
			for (LivingEntity e : fighterEntities(cx, REACH)) {
				Vec3 pos = e.position();
				double d = Math.pow(pos.x - apex.x, 2.0) + Math.pow(pos.z - apex.z, 2.0);
				if (d < bestD) {
					bestD = d;
					best = pos;
				}
			}
			return best;
		}

		private void aim(BossContext cx, boolean sweeping) {
			Vec3 pos = target(cx);
			if (pos == null) return;
			double dx = pos.x - apex.x;
			double dz = pos.z - apex.z;
			if (Math.sqrt(dx * dx + dz * dz) < 0.4) return;
			double desired = Math.atan2(dz, dx);
			if (!sweeping) {
				forward = new double[] {Math.cos(desired), Math.sin(desired)};
				return;
			}
			double current = Math.atan2(forward[1], forward[0]);
			double delta = remEuclid(desired - current + Math.PI, BespokeFx.TAU) - Math.PI;
			double step = Math.max(-turn, Math.min(turn, delta));
			double angle = current + step;
			forward = new double[] {Math.cos(angle), Math.sin(angle)};
		}

		private double remEuclid(double x, double m) {
			double r = x % m;
			return r < 0.0 ? r + m : r;
		}

		private List<List<Vec3>> points() {
			double base = range * tan();
			double[] side = {-forward[1], forward[0]};
			Vec3 far = new Vec3(apex.x + forward[0] * range, apex.y + 0.1, apex.z + forward[1] * range);
			List<Vec3> edge = new ArrayList<>(BespokeFx.line(BespokeFx.up(apex, 0.1),
				new Vec3(far.x + side[0] * base, far.y, far.z + side[1] * base), 10));
			edge.addAll(BespokeFx.line(BespokeFx.up(apex, 0.1),
				new Vec3(far.x - side[0] * base, far.y, far.z - side[1] * base), 10));
			List<Vec3> inside = new ArrayList<>();
			for (int i = 0; i <= 8; i++) {
				double a = Math.PI * (i / 8.0);
				Vec3 basePoint = new Vec3(far.x + side[0] * base * Math.cos(a), far.y,
					far.z + side[1] * base * Math.cos(a));
				double along = range * (0.3 + 0.7 * (i / 8.0));
				inside.add(new Vec3(apex.x + forward[0] * along, apex.y + 0.6,
					apex.z + forward[1] * along));
				edge.add(basePoint);
			}
			return List.of(edge, inside);
		}

		private boolean inside(Vec3 pos) {
			double dx = pos.x - apex.x;
			double dz = pos.z - apex.z;
			double along = dx * forward[0] + dz * forward[1];
			if (along < 0.0 || along > range) return false;
			double lateral = Math.abs(dx * forward[1] - dz * forward[0]);
			return lateral <= along * tan() + 0.8;
		}

		private void burn(BossContext cx) {
			ServerLevel level = cx.level();
			double base = range * tan() + 1.0;
			Vec3 far = new Vec3(apex.x + forward[0] * range, apex.y + 5.0, apex.z + forward[1] * range);
			AABB box = new AABB(Math.min(apex.x, far.x) - base, apex.y - 1.0,
				Math.min(apex.z, far.z) - base,
				Math.max(apex.x, far.x) + base, apex.y + 1.0,
				Math.max(apex.z, far.z) + base);
			for (Entity en : level.getEntities((Entity) null, box, e -> e instanceof LivingEntity)) {
				LivingEntity e = (LivingEntity) en;
				if (!hits(cx, e)) continue;
				Vec3 pos = e.position();
				if (!inside(pos)) continue;
				Vec3 at = new Vec3(pos.x, apex.y, pos.z);
				EquipmentSlot guard = guardSlot(e, at, true);
				if (guard != null) {
					blockHit(cx, e, guard, damage);
					continue;
				}
				hurtSoul(cx, e, damage);
				burst(level, DRAGON_BREATH, BespokeFx.up(pos, 1.0), 0.4, 0.4, 0.4, 0.05, 8);
			}
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			int t = tick++;
			int charging = charge;
			boolean breathing = t >= charging;
			aim(cx, breathing);
			if (t % 2 == 0 && lens >= 0) {
				Vec3 at = new Vec3(apex.x + forward[0] * 3.0,
					apex.y + 2.6 + 0.35 * Math.sin(t * 0.22),
					apex.z + forward[1] * 3.0);
				placeDisplay(cx, lens, at, (t * 19 % 360), 0.0f);
			}
			if (t % 2 == 0) {
				List<List<Vec3>> shape = points();
				List<Vec3> edge = shape.get(0);
				List<Vec3> inside = shape.get(1);
				if (breathing) {
					dense(level, ParticleTypes.END_ROD, edge, 2, 0.1);
					for (int i = 0; i < inside.size(); i += 2) {
						burst(level, DRAGON_BREATH, BespokeFx.up(inside.get(i), 0.4),
							0.6, 0.4, 0.6, 0.02, 3);
					}
				} else {
					dustDense(level, edge, 2, 0.15, VOID, 1.2f);
				}
			}
			if (!breathing) {
				Vec3 eyes = cx.eyePosition();
				if (eyes != null) burst(level, DRAGON_BREATH, eyes, 0.8, 0.8, 0.8, 0.03, 4);
			}
			if (t == charge) {
				BossUtil.sound(level, "minecraft:entity.ender_dragon.ambient", apex, 5.0f, 0.7f);
				BossUtil.sound(level, "minecraft:entity.breeze.shoot", apex, 3.0f, 0.5f);
			}
			if (breathing && (t - charge) % BREATH_INTERVAL == 0) {
				hit.clear();
				burn(cx);
			}
			if (t >= charge + duration) {
				if (lens >= 0) {
					discardId(cx, lens);
				}
				return true;
			}
			return false;
		}

		@Override
		public void cleanUp(BossContext cx) {
			if (lens >= 0) discardId(cx, lens);
		}
	}

	private Move startBreath(BossContext cx, Integer focus) {
		Vec3 apex = under(cx);
		if (apex == null) return null;
		Vec3 aim = aimAt(cx, focus, REACH);
		if (aim == null) return null;
		double dx = aim.x - apex.x;
		double dz = aim.z - apex.z;
		double len = Math.sqrt(dx * dx + dz * dz);
		double[] forward;
		if (len > 0.5) {
			forward = new double[] {dx / len, dz / len};
		} else {
			double a = rng.range(0.0, BespokeFx.TAU);
			forward = new double[] {Math.cos(a), Math.sin(a)};
		}
		return new BreathMove(cx, focus, apex, forward);
	}

	// ---- Turning Eye ----

	private static final double TURN_HALF_WIDTH = 1.9;
	private static final double TURN_RADIUS = 55.0;
	private static final int TURN_AFTER = 12;
	private static final double TURN_EYE_HEIGHT = 8.0;
	private static final float TURN_EYE_SCALE = 4.5f;
	private static final int TURN_EYE_GLOW = 0xFFF1D0;

	private final class TurningEyeMove implements Move {
		final int charge, sweep;
		final float damage;
		final Vec3 pivot;
		final double startAngle;
		final int eye;
		final Set<Integer> hit = new HashSet<>();
		int tick;
		boolean fired;

		TurningEyeMove(BossContext cx, double startAngle) {
			charge = (int) (ranged(cfg, "turning_eye", "charge_seconds", 1.7, 0.0, 30.0) * 20.0);
			sweep = (int) (ranged(cfg, "turning_eye", "sweep_seconds", 2.7, 0.5, 30.0) * 20.0);
			damage = (float) ranged(cfg, "turning_eye", "damage", 13.0, 0.0, 1000.0);
			pivot = ground(cx, PIVOT);
			this.startAngle = startAngle;
			burst(cx.level(), ParticleTypes.END_ROD, BespokeFx.up(pivot, 0.5), 0.8, 0.8, 0.8, 0.1, 30);
			BossUtil.sound(cx.level(), "minecraft:block.beacon.activate", pivot, 3.0f, 0.7f);
			eye = spawnDisplay(cx, "minecraft:ender_eye", TURN_EYE_SCALE, TURN_EYE_GLOW,
				new Vec3(pivot.x + 2.0 * Math.cos(startAngle), pivot.y + TURN_EYE_HEIGHT,
					pivot.z + 2.0 * Math.sin(startAngle)), 2);
		}

		private Vec3 atAngle(double angle) {
			return new Vec3(pivot.x + TURN_RADIUS * Math.cos(angle), pivot.y,
				pivot.z + TURN_RADIUS * Math.sin(angle));
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			int t = tick++;
			int chargeTicks = charge;
			boolean sweeping = t >= chargeTicks;
			double angle;
			if (sweeping) {
				double p = Math.max(0.0, Math.min(1.0, (t - chargeTicks) / (double) sweep));
				angle = startAngle + p * BespokeFx.TAU;
			} else angle = startAngle;
			Vec3 end = atAngle(angle);
			Vec3 start = pivot;
			if (eye >= 0) {
				double r = sweeping ? 3.0 : 2.0;
				Vec3 at = new Vec3(pivot.x + r * Math.cos(angle),
					pivot.y + TURN_EYE_HEIGHT + 0.4 * Math.sin(t * 0.18),
					pivot.z + r * Math.sin(angle));
				float yaw = (float) Math.toDegrees(angle) + (t * 5 % 360);
				placeDisplay(cx, eye, at, yaw, 0.0f);
			}
			if (t % 2 == 0 || sweeping) {
				if (sweeping) {
					dense(level, ParticleTypes.END_ROD,
						BespokeFx.line(BespokeFx.up(start, 1.0), BespokeFx.up(end, 1.0), 20), 2, 0.12);
				} else {
					markLane(cx, BespokeFx.up(start, 0.1), BespokeFx.up(end, 0.1),
						TURN_HALF_WIDTH, false, t);
				}
			}
			if (!sweeping) {
				List<Vec3> ring = KitCore.ring(BespokeFx.up(pivot, 0.1), 3.0, 12, t * 0.2);
				dense(level, DRAGON_BREATH, ring, 2, 0.15);
			}
			if (sweeping) {
				if (!fired) {
					fired = true;
					BossUtil.sound(level, "minecraft:entity.ender_dragon.growl", pivot, 5.0f, 0.6f);
				}
				damageLine(cx, start, end, TURN_HALF_WIDTH, true, damage, hit);
			}
			if (t >= chargeTicks + sweep + TURN_AFTER) {
				if (eye >= 0) discardId(cx, eye);
				return true;
			}
			return false;
		}

		@Override
		public void cleanUp(BossContext cx) {
			if (eye >= 0) discardId(cx, eye);
		}
	}

	private Move startTurningEye(BossContext cx, Integer focus) {
		Vec3 pivot = ground(cx, PIVOT);
		Vec3 aim = aimAt(cx, focus, REACH);
		double startAngle;
		if (aim != null) startAngle = Math.atan2(aim.z - pivot.z, aim.x - pivot.x);
		else startAngle = rng.range(0.0, BespokeFx.TAU);
		return new TurningEyeMove(cx, startAngle);
	}

	// ---- Crystal Guard ----

	private static final int CG_LOCK = 10;
	private static final int CG_AFTER = 14;
	private static final float CG_SHARD_SCALE = 2.2f;
	private static final int CG_SHARD_GLOW = 0xFFF1D0;
	private static final double CG_SHARD_HEIGHT = 13.0;

	private final class CrystalGuardMove implements Move {
		final int charge;
		final double radius;
		final float damage, edge, knockback;
		final List<Vec3> marks = new ArrayList<>();
		final List<Integer> shards = new ArrayList<>();
		final Set<Integer> hit = new HashSet<>();
		int tick;

		CrystalGuardMove(BossContext cx, List<Vec3> targets) {
			charge = (int) (ranged(cfg, "crystal_guard", "charge_seconds", 1.5, 0.2, 20.0) * 20.0);
			radius = ranged(cfg, "crystal_guard", "radius", 5.2, 2.0, 16.0);
			damage = (float) ranged(cfg, "crystal_guard", "damage", 11.0, 0.0, 1000.0);
			edge = (float) ranged(cfg, "crystal_guard", "damage_edge", 6.0, 0.0, 1000.0);
			knockback = (float) ranged(cfg, "crystal_guard", "knockback", 0.8, 0.0, 8.0);
			int maxMarks = count(cfg, "crystal_guard", "max_marks", 6, 1, 12);
			for (int i = 0; i < Math.min(targets.size(), maxMarks); i++) marks.add(ground(cx, targets.get(i)));
			if (marks.size() == 1) {
				double dir = rng.range(0.0, BespokeFx.TAU);
				Vec3 at = new Vec3(marks.get(0).x + 4.0 * Math.cos(dir), marks.get(0).y,
					marks.get(0).z + 4.0 * Math.sin(dir));
				marks.add(ground(cx, at));
			}
			for (Vec3 at : marks) {
				shards.add(spawnDisplay(cx, "minecraft:end_crystal", CG_SHARD_SCALE, CG_SHARD_GLOW,
					BespokeFx.up(at, CG_SHARD_HEIGHT), 2));
			}
			for (Vec3 at : marks) {
				burst(cx.level(), ParticleTypes.END_ROD, BespokeFx.up(at, 0.5), 0.8, 0.8, 0.8, 0.1, 16);
			}
			Vec3 from = cx.eyePosition();
			if (from == null) from = marks.get(0);
			BossUtil.sound(cx.level(), "minecraft:block.beacon.activate", from, 3.0f, 1.2f);
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			int t = tick++;
			int chargeTicks = charge;
			if (t < chargeTicks) {
				boolean armed = t >= chargeTicks - CG_LOCK;
				for (int i = 0; i < marks.size(); i++) {
					Vec3 at = marks.get(i);
					if (t % 2 == 0) markDisc(cx, at, radius, armed, t + i * 2);
					if (i < shards.size() && shards.get(i) >= 0) {
						double p = t / (double) Math.max(1, chargeTicks);
						double height = CG_SHARD_HEIGHT - 3.0 * p
							+ 0.4 * Math.sin(t * (0.2 + 0.4 * p));
						placeDisplay(cx, shards.get(i), BespokeFx.up(at, height),
							(float) (t * (12.0 + 24.0 * p)), 0.0f);
					}
					if (armed) {
						dust(level, BespokeFx.up(at, 0.4), radius * 0.4, 0.1, radius * 0.4,
							0.05, 3, LIGHT, 1.5f);
					}
				}
				if (t == chargeTicks - CG_LOCK) {
					Vec3 from = cx.eyePosition();
					if (from == null) from = marks.get(0);
					BossUtil.sound(level, "minecraft:entity.warden.sonic_charge", from, 3.0f, 1.1f);
				}
				return false;
			}
			if (t == chargeTicks) {
				Vec3 from = cx.eyePosition();
				if (from == null) from = marks.get(0);
				BossUtil.sound(level, "minecraft:entity.ender_dragon.growl", from, 5.0f, 0.6f);
				for (int i = 0; i < marks.size(); i++) {
					Vec3 at = marks.get(i);
					if (i < shards.size() && shards.get(i) >= 0) {
						discardId(cx, shards.get(i));
						shards.set(i, -1);
					}
					Vec3 top = BespokeFx.up(at, CG_SHARD_HEIGHT + 4.0);
					dense(level, ParticleTypes.END_ROD, BespokeFx.line(top, BespokeFx.up(at, 0.5), 14), 2, 0.14);
					BossUtil.sound(level, "minecraft:block.respawn_anchor.set_spawn", at, 2.4f, 1.4f);
					BossUtil.sound(level, "minecraft:entity.lightning_bolt.impact", at, 2.0f, 1.2f);
					lightning(level, at);
					impact(cx, at, false);
					explodePush(cx, BespokeFx.up(at, 0.5), (float) radius + 1.0f, knockback);
					damageDisc(cx, at, radius, 6.0, true, damage, edge, hit);
				}
			}
			return t >= chargeTicks + CG_AFTER;
		}

		@Override
		public void cleanUp(BossContext cx) {
			for (int id : shards) discardId(cx, id);
			shards.clear();
		}
	}

	private Move startCrystalGuard(BossContext cx, List<Vec3> targets) {
		if (targets.isEmpty()) return null;
		return new CrystalGuardMove(cx, targets);
	}

	// ---- Skyfall ----

	private static final int SKY_LOCK = 10;
	private static final int SKY_DIVE = 8;
	private static final int SKY_AFTER = 22;
	private static final double SKY_RISE = 30.0;
	private static final int SKY_WARD = 12;
	private static final float SKY_WARD_SCALE = 1.2f;
	private static final int SKY_WARD_GLOW = 0xCFE0FF;

	private final class SkyfallMove implements Move {
		final int charge;
		final double safeRadius, radius;
		final float damage, knockback;
		final Vec3 pivot, high;
		final List<Integer> ward = new ArrayList<>();
		final Set<Integer> hit = new HashSet<>();
		int tick;
		boolean fired;

		SkyfallMove(BossContext cx, Vec3 pivot, Vec3 high, double safeRadius, double radius,
				float damage, float knockback, int charge) {
			this.pivot = pivot;
			this.high = high;
			this.safeRadius = safeRadius;
			this.radius = radius;
			this.damage = damage;
			this.knockback = knockback;
			this.charge = charge;
			for (int i = 0; i < SKY_WARD; i++) {
				double a = i / (double) SKY_WARD * BespokeFx.TAU;
				Vec3 at = new Vec3(pivot.x + safeRadius * Math.cos(a), pivot.y + 0.8,
					pivot.z + safeRadius * Math.sin(a));
				ward.add(spawnDisplay(cx, "minecraft:end_crystal", SKY_WARD_SCALE, SKY_WARD_GLOW, at, 2));
			}
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			int t = tick++;
			int chargeTicks = charge;
			if (t < chargeTicks) {
				Vec3 position = cx.position();
				if (position != null && t % 4 == 0) {
					teleportBoss(e, new Vec3(high.x, position.y * 0.7 + high.y * 0.3, high.z), null, null);
					zeroVelocity(e);
				}
				setDragonPhase(e, EnderDragonPhase.HOVERING);
			}
			if (t < chargeTicks && t % 2 == 0) {
				double p = Math.max(0.0, Math.min(1.0, t / (double) Math.max(1, chargeTicks)));
				int n = Math.max(1, ward.size());
				for (int i = 0; i < ward.size(); i++) {
					double a = i / (double) n * BespokeFx.TAU + t * 0.02;
					Vec3 at = new Vec3(pivot.x + safeRadius * Math.cos(a),
						pivot.y + 0.8 + 2.2 * p + 0.25 * Math.sin(t * 0.2 + i),
						pivot.z + safeRadius * Math.sin(a));
					placeDisplay(cx, ward.get(i), at, t * 9 + i * 30, 0.0f);
				}
			}
			if (t % 2 == 0) {
				List<Vec3> ring = KitCore.ring(BespokeFx.up(pivot, 0.2), safeRadius, 36, t * 0.05);
				dense(level, ParticleTypes.END_ROD, ring, 2, 0.15);
				if (t < chargeTicks) {
					List<Vec3> wave = KitCore.ring(BespokeFx.up(pivot, 0.1),
						(t / (double) chargeTicks) * radius, 28, t * 0.05);
					dense(level, DRAGON_BREATH, wave, 2, 0.3);
				}
			}
			if (t >= chargeTicks - SKY_LOCK && !fired) {
				burst(level, ParticleTypes.EXPLOSION, pivot, 4.0, 4.0, 4.0, 0.0, 40);
				BossUtil.sound(level, "minecraft:entity.ender_dragon.growl", pivot, 8.0f, 0.4f);
			}
			if (t < chargeTicks + SKY_DIVE && t >= chargeTicks) {
				double p = (t - chargeTicks + 1) / (double) SKY_DIVE;
				double y = high.y * (1.0 - p) + (pivot.y + 3.0) * p;
				teleportBoss(e, new Vec3(pivot.x, y, pivot.z), null, null);
				zeroVelocity(e);
			}
			if (t >= chargeTicks + SKY_DIVE && !fired) {
				fired = true;
				for (int id : ward) discardId(cx, id);
				ward.clear();
				teleportBoss(e, BespokeFx.up(pivot, 3.0), null, null);
				setDragonPhase(e, EnderDragonPhase.TAKEOFF);
				impact(cx, pivot, true);
				lightning(level, BespokeFx.up(pivot, 12.0));
				explodePush(cx, pivot, (float) safeRadius, knockback);
				List<Vec3> positions = new ArrayList<>();
				for (Vec3 pos : fighterPositions(cx, REACH)) {
					double dx = pos.x - pivot.x;
					double dz = pos.z - pivot.z;
					double distance = Math.sqrt(dx * dx + dz * dz);
					if (distance > safeRadius && distance <= radius) positions.add(pos);
				}
				for (Vec3 pos : positions) {
					burst(level, ParticleTypes.EXPLOSION, BespokeFx.up(pos, 1.0), 1.2, 1.2, 1.2, 0.0, 8);
					damageDisc(cx, pos, 3.0, 2.0, true, damage, damage, hit);
				}
				BossUtil.sound(level, "minecraft:entity.lightning_bolt.thunder", pivot, 8.0f, 0.5f);
			}
			return fired && t >= chargeTicks + SKY_DIVE + SKY_AFTER;
		}

		@Override
		public void cleanUp(BossContext cx) {
			for (int id : ward) discardId(cx, id);
			ward.clear();
		}
	}

	private Move startSkyfall(BossContext cx) {
		if (fighterEntities(cx, REACH).isEmpty()) return null;
		Vec3 pivot = ground(cx, PIVOT);
		Vec3 high = BespokeFx.up(pivot, SKY_RISE);
		Vec3 position = cx.position();
		if (position == null) return null;
		if (position.y > pivot.y + 6.0) high = position;
		LivingEntity e = cx.entity();
		teleportBoss(e, high, null, null);
		zeroVelocity(e);
		setDragonPhase(e, EnderDragonPhase.HOVERING);
		BossUtil.sound(cx.level(), "minecraft:entity.ender_dragon.flap", high, 6.0f, 0.5f);
		BossUtil.sound(cx.level(), "minecraft:item.goat_horn.sound.5", pivot, 6.0f, 0.5f);
		double safeRadius = ranged(cfg, "skyfall", "safe_radius", 11.5, 1.0, 100.0);
		double radius = ranged(cfg, "skyfall", "radius", 70.0, 5.0, 200.0);
		float damage = (float) ranged(cfg, "skyfall", "damage", 15.0, 0.0, 1000.0);
		float knockback = (float) ranged(cfg, "skyfall", "knockback", 1.4, 0.0, 10.0);
		int charge = (int) (ranged(cfg, "skyfall", "charge_seconds", 3.0, 0.5, 30.0) * 20.0);
		return new SkyfallMove(cx, pivot, high, safeRadius, radius, damage, knockback, charge);
	}

	// ---- Yielding ----

	private static final Vec3 YIELD_PERCH = new Vec3(0.0, 70.0, 0.0);
	private static final float HEART_SCALE = 2.6f;
	private static final int HEART_GLOW = 0xFFE6A8;
	private static final int HEARTBEAT = 20;
	private static final float MOTE_SCALE = 1.8f;

	private final class YieldMove implements Move {
		final int ticks;
		final float multiplier;
		final List<Integer> motes = new ArrayList<>();
		int heart = -1;
		int tick;

		YieldMove(BossContext cx) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			ticks = (int) (ranged(cfg, "yield", "seconds", 7.0, 1.0, 60.0) * 20.0);
			multiplier = (float) ranged(cfg, "yield", "damage_multiplier", 2.0, 1.0, 10.0);
			yieldMultiplier = multiplier;
			String title = cfg.s("yield", "title", "I Yield");
			String line = cfg.s("yield", "line", "I have held this watch long enough. I am tired. Finish it.");
			String color = cfg.s("yield", "text_color", "light_purple");
			teleportBoss(e, YIELD_PERCH, 0.0f, 0.0f);
			zeroVelocity(e);
			setDragonPhase(e, EnderDragonPhase.SITTING_SCANNING);
			BossUtil.sound(level, "minecraft:entity.ender_dragon.growl", YIELD_PERCH, 4.0f, 0.5f);
			BossUtil.sound(level, "minecraft:block.beacon.deactivate", YIELD_PERCH, 2.0f, 0.6f);
			BossUtil.sound(level, "minecraft:entity.warden.heartbeat", YIELD_PERCH, 1.2f, 0.7f);
			burst(level, ParticleTypes.END_ROD, YIELD_PERCH, 2.5, 2.5, 2.5, 0.2, 80);
			dust(level, YIELD_PERCH, 2.0, 2.0, 2.0, 0.05, 40, LIGHT, 2.0f);
			BossUtil.title(level, e.position(), REACH, title, "", color);
			BossUtil.say(level, e.position(), OWN_NAME, line, color, REACH);
			for (int i = 0; i < 3; i++) {
				double a = i / 3.0 * BespokeFx.TAU;
				Vec3 at = new Vec3(YIELD_PERCH.x + 2.2 * Math.cos(a), YIELD_PERCH.y - 3.0,
					YIELD_PERCH.z + 2.2 * Math.sin(a));
				int id = spawnDisplay(cx, "minecraft:amethyst_shard", MOTE_SCALE, HEART_GLOW, at, 2);
				if (id >= 0) motes.add(id);
			}
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			int t = tick++;
			Vec3 pos = e.position();
			if (Math.abs(pos.x - YIELD_PERCH.x) + Math.abs(pos.y - YIELD_PERCH.y)
					+ Math.abs(pos.z - YIELD_PERCH.z) > 2.0) {
				teleportBoss(e, YIELD_PERCH, null, null);
			}
			zeroVelocity(e);
			if (e instanceof EnderDragon dragon) {
				var current = dragon.getPhaseManager().getCurrentPhase();
				if (current == null || current.getPhase() != EnderDragonPhase.SITTING_SCANNING) {
					dragon.getPhaseManager().setPhase(EnderDragonPhase.SITTING_SCANNING);
				}
			}
			Vec3 eyes = cx.eyePosition();
			if (heart < 0 && eyes != null) {
				heart = spawnDisplay(cx, "minecraft:end_crystal", HEART_SCALE, HEART_GLOW,
					new Vec3(eyes.x, eyes.y - 3.0, eyes.z), 2);
			}
			if (heart >= 0 && eyes != null) {
				double pulse = (t / 10) % 2 == 0 ? 0.25 : 0.0;
				placeDisplay(cx, heart, new Vec3(eyes.x, eyes.y - 3.0 + pulse, eyes.z),
					(t * 9 % 360), 0.0f);
			}
			if (eyes != null) {
				Vec3 heartAt = new Vec3(eyes.x, eyes.y - 3.0, eyes.z);
				int n = Math.max(1, motes.size());
				for (int i = 0; i < motes.size(); i++) {
					double a = i / (double) n * BespokeFx.TAU - t * 0.07;
					Vec3 at = new Vec3(heartAt.x + 2.2 * Math.cos(a),
						heartAt.y + 0.4 * Math.sin(t * 0.15 + i),
						heartAt.z + 2.2 * Math.sin(a));
					placeDisplay(cx, motes.get(i), at, t * 13, 0.0f);
				}
				burst(level, ParticleTypes.END_ROD, heartAt, 0.7, 0.7, 0.7, 0.02, 3);
				dust(level, heartAt, 0.8, 0.8, 0.8, 0.03, 4, LIGHT, 1.2f);
				if (t % HEARTBEAT == 0) {
					BossUtil.sound(level, "minecraft:entity.warden.heartbeat", heartAt, 1.4f, 0.8f);
				}
			}
			if (t + 1 >= ticks) {
				finish(cx);
				return true;
			}
			return false;
		}

		private void finish(BossContext cx) {
			yieldMultiplier = 1f;
			if (heart >= 0) {
				discardId(cx, heart);
				heart = -1;
			}
			for (int id : motes) discardId(cx, id);
			motes.clear();
			setDragonPhase(cx.entity(), EnderDragonPhase.TAKEOFF);
			BossUtil.sound(cx.level(), "minecraft:entity.ender_dragon.growl", YIELD_PERCH, 4.0f, 1.0f);
		}

		@Override
		public void cleanUp(BossContext cx) {
			yieldMultiplier = 1f;
			if (heart >= 0) {
				discardId(cx, heart);
				heart = -1;
			}
			for (int id : motes) discardId(cx, id);
			motes.clear();
		}
	}

	// ---- death / cleanup hooks ----

	@Override
	public float adjustDamage(BossContext cx, DamageSource source, float damage) {
		String type = BossUtil.damageTypeId(source);
		if ("minecraft:generic_kill".equals(type) || "minecraft:out_of_world".equals(type)) return damage;
		float adjusted = damage * yieldMultiplier;
		if (!guardHeld) return adjusted;
		float health = guardHealth >= 0f ? guardHealth : cx.entity().getHealth();
		return Math.min(adjusted, Math.max(health - KEEP_ALIVE, 0f));
	}

	@Override
	public void onDamagePost(BossContext cx, DamageSource source, float healthDamage) {
		if (guardHealth >= 0f) guardHealth = Math.max(0f, guardHealth - Math.max(0f, healthDamage));
	}

	@Override
	public boolean holdsDeath(BossContext cx, DamageSource source) {
		String type = BossUtil.damageTypeId(source);
		if ("minecraft:generic_kill".equals(type) || "minecraft:out_of_world".equals(type)) return false;
		if (state == STATE_TRANSITION) return true;
		if (phase < PHASE_SPECS.size() - 1) {
			pendingTransition = true;
			return true;
		}
		return false;
	}

	@Override
	public boolean isFinalPhase(BossContext cx) {
		return phase >= PHASE_SPECS.size() - 1;
	}

	@Override
	public void onDeath(BossContext cx, DamageSource source) {
		if (state == STATE_DEAD) return;
		String type = source == null ? "" : BossUtil.damageTypeId(source);
		if ("minecraft:generic_kill".equals(type) || "minecraft:out_of_world".equals(type)) {
			Advancements.forget("ender_dragon");
		}
		die(cx);
	}

	@Override
	public boolean shields(BossContext cx) {
		return false;
	}

	@Override
	public void cleanUp(BossContext cx) {
		if (attack != null) {
			attack.cleanUp(cx);
			attack = null;
		}
		if (transition != null) {
			transition.cleanUp(cx);
			transition = null;
		}
		clearCrystals(cx);
		cue = null;
		guardHeld = false;
		guardHealth = -1f;
		yieldMultiplier = 1f;
		pendingTransition = false;
		state = STATE_DEAD;
		LivingEntity e = cx.entity();
		Phases.guard(e.getId(), false);
		Phases.clearSize(e);
		setInvulnerable(cx, false);
		e.removeEffect(MobEffects.RESISTANCE);
		if (e instanceof Mob mob) mob.setNoAi(false);
		loaded = false;
	}
}
