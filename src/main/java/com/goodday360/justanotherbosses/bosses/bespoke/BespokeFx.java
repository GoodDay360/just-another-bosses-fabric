package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Look;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Note;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Pose;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Prop;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Style;
import com.goodday360.justanotherbosses.api.BossContext;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Rng;
import com.goodday360.justanotherbosses.core.Cine;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Shared exact helpers for the bespoke bosses: Rust {@code common::cine} look/sound/impact/
 * prop calls over the pure-Java {@link KitCore} implementation (no profile edits needed).
 */
final class BespokeFx {
	private BespokeFx() {
	}

	static final double TAU = Math.PI * 2.0;

	// ---- palette ----

	static Look look(String particle) {
		return Look.of(particle);
	}

	static Look dust(int rgb, float scale) {
		return Look.dust(rgb, scale);
	}

	static Look fade(int from, int to, float scale) {
		return Look.fade(from, to, scale);
	}

	static Look block(String block) {
		return Look.block(block);
	}

	static Look tinted(String particle, int rgb) {
		return Look.tinted(particle, rgb);
	}

	// ---- geometry ----

	static Vec3 up(Vec3 at, double dy) {
		return new Vec3(at.x, at.y + dy, at.z);
	}

	static Vec3 add(Vec3 at, double dx, double dy, double dz) {
		return new Vec3(at.x + dx, at.y + dy, at.z + dz);
	}

	static double flatDist(Vec3 a, Vec3 b) {
		double dx = a.x - b.x, dz = a.z - b.z;
		return Math.sqrt(dx * dx + dz * dz);
	}

	static double[] flatDir(Vec3 from, Vec3 to) {
		return KitCore.flatDir(from, to);
	}

	static double[] turn(double[] dir, double angle) {
		return KitCore.turn(dir, angle);
	}

	static Vec3 ahead(Vec3 at, double[] dir, double d) {
		return KitCore.ahead(at, dir, d);
	}

	static float yawOf(double[] dir) {
		return KitCore.yawOf(dir);
	}

	static List<Vec3> ring(Vec3 center, double radius, int n, double phase) {
		return KitCore.ring(center, radius, n, phase);
	}

	static List<Vec3> arc(Vec3 center, double radius, double[] dir, double width, int n) {
		return KitCore.arc(center, radius, dir, width, n);
	}

	static List<Vec3> line(Vec3 from, Vec3 to, int n) {
		return KitCore.line(from, to, n);
	}

	static List<Vec3> strip(Vec3 from, double[] dir, double length, double half, int perSide, int perEnd) {
		return KitCore.strip(from, dir, length, half, perSide, perEnd);
	}

	static List<Vec3> wedge(Vec3 apex, double[] dir, double reach, double width, int n) {
		return KitCore.wedge(apex, dir, reach, width, n);
	}

	static List<Vec3> helix(Vec3 center, double radius, double height, double turns, double phase, int n) {
		return KitCore.helix(center, radius, height, turns, phase, n);
	}

	static List<Vec3> sphere(Vec3 center, double radius, int n) {
		return KitCore.sphere(center, radius, n);
	}

	static double ease(double t) {
		return KitCore.ease(t);
	}

	static double easeIn(double t) {
		return KitCore.easeIn(t);
	}

	static double easeOut(double t) {
		return KitCore.easeOut(t);
	}

	static float[] quat(float ax, float ay, float az, float angle) {
		return KitCore.quat(ax, ay, az, angle);
	}

	static float[] quat(float[] axis, float angle) {
		return KitCore.quat(axis[0], axis[1], axis[2], angle);
	}

	// ---- drawing ----

	static void draw(ServerLevel level, Look look, List<Vec3> points) {
		if (level == null || look == null || points == null || points.isEmpty()) return;
		KitCore.drawAt(level, look, points);
	}

	static void puff(ServerLevel level, Look look, Vec3 at) {
		if (level == null || look == null || at == null) return;
		KitCore.puffAt(level, look, at);
	}

