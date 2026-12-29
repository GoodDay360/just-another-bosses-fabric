package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Fearless Zoglin (rust/src/bosses/zoglin): charge, wall bounce, tusks, trample. */
public final class ZoglinKit implements Kit {
	static final double REACH = 30.0;
	static final int AIM_RGB = 0xC2410C;
	static final int LOCKED_RGB = 0xFFE2C4;
	static final int LOCK = 7;
	static final KitCore.Look AIM = KitCore.Look.dust(AIM_RGB, 1.4f);
	static final KitCore.Look LOCKED = KitCore.Look.dust(LOCKED_RGB, 1.7f);

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.zoglin.ambient", 0.5f, 4.0f),
		KitCore.hit(0, "entity.zoglin.angry", 0.55f, 3.5f),
		KitCore.roll(3, "entity.zoglin.step", 0.55f, 3.0f, 3, 4, 0.05f),
		KitCore.hit(12, "item.goat_horn.sound.6", 0.55f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.zoglin.hurt", 0.5f, 4.0f),
		KitCore.hit(0, "item.goat_horn.sound.6", 0.55f, 4.5f),
		KitCore.roll(3, "entity.zoglin.angry", 0.5f, 3.5f, 4, 6, 0.05f),
		KitCore.hit(38, "entity.zoglin.attack", 0.55f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.zoglin.death", 0.55f, 4.0f),
		KitCore.hit(0, "entity.hoglin.death", 0.55f, 3.5f),
		KitCore.roll(4, "block.netherrack.break", 0.6f, 2.5f, 4, 4, -0.04f),
		KitCore.hit(18, "item.goat_horn.sound.6", 0.55f, 3.5f));
	static final KitCore.Note[] CHARGE_CUE = KitCore.score(
		KitCore.hit(0, "entity.zoglin.angry", 0.55f, 4.0f),
		KitCore.hit(0, "entity.hoglin.angry", 0.6f, 3.5f),
		KitCore.roll(3, "entity.zoglin.step", 0.55f, 3.0f, 4, 4, 0.05f),
		KitCore.hit(12, "item.goat_horn.sound.6", 0.55f, 4.0f));
	static final KitCore.Note[] CHARGE_LAUNCH = KitCore.score(
		KitCore.hit(0, "entity.zoglin.attack", 0.6f, 4.0f),
		KitCore.hit(0, "item.trident.riptide_3", 0.65f, 3.0f));
	static final KitCore.Note[] CHARGE_CRASH = KitCore.score(
		KitCore.hit(0, "entity.generic.explode", 0.55f, 4.0f),
		KitCore.hit(0, "item.mace.smash_ground_heavy", 0.55f, 4.0f),
		KitCore.roll(2, "block.netherrack.break", 0.6f, 3.0f, 3, 3, -0.05f));
	static final KitCore.Note[] BOUNCE_CUE = KitCore.score(
		KitCore.hit(0, "entity.zoglin.angry", 0.55f, 4.0f),
		KitCore.hit(0, "block.bell.resonate", 0.6f, 3.5f),
		KitCore.roll(3, "entity.zoglin.step", 0.55f, 3.0f, 3, 4, 0.05f));
	static final KitCore.Note[] BOUNCE_LAUNCH = CHARGE_LAUNCH;
	static final KitCore.Note[] BOUNCE_CAROM = KitCore.score(
		KitCore.hit(0, "item.mace.smash_ground", 0.55f, 4.0f),
		KitCore.hit(0, "block.stone.break", 0.6f, 3.0f),
		KitCore.hit(2, "entity.zoglin.angry", 0.6f, 3.0f));
	static final KitCore.Note[] TUSKS_CUE = KitCore.score(
		KitCore.hit(0, "entity.zoglin.attack", 0.6f, 3.5f),
		KitCore.hit(0, "entity.zoglin.angry", 0.65f, 3.5f));
	static final KitCore.Note[] TUSKS_SWIPE = KitCore.score(
		KitCore.hit(0, "entity.zoglin.attack", 0.65f, 3.5f),
		KitCore.hit(0, "entity.hoglin.attack", 0.7f, 3.0f),
		KitCore.hit(1, "entity.player.attack.sweep", 0.6f, 2.5f));
	static final KitCore.Note[] TRAMPLE_CUE = KitCore.score(
		KitCore.hit(0, "entity.zoglin.angry", 0.55f, 3.5f),
		KitCore.roll(2, "entity.zoglin.step", 0.55f, 3.0f, 3, 3, 0.05f),
		KitCore.hit(8, "entity.zoglin.attack", 0.6f, 3.0f));
	static final KitCore.Note[] TRAMPLE_SLAM = KitCore.score(
		KitCore.hit(0, "item.mace.smash_ground", 0.55f, 3.5f),
		KitCore.hit(0, "block.netherrack.break", 0.6f, 2.5f),
		KitCore.roll(1, "entity.zoglin.step", 0.5f, 3.0f, 2, 2, -0.03f));

	private boolean enraged, squeezed;
	private int frame, lastMove = -1;
	private LivingEntity lastTarget;

	@Override
	public boolean variantBrain() {
		return true;
	}

	@Override
	public double rate(int phase, float frac) {
		if (phase == 0) return 0.75;
		return frac > 0.5f ? 1.05 : 1.55;
	}

	static double bulk(KitHost h) {
		return Math.max(0.6, Math.min(4.0, h.entity().getBbHeight() / 1.95));
	}

	static double bodyHeight(KitHost h) {
		return h.entity().getBbHeight();
	}

	static void danger(KitHost h, List<Vec3> pts, boolean locked) {
		KitCore.draw(h, locked ? LOCKED : AIM, pts, true);
	}

	static List<Vec3> arcPoints(Vec3 center, double[] dir, double radius, double halfAngle) {
		Vec3 g = KitCore.up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(KitCore.wedge(g, dir, radius, halfAngle * 2.0, 26));
		pts.addAll(KitCore.arc(g, radius * 0.58, dir, halfAngle * 2.0, 10));
		return pts;
	}

	static List<Vec3> discPoints(Vec3 center, double radius) {
		Vec3 g = KitCore.up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(KitCore.ring(g, radius, 26, 0.0));
		pts.addAll(KitCore.ring(g, radius * 0.55, 14, 0.0));
		return pts;
	}

	static List<Vec3> lanePoints(Vec3 center, double[] dir, double length, double half) {
		double hw = Math.max(0.25, half);
		Vec3 from = KitCore.up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(KitCore.strip(from, dir, length, hw, 12, 3));
		Vec3 mid = KitCore.ahead(from, dir, length * 0.5);
		Vec3 side = new Vec3(-dir[1] * hw, 0.0, dir[0] * hw);
		pts.addAll(KitCore.line(mid.add(side), mid.subtract(side), 5));
		return pts;
	}

	static double traceLen(KitHost h, Vec3 from, double[] dir, double maxLen, double half, double height) {
		double step = 0.45, travelled = 0.0;
		while (travelled + step <= maxLen) {
			double x = from.x + dir[0] * (travelled + step);
			double z = from.z + dir[1] * (travelled + step);
			boolean solid = BossUtil.hasCollisions(h.level(), new AABB(x - half, from.y + 0.15, z - half,
				x + half, from.y + height, z + half));
			if (solid) break;
			travelled += step;
		}
		return travelled;
	}

	static void hitSparks(KitHost h, Vec3 at) {
		Vec3 mid = KitCore.up(at, 1.2);
		KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.3, 0.4, 0.3).speed(0.08).count(6), mid, true);
		KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.25, 0.25, 0.25).speed(0.04).count(3), mid, true);
	}

	static boolean arcHit(KitHost h, Vec3 center, double[] dir, double radius, double halfAngle, double height, KitCore.Blow blow) {
		double cos = Math.cos(halfAngle);
		boolean any = false;
		for (LivingEntity e : KitCore.within(h, center, radius, height)) {
			Vec3 at = e.position();
			double[] to = KitCore.flatDir(center, at);
			if (to[0] * dir[0] + to[1] * dir[1] < cos) continue;
			if (KitCore.land(h, e, center, blow)) { hitSparks(h, at); any = true; }
		}
		return any;
	}

	@Override
	public void enter(KitHost h, int phase) {
		Vec3 feet = h.entity().position();
		double k = bulk(h);
		Vec3 chest = KitCore.up(feet, 1.5 * k);
		KitCore.stage(h, KitCore.scoreEffect(chest, ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(feet, 7.0, 14, AIM));
		KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.8 * k, 0.6, 0.8 * k).speed(0.05).count(16), chest, true);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enragedFlag, boolean attacking) {
		frame++;
		if (frame % 6 == 0) {
			double k = bulk(h);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.5 * k, 0.3, 0.5 * k).speed(0.03).count(2),
				KitCore.up(h.entity().position(), 0.5 * k), false);
		}
		float frac = h.entity().getMaxHealth() <= 0 ? 1 : h.entity().getHealth() / h.entity().getMaxHealth();
		if (!enraged && frac <= 0.5f && frame > 1) {
			enraged = true;
			Vec3 feet = h.entity().position();
			double k = bulk(h);
			Vec3 chest = KitCore.up(feet, 1.6 * k);
			KitCore.stage(h, KitCore.scoreEffect(chest, TURN));
			KitCore.stage(h, new KitCore.Shockwave(feet, 8.0, 14, AIM));
			KitCore.puff(h, KitCore.Look.of("minecraft:small_flame").spread(0.9 * k, 0.8 * k, 0.9 * k).speed(0.05).count(18), chest, true);
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 feet = h.entity().position();
		double k = bulk(h);
		Vec3 chest = KitCore.up(feet, 1.3 * k);
		KitCore.stage(h, KitCore.scoreEffect(chest, DEATH));
		KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.8 * k, 0.8, 0.8 * k).speed(0.05).count(20), chest, true);
		KitCore.puff(h, KitCore.Look.of("minecraft:small_flame").spread(0.6 * k, 0.6, 0.6 * k).speed(0.05).count(14), chest, true);
	}

	@Override
	public void clean(KitHost h) {
		enraged = false;
		frame = 0;
		lastMove = -1;
	}

	@Override
	public KitAttack pick(KitHost h, int phase, boolean enragedFlag, float frac) {
		LivingEntity target = h.cx().target();
		if (target == null || !target.isAlive()) {
			List<ServerPlayer> fighters = h.cx().fighters(h.profile().reach);
			target = fighters.isEmpty() ? null : fighters.get(0);
			if (target != null && h.mob() != null) h.mob().setTarget(target);
		}
		if (target == null) return null;
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		lastTarget = target;
		if (phase == 0) {
			if (h.rng().unit() < 0.55) return null;
			return FearlessCharge.start(this, h, h.rng(), focus, false);
		}
		int[] idx = {0, 1, 2, 3};
		double[] w = {1.1, 1.0, 1.0, 0.95};
		if (lastMove >= 0) for (int i = 0; i < 4; i++) if (idx[i] == lastMove) w[i] *= 0.35;
		double total = 0;
		for (double x : w) total += x;
		double roll = h.rng().unit() * total;
		int choice = idx[idx.length - 1];
		for (int i = 0; i < 4; i++) {
			roll -= w[i];
			if (roll < 0) { choice = idx[i]; break; }
		}
		KitAttack a = switch (choice) {
			case 0 -> FearlessCharge.start(this, h, h.rng(), focus, true);
			case 1 -> WallBounce.start(this, h, h.rng(), focus);
			case 2 -> ZoglinTusks.start(this, h, h.rng(), focus, true);
			case 3 -> Trample.start(this, h, h.rng(), focus, true);
			default -> null;
		};
		if (a != null) lastMove = choice;
		return a;
	}

	static final class FearlessCharge implements KitAttack {
		final ZoglinKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		Vec3 from;
		double[] dir;
		double k, half, maxLen, speed, push, lift, damage, daze, len, dist;
		int left, wind, jitter, mode, subLeft, tick;
		boolean enr, wall;
		final List<Integer> hitIds = new ArrayList<>();

		private FearlessCharge(ZoglinKit kit) { this.kit = kit; }

		static FearlessCharge start(ZoglinKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			FearlessCharge a = new FearlessCharge(kit);
			a.focus = focus; a.enr = enraged; a.k = bulk(h);
			a.half = v.ranged("fearless_charge.half_width", 1.4, 0.2, 6.0) * a.k;
			a.maxLen = v.ranged("fearless_charge.length", 7.0, 1.0, 20.0) * a.k;
			a.speed = v.ranged("fearless_charge.speed", 1.6, 0.2, 8.0);
			a.push = v.ranged("fearless_charge.push", 1.2, 0.0, 10.0);
			a.lift = v.ranged("fearless_charge.lift", 0.4, 0.0,4.0);
			a.damage = v.ranged("fearless_charge.damage", 15.0, 0.0, 1000.0);
			a.daze = v.ranged("fearless_charge.daze_ticks", 60.0, 10.0, 300.0);
			a.wind = (int) v.ranged("fearless_charge.wind_up_ticks", 16.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("fearless_charge.wind_up_jitter", 5.0, 0.0, 100.0);
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, 0.2));
			a.dir = KitCore.flatDir(me, aim);
			a.voices.play(KitCore.up(me, 1.6 * a.k), CHARGE_CUE);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Vec3 me = h.entity().position();
			double height = bodyHeight(h);
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) dir = KitCore.flatDir(me, aim);
				}
				len = traceLen(h, me, dir, maxLen, half, height);
				wall = len < maxLen - 0.15;
				danger(h, lanePoints(me, dir, Math.max(0.4, len), half), locked);
				if (tick % 3 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(half * 0.4, 0.15, half * 0.4)
						.speed(0.03).count(4), KitCore.up(KitCore.ahead(me, dir, 0.5), 0.25), false);
				}
				if (left == LOCK) KitCore.sound(h.level(), "entity.zoglin.hurt", KitCore.up(me, 1.4 * k), 2.0f, 0.6f);
				if (left <= 1) {
					if (len < 0.8) { mode = 4; subLeft = 6; }
					else {
						voices.play(KitCore.up(me, 1.4 * k), CHARGE_LAUNCH);
						hitIds.clear();
						from = me; dist = 0.0; mode = 1;
					}
				} else left--;
			} else if (mode == 1) {
				double boost = enr ? 1.12 : 1.0;
				double p = Math.max(0.0, Math.min(1.0, dist / Math.max(0.1, len)));
				double sp = speed * k * boost * (1.0 + 0.2 * p);
				double travel = Math.min(sp, len - dist);
				Vec3 next = KitCore.ahead(from, dir, dist + travel);
				h.entity().teleportTo(next.x, next.y, next.z);
				h.entity().setYRot(KitCore.yawOf(dir));
				KitCore.Blow blow = new KitCore.Blow((float) damage, false).push(push, lift);
				for (LivingEntity e : KitCore.within(h, next, half, height)) {
					if (hitIds.contains(e.getId())) continue;
					Vec3 at = e.position();
					if (!KitCore.onLane(from, dir, dist + travel + 0.5, half, at)) continue;
					hitIds.add(e.getId());
					if (KitCore.land(h, e, from, blow)) hitSparks(h, at);
				}
				KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(half * 0.5, 0.3, half * 0.5)
					.speed(0.04).count(5), KitCore.up(next, 0.35), true);
				if (tick % 2 == 0) KitCore.sound(h.level(), "entity.zoglin.step", next, 2.2f, 0.75f);
				double newDist = dist + travel;
				if (newDist >= len - 1e-6) {
					if (wall) {
						KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", LOCKED_RGB), KitCore.up(next, 1.4), true);
						KitCore.stage(h, new KitCore.Shockwave(next, half + 3.0, 12, AIM));
						KitCore.Debris.burst(h, "minecraft:netherrack", KitCore.up(next, 0.5), 5, 0.5, 0.3f, h.rng());
						KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(half, 0.6, half).speed(0.08).count(16),
							KitCore.up(next, 1.2), true);
						voices.play(KitCore.up(next, 1.0), CHARGE_CRASH);
						mode = 2; subLeft = Math.max(10, (int) daze);
					} else { mode = 3; subLeft = 12; }
				} else dist = newDist;
			} else if (mode == 2) {
				if (subLeft % 5 == 0) {
					Vec3 at = KitCore.up(me, 1.6 * k);
					KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.6, 0.4, 0.6).speed(0.04).count(4), at, false);
					KitCore.draw(h, KitCore.Look.of("minecraft:crit"), KitCore.ring(at, 0.9 * k, 8, subLeft * 0.4), false);
				}
				if (subLeft <= 1) { voices.tick(h.level()); return true; }
				subLeft--;
			} else if (mode == 3) {
				if (subLeft % 3 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.5, 0.2, 0.5).speed(0.03).count(3),
						KitCore.up(me, 0.3), false);
				}
				if (subLeft <= 1) { voices.tick(h.level()); return true; }
				subLeft--;
			} else {
				if (subLeft <= 1) { voices.tick(h.level()); return true; }
				subLeft--;
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class WallBounce implements KitAttack {
		final ZoglinKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		static final class Seg { Vec3 from; double[] dir; double len; }
		LivingEntity focus;
		List<Seg> segs = new ArrayList<>();
		double k, half, maxLeg, speed, push, lift, damage, stumble, along;
		int left, wind, jitter, mode, segIdx, subLeft, tick;
		Vec3 pos;
		final List<Integer> hitIds = new ArrayList<>();

		private WallBounce(ZoglinKit kit) { this.kit = kit; }

		static WallBounce start(ZoglinKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			WallBounce a = new WallBounce(kit);
			a.focus = focus; a.k = bulk(h);
			a.half = v.ranged("wall_bounce.half_width", 1.3, 0.2, 6.0) * a.k;
			a.maxLeg = v.ranged("wall_bounce.length", 6.0, 1.0, 20.0) * a.k;
			a.speed = v.ranged("wall_bounce.speed", 1.5, 0.2, 8.0);
			a.push = v.ranged("wall_bounce.push", 1.0, 0.0, 10.0);
			a.lift = v.ranged("wall_bounce.lift", 0.35, 0.0, 4.0);
			a.damage = v.ranged("wall_bounce.damage", 14.0, 0.0, 1000.0);
			a.stumble = v.ranged("wall_bounce.stumble_ticks", 26.0, 5.0, 200.0);
			a.wind = (int) v.ranged("wall_bounce.wind_up_ticks", 18.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("wall_bounce.wind_up_jitter", 5.0, 0.0, 100.0);
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, 0.2));
			a.segs = plan(h, me, aim, a.settings(h));
			a.voices.play(KitCore.up(me, 1.6 * a.k), BOUNCE_CUE);
			return a;
		}

		Values settings(KitHost h) { return h.values(); }

		static List<Seg> plan(KitHost h, Vec3 me, Vec3 aim, Values v) {
			double k = bulk(h);
			double half = v.ranged("wall_bounce.half_width", 1.3, 0.2, 6.0) * k;
			double maxLeg = v.ranged("wall_bounce.length", 6.0, 1.0, 20.0) * k;
			double height = bodyHeight(h);
			double[] dir0 = KitCore.flatDir(me, aim);
			double len1 = traceLen(h, me, dir0, maxLeg, half, height);
			List<Seg> out = new ArrayList<>();
			Seg s1 = new Seg(); s1.from = me; s1.dir = dir0; s1.len = Math.max(0.4, len1); out.add(s1);
			if (len1 < maxLeg - 0.15 && len1 > 0.6) {
				Vec3 wallPt = KitCore.ahead(me, dir0, len1);
				AABB bx = new AABB(wallPt.x + dir0[0] * 0.45 - half, me.y + 0.15, me.z - half,
					wallPt.x + dir0[0] * 0.45 + half, me.y + height, me.z + half);
				AABB bz = new AABB(me.x - half, me.y + 0.15, wallPt.z + dir0[1] * 0.45 - half,
					me.x + half, me.y + height, wallPt.z + dir0[1] * 0.45 + half);
				boolean bxSolid = BossUtil.hasCollisions(h.level(), bx);
				boolean bzSolid = BossUtil.hasCollisions(h.level(), bz);
				double[] dir2;
				if (bxSolid && !bzSolid) dir2 = new double[] {-dir0[0], dir0[1]};
				else if (!bxSolid && bzSolid) dir2 = new double[] {dir0[0], -dir0[1]};
				else dir2 = new double[] {-dir0[0], -dir0[1]};
				Vec3 start = KitCore.ahead(wallPt, dir2, 0.25);
				double len2 = traceLen(h, start, dir2, maxLeg, half, height);
				Seg s2 = new Seg(); s2.from = start; s2.dir = dir2; s2.len = Math.max(0.4, len2); out.add(s2);
			}
			return out;
		}

		void drawPath(KitHost h, List<Seg> path, boolean locked) {
			List<Vec3> pts = new ArrayList<>();
			double hw = v(h).ranged("wall_bounce.half_width", 1.3, 0.2, 6.0) * k;
			for (int i = 0; i < path.size(); i++) {
				Seg s = path.get(i);
				pts.addAll(lanePoints(s.from, s.dir, s.len, hw));
				if (i > 0) pts.addAll(KitCore.ring(KitCore.up(s.from, 0.12), 0.8 * k, 12, 0.0));
			}
			danger(h, pts, locked);
		}

		Values v(KitHost h) { return h.values(); }

		void sweep(KitHost h, Seg s, Vec3 next, double hw, double height, KitCore.Blow blow) {
			for (LivingEntity e : KitCore.within(h, next, hw, height)) {
				if (hitIds.contains(e.getId())) continue;
				Vec3 at = e.position();
				if (!KitCore.onLane(s.from, s.dir, s.len, hw, at)) continue;
				hitIds.add(e.getId());
				if (KitCore.land(h, e, s.from, blow)) hitSparks(h, at);
			}
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Vec3 me = h.entity().position();
			double hw = v(h).ranged("wall_bounce.half_width", 1.3, 0.2, 6.0) * k;
			double height = bodyHeight(h);
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) segs = plan(h, me, aim, v(h));
				}
				drawPath(h, segs, locked);
				if (left == LOCK) KitCore.sound(h.level(), "entity.zoglin.hurt", KitCore.up(me, 1.4 * k), 2.0f, 0.6f);
				if (left <= 1) {
					pos = segs.isEmpty() ? me : segs.get(0).from;
					voices.play(KitCore.up(me, 1.4 * k), BOUNCE_LAUNCH);
					hitIds.clear();
					segIdx = 0; along = 0.0; mode = 1;
				} else left--;
			} else if (mode == 1) {
				List<Seg> path = segs;
				double remaining = Math.max(0.4, speed * k);
				KitCore.Blow blow = new KitCore.Blow((float) damage, false).push(push, lift);
				boolean finished = path.isEmpty();
				int seg = segIdx;
				double al = along;
				Vec3 p = pos;
				while (remaining > 0 && seg < path.size()) {
					Seg s = path.get(seg);
					double room = Math.max(0.0, s.len - al);
					double take = Math.min(remaining, room);
					Vec3 next = KitCore.ahead(s.from, s.dir, Math.min(s.len, al + take));
					sweep(h, s, next, hw, height, blow);
					al += take;
					remaining -= take;
					p = next;
					if (al >= s.len - 1e-6) {
						seg++;
						al = 0.0;
						if (seg < path.size()) {
							KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", LOCKED_RGB), KitCore.up(p, 1.2), true);
							KitCore.stage(h, new KitCore.Shockwave(p, hw + 2.5, 10, AIM));
							KitCore.Debris.burst(h, "minecraft:netherrack", KitCore.up(p, 0.5), 3, 0.4, 0.25f, h.rng());
							KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(hw * 0.7, 0.5, hw * 0.7)
								.speed(0.06).count(10), KitCore.up(p, 1.0), true);
							voices.play(KitCore.up(p, 0.8), BOUNCE_CAROM);
						} else finished = true;
					}
				}
				segIdx = seg; along = al; pos = p;
				float yaw = 0f;
				if (!path.isEmpty()) {
					int idx = Math.min(seg, path.size() - 1);
					yaw = KitCore.yawOf(path.get(idx).dir);
				}
				h.entity().teleportTo(p.x, p.y, p.z);
				h.entity().setYRot(yaw);
				if (tick % 2 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(hw * 0.5, 0.3, hw * 0.5)
						.speed(0.04).count(4), KitCore.up(p, 0.35), true);
					KitCore.sound(h.level(), "entity.zoglin.step", p, 2.2f, 0.75f);
				}
				if (finished) { mode = 2; subLeft = Math.max(5, (int) stumble); }
			} else if (mode == 2) {
				if (subLeft % 4 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:smoke").spread(0.6, 0.3, 0.6).speed(0.02).count(3),
						KitCore.up(me, 0.4), false);
					KitCore.draw(h, KitCore.Look.of("minecraft:crit"), KitCore.ring(KitCore.up(me, 1.6 * k), 0.8 * k, 8, subLeft * 0.4), false);
				}
				if (subLeft <= 1) { voices.tick(h.level()); return true; }
				subLeft--;
			} else {
				if (subLeft <= 1) { voices.tick(h.level()); return true; }
				subLeft--;
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class ZoglinTusks implements KitAttack {
		final ZoglinKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double[] dir;
		double k, radius, damage, push, lift;
		int wind, jitter, left, mode, leaveLeft, beat, tick;
		boolean enr;

		private ZoglinTusks(ZoglinKit kit) { this.kit = kit; }

		static ZoglinTusks start(ZoglinKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			ZoglinTusks a = new ZoglinTusks(kit);
			a.focus = focus; a.enr = enraged; a.k = bulk(h);
			a.damage = v.ranged("tusks.damage", 13.0, 0.0, 500.0);
			a.push = v.ranged("tusks.push", 0.8, 0.0, 10.0);
			a.lift = v.ranged("tusks.lift", 0.3, 0.0, 4.0);
			a.radius = v.ranged("tusks.radius", 2.0, 0.4, 8.0) * a.k;
			a.wind = (int) v.ranged("tusks.wind_up_ticks", 8.0, 3.0, 100.0);
			a.jitter = (int) v.ranged("tusks.wind_up_jitter", 3.0, 0.0, 50.0);
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, 0.2));
			a.dir = KitCore.flatDir(me, aim);
			a.voices.play(KitCore.up(me, 1.3 * a.k), TUSKS_CUE);
			return a;
		}

		void cut(KitHost h, Vec3 me, double[] dir) {
			KitCore.Blow blow = new KitCore.Blow((float) damage, false).push(push, lift);
			arcHit(h, me, dir, radius, 1.0, 2.4 * k, blow);
			KitCore.stage(h, new KitCore.Slash(KitCore.up(me, 0.8 * k), radius * 0.92, dir, 1.9, 5, AIM, 2));
			KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(radius * 0.4, 0.3, radius * 0.4).speed(0.06).count(7),
				KitCore.up(me, 0.7 * k), true);
			voices.play(KitCore.up(me, 1.3 * k), TUSKS_SWIPE);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Vec3 me = h.entity().position();
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) dir = KitCore.flatDir(me, aim);
				}
				danger(h, arcPoints(me, dir, radius, 1.0), locked);
				if (left <= 1) {
					cut(h, me, dir);
					beat++;
					double chance = enr ? 0.45 : 0.3;
					if (beat == 1 && h.rng().unit() < chance) { left = 7; }
					else { mode = 1; leaveLeft = 6; }
				} else left--;
			} else {
				if (leaveLeft <= 1) { voices.tick(h.level()); return true; }
				leaveLeft--;
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class Trample implements KitAttack {
		final ZoglinKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double k, damage, edge, push, lift, radius, stepDist;
		int left, gap, pulses, wind, pulse, mode, settle, tick;
		boolean enr;

		private Trample(ZoglinKit kit) { this.kit = kit; }

		static Trample start(ZoglinKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			h.entity().position();
			if (KitCore.aimAt(h, focus, REACH) == null) return null;
			Trample a = new Trample(kit);
			a.focus = focus; a.enr = enraged; a.k = bulk(h);
			a.damage = v.ranged("trample.damage", 13.0, 0.0, 500.0);
			a.edge = v.ranged("trample.edge_share", 0.5, 0.0, 1.0);
			a.push = v.ranged("trample.push", 0.8, 0.0, 10.0);
			a.lift = v.ranged("trample.lift", 0.3, 0.0, 4.0);
			a.radius = v.ranged("trample.radius", 2.1, 0.4, 8.0) * a.k;
			a.pulses = (int) v.ranged("trample.pulses", 3.0, 1.0, 6.0);
			a.wind = (int) v.ranged("trample.wind_up_ticks", 12.0, 4.0, 100.0);
			a.gap = (int) v.ranged("trample.gap_ticks", 8.0, 3.0, 60.0);
			a.stepDist = v.ranged("trample.step", 1.2, 0.2, 4.0);
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, 4, 0.2));
			a.voices.play(h.entity().position(), TRAMPLE_CUE);
			return a;
		}

		void slam(KitHost h, Vec3 me, Rng rng) {
			KitCore.Blow blow = new KitCore.Blow((float) damage, false).push(push, lift);
			KitCore.disc(h, me, radius, 2.6 * k, blow, (float) edge);
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xFFE2C4), KitCore.up(me, 0.5), true);
			KitCore.stage(h, new KitCore.Shockwave(me, radius + 2.0, 10, AIM));
			KitCore.Debris.burst(h, "minecraft:netherrack", me, 3, 0.4, 0.25f, rng);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(radius * 0.45, 0.3, radius * 0.45)
				.speed(0.05).count(10), KitCore.up(me, 0.35), true);
		}

		void stepToward(KitHost h, Vec3 me) {
			Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
			if (aim == null) return;
			double[] dir = KitCore.flatDir(me, aim);
			Vec3 at = KitCore.ahead(me, dir, stepDist * k);
			Vec3 g = BossUtil.groundBelow(h.level(), new Vec3(at.x, me.y + 1.5, at.z), 3.0, 6.0);
			if (g == null) g = new Vec3(at.x, me.y, at.z);
			h.entity().teleportTo(g.x, g.y, g.z);
			h.entity().setYRot(KitCore.yawOf(dir));
			KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.4, 0.2, 0.4).speed(0.03).count(4),
				KitCore.up(g, 0.3), true);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Vec3 me = h.entity().position();
			int total = Math.max(1, pulses) + (enr ? 1 : 0);
			if (mode == 0) {
				boolean locked = left <= LOCK;
				danger(h, discPoints(me, radius), locked);
				if (left == LOCK) KitCore.sound(h.level(), "entity.zoglin.hurt", KitCore.up(me, 1.2 * k), 1.8f, 0.7f);
				if (left <= 1) {
					slam(h, me, h.rng());
					voices.play(KitCore.up(me, 0.6), TRAMPLE_SLAM);
					int next = pulse + 1;
					if (next < total) {
						stepToward(h, me);
						int g = gap + (tick % 3);
						left = Math.max(3, g);
						pulse = next;
					} else { mode = 1; settle = 12; }
				} else left--;
			} else {
				if (settle % 4 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:smoke").spread(0.5, 0.25, 0.5).speed(0.02).count(3),
						KitCore.up(me, 0.35), false);
				}
				if (settle <= 1) { voices.tick(h.level()); return true; }
				settle--;
			}
			voices.tick(h.level());
			return false;
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.zoglinPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.zoglinRite();
	}
}
