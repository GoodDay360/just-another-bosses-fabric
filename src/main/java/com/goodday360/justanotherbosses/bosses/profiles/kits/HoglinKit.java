package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Crimson Hoglin (rust/src/bosses/hoglin): Herd Momentum, herd growths, four moves. */
public final class HoglinKit implements Kit {
	static final double REACH = 40.0;
	static final int AIM_RGB = 0xA61E4D;
	static final int LOCKED_RGB = 0xFFE0E8;
	static final int GLOW = 0xA61E4D;
	static final int HOT_GLOW = 0xFF5A00;
	static final int LOCK = 8;
	static final KitCore.Look AIM = KitCore.Look.dust(AIM_RGB, 1.4f);
	static final KitCore.Look LOCKED = KitCore.Look.dust(LOCKED_RGB, 1.7f);
	static final KitCore.Blast DUST_BLAST = new KitCore.Blast(3.5f, "minecraft:explosion", "minecraft:entity.hoglin.hurt",
		new Object[] {"minecraft:large_smoke", 3}, new Object[] {"minecraft:poof", 2});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.hoglin.ambient", 0.5f, 4.0f),
		KitCore.hit(0, "entity.hoglin.angry", 0.55f, 3.5f),
		KitCore.roll(3, "entity.hoglin.step", 0.55f, 3.0f, 3, 4, 0.05f),
		KitCore.hit(12, "item.goat_horn.sound.5", 0.5f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.hoglin.hurt", 0.5f, 4.0f),
		KitCore.roll(0, "entity.hoglin.angry", 0.5f, 3.5f, 4, 7, 0.05f),
		KitCore.roll(4, "entity.hoglin.step", 0.5f, 3.0f, 6, 4, 0.04f),
		KitCore.hit(38, "item.goat_horn.sound.5", 0.5f, 4.5f),
		KitCore.hit(40, "entity.ravager.roar", 0.55f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.hoglin.death", 0.5f, 4.0f),
		KitCore.hit(0, "entity.ravager.death", 0.5f, 3.5f),
		KitCore.roll(4, "block.crimson_stem.break", 0.55f, 2.5f, 4, 4, -0.04f),
		KitCore.hit(18, "item.goat_horn.sound.5", 0.5f, 3.5f));

	static final KitCore.Note[] SHOVE_CUE = KitCore.score(
		KitCore.hit(0, "entity.hoglin.angry", 0.55f, 3.5f),
		KitCore.hit(0, "entity.hoglin.attack", 0.65f, 3.0f),
		KitCore.roll(2, "entity.hoglin.step", 0.6f, 2.5f, 2, 4, 0.05f));
	static final KitCore.Note[] SHOVE_SWEEP = KitCore.score(
		KitCore.hit(0, "entity.hoglin.attack", 0.6f, 3.5f),
		KitCore.hit(0, "entity.player.attack.sweep", 0.55f, 3.0f),
		KitCore.hit(1, "entity.ravager.attack", 0.65f, 2.5f));
	static final KitCore.Note[] RUN_CUE = KitCore.score(
		KitCore.hit(0, "entity.hoglin.angry", 0.5f, 4.0f),
		KitCore.roll(2, "entity.hoglin.step", 0.55f, 3.0f, 4, 4, 0.05f),
		KitCore.hit(12, "item.goat_horn.sound.5", 0.5f, 4.0f),
		KitCore.hit(20, "entity.hoglin.attack", 0.6f, 3.5f));
	static final KitCore.Note[] RUN_LAUNCH = KitCore.score(
		KitCore.hit(0, "entity.hoglin.hurt", 0.55f, 4.0f),
		KitCore.hit(0, "entity.ravager.roar", 0.6f, 3.5f),
		KitCore.roll(1, "entity.hoglin.step", 0.5f, 3.5f, 4, 2, 0.05f));
	static final KitCore.Note[] RUN_CRASH = KitCore.score(
		KitCore.hit(0, "entity.generic.explode", 0.55f, 4.0f),
		KitCore.hit(0, "item.mace.smash_ground_heavy", 0.55f, 4.0f),
		KitCore.roll(2, "block.wood.break", 0.55f, 3.0f, 3, 3, -0.05f));
	static final KitCore.Note[] GORE_CUE = KitCore.score(
		KitCore.hit(0, "entity.hoglin.angry", 0.6f, 3.5f),
		KitCore.hit(0, "entity.hoglin.attack", 0.7f, 3.0f),
		KitCore.roll(2, "entity.hoglin.step", 0.65f, 2.5f, 2, 4, 0.05f));
	static final KitCore.Note[] GORE_THRUST = KitCore.score(
		KitCore.hit(0, "entity.hoglin.attack", 0.55f, 3.5f),
		KitCore.hit(0, "entity.ravager.attack", 0.6f, 3.0f),
		KitCore.hit(1, "item.trident.hit_ground", 0.55f, 2.5f));
	static final KitCore.Note[] TOSS_CUE = KitCore.score(
		KitCore.hit(0, "entity.hoglin.angry", 0.55f, 3.5f),
		KitCore.hit(0, "entity.hoglin.ambient", 0.6f, 3.0f),
		KitCore.roll(4, "entity.hoglin.step", 0.6f, 2.5f, 2, 5, 0.05f));
	static final KitCore.Note[] TOSS_FLING = KitCore.score(
		KitCore.hit(0, "entity.hoglin.attack", 0.6f, 3.5f),
		KitCore.hit(0, "entity.player.attack.knockback", 0.65f, 3.0f),
		KitCore.hit(1, "item.trident.riptide_1", 0.7f, 2.5f));

	private final List<KitCore.Prop> pieces = new ArrayList<>();
	private double spin, spread = 1.0;
	private boolean hot, started;
	private int tick;
	private KitCore.Playing turnSound;
	private LivingEntity lastTarget;
	private int lastAbility = -1;

	@Override
	public boolean handlesEnrage() {
		return true;
	}

	@Override
	public int enrageTicks(KitHost h) {
		return 56;
	}

	static double bulk(KitHost h) {
		return Math.max(0.6, Math.min(4.0, h.entity().getBbHeight() / 1.95));
	}

	static double bodyHeight(KitHost h) {
		return h.entity().getBbHeight();
	}

	static List<Vec3> arcPoints(Vec3 center, double[] dir, double radius, double halfAngle) {
		Vec3 ground = KitCore.up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(KitCore.wedge(ground, dir, radius, halfAngle * 2.0, 26));
		pts.addAll(KitCore.arc(ground, radius * 0.58, dir, halfAngle * 2.0, 10));
		return pts;
	}

	static List<Vec3> lanePoints(Vec3 center, double[] dir, double length, double half) {
		Vec3 from = KitCore.up(center, 0.12);
		double hw = Math.max(half, 0.25);
		List<Vec3> pts = new ArrayList<>(KitCore.strip(from, dir, length, hw, 12, 3));
		Vec3 mid = KitCore.ahead(from, dir, length * 0.5);
		Vec3 side = new Vec3(-dir[1] * hw, 0.0, dir[0] * hw);
		pts.addAll(KitCore.line(mid.add(side), mid.subtract(side), 5));
		return pts;
	}

	static double traceLen(KitHost h, Vec3 from, double[] dir, double maxLen, double half, double height) {
		double step = 0.45;
		double travelled = 0.0;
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

	static void drawDanger(KitHost h, List<Vec3> points, boolean locked) {
		KitCore.draw(h, locked ? LOCKED : AIM, points, true);
	}

	static void hitSparks(KitHost h, Vec3 at) {
		Vec3 mid = KitCore.up(at, 1.2);
		KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.3, 0.4, 0.3).speed(0.08).count(6), mid, true);
		KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.25, 0.25, 0.25).speed(0.04).count(3), mid, true);
	}

	static void hitLane(KitHost h, Vec3 from, double[] dir, double length, double half, double height,
			KitCore.Blow blow) {
		Vec3 mid = KitCore.ahead(from, dir, length / 2.0);
		for (LivingEntity e : KitCore.within(h, mid, length / 2.0 + half, height)) {
			Vec3 at = e.position();
			if (!KitCore.onLane(from, dir, length, half, at)) continue;
			if (at.y < from.y - 1.0 || at.y > from.y + height) continue;
			if (KitCore.land(h, e, from, blow)) hitSparks(h, at);
		}
	}

	static void hitArc(KitHost h, Vec3 center, double[] dir, double radius, double halfAngle, double height,
			KitCore.Blow blow) {
		double cos = Math.cos(halfAngle);
		for (LivingEntity e : KitCore.within(h, center, radius, height)) {
			double[] to = KitCore.flatDir(center, e.position());
			if (to[0] * dir[0] + to[1] * dir[1] < cos) continue;
			if (KitCore.land(h, e, center, blow)) hitSparks(h, e.position());
		}
	}

	// ---- Presence ----
	private void ensure(KitHost h) {
		started = true;
		if (!pieces.isEmpty() || tick % 20 != 0) return;
		Vec3 feet = h.entity().position();
		double k = bulk(h);
		for (int i = 0; i < 4; i++) {
			KitCore.Pose pose = KitCore.Pose.sized((float) (0.95 * k))
				.turned(KitCore.quat(0.2f, 1.0f, 0.1f, i * 0.8f));
			int glow = hot ? HOT_GLOW : GLOW;
			KitCore.Prop p = KitCore.spawnItem(h, "minecraft:crimson_fungus", KitCore.up(feet, 1.6 * k), 0f, 0f,
				pose, KitCore.Style.glowing(glow).glide(2));
			if (p != null) pieces.add(p);
		}
		spread = 1.0;
	}

	private void place(KitHost h, double radius, double lift) {
		Vec3 feet = h.entity().position();
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(tick * 0.16 + i * 1.3) * 0.07;
			pieces.get(i).glide(h, new Vec3(feet.x + radius * Math.cos(a), feet.y + lift + bob,
				feet.z + radius * Math.sin(a)));
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		ensure(h);
		Vec3 feet = h.entity().position();
		double k = bulk(h);
		Vec3 chest = KitCore.up(feet, 1.4 * k);
		KitCore.stage(h, KitCore.scoreEffect(chest, ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(feet, 7.0, 14, KitCore.Look.dust(AIM_RGB, 1.4f)));
		KitCore.stage(h, new KitCore.Column(feet, 6.0, 0.8 * k, 8, 10,
			KitCore.Look.of("minecraft:large_smoke").spread(0.2, 0.3, 0.2)));
		KitCore.blast(h, chest, DUST_BLAST);
		KitCore.Debris.burst(h, "minecraft:crimson_stem", feet, 6, 0.5, 0.35f, h.rng());
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		ensure(h);
		tick++;
		double size = Math.max(0.5, KitCore.scaleFor(h, "hoglin", "phase_" + (phase + 1), 3.0));
		spin += enraged ? 0.22 : 0.1;
		if (tick % 2 == 0) place(h, (enraged ? 1.9 : 1.6) * size, 1.6 * size);
		if (tick % 4 == 0) {
			Vec3 feet = h.entity().position();
			Vec3 body = KitCore.up(feet, 0.6 * size);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.5 * size, 0.3, 0.5 * size)
				.speed(0.03).count(2), body, false);
			KitCore.puff(h, KitCore.Look.dust(enraged ? HOT_GLOW : GLOW, 1.1f).spread(0.8, 0.5, 0.8).count(2),
				body, false);
		}
	}

	@Override
	public void enrageTick(KitHost h, int t, int total) {
		ensure(h);
		Vec3 feet = h.entity().position();
		double k = bulk(h);
		Vec3 chest = KitCore.up(feet, 1.4 * k);
		if (t == 0) {
			turnSound = new KitCore.Playing(TURN);
			KitCore.stage(h, new KitCore.Vortex(chest, 7.0, 3.5, 40, 6, true,
				KitCore.Look.of("minecraft:large_smoke")));
		}
		if (turnSound != null && !turnSound.tick(h.level(), chest)) turnSound = null;
		spin += 0.3;
		tick++;
		if (t < 40) spread = 1.0 + 2.5 * KitCore.easeOut(t / 28.0);
		else spread = 1.0 + 2.5 * (1.0 - KitCore.easeIn((t - 40) / 8.0));
		if (t % 2 == 0) place(h, 0.9 * spread * k, 1.4 + 0.3 * (spread - 1.0));
		if (t % 3 == 0) {
			KitCore.puff(h, KitCore.Look.dust(0xB3243A, 1.4f).spread(0.9 * spread, 0.7, 0.9 * spread)
				.speed(0.03).count(8), KitCore.up(feet, 1.2), true);
		}
		if (t == 40 && !hot) {
			hot = true;
			for (KitCore.Prop p : pieces) p.setBlock(h, "minecraft:shroomlight");
		}
		if (t == 42) {
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xFFE0E8), KitCore.up(feet, 1.5), true);
			KitCore.blast(h, KitCore.up(feet, 1.2), new KitCore.Blast(5.0f, "minecraft:explosion_emitter",
				"minecraft:entity.hoglin.hurt", new Object[] {"minecraft:large_smoke", 3},
				new Object[] {"minecraft:poof", 2}));
			KitCore.stage(h, new KitCore.Shockwave(feet, 11.0, 16, KitCore.Look.dust(AIM_RGB, 1.4f)));
			KitCore.stage(h, new KitCore.Column(feet, 11.0, 0.9, 6, 14,
				KitCore.Look.of("minecraft:large_smoke").spread(0.2, 0.4, 0.2)));
			KitCore.Debris.burst(h, "minecraft:crimson_stem", feet, 8, 0.65, 0.4f, h.rng());
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 feet = h.entity().position();
		if (feet == null) {
			KitCore.Prop.removeAll(h, pieces);
			return;
		}
		double k = bulk(h);
		Vec3 chest = KitCore.up(feet, 1.2 * k);
		for (KitCore.Prop p : new ArrayList<>(pieces)) {
			Vec3 at = p.position(h);
			if (at != null) {
				Vec3 v = new Vec3(h.rng().range(-0.15, 0.15), 0.22, h.rng().range(-0.15, 0.15));
				KitCore.Debris.fling(h, "minecraft:crimson_stem", at, v, feet.y, 0.3f, h.rng());
			}
			p.remove(h);
		}
		pieces.clear();
		KitCore.stage(h, KitCore.scoreEffect(chest, DEATH));
		KitCore.stage(h, new KitCore.Column(feet, 13.0, 0.7, 24, 34,
			KitCore.Look.of("minecraft:campfire_signal_smoke").spread(0.2, 0.4, 0.2).speed(0.02)));
		KitCore.blast(h, chest, DUST_BLAST);
		KitCore.Debris.burst(h, "minecraft:crimson_stem", feet, 10, 0.7, 0.4f, h.rng());
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, pieces);
		turnSound = null;
	}

	@Override
	public KitAttack pick(KitHost h, int phase, boolean lowFlag, float frac) {
		LivingEntity target = h.cx().target();
		if (target == null || !target.isAlive()) {
			List<ServerPlayer> fighters = h.cx().fighters(h.profile().reach);
			target = fighters.isEmpty() ? null : fighters.get(0);
			if (target != null && h.mob() != null) h.mob().setTarget(target);
		}
		if (target == null && h.cx().fighters(h.profile().reach).isEmpty()) return null;
		List<Integer> pool = new ArrayList<>();
		if (phase == 0 && h.profile().phase1Pool.length > 0) {
			for (int i : h.profile().phase1Pool) pool.add(i);
		} else if (phase == 0 && frac > 0.5f && h.profile().halfPool.length > 0) {
			for (int i : h.profile().halfPool) pool.add(i);
		} else {
			for (int i = 0; i < 4; i++) pool.add(i);
		}
		double total = 0;
		double[] weights = new double[pool.size()];
		for (int i = 0; i < pool.size(); i++) {
			double w = pool.get(i) == lastAbility && pool.size() > 1 ? 0.35 : 1.0;
			weights[i] = w;
			total += w;
		}
		double roll = h.rng().unit() * total;
		int index = pool.get(pool.size() - 1);
		for (int i = 0; i < pool.size(); i++) {
			roll -= weights[i];
			if (roll < 0) {
				index = pool.get(i);
				break;
			}
		}
		boolean enraged = h.enraged();
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		KitAttack attack = switch (index) {
			case 0 -> TusksShove.start(this, h, h.rng(), focus, enraged);
			case 1 -> StampedeRun.start(this, h, h.rng(), focus, enraged);
			case 2 -> Gore.start(this, h, h.rng(), focus);
			case 3 -> Toss.start(this, h, h.rng(), focus);
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastAbility = index;
		return attack;
	}

	static final class TusksShove implements KitAttack {
		static final double ARC_HALF = 1.2;
		final HoglinKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double k, radius, push, lift;
		float damage;
		int wind, jitter, beat, mode; // 0 wind,1 leave,2 done
		int left, subLeft;
		double[] dir;
		boolean enraged;

		private TusksShove(HoglinKit kit) {
			this.kit = kit;
		}

		static TusksShove start(HoglinKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			TusksShove a = new TusksShove(kit);
			a.damage = (float) v.ranged("tusks_shove.damage", 10.0, 0.0, 500.0);
			a.push = v.ranged("tusks_shove.push", 2.2, 0.0, 10.0);
			a.lift = v.ranged("tusks_shove.lift", 0.4, 0.0, 4.0);
			a.radius = v.ranged("tusks_shove.radius", 2.4, 0.5, 8.0);
			a.wind = (int) v.ranged("tusks_shove.wind_up_ticks", 10.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("tusks_shove.wind_up_jitter", 5.0, 0.0, 100.0);
			a.k = bulk(h);
			a.focus = focus;
			a.enraged = enraged;
			int wind = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, 0.2));
			a.left = wind;
			a.dir = KitCore.flatDir(me, aim);
			a.voices.play(KitCore.up(me, 1.4 * a.k), SHOVE_CUE);
			return a;
		}

		void cut(KitHost h, Vec3 me, double[] dir) {
			double r = radius * k;
			KitCore.Blow blow = new KitCore.Blow(damage, false).push(push, lift);
			hitArc(h, me, dir, r, ARC_HALF, 2.6 * k, blow);
			Vec3 from = KitCore.ahead(me, dir, r * 0.5);
			Vec3 side = new Vec3(-dir[1] * r * 0.5, 0.0, dir[0] * r * 0.5);
			List<Vec3> trail = KitCore.arc(KitCore.up(from, 0.9 * k), r * 0.55, dir, 2.0, 10);
			KitCore.draw(h, KitCore.Look.of("minecraft:crit").spread(0.2, 0.2, 0.2).count(2), trail, true);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(r * 0.5, 0.2, r * 0.5)
				.speed(0.05).count(6), KitCore.up(from.add(side), 0.3), true);
			voices.play(KitCore.up(me, 1.4 * k), SHOVE_SWEEP);
		}

		@Override
		public boolean tick(KitHost h) {
			Vec3 me = h.entity().position();
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) dir = KitCore.flatDir(me, aim);
				}
				double r = radius * k;
				drawDanger(h, arcPoints(me, dir, r, ARC_HALF), locked);
				if (left == LOCK) {
					KitCore.sound(h.level(), "minecraft:entity.hoglin.hurt", KitCore.up(me, 1.2 * k), 1.8f, 0.8f);
				}
				if (left <= 1) {
					cut(h, me, dir);
					beat++;
					double chance = enraged ? 0.4 : 0.3;
					if (beat == 1 && h.rng().unit() < chance) {
						left = 7 + (int) (h.rng().unit() * 3.0);
						mode = 0;
					} else {
						mode = 1;
						subLeft = 6;
					}
				} else left--;
			} else if (mode == 1) {
				if (subLeft <= 1) mode = 2;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 2;
		}
	}

	static final class StampedeRun implements KitAttack {
		final HoglinKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		final List<Integer> hitIds = new ArrayList<>();
		LivingEntity focus;
		double k, push, lift, turnDeg, length, half, speedStart, speedEnd;
		float damage;
		int wind, jitter, daze, tick, mode; // 0 wind,1 run,2 daze,3 skid,4 leave,5 done
		int left, subLeft;
		double[] dir;
		Vec3 from;
		double dist, len;
		boolean wall, enraged;

		private StampedeRun(HoglinKit kit) {
			this.kit = kit;
		}

		static StampedeRun start(HoglinKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			StampedeRun a = new StampedeRun(kit);
			a.damage = (float) v.ranged("stampede_run.damage", 15.0, 0.0, 1000.0);
			a.push = v.ranged("stampede_run.push", 1.2, 0.0, 10.0);
			a.lift = v.ranged("stampede_run.lift", 0.4, 0.0, 4.0);
			a.wind = (int) v.ranged("stampede_run.wind_up_ticks", 21.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("stampede_run.wind_up_jitter", 6.0, 0.0, 100.0);
			a.turnDeg = v.ranged("stampede_run.turn_degrees_per_tick", 4.5, 0.2, 30.0);
			a.length = v.ranged("stampede_run.length", 8.5, 2.0, 20.0);
			a.half = v.ranged("stampede_run.half_width", 1.4, 0.2, 6.0);
			a.speedStart = v.ranged("stampede_run.speed_start", 0.55, 0.1, 4.0);
			a.speedEnd = v.ranged("stampede_run.speed_end", 1.15, 0.2, 6.0);
			a.daze = (int) v.ranged("stampede_run.daze_ticks", 55.0, 10.0, 300.0);
			a.k = bulk(h);
			a.focus = focus;
			a.enraged = enraged;
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, 0.2));
			a.dir = KitCore.flatDir(me, aim);
			a.voices.play(KitCore.up(me, 1.6 * a.k), RUN_CUE);
			return a;
		}

		static double[] turnToward(double[] dir, double[] desired, double maxRad) {
			double cross = dir[0] * desired[1] - dir[1] * desired[0];
			double dot = dir[0] * desired[0] + dir[1] * desired[1];
			double angle = Math.atan2(cross, dot);
			return KitCore.turn(dir, Math.max(-maxRad, Math.min(maxRad, angle)));
		}

		void draw(KitHost h, Vec3 me, double[] dir, double len, boolean locked) {
			double hw = half * k;
			List<Vec3> pts = new ArrayList<>(lanePoints(me, dir, Math.max(0.4, len), hw));
			double[] side = {-dir[1], dir[0]};
			for (double t : new double[] {0.34, 0.67, 0.95}) {
				Vec3 at = KitCore.ahead(KitCore.up(me, 0.12), dir, len * t);
				double w = hw * 0.5;
				pts.add(new Vec3(at.x + side[0] * w, at.y, at.z + side[1] * w));
				pts.add(new Vec3(at.x - side[0] * w, at.y, at.z - side[1] * w));
			}
			drawDanger(h, pts, locked);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Vec3 me = h.entity().position();
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) dir = turnToward(dir, KitCore.flatDir(me, aim), Math.toRadians(turnDeg));
				}
				double hw = half * k;
				double maxLen = length * k;
				double height = bodyHeight(h);
				double traced = traceLen(h, me, dir, maxLen, hw, height);
				boolean wallHit = traced < maxLen - 0.15;
				draw(h, me, dir, traced, locked);
				if (tick % 3 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(hw * 0.4, 0.15, hw * 0.4)
						.speed(0.03).count(4), KitCore.up(KitCore.ahead(me, dir, 0.5), 0.25), false);
				}
				if (left == LOCK) {
					KitCore.sound(h.level(), "minecraft:entity.hoglin.hurt", KitCore.up(me, 1.2 * k), 2.2f, 0.6f);
				}
				if (left <= 1) {
					if (traced < 0.8) {
						mode = 4;
						subLeft = 5;
					} else {
						voices.play(KitCore.up(me, 1.4 * k), RUN_LAUNCH);
						hitIds.clear();
						mode = 1;
						len = traced;
						wall = wallHit;
						dist = 0.0;
						from = me;
					}
				} else left--;
			} else if (mode == 1) {
				double hw = half * k;
				double boost = enraged ? 1.12 : 1.0;
				double p = Math.max(0.0, Math.min(1.0, dist / Math.max(0.1, len)));
				double speed = (speedStart + (speedEnd - speedStart) * p) * k * boost;
				double travel = Math.min(speed, len - dist);
				Vec3 next = KitCore.ahead(from, dir, dist + travel);
				h.entity().teleportTo(next.x, next.y, next.z);
				float yaw = KitCore.yawOf(dir);
				h.entity().setYRot(yaw);
				h.entity().setYHeadRot(yaw);
				h.entity().setYBodyRot(yaw);
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(push, lift);
				for (LivingEntity e : KitCore.within(h, next, hw, bodyHeight(h))) {
					if (hitIds.contains(e.getId())) continue;
					if (!KitCore.onLane(from, dir, dist + travel + 0.5, hw, e.position())) continue;
					hitIds.add(e.getId());
					if (KitCore.land(h, e, from, blow)) hitSparks(h, e.position());
				}
				KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(hw * 0.5, 0.25, hw * 0.5)
					.speed(0.04).count(5), KitCore.up(next, 0.3), true);
				if (tick % 2 == 0) {
					KitCore.sound(h.level(), "minecraft:entity.hoglin.step", next, 2.2f, 0.75f);
				}
				double newDist = dist + travel;
				if (newDist >= len - 1e-6) {
					if (wall) {
						KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xFFE0E8), KitCore.up(next, 1.2), true);
						KitCore.stage(h, new KitCore.Shockwave(next, hw + 3.0, 12, KitCore.Look.dust(AIM_RGB, 1.4f)));
						KitCore.Debris.burst(h, "minecraft:crimson_stem", KitCore.up(next, 0.5), 5, 0.5, 0.3f, h.rng());
						KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(hw, 0.6, hw).speed(0.08).count(16),
							KitCore.up(next, 1.2), true);
						voices.play(KitCore.up(next, 1.0), RUN_CRASH);
						mode = 2;
						subLeft = Math.max(10, daze);
					} else {
						mode = 3;
						subLeft = 7;
					}
				} else dist = newDist;
			} else if (mode == 2) {
				if (subLeft % 5 == 0) {
					Vec3 at = KitCore.up(me, 1.6 * k);
					KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.6, 0.4, 0.6).speed(0.04).count(4), at, false);
					KitCore.draw(h, KitCore.Look.of("minecraft:crit"), KitCore.ring(at, 0.9 * k, 8, subLeft * 0.4), false);
				}
				if (subLeft <= 1) mode = 5;
				else subLeft--;
			} else if (mode == 3) {
				if (subLeft % 3 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.5, 0.2, 0.5).speed(0.03).count(3),
						KitCore.up(me, 0.3), false);
				}
				if (subLeft <= 1) mode = 5;
				else subLeft--;
			} else if (mode == 4) {
				if (subLeft <= 1) mode = 5;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 5;
		}
	}

	static final class Gore implements KitAttack {
		final HoglinKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double k, push, lift, length, half, spread;
		float damage;
		int wind, jitter, mode; // 0 wind,1 settle,2 done
		int left, subLeft, tick;
		double[] dir;

		private Gore(HoglinKit kit) {
			this.kit = kit;
		}

		static Gore start(HoglinKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			Gore a = new Gore(kit);
			a.damage = (float) v.ranged("herd_gore.damage", 16.0, 0.0, 1000.0);
			a.push = v.ranged("herd_gore.push", 1.0, 0.0, 10.0);
			a.lift = v.ranged("herd_gore.lift", 0.35, 0.0, 4.0);
			a.wind = (int) v.ranged("herd_gore.wind_up_ticks", 13.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("herd_gore.wind_up_jitter", 5.0, 0.0, 100.0);
			a.length = v.ranged("herd_gore.length", 3.0, 0.5, 8.0);
			a.half = v.ranged("herd_gore.half_width", 1.1, 0.2, 5.0);
			a.spread = Math.toRadians(v.ranged("herd_gore.spread_degrees", 32.0, 10.0, 70.0));
			a.k = bulk(h);
			a.focus = focus;
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, 0.25));
			a.dir = KitCore.flatDir(me, aim);
			a.voices.play(KitCore.up(me, 1.4 * a.k), GORE_CUE);
			return a;
		}

		void tickSounds(KitHost h) {
			voices.tick(h.level());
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
				double hw = half * k;
				double offset = hw * 1.15;
				double[] leftDir = {-dir[1], dir[0]};
				double[] rightDir = {dir[1], -dir[0]};
				double[][] dirs = {dir, KitCore.turn(dir, spread), KitCore.turn(dir, -spread)};
				Vec3[] froms = {me, KitCore.ahead(me, leftDir, offset), KitCore.ahead(me, rightDir, offset)};
				double[] factors = {1.0, 0.85, 0.85};
				double height = bodyHeight(h);
				double[] lens = new double[3];
				for (int i = 0; i < 3; i++) {
					double len = traceLen(h, froms[i], dirs[i], length * factors[i] * k, hw, height);
					lens[i] = len;
					drawDanger(h, lanePoints(froms[i], dirs[i], Math.max(0.3, len), hw), locked);
				}
				if (left == LOCK) {
					KitCore.sound(h.level(), "minecraft:entity.hoglin.hurt", KitCore.up(me, 1.2 * k), 1.8f, 0.75f);
				}
				if (left <= 1) {
					if (lens[0] < 0.8) {
						mode = 1;
						subLeft = 4;
					} else {
						KitCore.Blow blow = new KitCore.Blow(damage, false).push(push, lift);
						for (int i = 0; i < 3; i++) {
							if (lens[i] >= 0.8) hitLane(h, froms[i], dirs[i], lens[i], hw, 2.6 * k, blow);
						}
						double into = Math.min(lens[0] * 0.55, 1.6 * k);
						Vec3 at = KitCore.ahead(me, dir, into);
						h.entity().teleportTo(at.x, at.y, at.z);
						float yaw = KitCore.yawOf(dir);
						h.entity().setYRot(yaw);
						h.entity().setYHeadRot(yaw);
						h.entity().setYBodyRot(yaw);
						for (int i = 0; i < 3; i++) {
							if (lens[i] < 0.8) continue;
							Vec3 start = KitCore.up(KitCore.ahead(froms[i], dirs[i], 0.5), 0.9 * k);
							Vec3 end = KitCore.up(KitCore.ahead(froms[i], dirs[i], lens[i]), 0.9 * k);
							KitCore.draw(h, KitCore.Look.of("minecraft:crit").spread(0.15, 0.15, 0.15).count(2),
								KitCore.line(start, end, 8), true);
						}
						KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(hw * 0.6, 0.2, hw * 0.6)
							.speed(0.04).count(6), KitCore.up(at, 0.3), true);
						voices.play(KitCore.up(me, 1.3 * k), GORE_THRUST);
						mode = 1;
						subLeft = 9;
					}
				} else left--;
			} else if (mode == 1) {
				if (subLeft % 4 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:smoke").spread(0.5, 0.2, 0.5).speed(0.02).count(2),
						KitCore.up(me, 0.3), false);
				}
				if (subLeft <= 1) mode = 2;
				else subLeft--;
			}
			tickSounds(h);
			return mode == 2;
		}
	}

	static final class Toss implements KitAttack {
		final HoglinKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double k, push, lift, length, half;
		float damage;
		int wind, jitter, mode; // 0 wind,1 settle,2 done
		int left, subLeft;
		double[] dir;

		private Toss(HoglinKit kit) {
			this.kit = kit;
		}

		static Toss start(HoglinKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			Toss a = new Toss(kit);
			a.damage = (float) v.ranged("toss.damage", 12.0, 0.0, 500.0);
			a.push = v.ranged("toss.push", 0.8, 0.0, 10.0);
			a.lift = v.ranged("toss.lift", 1.05, 0.0, 4.0);
			a.wind = (int) v.ranged("toss.wind_up_ticks", 17.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("toss.wind_up_jitter", 5.0, 0.0, 100.0);
			a.length = v.ranged("toss.length", 2.5, 0.5, 8.0);
			a.half = v.ranged("toss.half_width", 1.15, 0.2, 5.0);
			a.k = bulk(h);
			a.focus = focus;
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, 0.25));
			a.dir = KitCore.flatDir(me, aim);
			a.voices.play(KitCore.up(me, 1.4 * a.k), TOSS_CUE);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			Vec3 me = h.entity().position();
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) dir = KitCore.flatDir(me, aim);
				}
				double hw = half * k;
				double len = length * k;
				drawDanger(h, lanePoints(me, dir, len, hw), locked);
				if (left == LOCK) {
					KitCore.sound(h.level(), "minecraft:entity.hoglin.hurt", KitCore.up(me, 1.2 * k), 1.8f, 0.7f);
				}
				if (left <= 1) {
					KitCore.Blow blow = new KitCore.Blow(damage, false).push(push, lift);
					hitLane(h, me, dir, len, hw, 2.6 * k, blow);
					Vec3 flick0 = KitCore.up(KitCore.ahead(me, dir, 0.3), 0.5 * k);
					Vec3 flick1 = KitCore.up(KitCore.ahead(me, dir, len * 0.7), 1.8 * k);
					KitCore.draw(h, KitCore.Look.of("minecraft:crit").spread(0.15, 0.15, 0.15).count(2),
						KitCore.line(flick0, flick1, 8), true);
					KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(hw * 0.5, 0.25, hw * 0.5)
						.speed(0.05).count(8), KitCore.up(KitCore.ahead(me, dir, len * 0.5), 0.4), true);
					voices.play(KitCore.up(me, 1.3 * k), TOSS_FLING);
					mode = 1;
					subLeft = 9;
				} else left--;
			} else if (mode == 1) {
				if (subLeft % 4 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:smoke").spread(0.5, 0.2, 0.5).speed(0.02).count(2),
						KitCore.up(me, 0.3), false);
				}
				if (subLeft <= 1) mode = 2;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 2;
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.hoglinPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.hoglinRite();
	}
}