	static void flash(ServerLevel level, Vec3 at, int rgb) {
		puff(level, Look.tinted("minecraft:flash", rgb), at);
	}

	// ---- sound ----

	static void sound(ServerLevel level, String id, Vec3 at, float volume, float pitch) {
		KitCore.sound(level, id, at, volume, pitch);
	}

	static Note hit(int at, String sound, float pitch, float volume) {
		return KitCore.hit(at, sound, pitch, volume);
	}

	static Note roll(int at, String sound, float pitch, float volume, int times, int every, float step) {
		return KitCore.roll(at, sound, pitch, volume, times, every, step);
	}

	static Note[] score(Note... notes) {
		return notes;
	}

	/** Rust {@code tell::windup}: least + up to jitter, sometimes held 10-20 ticks longer. */
	static int windup(Rng rng, int least, int jitter, double holdChance) {
		return KitCore.windup(rng, least, jitter, holdChance);
	}

	/** Scores playing at fixed spots (Rust {@code tell::Voices} / attack sound lists). */
	static final class Voices {
		private final List<Object[]> voices = new ArrayList<>();

		void play(Vec3 at, Note... score) {
			voices.add(new Object[] {at, new KitCore.Playing(score)});
		}

		void play(Note[] score, Vec3 at) {
			play(at, score);
		}

		void tick(ServerLevel level) {
			voices.removeIf(v -> !((KitCore.Playing) v[1]).tick(level, (Vec3) v[0]));
		}

		void clear() {
			voices.clear();
		}

		boolean isEmpty() {
			return voices.isEmpty();
		}
	}

	/** Telegraphed shape helpers ported from boss hit.rs files. */
	static List<Vec3> discPoints(Vec3 center, double radius) {
		Vec3 ground = up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(ring(ground, radius, 28, 0.0));
		pts.addAll(ring(ground, radius * 0.55, 14, 0.0));
		return pts;
	}

	static List<Vec3> arcPoints(Vec3 center, double[] dir, double radius, double halfAngle, int n) {
		Vec3 ground = up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(wedge(ground, dir, radius, halfAngle * 2.0, n));
		pts.addAll(arc(ground, radius * 0.55, dir, halfAngle * 2.0, 14));
		return pts;
	}


	// ---- combat shape helpers (common/strike.rs + hit.rs conventions) ----

	static List<LivingEntity> within(BossContext cx, Vec3 at, double radius, double height) {
		List<LivingEntity> out = new ArrayList<>();
		double reach = radius + 0.5;
		AABB box = new AABB(at.x - reach, at.y - 1.0, at.z - reach,
			at.x + reach, at.y + height, at.z + reach);
		LivingEntity target = cx.target();
		for (var e : cx.level().getEntities((net.minecraft.world.entity.Entity) null, box, en -> true)) {
			if (!(e instanceof LivingEntity le)) continue;
			if (!le.isAlive() || BespokeUtil.isAlly(cx.entity(), le)) continue;
			boolean isPlayer = le instanceof Player p && !p.isCreative() && !p.isSpectator();
			if (!isPlayer && (target == null || target != le)) continue;
			Vec3 p = le.position();
			if (flatDist(p, at) <= radius && p.y >= at.y - 1.0 && p.y <= at.y + height) out.add(le);
		}
		return out;
	}

	static boolean onLane(Vec3 from, double[] dir, double length, double half, Vec3 at) {
		double dx = at.x - from.x, dz = at.z - from.z;
		double along = dx * dir[0] + dz * dir[1];
		double across = Math.abs(dz * dir[0] - dx * dir[1]);
		return along >= 0.0 && along <= length && across <= half;
	}

	static List<Vec3> lanePoints(Vec3 center, double[] dir, double length, double half) {
		Vec3 from = up(center, 0.12);
		double h = Math.max(half, 0.25);
		List<Vec3> pts = new ArrayList<>(strip(from, dir, length, h, 10, 3));
		Vec3 mid = ahead(from, dir, length * 0.5);
		Vec3 side = new Vec3(-dir[1] * h, 0.0, dir[0] * h);
		pts.addAll(line(mid.add(side), mid.subtract(side), 5));
		return pts;
	}

