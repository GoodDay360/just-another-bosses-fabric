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
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The Unyoked Ravager: exact port of {@code rust/src/bosses/ravager/**} + common::variant brain. */
public final class RavagerBoss implements BossBrain {
	private static final String NAME = "ravager";
	private static final double REACH = 44.0;
	private static final String VOICE = "minecraft:entity.ravager.roar";
	private static final int FIRST_COOLDOWN = 40;
	private static final int LOCK = 7;
	private static final Look AIM = BespokeFx.dust(0xB07A3C, 1.4f);
	private static final Look LOCKED = BespokeFx.dust(0xF2E3C8, 1.7f);
	private static final int PIT = 0x5A4232;

	private static final List<Phases.PhaseSpec> PHASE_SPECS = List.of(
		new Phases.PhaseSpec("phase_1", "The Unyoked Ravager", "red", 25.0, null,
			"The beast falls, but the road is not safe yet.",
			"", "", "dark_red", 2.18,
			"The rider is dead, and I answer to no one now."),
		new Phases.PhaseSpec("phase_2", "The Unyoked Ravager", "purple", 75.0, 6.0,
			"The ravager is dead. The road is safe now.",
			"The Rift Opens", "The Unyoked Ravager", "dark_red", 2.18,
			"The road is mine|The riders are dead, and this road belongs to the ravager."));

	private static final Note[] ARRIVE_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.ravager.roar", 0.5f, 4.5f),
		BespokeFx.hit(0, "entity.ravager.ambient", 0.55f, 3.5f),
		BespokeFx.roll(3, "entity.ravager.step", 0.55f, 3.0f, 3, 4, 0.05f),
		BespokeFx.hit(12, "item.goat_horn.sound.1", 0.55f, 4.0f));
	private static final Note[] TURN_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.ravager.roar", 0.5f, 4.5f),
		BespokeFx.hit(0, "item.goat_horn.sound.1", 0.55f, 4.5f),
		BespokeFx.roll(3, "block.stone.break", 0.55f, 3.0f, 4, 5, 0.04f),
		BespokeFx.hit(38, "item.mace.smash_ground_heavy", 0.55f, 4.0f));
	private static final Note[] DEATH_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.ravager.death", 0.55f, 4.5f),
		BespokeFx.hit(0, "block.stone.break", 0.55f, 3.5f),
		BespokeFx.roll(4, "block.gravel.break", 0.6f, 2.5f, 4, 5, -0.04f),
		BespokeFx.hit(18, "item.goat_horn.sound.1", 0.55f, 3.5f));
	private static final Note[] STOMP_CUE = BespokeFx.score(
		BespokeFx.hit(0, "entity.ravager.roar", 0.55f, 4.0f),
		BespokeFx.roll(2, "entity.ravager.step", 0.55f, 3.0f, 3, 4, 0.05f),
		BespokeFx.hit(12, "item.goat_horn.sound.1", 0.55f, 4.0f));
	private static final Note[] STOMP_SLAM = BespokeFx.score(
		BespokeFx.hit(0, "item.mace.smash_ground_heavy", 0.5f, 4.5f),
		BespokeFx.hit(0, "entity.generic.explode", 0.55f, 4.0f),
		BespokeFx.hit(1, "block.stone.break", 0.55f, 3.5f),
		BespokeFx.roll(3, "block.gravel.break", 0.6f, 3.0f, 4, 3, -0.04f));
	private static final Note[] GORE_CUE = BespokeFx.score(
		BespokeFx.hit(0, "entity.ravager.roar", 0.6f, 3.5f),
		BespokeFx.hit(0, "entity.ravager.attack", 0.7f, 3.0f),
		BespokeFx.roll(2, "entity.ravager.step", 0.65f, 2.5f, 2, 4, 0.05f));
	private static final Note[] GORE_THRUST = BespokeFx.score(
		BespokeFx.hit(0, "entity.ravager.roar", 0.55f, 3.5f),
		BespokeFx.hit(0, "entity.ravager.attack", 0.6f, 3.0f),
		BespokeFx.hit(1, "item.trident.hit_ground", 0.55f, 2.5f));
	private static final Note[] ROAR_CUE = BespokeFx.score(
		BespokeFx.hit(0, "entity.ravager.roar", 0.5f, 4.5f),
		BespokeFx.roll(3, "entity.ravager.ambient", 0.55f, 3.5f, 3, 4, 0.04f),
		BespokeFx.hit(10, "item.goat_horn.sound.2", 0.55f, 4.0f));
	private static final Note[] ROAR_ROLL = BespokeFx.score(
		BespokeFx.hit(0, "entity.ravager.roar", 0.6f, 4.0f),
		BespokeFx.roll(0, "entity.iron_golem.step", 0.5f, 3.5f, 4, 3, 0.04f),
		BespokeFx.hit(2, "entity.generic.explode", 0.6f, 3.0f));
	private static final Note[] SWEEP_CUE = BespokeFx.score(
		BespokeFx.hit(0, "entity.ravager.roar", 0.55f, 3.8f),
		BespokeFx.roll(2, "entity.ravager.step", 0.55f, 2.8f, 3, 4, 0.05f),
		BespokeFx.hit(12, "item.goat_horn.sound.3", 0.55f, 4.0f));
	private static final Note[] SWEEP_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.ravager.attack", 0.6f, 3.8f),
		BespokeFx.hit(0, "item.trident.riptide_3", 0.65f, 3.0f),
		BespokeFx.roll(2, "block.stone.break", 0.6f, 3.0f, 3, 3, -0.05f));
	private static final Note[] CHARGE_CUE = BespokeFx.score(
		BespokeFx.hit(0, "entity.ravager.roar", 0.5f, 4.5f),
		BespokeFx.hit(0, "entity.ravager.ambient", 0.55f, 4.0f),
		BespokeFx.roll(4, "entity.ravager.step", 0.55f, 3.0f, 3, 4, 0.06f),
		BespokeFx.hit(0, "item.goat_horn.sound.1", 0.55f, 4.0f));
	private static final Note[] CHARGE_LAUNCH = BespokeFx.score(
		BespokeFx.hit(0, "entity.ravager.roar", 0.45f, 5.0f),
		BespokeFx.hit(0, "entity.ravager.attack", 0.6f, 4.5f),
		BespokeFx.roll(2, "entity.ravager.step", 0.5f, 4.0f, 5, 3, 0.05f));
	private static final Note[] CHARGE_CRASH = BespokeFx.score(
		BespokeFx.hit(0, "item.mace.smash_ground_heavy", 0.55f, 4.5f),
		BespokeFx.hit(0, "block.stone.break", 0.55f, 4.5f),
		BespokeFx.hit(2, "entity.ravager.stunned", 0.5f, 4.0f));

	private static final int STATE_IDLE = 0;
	private static final int STATE_RECOVERING = 1;
	private static final int STATE_ATTACKING = 2;
	private static final int STATE_RISING = 3;
	private static final int STATE_DEAD = 4;

	private final Rng rng;
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final BespokeUtil.Bar bar = new BespokeUtil.Bar("The Unyoked Ravager", BossEvent.BossBarColor.RED);
	private final BespokeFx.Cadence cadence = new BespokeFx.Cadence();
	private final WornArmor worn = new WornArmor();
	private final List<PitReq> pendingPits = new ArrayList<>();
	private final List<Pit> pits = new ArrayList<>();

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
	private int frame;
	private int brainTick;
	private UUID lastTarget;
	private Integer lastMove;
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

	private record PitReq(Vec3 at, double half) {
	}

	private static final class Pit {
		final Vec3 at;
		final double half;
		int left;
		final int total;
		Prop prop;

		Pit(Vec3 at, double half, int left, int total, Prop prop) {
			this.at = at;
			this.half = half;
			this.left = left;
			this.total = Math.max(1, total);
			this.prop = prop;
		}
	}

	public RavagerBoss(LivingEntity entity) {
		this.rng = new Rng(entity.getId());
	}

	private Phases.Phase currentPhase() {
		cacheIn--;
		if (cachedPhase != null && cacheIn > 0) return cachedPhase;
		cachedPhase = PHASE_SPECS.get(Math.min(phase, PHASE_SPECS.size() - 1)).load(NAME);
		cacheIn = 20;
		return cachedPhase;
	}

	private double bulk(BossContext cx) {
		return Math.max(0.6, Math.min(4.0, cx.entity().getBbHeight() / 1.95));
	}

	private double bodyHeight(BossContext cx) {
		return cx.entity().getBbHeight();
	}

	private double phaseMax(BossContext cx) {
		int players = Math.max(1, BespokeUtil.aliveFighters(cx, REACH));
		double total = BespokeUtil.healthScaleTotal(cfg, 8.5, false, false, 100.0, players, REACH);
		return Math.max(20.0, total * (phase == 0 ? 0.25 : 0.75));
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

	private void applyAttributes(BossContext cx, LivingEntity e) {
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, cfg.d("boss", "melee_damage", 19.0));
		BespokeUtil.setAttr(e, Attributes.KNOCKBACK_RESISTANCE, cfg.d("boss", "knockback_resistance", 1.0));
		double[] hide = BespokeUtil.bossHide(NAME, cfg.d("boss", "base_armor", 13.0),
			cfg.d("boss", "base_toughness", 6.0));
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
			Phases.Phase def = currentPhase();
			BossUtil.say(cx.level(), e.position(), def.speaker("The Unyoked Ravager"), def.riseLine, def.textColor, REACH);
		}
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
			if (saved == null) enter(cx, e);
		}
		mob.setPersistenceRequired();
	}

	private void enter(BossContext cx, LivingEntity e) {
		Vec3 feet = cx.position();
		if (feet == null) return;
		double k = bulk(cx);
		Vec3 chest = new Vec3(feet.x, feet.y + 1.5 * k, feet.z);
		BespokeFx.stage(cx.level(), KitCore.scoreEffect(chest, ARRIVE_SCORE));
		BespokeFx.stage(cx.level(), new KitCore.Shockwave(feet, 8.0, 14, AIM));
		BespokeFx.puff(cx.level(), Look.of("minecraft:large_smoke").spread(0.9 * k, 0.6, 0.9 * k).speed(0.05)
			.count(16), chest);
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
		if (t instanceof net.minecraft.world.entity.player.Player p && p.isAlive()) {
			if (!p.isCreative() && !p.isSpectator()) return;
		}
		pickTarget(cx, REACH, null);
	}

	// ---- geometry ----

	private static void danger(BossContext cx, List<Vec3> pts, boolean locked) {
		BespokeFx.draw(cx.level(), locked ? LOCKED : AIM, pts);
	}

	private static List<Vec3> discPoints(Vec3 center, double radius) {
		Vec3 ground = BespokeFx.up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(BespokeFx.ring(ground, radius, 26, 0.0));
		pts.addAll(BespokeFx.ring(ground, radius * 0.55, 14, 0.0));
		return pts;
	}

	private static List<Vec3> lanePoints(Vec3 center, double[] dir, double length, double half) {
		Vec3 from = BespokeFx.up(center, 0.12);
		double h = Math.max(half, 0.25);
		List<Vec3> pts = new ArrayList<>(BespokeFx.strip(from, dir, length, h, 12, 3));
		Vec3 mid = BespokeFx.ahead(from, dir, length * 0.5);
		Vec3 side = new Vec3(-dir[1] * h, 0.0, dir[0] * h);
		pts.addAll(BespokeFx.line(mid.add(side), mid.subtract(side), 5));
		return pts;
	}

	private static List<Vec3> squarePoints(Vec3 center, double half) {
		Vec3 g = BespokeFx.up(center, 0.12);
		java.util.function.BiFunction<Double, Double, Vec3> c = (x, z) ->
			new Vec3(g.x + x * half, g.y, g.z + z * half);
		List<Vec3> pts = new ArrayList<>();
		pts.addAll(BespokeFx.line(c.apply(-1.0, -1.0), c.apply(1.0, -1.0), 6));
		pts.addAll(BespokeFx.line(c.apply(1.0, -1.0), c.apply(1.0, 1.0), 6));
		pts.addAll(BespokeFx.line(c.apply(1.0, 1.0), c.apply(-1.0, 1.0), 6));
		pts.addAll(BespokeFx.line(c.apply(-1.0, 1.0), c.apply(-1.0, -1.0), 6));
		pts.addAll(BespokeFx.line(c.apply(-1.0, -1.0), c.apply(1.0, 1.0), 5));
		pts.addAll(BespokeFx.line(c.apply(-1.0, 1.0), c.apply(1.0, -1.0), 5));
		return pts;
	}

	private static double traceLen(BossContext cx, Vec3 from, double[] dir, double maxLen, double half,
			double height) {
		double step = 0.45;
		double travelled = 0.0;
		while (travelled + step <= maxLen) {
			double x = from.x + dir[0] * (travelled + step);
			double z = from.z + dir[1] * (travelled + step);
			var box = new net.minecraft.world.phys.AABB(x - half, from.y + 0.15, z - half,
				x + half, from.y + height, z + half);
			if (BossUtil.hasCollisions(cx.level(), box)) break;
			travelled += step;
		}
		return travelled;
	}

	private static void hitSparks(BossContext cx, Vec3 at) {
		Vec3 mid = BespokeFx.up(at, 1.2);
		BespokeFx.puff(cx.level(), Look.of("minecraft:crit").spread(0.3, 0.4, 0.3).speed(0.08).count(6), mid);
		BespokeFx.puff(cx.level(), Look.block("minecraft:stone").spread(0.3, 0.2, 0.3).speed(0.1).count(6), mid);
	}

	private boolean laneHit(BossContext cx, Vec3 from, double[] dir, double length, double half, double height,
			float damage, double push, double lift) {
		Vec3 mid = BespokeFx.ahead(from, dir, length / 2.0);
		boolean any = false;
		for (LivingEntity e : BespokeFx.within(cx, mid, length / 2.0 + half, height)) {
			Vec3 at = e.position();
			if (!BespokeFx.onLane(from, dir, length, half, at) || at.y < from.y - 1.0 || at.y > from.y + height) {
				continue;
			}
			if (BespokeFx.land(cx, e, from, damage, false, push, lift)) {
				any = true;
				hitSparks(cx, at);
			}
		}
		return any;
	}

	private boolean hitDisc(BossContext cx, Vec3 center, double radius, double height, float damage, boolean soul,
			double push, double lift, float edge) {
		boolean any = false;
		for (LivingEntity e : BespokeFx.within(cx, center, radius, height)) {
			double d = BespokeFx.flatDist(e.position(), center);
			float k = (float) (1.0 - (1.0 - edge) * (d / Math.max(0.01, radius)));
			if (BespokeFx.land(cx, e, center, damage * k, soul, push, lift)) any = true;
		}
		return any;
	}

	private static List<Vec3> crossTiles(Vec3 center, double tile) {
		List<Vec3> out = new ArrayList<>();
		out.add(center);
		out.add(new Vec3(center.x + tile, center.y, center.z));
		out.add(new Vec3(center.x - tile, center.y, center.z));
		out.add(new Vec3(center.x, center.y, center.z + tile));
		out.add(new Vec3(center.x, center.y, center.z - tile));
		return out;
	}

	// ---- brain ----

	private void brainTick(BossContext cx, Rng rng) {
		frame++;
		layOut(cx, rng);
		tickPits(cx);
		if (!enraged && cx.healthFraction() <= 0.5f) {
			enraged = true;
			Vec3 feet = cx.position();
			if (feet != null) {
				double k = bulk(cx);
				Vec3 chest = BespokeFx.up(feet, 1.6 * k);
				BespokeFx.stage(cx.level(), KitCore.scoreEffect(chest, TURN_SCORE));
				BespokeFx.stage(cx.level(), new KitCore.Shockwave(feet, 9.0, 14, AIM));
				BespokeFx.puff(cx.level(), Look.of("minecraft:large_smoke").spread(0.9 * k, 0.7, 0.9 * k).speed(0.05)
					.count(18), chest);
			}
		}
	}

	private void layOut(BossContext cx, Rng rng) {
		int ticks = (int) Math.round(cfg.d("shatterfloor", "pit_seconds", 10.0) * 20.0);
		int pulse = Math.max(4, cfg.i("shatterfloor", "pulse_ticks", 10));
		float damage = (float) cfg.d("shatterfloor", "pulse_damage", 3.0);
		List<PitReq> incoming = new ArrayList<>(pendingPits);
		pendingPits.clear();
		for (PitReq req : incoming) {
			boolean refreshed = false;
			for (Pit p : pits) {
				if (BespokeFx.flatDist(p.at, req.at()) < Math.min(p.half, req.half()) * 0.6) {
					p.left = ticks;
					refreshed = true;
					break;
				}
			}
			if (refreshed) continue;
			double k = bulk(cx);
			Prop prop = KitCore.Prop.spawnAt(cx.level(), "block:minecraft:blackstone",
				BespokeFx.up(req.at(), 0.03), 0.0f, 0.0f,
				Pose.block((float) (req.half() * 2.0), 0.08f, (float) (req.half() * 2.0)),
				Style.glowing(PIT).glide(2));
			KitCore.Debris.burstAt(cx.level(), "minecraft:cobblestone", BespokeFx.up(req.at(), 0.2), 4, 0.45,
				0.22f, rng);
			BespokeFx.puff(cx.level(), Look.block("minecraft:cobblestone")
				.spread(req.half() * 0.6, 0.15, req.half() * 0.6).speed(0.1).count(14),
				BespokeFx.up(req.at(), 0.25));
			BespokeFx.puff(cx.level(), Look.of("minecraft:large_smoke")
				.spread(req.half() * 0.5, 0.3, req.half() * 0.5).speed(0.04).count(8),
				BespokeFx.up(req.at(), 0.4));
			BespokeFx.sound(cx.level(), "block.stone.break", req.at(), 2.2f, 0.65f);
			pits.add(new Pit(new Vec3(req.at().x, req.at().y, req.at().z), req.half(), ticks,
				Math.max(1, ticks), prop));
		}
	}

	private void tickPits(BossContext cx) {
		int pulse = Math.max(4, cfg.i("shatterfloor", "pulse_ticks", 10));
		float damage = (float) cfg.d("shatterfloor", "pulse_damage", 3.0);
		double k = bulk(cx);
		int i = 0;
		while (i < pits.size()) {
			Pit p = pits.get(i);
			Vec3 at = p.at;
			double half = p.half;
			p.left--;
			int left = p.left;
			int age = p.total - left;
			if (frame % 2 == 0) {
				BespokeFx.draw(cx.level(), BespokeFx.dust(0xE8C9A0, 1.2f), squarePoints(at, half * 0.92));
				if (frame % 4 == 0) {
					BespokeFx.puff(cx.level(), Look.of("minecraft:smoke")
						.spread(half * 0.5, 0.1, half * 0.5).speed(0.02).count(2),
						BespokeFx.up(at, 0.2));
				}
			}
			if (age > 0 && age % pulse == 0) {
				for (LivingEntity e : BespokeFx.within(cx, at, half * 1.5, 2.0 * k)) {
					Vec3 pos = e.position();
					double dx = Math.abs(pos.x - at.x);
					double dz = Math.abs(pos.z - at.z);
					if (dx <= half && dz <= half && pos.y >= at.y - 1.0 && pos.y <= at.y + 2.0 * k) {
						if (BespokeFx.land(cx, e, at, damage, true, 0.6, 0.3)) hitSparks(cx, pos);
					}
				}
				BespokeFx.puff(cx.level(), BespokeFx.dust(0xE8C9A0, 1.5f)
					.spread(half * 0.7, 0.2, half * 0.7).count(6), BespokeFx.up(at, 0.25));
			}
			if (left <= 0) {
				pits.remove(i);
				BespokeFx.puff(cx.level(), Look.of("minecraft:poof")
					.spread(half * 0.6, 0.2, half * 0.6).count(8), BespokeFx.up(at, 0.2));
				if (p.prop != null) {
					p.prop.removeAt(cx.level());
					p.prop = null;
				}
				continue;
			}
			i++;
		}
	}

	private int pickWeighted(Rng rng, boolean low) {
		int[] idx = {0, 1, 2, 3, 4};
		double[] w = {low ? 1.35 : 1.15, 1.0, 0.9, low ? 1.1 : 1.0, 1.35};
		if (lastMove != null) {
			for (int i = 0; i < idx.length; i++) if (idx[i] == lastMove) w[i] *= 0.35;
		}
		double total = 0;
		for (double x : w) total += x;
		double roll = rng.unit() * total;
		for (int i = 0; i < idx.length; i++) {
			roll -= w[i];
			if (roll < 0) return idx[i];
		}
		return 4;
	}

	private Move pick(BossContext cx, Rng rng, int phase) {
		LivingEntity target = pickTarget(cx, REACH, lastTarget);
		if (target == null) return null;
		lastTarget = target.getUUID();
		if (phase == 0) {
			Move attack;
			if (rng.unit() < 0.55) attack = new GoreMove(cx, rng, target.getUUID());
			else attack = new StompMove(cx, rng, false);
			if (attack instanceof ValidCheck vc && !vc.valid()) attack = null;
			if (attack != null) lastMove = 0;
			return attack;
		}
		boolean low = phase > 0 || cx.healthFraction() <= 0.5f;
		int choice = pickWeighted(rng, low);
		Move attack = switch (choice) {
			case 0 -> new StompMove(cx, rng, low);
			case 1 -> new GoreMove(cx, rng, target.getUUID());
			case 2 -> new RoarMove(cx, rng, low);
			case 3 -> new SweepMove(cx, rng, target.getUUID(), low);
			case 4 -> new ChargeMove(cx, rng, target.getUUID());
			default -> null;
		};
		if (attack instanceof ValidCheck vc && !vc.valid()) attack = null;
		if (attack != null) lastMove = choice;
		return attack;
	}

	private double brainRate(int phase, float health) {
		if (phase == 0) return 0.6;
		if (health > 0.5) return 1.0;
		return 1.3;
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
				stateLeft = Math.max(1, (int) Math.round(cfg.d("boss", "recovery_seconds", 1.3) * 20.0));
			}
		} else if (state == STATE_RECOVERING) {
			pause(mob, true);
			if (stateLeft > 1) {
				stateLeft--;
			} else {
				pause(mob, false);
				cooldown = cadence.next(rng, cfg, brainRate(phase, fraction) * 1.2);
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

	// ---- Moves ----

	private final class GoreMove implements Move, ValidCheck {
		final double k;
		final double push;
		final double lift;
		final double length;
		final double half;
		final float damage;
		final UUID focus;
		final Voices sound = new Voices();
		int stage; // 0 wind, 1 settle
		int left;
		int settle;
		double[] dir;
		int tick;
		boolean valid = true;

		GoreMove(BossContext cx, Rng rng, UUID focus) {
			this.focus = focus;
			this.damage = (float) cfg.d("gore", "damage", 16.0);
			this.push = cfg.d("gore", "push", 1.0);
			this.lift = cfg.d("gore", "lift", 0.35);
			this.length = cfg.d("gore", "length", 2.4);
			this.half = cfg.d("gore", "half_width", 1.1);
			int wind = cfg.i("gore", "wind_up_ticks", 13);
			int jitter = cfg.i("gore", "wind_up_jitter", 5);
			Vec3 me = cx.position();
			Vec3 aim = aimAt(cx, focus, REACH);
			if (me == null || aim == null) {
				valid = false;
				this.k = 1;
				return;
			}
			this.k = bulk(cx);
			this.left = Math.max(LOCK + 2, BespokeFx.windup(rng, wind, jitter, 0.25));
			this.dir = BespokeFx.flatDir(me, aim);
			sound.play(BespokeFx.up(me, 1.4 * k), GORE_CUE);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			Vec3 me = cx.position();
			if (me == null) return true;
			double h = half * k;
			double height = bodyHeight(cx);
			if (stage == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = aimAt(cx, focus, REACH * 1.5);
					if (aim != null) dir = BespokeFx.flatDir(me, aim);
				}
				double len = traceLen(cx, me, dir, length * k, h, height);
				danger(cx, lanePoints(me, dir, Math.max(len, 0.3), h), locked);
				if (left == LOCK) {
					BespokeFx.sound(level, "entity.ravager.roar", BespokeFx.up(me, 1.2 * k), 1.8f, 0.75f);
				}
				if (left <= 1) {
					if (len < 0.8) {
						stage = 1;
						settle = 4;
					} else {
						laneHit(cx, me, dir, len, h, 2.6 * k, damage, push, lift);
						double into = Math.min(len * 0.55, 1.6 * k);
						Vec3 at = BespokeFx.ahead(me, dir, into);
						teleportFacing(cx.entity(), at, BespokeFx.yawOf(dir), 0.0f);
						Vec3 startP = BespokeFx.up(BespokeFx.ahead(me, dir, 0.5), 0.9 * k);
						Vec3 endP = BespokeFx.up(BespokeFx.ahead(me, dir, len), 0.9 * k);
						BespokeFx.draw(level, Look.of("minecraft:crit").spread(0.15, 0.15, 0.15).count(2),
							BespokeFx.line(startP, endP, 8));
						BespokeFx.puff(level, Look.of("minecraft:large_smoke").spread(h * 0.6, 0.2, h * 0.6).speed(0.04)
							.count(6), BespokeFx.up(at, 0.3));
						sound.play(BespokeFx.up(me, 1.3 * k), GORE_THRUST);
						stage = 1;
						settle = 10;
					}
				} else {
					left--;
				}
				sound.tick(level);
				return false;
			}
			if (settle % 4 == 0) {
				BespokeFx.puff(level, Look.of("minecraft:smoke").spread(0.5, 0.2, 0.5).speed(0.02).count(2),
					BespokeFx.up(me, 0.3));
			}
			sound.tick(level);
			if (settle <= 1) return true;
			settle--;
			return false;
		}
	}

	private final class StompMove implements Move, ValidCheck {
		final double k;
		final double radius;
		final double tileHalf;
		final float damage;
		final float edge;
		final double push;
		final double lift;
		final boolean enraged;
		final int settleTicks;
		final Voices sound = new Voices();
		final Vec3 me;
		int stage; // 0 wind, 1 settle
		int left;
		int settle;
		int tick;
		boolean valid = true;
		List<Vec3> tiles = new ArrayList<>();

		StompMove(BossContext cx, Rng rng, boolean enraged) {
			this.enraged = enraged;
			this.damage = (float) cfg.d("rampage_stomp", "damage", 16.0);
			this.edge = (float) cfg.d("rampage_stomp", "edge_share", 0.5);
			this.push = cfg.d("rampage_stomp", "push", 1.0);
			this.lift = cfg.d("rampage_stomp", "lift", 0.4);
			this.radius = cfg.d("rampage_stomp", "radius", 1.9);
			this.tileHalf = cfg.d("rampage_stomp", "tile_half", 1.2);
			this.settleTicks = cfg.i("rampage_stomp", "settle_ticks", 14);
			Vec3 me = cx.position();
			if (me == null || aimAt(cx, null, REACH) == null) {
				valid = false;
				this.k = 1;
				this.me = Vec3.ZERO;
				return;
			}
			this.me = me;
			this.k = bulk(cx);
			int wind = BespokeFx.windup(rng, cfg.i("rampage_stomp", "wind_up_ticks", 22),
				cfg.i("rampage_stomp", "wind_up_jitter", 5), 0.2);
			this.left = Math.max(LOCK + 2, wind);
			double side = tileHalf * k * 2.0;
			this.tiles = new ArrayList<>(crossTiles(me, side));
			if (enraged) {
				for (double[] s : new double[][] {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
					tiles.add(new Vec3(me.x + s[0] * side, me.y, me.z + s[1] * side));
				}
			}
			sound.play(BespokeFx.up(me, 1.6 * k), STOMP_CUE);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		void slam(BossContext cx, Rng rng) {
			double r = radius * k;
			hitDisc(cx, me, r, 2.6 * k, damage, false, push, lift, edge);
			double half = tileHalf * k;
			for (Vec3 tile : tiles) pendingPits.add(new PitReq(tile, half));
			BespokeFx.flash(cx.level(), BespokeFx.up(me, 0.6), 0xF2E3C8);
			BespokeFx.stage(cx.level(), new KitCore.Shockwave(me, r + 3.0, 14, AIM));
			KitCore.Debris.burstAt(cx.level(), "minecraft:stone", me, 7, 0.55, 0.3f, rng);
			BespokeFx.puff(cx.level(), Look.of("minecraft:large_smoke").spread(r * 0.6, 0.4, r * 0.6).speed(0.06)
				.count(16), BespokeFx.up(me, 0.5));
			sound.play(BespokeFx.up(me, 0.5), STOMP_SLAM);
			stage = 1;
			settle = Math.max(2, settleTicks);
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			tick++;
			double r = radius * k;
			if (stage == 0) {
				boolean locked = left <= LOCK;
				double half = tileHalf * k;
				List<Vec3> pts = new ArrayList<>(discPoints(me, r));
				for (Vec3 tile : tiles) pts.addAll(squarePoints(tile, half));
				danger(cx, pts, locked);
				if (tick % 4 == 0) {
					BespokeFx.puff(cx.level(), Look.of("minecraft:large_smoke").spread(0.6 * k, 0.2, 0.6 * k).speed(0.03)
						.count(3), BespokeFx.up(me, 0.3));
				}
				if (left == LOCK) {
					BespokeFx.sound(cx.level(), "block.anvil.place", BespokeFx.up(me, 1.2 * k), 2.0f, 0.5f);
				}
				if (left <= 1) slam(cx, rng);
				else left--;
				sound.tick(cx.level());
				return false;
			}
			if (settle % 5 == 0) {
				BespokeFx.puff(cx.level(), Look.of("minecraft:smoke").spread(0.6, 0.25, 0.6).speed(0.02).count(3),
					BespokeFx.up(me, 0.4));
			}
			sound.tick(cx.level());
			if (settle <= 1) return true;
			settle--;
			return false;
		}
	}

	private final class RoarMove implements Move, ValidCheck {
		final double k;
		final float damage;
		final double push;
		final double lift;
		final double start;
		final double end;
		final double band;
		final int ticks;
		final boolean enraged;
		final Voices sound = new Voices();
		final Vec3 me;
		final List<LivingEntity> hitIds = new ArrayList<>();
		int stage; // 0 wind, 1 ring, 2 leave
		int left;
		int ringT;
		int tick;
		boolean valid = true;

		RoarMove(BossContext cx, Rng rng, boolean enraged) {
			this.enraged = enraged;
			this.damage = (float) cfg.d("roar", "damage", 11.0);
			this.push = cfg.d("roar", "push", 1.6);
			this.lift = cfg.d("roar", "lift", 0.3);
			this.start = cfg.d("roar", "ring_start", 0.5);
			this.end = cfg.d("roar", "ring_end", 5.0);
			this.band = cfg.d("roar", "band", 0.65);
			this.ticks = cfg.i("roar", "ticks", 16);
			Vec3 me = cx.position();
			if (me == null || aimAt(cx, null, REACH) == null) {
				valid = false;
				this.k = 1;
				this.me = Vec3.ZERO;
				return;
			}
			this.me = me;
			this.k = bulk(cx);
			this.left = Math.max(LOCK + 2, BespokeFx.windup(rng, cfg.i("roar", "wind_up_ticks", 16),
				cfg.i("roar", "wind_up_jitter", 5), 0.2));
			sound.play(BespokeFx.up(me, 1.6 * k), ROAR_CUE);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		double inner() {
			return start * k;
		}

		double outer() {
			return end * k * (enraged ? 1.1 : 1.0);
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			tick++;
			double k = this.k;
			double inner = inner();
			double outer = outer();
			double bd = band * k;
			if (stage == 0) {
				boolean locked = left <= LOCK;
				Vec3 ground = BespokeFx.up(me, 0.12);
				List<Vec3> pts = new ArrayList<>(BespokeFx.ring(ground, outer, 36, 0.0));
				pts.addAll(BespokeFx.ring(ground, inner, 16, 0.0));
				pts.addAll(BespokeFx.ring(ground, (inner + outer) * 0.5, 24, tick * 0.1));
				danger(cx, pts, locked);
				if (left == LOCK) {
					BespokeFx.sound(cx.level(), "block.bell.resonate", BespokeFx.up(me, 1.4 * k), 1.8f, 0.55f);
				}
				if (left <= 1) {
					sound.play(BespokeFx.up(me, 1.4 * k), ROAR_ROLL);
					hitIds.clear();
					stage = 1;
					ringT = 0;
				} else {
					left--;
				}
				sound.tick(cx.level());
				return false;
			}
			if (stage == 1) {
				int tks = Math.max(4, ticks);
				double p = BespokeFx.easeOut((ringT + 1) / (double) tks);
				double r = inner + (outer - inner) * p;
				Vec3 ground = BespokeFx.up(me, 0.15);
				BespokeFx.draw(cx.level(), LOCKED, BespokeFx.ring(ground, r, 32, 0.0));
				BespokeFx.draw(cx.level(), AIM, BespokeFx.ring(ground, Math.max(r - bd * 0.7, 0.1), 22, 0.0));
				BespokeFx.puff(cx.level(), Look.of("minecraft:large_smoke").spread(0.2, 0.1, 0.2).count(4),
					BespokeFx.up(BespokeFx.ahead(me, new double[] {1.0, 0.0}, r), 0.3));
				for (LivingEntity e : BespokeFx.within(cx, me, outer + bd, 2.6 * k)) {
					if (hitIds.contains(e)) continue;
					Vec3 at = e.position();
					double d = BespokeFx.flatDist(at, me);
					if (Math.abs(d - r) <= bd) {
						hitIds.add(e);
						if (BespokeFx.land(cx, e, me, damage, false, push, lift)) hitSparks(cx, at);
					}
				}
				if (ringT + 1 >= tks) {
					stage = 2;
					left = 10;
				} else {
					ringT++;
				}
				sound.tick(cx.level());
				return false;
			}
			sound.tick(cx.level());
			if (left <= 1) return true;
			left--;
			return false;
		}
	}

	private final class SweepMove implements Move, ValidCheck {
		final double k;
		final double radiusCfg;
		final double halfAngle;
		final double tileHalf;
		final float damage;
		final double push;
		final double lift;
		final boolean enraged;
		final int settleTicks;
		final UUID focus;
		final Voices sound = new Voices();
		final Vec3 me;
		double[] dir;
		int stage; // 0 wind, 1 settle
		int left;
		int settle;
		int tick;
		boolean valid = true;

		SweepMove(BossContext cx, Rng rng, UUID focus, boolean enraged) {
			this.focus = focus;
			this.enraged = enraged;
			this.damage = (float) cfg.d("horn_sweep", "damage", 16.0);
			this.push = cfg.d("horn_sweep", "push", 1.2);
			this.lift = cfg.d("horn_sweep", "lift", 0.35);
			this.radiusCfg = cfg.d("horn_sweep", "radius", 2.8);
			this.halfAngle = Math.toRadians(cfg.d("horn_sweep", "half_angle_degrees", 80.0));
			this.tileHalf = cfg.d("horn_sweep", "tile_half", 1.0);
			this.settleTicks = cfg.i("horn_sweep", "settle_ticks", 14);
			Vec3 me = cx.position();
			Vec3 aim = aimAt(cx, focus, REACH);
			if (me == null || aim == null) {
				valid = false;
				this.k = 1;
				this.me = Vec3.ZERO;
				return;
			}
			this.me = me;
			this.k = bulk(cx);
			this.dir = BespokeFx.flatDir(me, aim);
			this.left = Math.max(LOCK + 2, BespokeFx.windup(rng, cfg.i("horn_sweep", "wind_up_ticks", 15),
				cfg.i("horn_sweep", "wind_up_jitter", 5), 0.2));
			sound.play(BespokeFx.up(me, 1.4 * k), SWEEP_CUE);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		double radius() {
			return radiusCfg * k * (enraged ? 1.08 : 1.0);
		}

		List<Vec3> tiles(double[] dir) {
			double radius = radius();
			double base = Math.atan2(dir[1], dir[0]);
			List<Vec3> tiles = new ArrayList<>();
			for (double ring : new double[] {0.55, 1.0}) {
				double r = radius * ring;
				for (int i = 0; i < 5; i++) {
					double a = base + halfAngle * (i / 4.0 * 2.0 - 1.0) * 0.85;
					Vec3 at = new Vec3(me.x + Math.cos(a) * r, me.y, me.z + Math.sin(a) * r);
					boolean ok = true;
					for (Vec3 t : tiles) {
						if (BespokeFx.flatDist(t, at) <= tileHalf * k * 1.1) {
							ok = false;
							break;
						}
					}
					if (ok) tiles.add(at);
				}
			}
			return tiles;
		}

		List<Vec3> arcPoints(double[] dir) {
			Vec3 ground = BespokeFx.up(me, 0.12);
			double radius = radius();
			List<Vec3> pts = new ArrayList<>(BespokeFx.wedge(ground, dir, radius, halfAngle * 2.0, 30));
			pts.addAll(BespokeFx.arc(ground, radius * 0.58, dir, halfAngle * 2.0, 12));
			return pts;
		}

		boolean inside(double[] dir, double radius, Vec3 at) {
			double dx = at.x - me.x, dz = at.z - me.z;
			double d = Math.sqrt(dx * dx + dz * dz);
			if (d > radius) return false;
			if (d < 0.05) return true;
			return ((dx * dir[0] + dz * dir[1]) / d) >= Math.cos(halfAngle);
		}

		void sweep(BossContext cx, double[] dir, Rng rng) {
			double radius = radius();
			List<LivingEntity> hitIds = new ArrayList<>();
			for (LivingEntity e : BespokeFx.within(cx, me, radius, 2.6 * k)) {
				Vec3 at = e.position();
				if (inside(dir, radius, at) && !hitIds.contains(e)) {
					hitIds.add(e);
					BespokeFx.land(cx, e, me, damage, false, push, lift);
				}
			}
			double half = tileHalf * k;
			for (Vec3 tile : tiles(dir)) pendingPits.add(new PitReq(tile, half));
			BespokeFx.flash(cx.level(), BespokeFx.up(me, 0.6), 0xF2E3C8);
			BespokeFx.stage(cx.level(), new KitCore.Shockwave(me, radius + 1.5, 14, AIM));
			KitCore.Debris.burstAt(cx.level(), "minecraft:stone", me, 8, 0.6, 0.3f, rng);
			BespokeFx.puff(cx.level(), Look.of("minecraft:large_smoke")
				.spread(radius * 0.45, 0.35, radius * 0.45).speed(0.06).count(16), BespokeFx.up(me, 0.5));
			sound.play(BespokeFx.up(me, 0.5), SWEEP_SCORE);
			stage = 1;
			settle = Math.max(2, settleTicks);
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			tick++;
			if (stage == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = aimAt(cx, focus, REACH * 1.5);
					if (aim != null) dir = BespokeFx.flatDir(me, aim);
				}
				double half = tileHalf * k;
				List<Vec3> pts = new ArrayList<>(arcPoints(dir));
				for (Vec3 tile : tiles(dir)) pts.addAll(squarePoints(tile, half));
				danger(cx, pts, locked);
				if (tick % 4 == 0) {
					BespokeFx.puff(cx.level(), Look.of("minecraft:large_smoke").spread(0.6 * k, 0.2, 0.6 * k).speed(0.03)
						.count(3), BespokeFx.up(me, 0.3));
				}
				if (left == LOCK) {
					BespokeFx.sound(cx.level(), "entity.ravager.hurt", BespokeFx.up(me, 1.0 * k), 1.8f, 0.8f);
				}
				if (left <= 1) sweep(cx, dir, rng);
				else left--;
				sound.tick(cx.level());
				return false;
			}
			if (settle % 4 == 0) {
				BespokeFx.puff(cx.level(), Look.of("minecraft:smoke").spread(0.5, 0.25, 0.5).speed(0.02).count(3),
					BespokeFx.up(me, 0.4));
			}
			sound.tick(cx.level());
			if (settle <= 1) return true;
			settle--;
			return false;
		}
	}

	private static final class ShotHit {
	}

	private final class ChargeMove implements Move, ValidCheck {
		final double k;
		final float damage;
		final double push;
		final double lift;
		final double length;
		final double speed;
		final int stunTicks;
		final UUID focus;
		final Voices sound = new Voices();
		Vec3 me;
		double[] dir;
		int stage; // 0 wind, 1 charge, 2 stunned
		int left;
		double travelled;
		final Set<UUID> hitIds = new HashSet<>();
		int stunLeft;
		boolean stunnedSounded;
		int tick;
		boolean valid = true;

		ChargeMove(BossContext cx, Rng rng, UUID focus) {
			this.focus = focus;
			this.damage = (float) cfg.d("unstoppable_charge", "damage", 20.0);
			this.push = cfg.d("unstoppable_charge", "push", 1.3);
			this.lift = cfg.d("unstoppable_charge", "lift", 0.45);
			this.length = cfg.d("unstoppable_charge", "length", 20.0);
			this.speed = cfg.d("unstoppable_charge", "speed", 0.85);
			this.stunTicks = (int) Math.round(cfg.d("unstoppable_charge", "stun_seconds", 2.8) * 20.0);
			Vec3 me = cx.position();
			Vec3 aim = aimAt(cx, focus, REACH);
			if (me == null || aim == null) {
				valid = false;
				this.k = 1;
				this.me = Vec3.ZERO;
				return;
			}
			this.me = me;
			this.k = bulk(cx);
			this.left = Math.max(LOCK + 2, BespokeFx.windup(rng, cfg.i("unstoppable_charge", "wind_up_ticks", 18),
				cfg.i("unstoppable_charge", "wind_up_jitter", 5), 0.25));
			this.dir = BespokeFx.flatDir(me, aim);
			sound.play(BespokeFx.up(me, 1.5 * k), CHARGE_CUE);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		double halfWidth() {
			return 1.35 * k;
		}

		void beginStun(BossContext cx) {
			stage = 2;
			stunLeft = Math.max(10, stunTicks);
			stunnedSounded = false;
			sound.play(BespokeFx.up(me, 1.2 * k), CHARGE_CRASH);
			BespokeFx.sound(cx.level(), "entity.ravager.stunned", BespokeFx.up(me, 1.3 * k), 3.5f, 0.8f);
			stunnedSounded = true;
		}

		boolean keepsItems(BlockState state) {
			Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
			String name = id == null ? "" : id.toString();
			if (name.contains("shulker_box")) return true;
			return switch (name) {
				case "minecraft:chest", "minecraft:trapped_chest", "minecraft:barrel", "minecraft:hopper",
					"minecraft:dispenser", "minecraft:dropper", "minecraft:furnace", "minecraft:blast_furnace",
					"minecraft:smoker", "minecraft:brewing_stand", "minecraft:beacon", "minecraft:lectern",
					"minecraft:decorated_pot", "minecraft:flower_pot", "minecraft:campfire",
					"minecraft:soul_campfire", "minecraft:jukebox", "minecraft:chiseled_bookshelf",
					"minecraft:crafter", "minecraft:ender_chest", "minecraft:enchanting_table",
					"minecraft:anvil", "minecraft:chipped_anvil", "minecraft:damaged_anvil",
					"minecraft:grindstone", "minecraft:smithing_table", "minecraft:cartography_table",
					"minecraft:loom", "minecraft:stonecutter", "minecraft:fletching_table" -> true;
				default -> false;
			};
		}

		boolean carve(BossContext cx, Vec3 at) {
			ServerLevel level = cx.level();
			double half = halfWidth();
			double height = bodyHeight(cx);
			int x0 = (int) Math.floor(at.x - half);
			int x1 = (int) Math.floor(at.x + half);
			int z0 = (int) Math.floor(at.z - half);
			int z1 = (int) Math.floor(at.z + half);
			int y0 = (int) Math.floor(at.y + 0.05);
			int y1 = (int) Math.floor(at.y + height - 0.05);
			for (int x = x0; x <= x1; x++) {
				for (int y = y0; y <= y1; y++) {
					for (int z = z0; z <= z1; z++) {
						BlockPos pos = new BlockPos(x, y, z);
						if (!level.isLoaded(pos)) return false;
						BlockState state = level.getBlockState(pos);
						if (state.canBeReplaced()) continue;
						boolean breakable = state.getDestroySpeed(level, pos) >= 0.0f && !keepsItems(state);
						if (!breakable) return false;
					}
				}
			}
			int broken = 0;
			for (int x = x0; x <= x1; x++) {
				for (int y = y0; y <= y1; y++) {
					for (int z = z0; z <= z1; z++) {
						BlockPos pos = new BlockPos(x, y, z);
						if (!level.isLoaded(pos)) continue;
						BlockState state = level.getBlockState(pos);
						if (state.canBeReplaced()) continue;
						level.destroyBlock(pos, false);
						broken++;
					}
				}
			}
			if (broken > 0) {
				BespokeFx.puff(level, Look.block("minecraft:stone").spread(1.0 * k, 0.9 * k, 1.0 * k).speed(0.12)
					.count(10), BespokeFx.up(at, 1.0));
				BespokeFx.puff(level, Look.of("minecraft:large_smoke").spread(0.8 * k, 0.6 * k, 0.8 * k).speed(0.06)
					.count(6), BespokeFx.up(at, 0.8));
				BespokeFx.sound(level, "block.stone.break", BespokeFx.up(at, 1.0), 2.4f, 0.75f);
			}
			return true;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			tick++;
			double half = halfWidth();
			if (stage == 0) {
				Vec3 aim = aimAt(cx, focus, REACH * 1.5);
				Vec3 pos = cx.position();
				if (aim != null && pos != null) {
					dir = BespokeFx.flatDir(pos, aim);
					me = pos;
				} else if (pos != null) me = pos;
				boolean locked = left <= LOCK;
				danger(cx, lanePoints(me, dir, length, half), locked);
				if (tick % 4 == 0) {
					BespokeFx.puff(level, Look.of("minecraft:large_smoke").spread(0.6 * k, 0.2, 0.6 * k).speed(0.04)
						.count(4), BespokeFx.up(me, 0.3));
				}
				if (left <= 1) {
					sound.play(BespokeFx.up(me, 1.5 * k), CHARGE_LAUNCH);
					stage = 1;
					travelled = 0;
					hitIds.clear();
				} else {
					left--;
				}
				sound.tick(level);
				return false;
			}
			if (stage == 1) {
				Vec3 from = cx.position();
				if (from == null) from = me;
				double stepLen = Math.max(0.05, Math.min(speed, length - travelled + 0.01));
				double nx = from.x + dir[0] * stepLen;
				double nz = from.z + dir[1] * stepLen;
				Vec3 probe = new Vec3(nx, from.y + 1.0, nz);
				Vec3 g = BossUtil.groundBelow(level, probe, 2.0, 6.0);
				Vec3 next = g != null ? new Vec3(nx, g.y, nz) : new Vec3(nx, from.y, nz);
				me = next;
				if (!carve(cx, next)) {
					BespokeFx.puff(level, Look.of("minecraft:crit").spread(0.8 * k, 0.8 * k, 0.8 * k).speed(0.12)
						.count(16), BespokeFx.up(from, 1.2 * k));
					BespokeFx.sound(level, "block.anvil.land", BespokeFx.up(from, 1.2 * k), 3.0f, 0.6f);
					teleportFacing(cx.entity(), from, BespokeFx.yawOf(dir), 0.0f);
					beginStun(cx);
					return false;
				}
				for (LivingEntity e : BespokeFx.within(cx, next, half + 0.6 * k, bodyHeight(cx))) {
					if (hitIds.contains(e.getUUID())) continue;
					hitIds.add(e.getUUID());
					if (BespokeFx.land(cx, e, next, damage, false, push, lift)) hitSparks(cx, e.position());
				}
				teleportFacing(cx.entity(), next, BespokeFx.yawOf(dir), 0.0f);
				if (tick % 2 == 0) {
					BespokeFx.puff(level, Look.of("minecraft:large_smoke").spread(0.5 * k, 0.25, 0.5 * k).speed(0.05)
						.count(4), BespokeFx.up(next, 0.4));
				}
				travelled += stepLen;
				if (travelled >= length - 0.05) {
					beginStun(cx);
					sound.tick(level);
					return false;
				}
				sound.tick(level);
				return false;
			}
			if (stage == 2) {
				if (!stunnedSounded) {
					stunnedSounded = true;
					Vec3 at = cx.position();
					if (at != null) {
						BespokeFx.sound(level, "entity.ravager.stunned", BespokeFx.up(at, 1.2 * k), 3.0f, 0.8f);
					}
				}
				Vec3 at = cx.position();
				if (at != null) {
					if (tick % 3 == 0) {
						double a = tick * 0.25;
						double r = 0.7 * k;
						Vec3 head = new Vec3(at.x + Math.cos(a) * r, at.y + bodyHeight(cx) + 0.3,
							at.z + Math.sin(a) * r);
						BespokeFx.puff(level, Look.tinted("minecraft:effect", 0xFFE7C2).spread(0.1, 0.1, 0.1).count(2),
							head);
					}
					if (tick % 6 == 0) {
						BespokeFx.puff(level, Look.of("minecraft:smoke").spread(0.5, 0.25, 0.5).speed(0.02).count(2),
							BespokeFx.up(at, 0.3));
					}
				}
				sound.tick(level);
				if (stunLeft <= 1) return true;
				stunLeft--;
				return false;
			}
			sound.tick(level);
			return true;
		}
	}

	private static void teleportFacing(Entity e, Vec3 at, float yaw, float pitch) {
		e.teleportTo(at.x, at.y, at.z);
		e.setYRot(yaw);
		e.setYHeadRot(yaw);
		e.setXRot(pitch);
	}

	// ---- death / cleanup ----

	private void brainDeath(BossContext cx, LivingEntity e) {
		for (Pit p : pits) {
			if (p.prop != null) {
				p.prop.removeAt(cx.level());
				p.prop = null;
			}
		}
		pits.clear();
		pendingPits.clear();
		Vec3 feet = cx.position();
		if (feet != null) {
			double k = bulk(cx);
			Vec3 chest = BespokeFx.up(feet, 1.4 * k);
			BespokeFx.stage(cx.level(), KitCore.scoreEffect(chest, DEATH_SCORE));
			BespokeFx.puff(cx.level(), Look.of("minecraft:large_smoke").spread(0.9 * k, 0.8, 0.9 * k).speed(0.05)
				.count(20), chest);
		}
	}

	private void cleanBrain(BossContext cx) {
		for (Pit p : pits) {
			if (p.prop != null) {
				p.prop.removeAt(cx.level());
				p.prop = null;
			}
		}
		pits.clear();
		pendingPits.clear();
	}

	private void die(BossContext cx, boolean rises) {
		if (dead) return;
		if (attack != null) {
			attack.cleanUp(cx);
			attack = null;
		}
		LivingEntity e = cx.entity();
		brainDeath(cx, e);
		cleanBrain(cx);
		pause(e instanceof Mob m ? m : null, false);
		bar.removeAll();
		worn.clear(e);
		dead = true;
		state = STATE_DEAD;
		Phases.Phase def = currentPhase();
		BossUtil.say(cx.level(), e.position(), def.speaker("The Unyoked Ravager"), def.deathLine, def.textColor, REACH);
		BespokeDeathFx.startVariantDeath(cx.level(), e.position(), "minecraft:saddle", 0x6B4A2E,
			"minecraft:entity.ravager.death");
		int next = phase + 1;
		if (rises && next < PHASE_SPECS.size()) {
			Phases.takeFair(e.getId());
			Phases.Phase nextDef = PHASE_SPECS.get(next).load(NAME);
			int delay = (int) Math.round(nextDef.delay * rng.range(0.8, 1.2));
			Phases.Rise rise = new Phases.Rise(BossUtil.dimensionId(cx.level()), "minecraft:ravager", e.position(),
				next, delay);
			rise.title = nextDef.riseTitle;
			rise.subtitle = nextDef.riseSubtitle;
			rise.color = nextDef.textColor;
			rise.reach = REACH;
			rise.speaker = nextDef.speaker("The Unyoked Ravager");
			rise.line = nextDef.riseLine;
			rise.prelude = new BespokePreludes.HoovesReturn();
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
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, 12.0);
		BespokeUtil.setAttr(e, Attributes.ARMOR, 0.0);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, 0.0);
		BespokeUtil.setAttr(e, Attributes.KNOCKBACK_RESISTANCE, 0.0);
	}
}