	static double traceLen(BossContext cx, Vec3 from, double[] dir, double maxLen, double half) {
		double step = 0.35;
		double band = 0.45;
		double h = Math.max(half, 0.2);
		double travelled = 0.0;
		while (travelled + step <= maxLen) {
			double x = from.x + dir[0] * (travelled + step);
			double z = from.z + dir[1] * (travelled + step);
			AABB box = new AABB(x - h, from.y + 0.3, z - h,
				x + h, from.y + band + 1.2, z + h);
			if (BossUtil.hasCollisions(cx.level(), box)) break;
			travelled += step;
		}
		return travelled;
	}

	static EquipmentSlot facingShield(LivingEntity entity, Vec3 from) {
		if (!(entity instanceof Player p)) return null;
		if (!p.isBlocking()) return null;
		Vec3 eye = p.getEyePosition();
		Vec3 look = p.getViewVector(1.0f);
		double tx = from.x - eye.x, tz = from.z - eye.z;
		double len = Math.sqrt(tx * tx + tz * tz);
		if (len < 0.5 || look.x * tx + look.z * tz > 0.0 || look.y > 0.5) {
			return p.getMainHandItem() == p.getUseItem() ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
		}
		return null;
	}

	static boolean land(BossContext cx, LivingEntity entity, Vec3 from, float damage, boolean soul, double push,
			double lift) {
		if (entity == null || !entity.isAlive()) return false;
		Vec3 at = entity.position();
		boolean took;
		EquipmentSlot guard = soul ? null : facingShield(entity, from);
		if (guard != null) {
			if (damage >= 3.0f) {
				int wear = 1 + (int) Math.floor(damage);
				entity.getUseItem().hurtAndBreak(wear, entity, guard);
			}
			BossUtil.sound(cx.level(), "minecraft:item.shield.block", at, net.minecraft.sounds.SoundSource.HOSTILE,
				1.0f, 0.8f);
			took = false;
		} else {
			entity.setInvulnerableTime(0);
			took = soul ? BossUtil.soul(cx.level(), entity, damage, cx.entity())
				: BossUtil.physical(cx.level(), cx.entity(), entity, damage);
		}
		double[] dir = flatDir(from, at);
		double scale = took ? 1.0 : 0.35;
		if (push > 0.0 || lift > 0.0) {
			entity.push(dir[0] * push * scale, lift * scale, dir[1] * push * scale);
		}
		return took;
	}

	// ---- stage effects ----

	static void stage(ServerLevel level, Cine.Effect effect) {
		if (level == null || effect == null) return;
		Cine.play(BossUtil.dimensionId(level), effect);
	}

	static void stageLater(ServerLevel level, int delay, Cine.Effect effect) {
		if (level == null || effect == null) return;
		Cine.later(BossUtil.dimensionId(level), delay, effect);
	}


	/** Rust {@code common::cadence::Cadence}. */
	static final class Cadence {
		int chained = 0;

		int next(Rng rng, BespokeConfig cfg, double rate) {
			int maxChain = cfg.i("boss", "max_chain", 2);
			double chainChance = cfg.d("boss", "chain_chance", 0.35);
			int min = (int) Math.round(cfg.d("boss", "min_cooldown_seconds", 1.5) * 20.0);
			int max = (int) Math.round(cfg.d("boss", "max_cooldown_seconds", 6.0) * 20.0);
			int chainMax = (int) Math.round(cfg.d("boss", "chain_max_seconds", 1.0) * 20.0);
			if (chained < maxChain && rng.unit() < chainChance) {
				chained++;
				return (int) Math.round(rng.unit() * chainMax) + 5;
			}
			chained = 0;
			double lo = Math.min(min, max);
			double hi = Math.max(min, max);
			double p = (rng.unit() + rng.unit()) / 2.0;
			return Math.max(20, (int) Math.round((lo + (hi - lo) * p) / Math.max(0.01, rate)));
		}
	}

	static int ceilToInt(double v) {
		return (int) Math.ceil(v);
	}

	static void spikes(ServerLevel level, String block, List<Vec3> points, float height, float width, int rise,
			int hold, int sink, Rng rng) {
		KitCore.Spikes.eruptAt(level, block, points, height, width, rise, hold, sink, rng);
	}

	static void blast(ServerLevel level, net.minecraft.world.entity.Entity source, Vec3 at, float radius,
			String centre, String sound, Object[]... scatter) {
		KitCore.blastAt(level, source, at, new KitCore.Blast(radius, centre, sound, scatter));
	}

	static void effect(LivingEntity target, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect,
			int ticks, int amps) {
		if (target != null && target.isAlive()) {
			target.addEffect(new net.minecraft.world.effect.MobEffectInstance(effect, Math.max(1, ticks), amps,
				false, true, true));
		}
	}

	/** Entry points for the remaining Rust stage effects not carried by KitCore itself. */
	static final class Craft {
		void shockwave(ServerLevel level, Vec3 center, double to, int ticks, Look look) {
			BespokeFx.stage(level, new KitCore.Shockwave(center, to, ticks, look));
		}

		void shockwave(ServerLevel level, Vec3 center, double from, double to, int ticks, Look look, Look trail,
				double density) {
			BespokeFx.stage(level, new KitCore.Shockwave(center, from, to, ticks, look, trail, density));
		}

		void column(ServerLevel level, Vec3 base, double height, double radius, int ticks, int hold, Look look) {
			BespokeFx.stage(level, new KitCore.Column(base, height, radius, ticks, hold, look));
		}

		void vortex(ServerLevel level, Vec3 center, double radius, double height, int ticks, int arms, boolean inward,
				Look look) {
			BespokeFx.stage(level, new KitCore.Vortex(center, radius, height, ticks, arms, inward, look));
		}

		void rain(ServerLevel level, Vec3 center, double radius, double height, int rate, int ticks, Look look) {
			BespokeFx.stage(level, new KitCore.Rain(center, radius, height, rate, ticks, look));
		}

		void slash(ServerLevel level, Vec3 center, double radius, double[] from, double sweep, int ticks, Look look,
				int depth) {
			BespokeFx.stage(level, new KitCore.Slash(center, radius, from, sweep, ticks, look, depth));
		}

		void beam(ServerLevel level, Vec3 from, Vec3 to, int ticks, Look look, double density) {
			BespokeFx.stage(level, new KitCore.Beam(from, to, ticks, look, density));
		}

		void fissure(ServerLevel level, List<Vec3> path, int ticks, int linger, Look look, Look glow) {
			BespokeFx.stage(level, new KitCore.Fissure(path, ticks, linger, look, glow));
		}

		void debrisBurst(ServerLevel level, String block, Vec3 center, int n, double power, float size, Rng rng) {
			KitCore.Debris.burstAt(level, block, center, n, power, size, rng);
		}

		void blast(ServerLevel level, net.minecraft.world.entity.Entity source, Vec3 at, KitCore.Blast blast) {
			KitCore.blastAt(level, source, at, blast);
		}

		void spikes(ServerLevel level, String block, List<Vec3> points, float height, float width, int rise, int hold,
				int sink, Rng rng) {
			KitCore.Spikes.eruptAt(level, block, points, height, width, rise, hold, sink, rng);
		}

		Prop block(ServerLevel level, String block, Vec3 at, float yaw, float pitch, Pose pose, Style style) {
			return KitCore.Prop.spawnAt(level, "block:" + block, at, yaw, pitch, pose, style);
		}

		Prop item(ServerLevel level, String item, Vec3 at, float yaw, float pitch, Pose pose, Style style) {
			return KitCore.Prop.spawnAt(level, "item:" + item, at, yaw, pitch, pose, style);
		}
	}
}
