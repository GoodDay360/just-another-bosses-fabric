package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Gale Breeze (rust/src/bosses/breeze): gyroscope presence and its four wind moves. */
public final class BreezeKit implements Kit {
	static final int SKY = 0xA8E6FF;
	static final int STORM = 0xB77BFF;
	static final int LOCK = 8;
	static final KitCore.Palette PALETTE = new KitCore.Palette(KitCore.Look.dust(SKY, 1.5f),
		KitCore.Look.dust(STORM, 1.8f), LOCK);
	static final KitCore.Blast WIND_BLAST = new KitCore.Blast(3.0f, "minecraft:gust_emitter_large",
		"minecraft:entity.wind_charge.wind_burst", new Object[] {"minecraft:gust", 2},
		new Object[] {"minecraft:cloud", 3}, new Object[] {"minecraft:white_ash", 2});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.breeze.wind_burst", 0.5f, 4.0f),
		KitCore.hit(0, "entity.breeze.inhale", 0.5f, 3.0f),
		KitCore.roll(2, "entity.breeze.whirl", 0.5f, 3.0f, 4, 4, 0.12f),
		KitCore.hit(8, "item.goat_horn.sound.2", 0.7f, 3.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.breeze.inhale", 0.5f, 4.0f),
		KitCore.roll(0, "entity.breeze.whirl", 0.5f, 3.0f, 12, 4, 0.08f),
		KitCore.roll(10, "item.elytra.flying", 0.6f, 2.0f, 2, 18, 0.2f),
		KitCore.hit(44, "item.goat_horn.sound.2", 0.5f, 5.0f),
		KitCore.hit(45, "entity.wind_charge.wind_burst", 0.5f, 5.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.breeze.death", 0.5f, 4.0f),
		KitCore.roll(0, "entity.breeze.whirl", 1.2f, 2.0f, 10, 3, -0.07f),
		KitCore.hit(30, "entity.breeze.wind_burst", 0.5f, 3.0f));

	static final KitCore.Note[] CYCLONE_CALL = KitCore.score(
		KitCore.hit(0, "entity.breeze.inhale", 0.5f, 4.0f),
		KitCore.roll(0, "entity.breeze.whirl", 0.6f, 3.0f, 6, 5, 0.06f),
		KitCore.hit(10, "item.goat_horn.sound.0", 0.7f, 2.5f));
	static final KitCore.Note[] CYCLONE_GO = KitCore.score(
		KitCore.hit(0, "entity.breeze.wind_burst", 0.6f, 3.0f),
		KitCore.roll(0, "item.elytra.flying", 0.7f, 1.5f, 1, 1, 0.0f));

	static final KitCore.Note[] BURST_CALL = KitCore.score(
		KitCore.hit(0, "entity.breeze.charge", 0.5f, 4.0f),
		KitCore.roll(4, "entity.breeze.idle_air", 0.6f, 3.0f, 4, 5, 0.1f),
		KitCore.hit(18, "item.trident.thunder", 0.8f, 2.0f));
	static final KitCore.Note[] BURST_HIT = KitCore.score(
		KitCore.hit(0, "entity.wind_charge.wind_burst", 0.5f, 4.0f),
		KitCore.hit(0, "entity.breeze.land", 0.5f, 3.0f),
		KitCore.hit(1, "block.tuff.break", 0.5f, 3.0f));

	static final KitCore.Note[] CRESCENT_CALL = KitCore.score(
		KitCore.hit(0, "entity.breeze.charge", 0.6f, 3.5f),
		KitCore.roll(0, "entity.breeze.whirl", 0.8f, 2.5f, 4, 4, 0.1f));
	static final KitCore.Note[] CRESCENT_GO = KitCore.score(
		KitCore.hit(0, "entity.player.attack.sweep", 0.5f, 4.0f),
		KitCore.hit(0, "entity.breeze.shoot", 0.5f, 4.0f),
		KitCore.hit(2, "entity.wind_charge.wind_burst", 0.7f, 3.0f));

	static final KitCore.Note[] STORM_SCORE = KitCore.score(
		KitCore.hit(0, "entity.breeze.inhale", 0.5f, 5.0f),
		KitCore.hit(0, "item.goat_horn.sound.6", 0.5f, 4.0f),
		KitCore.roll(4, "entity.breeze.whirl", 0.5f, 4.0f, 16, 4, 0.03f),
		KitCore.roll(10, "item.elytra.flying", 0.5f, 3.0f, 2, 24, 0.2f),
		KitCore.roll(20, "entity.lightning_bolt.thunder", 0.9f, 1.5f, 3, 12, 0.05f));
	static final KitCore.Note[] STORM_BURST = KitCore.score(
		KitCore.hit(0, "entity.wind_charge.wind_burst", 0.5f, 5.0f),
		KitCore.hit(0, "entity.generic.explode", 0.6f, 4.0f),
		KitCore.hit(1, "entity.breeze.wind_burst", 0.5f, 5.0f),
		KitCore.hit(2, "entity.lightning_bolt.thunder", 0.6f, 3.0f));

	private final List<KitCore.Prop> rods = new ArrayList<>();
	private double spin;
	private int gyreTick;
	private KitCore.Playing sound;
	private int lastAbility = -1;
	private LivingEntity lastTarget;

	@Override
	public boolean handlesEnrage() {
		return true;
	}

	@Override
	public int enrageTicks(KitHost h) {
		return 60;
	}

	@Override
	public void enter(KitHost h, int phase) {
		ensureRods(h);
		Vec3 at = h.entity().position();
		KitCore.stage(h, KitCore.scoreEffect(at, ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(at, 9.0, 12, KitCore.Look.of("minecraft:cloud").count(2))
			.trail(KitCore.Look.of("minecraft:gust")));
		KitCore.stage(h, new KitCore.Vortex(at, 1.5, 6.0, 20, 4, false,
			KitCore.Look.of("minecraft:white_ash").count(3)));
		KitCore.blast(h, KitCore.up(at, 1.0), WIND_BLAST);
		KitCore.Debris.burst(h, "minecraft:tuff", at, 4, 0.5, 0.35f, h.rng());
	}

	private static Vec3 gyrePoint(Vec3 centre, int ring, int i, double spin, double radius) {
		double a = spin * (ring == 0 ? 1.0 : -1.3) + i / 3.0 * KitCore.TAU;
		double x = radius * Math.cos(a), z = radius * Math.sin(a);
		double tilt = ring == 0 ? 0.6 : -0.6;
		double s = Math.sin(tilt), c = Math.cos(tilt);
		if (ring == 0) return new Vec3(centre.x + x, centre.y + z * s, centre.z + z * c);
		return new Vec3(centre.x + x * c, centre.y + x * s, centre.z + z);
	}

	private void ensureRods(KitHost h) {
		if (!rods.isEmpty() || gyreTick % 20 != 0) return;
		Vec3 eyes = h.entity().getEyePosition();
		for (int i = 0; i < 6; i++) {
			KitCore.Prop p = KitCore.spawnItem(h, "minecraft:breeze_rod", eyes, 0f, 0f,
				KitCore.Pose.sized(1.1f), KitCore.Style.glowing(SKY).glide(2));
			if (p != null) rods.add(p);
		}
	}

	private void place(KitHost h, double radius) {
		Vec3 at = h.entity().position();
		Vec3 centre = KitCore.up(at, 0.9);
		for (int k = 0; k < rods.size(); k++) {
			Vec3 pt = gyrePoint(centre, k / 3, k % 3, spin, radius);
			rods.get(k).glide(h, pt, (float) (spin * 120.0) + k * 60.0f, (float) (spin * 80.0), true);
		}
	}

	private double sizeOf(KitHost h, int phase) {
		return KitCore.scaleFor(h, "breeze", "phase_" + (phase + 1), 1.8);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		ensureRods(h);
		gyreTick++;
		spin += enraged ? 0.32 : 0.18;
		double size = sizeOf(h, phase);
		if (gyreTick % 2 == 0 && sound == null) place(h, (enraged ? 1.9 : 1.5) * size);
		Vec3 at = h.entity().position();
		if (gyreTick % 2 == 0) {
			List<Vec3> helix = KitCore.helix(KitCore.up(at, 0.2), 1.1 * size, 2.4 * size, 1.2, spin * 0.7, 8);
			KitCore.draw(h, KitCore.Look.of("minecraft:white_ash").count(2), helix, false);
		}
		if (gyreTick % 4 == 0) {
			KitCore.puff(h, KitCore.Look.of("minecraft:cloud").spread(0.8, 0.05, 0.8).speed(0.02).count(2), at, false);
		}
		if (enraged && gyreTick % 6 == 0) {
			KitCore.puff(h, KitCore.Look.of("minecraft:gust").spread(1.5, 1.0, 1.5).count(1),
				KitCore.up(at, 1.2), false);
			KitCore.puff(h, KitCore.Look.dust(STORM, 1.2f).spread(1.5, 1.5, 1.5).count(6),
				KitCore.up(at, 1.2), false);
		}
	}

	@Override
	public void enrageTick(KitHost h, int t, int total) {
		Vec3 at = h.entity().position();
		if (t == 0) sound = new KitCore.Playing(TURN);
		if (sound != null && !sound.tick(h.level(), at)) sound = null;
		gyreTick++;
		spin += 0.2 + 0.02 * Math.min(44, t);
		double radius = t < 44 ? 1.5 + 3.5 * KitCore.ease(t / 44.0) : 1.9;
		if (t % 2 == 0) place(h, radius);
		if (t % 2 == 0) {
			List<Vec3> h1 = KitCore.helix(at, radius + 0.5, 7.0, 3.0, spin, 24);
			KitCore.draw(h, KitCore.Look.of("minecraft:cloud").count(1), h1, true);
			List<Vec3> h2 = KitCore.helix(at, radius * 0.6, 7.0, 3.0, spin + 3.1, 16);
			KitCore.draw(h, KitCore.Look.dust(STORM, 1.6f), h2, true);
		}
		if (t == 45) {
			KitCore.blast(h, KitCore.up(at, 1.0), new KitCore.Blast(6.0f, "minecraft:gust_emitter_large",
				"minecraft:entity.wind_charge.wind_burst", new Object[] {"minecraft:gust", 2},
				new Object[] {"minecraft:cloud", 3}, new Object[] {"minecraft:white_ash", 2}));
			KitCore.stage(h, new KitCore.Shockwave(at, 14.0, 14, KitCore.Look.of("minecraft:gust"))
				.trail(KitCore.Look.of("minecraft:cloud").count(2)));
			KitCore.stage(h, new KitCore.Shockwave(at, 10.0, 10, KitCore.Look.dust(STORM, 1.8f)));
			KitCore.stage(h, new KitCore.Column(at, 14.0, 1.0, 5, 8,
				KitCore.Look.of("minecraft:cloud").spread(0.3, 0.6, 0.3)));
			KitCore.Debris.burst(h, "minecraft:tuff", at, 6, 0.7, 0.4f, h.rng());
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 at = h.entity().position();
		for (KitCore.Prop p : rods) {
			KitCore.stage(h, new KitCore.Keyframed(p, List.of(new int[] {20}),
				List.of(KitCore.Pose.sized(0.01f).turned(KitCore.quat(1f, 0f, 0f, 3.0f))), 0));
		}
		rods.clear();
		KitCore.stage(h, KitCore.scoreEffect(at, DEATH));
		KitCore.stage(h, new KitCore.Vortex(at, 6.0, 4.0, 30, 6, true, KitCore.Look.of("minecraft:cloud").count(2)));
		KitCore.stageLater(h, 30, new KitCore.Shockwave(at, 6.0, 10, KitCore.Look.of("minecraft:white_ash").count(3)));
		KitCore.puff(h, KitCore.Look.of("minecraft:gust").spread(1.0, 1.0, 1.0).count(6), KitCore.up(at, 1.0), true);
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, rods);
	}

	@Override
	public KitAttack pick(KitHost h, int phase, boolean lowFlag, float frac) {
		LivingEntity target = h.cx().target();
		if (target == null || !target.isAlive()) {
			List<net.minecraft.server.level.ServerPlayer> fighters = h.cx().fighters(h.profile().reach);
			target = fighters.isEmpty() ? null : fighters.get(0);
			if (target != null && h.mob() != null) h.mob().setTarget(target);
		}
		if (target == null && h.cx().fighters(h.profile().reach).isEmpty()) return null;
		List<Integer> pool = new ArrayList<>();
		if (phase == 0) {
			pool.add(0);
			pool.add(1);
		} else if (frac > 0.5f) {
			pool.add(0);
			pool.add(1);
			pool.add(2);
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
			case 0 -> CycloneLanes.start(h, h.rng(), focus, enraged);
			case 1 -> Downburst.start(h, h.rng(), focus, enraged);
			case 2 -> GaleCrescents.start(h, h.rng(), focus, enraged);
			case 3 -> EyeOfTheStorm.start(h, h.rng());
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastAbility = index;
		return attack;
	}

	static Vec3 ground(KitHost h, Vec3 at) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(at, 1.0), 3.0, 8.0);
		return g == null ? at : g;
	}

	static void drawTornado(KitHost h, Vec3 at, double radius, int tick) {
		double spinT = tick * 0.7;
		List<Vec3> pts = new ArrayList<>();
		for (int k = 0; k < 3; k++) {
			double phase = spinT + k * 2.09;
			for (int i = 0; i < 10; i++) {
				double hh = i * 0.55;
				double r = radius * (0.35 + hh / 5.5);
				double a = phase + hh * 1.3;
				pts.add(new Vec3(at.x + r * Math.cos(a), at.y + hh, at.z + r * Math.sin(a)));
			}
		}
		KitCore.draw(h, KitCore.Look.of("minecraft:cloud"), pts, true);
		List<Vec3> core = KitCore.helix(at, radius * 0.3, 5.0, 2.0, -spinT, 10);
		KitCore.draw(h, KitCore.Look.dust(STORM, 1.5f), core, true);
		KitCore.puff(h, KitCore.Look.of("minecraft:gust").spread(0.5, 0.1, 0.5), at, true);
		KitCore.puff(h, KitCore.Look.block("minecraft:tuff").spread(radius * 0.6, 0.1, radius * 0.6).speed(0.2).count(4),
			at, false);
	}

	// ---- Cyclone Lanes ----
	static final class CycloneLanes implements KitAttack {
		static final double LENGTH = 19.0;
		static final double RADIUS = 2.05;
		static final double SPEED = 0.55;

		static final class Cyclone {
			Vec3 from;
			double[] dir;
			int left;
			double along = RADIUS;
			final List<Integer> struck = new ArrayList<>();
		}

		record Landing(Vec3 at, int left) {
		}

		final List<Cyclone> cyclones = new ArrayList<>();
		final List<Landing> landings = new ArrayList<>();
		float damage;
		double updraft, landRadius;
		float landDamage;
		int landWait;
		final KitCore.Voices voices = new KitCore.Voices();
		int tick;

		static CycloneLanes start(KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			double range = h.values().ranged("cyclone_lanes.range", 28.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, range);
			if (target == null) return null;
			Vec3 me = h.entity().position();
			double[] toward = KitCore.flatDir(me, target);
			int n = enraged ? 3 : 2;
			CycloneLanes a = new CycloneLanes();
			for (int i = 0; i < n; i++) {
				double slant = Math.PI / 2.0 + rng.range(-0.5, 0.5) + i * 0.9;
				double[] dir = KitCore.turn(toward, slant);
				Vec3 mid = KitCore.ahead(target, toward, rng.range(-2.0, 2.0));
				Cyclone c = new Cyclone();
				c.from = ground(h, KitCore.ahead(mid, dir, -LENGTH / 2.0));
				c.dir = dir;
				c.left = KitCore.windup(rng, 18, 5, 0.0) + LOCK + i * 12;
				a.cyclones.add(c);
			}
			a.voices.play(h.entity().getEyePosition(), CYCLONE_CALL);
			a.damage = (float) h.values().ranged("cyclone_lanes.damage", 9.0, 0.0, 1000.0);
			a.updraft = h.values().ranged("cyclone_lanes.updraft", 1.3, 0.0, 4.0);
			a.landRadius = h.values().ranged("cyclone_lanes.land_radius", 2.3, 0.5, 6.0);
			a.landDamage = (float) h.values().ranged("cyclone_lanes.land_damage", 10.0, 0.0, 1000.0);
			a.landWait = (int) h.values().ranged("cyclone_lanes.land_wait_ticks", 20.0, 6.0, 80.0);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.4, updraft);
			List<Vec3> go = new ArrayList<>();
			List<Vec3> launched = new ArrayList<>();
			for (Cyclone c : cyclones) {
				if (c.left > 0) {
					if (c.left < 50) {
						PALETTE.draw(h, KitCore.strip(KitCore.up(c.from, 0.1), c.dir, LENGTH, RADIUS, 16, 4), c.left);
					}
					c.left--;
					if (c.left == 0) go.add(c.from);
					continue;
				}
				if (c.along > LENGTH - RADIUS) continue;
				Vec3 at = KitCore.ahead(c.from, c.dir, c.along);
				drawTornado(h, at, RADIUS, tick);
				for (LivingEntity e : KitCore.within(h, at, RADIUS, 5.0)) {
					if (!c.struck.contains(e.getId())) {
						c.struck.add(e.getId());
						if (KitCore.land(h, e, at, blow)) {
							launched.add(ground(h, e.position()));
						}
					}
				}
				if (tick % 5 == 0) {
					KitCore.sound(h.level(), "entity.breeze.whirl", at, 2.5f, 0.6f);
				}
				c.along += SPEED;
			}
			for (Vec3 at : go) {
				voices.play(at, CYCLONE_GO);
				KitCore.blast(h, KitCore.up(at, 0.5), WIND_BLAST);
			}
			for (Vec3 at : launched) landings.add(new Landing(at, Math.max(6, landWait)));
			List<Vec3> burst = new ArrayList<>();
			List<Landing> keep = new ArrayList<>();
			for (Landing l : landings) {
				List<Vec3> ring = KitCore.ring(KitCore.up(l.at(), 0.12), landRadius, 20, tick * 0.08);
				PALETTE.draw(h, ring, l.left());
				List<Vec3> inner = KitCore.ring(KitCore.up(l.at(), 0.12), 0.4, 8, -tick * 0.1);
				KitCore.draw(h, KitCore.Look.dust(STORM, 1.4f), inner, true);
				if (l.left() - 1 <= 0) burst.add(l.at());
				else keep.add(new Landing(l.at(), l.left() - 1));
			}
			landings.clear();
			landings.addAll(keep);
			for (Vec3 at : burst) {
				KitCore.Blow b = new KitCore.Blow(landDamage, false).push(0.5, 0.3);
				KitCore.disc(h, at, landRadius, 3.0, b, 0.5f);
				KitCore.blast(h, KitCore.up(at, 0.4), WIND_BLAST);
				KitCore.puff(h, KitCore.Look.of("minecraft:cloud").spread(landRadius * 0.6, 0.4, landRadius * 0.6)
					.count(10), KitCore.up(at, 0.4), true);
				KitCore.puff(h, KitCore.Look.of("minecraft:gust").spread(landRadius * 0.6, 0.2, landRadius * 0.6)
					.speed(0.1).count(8), KitCore.up(at, 0.3), true);
				KitCore.sound(h.level(), "entity.breeze.wind_burst", KitCore.up(at, 0.5), 2.2f, 0.7f);
			}
			voices.tick(h.level());
			boolean allDone = true;
			for (Cyclone c : cyclones) if (!(c.left == 0 && c.along > LENGTH - RADIUS)) allDone = false;
			return allDone && landings.isEmpty();
		}
	}

	// ---- Downburst ----
	static final class Downburst implements KitAttack {
		final List<KitCore.Mark> marks = new ArrayList<>();
		float damage;
		final KitCore.Voices voices = new KitCore.Voices();
		int after = 4;

		static Downburst start(KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			double range = h.values().ranged("downburst.range", 32.0, 4.0, 64.0);
			double radius = h.values().ranged("downburst.radius", 3.3, 1.0, 6.0);
			Vec3 first = KitCore.aimAt(h, focus, range);
			if (first == null) return null;
			List<Vec3> spots = new ArrayList<>();
			spots.add(first);
			int taken = 0;
			for (net.minecraft.server.level.ServerPlayer p : h.cx().fighters(range)) {
				if (taken >= 2) break;
				if (KitCore.flatDist(p.position(), first) > radius * 2.0) {
					spots.add(p.position());
					taken++;
				}
			}
			if (enraged) {
				for (int i = 0; i < 2; i++) {
					double a = rng.unit() * KitCore.TAU;
					spots.add(new Vec3(first.x + 6.0 * Math.cos(a), first.y, first.z + 6.0 * Math.sin(a)));
				}
			}
			Downburst d = new Downburst();
			for (int i = 0; i < spots.size(); i++) {
				int left = KitCore.windup(rng, 20, 5, 0.2) + LOCK + i * 4;
				d.marks.add(new KitCore.Mark(ground(h, spots.get(i)), radius, left, 0));
			}
			d.voices.play(h.entity().getEyePosition(), BURST_CALL);
			d.damage = (float) h.values().ranged("downburst.damage", 11.5, 0.0, 1000.0);
			return d;
		}

		@Override
		public boolean tick(KitHost h) {
			Rng rng = h.rng();
			for (KitCore.Mark m : marks) {
				if (m.left == 5) {
					KitCore.stage(h, new KitCore.Beam(KitCore.up(m.at, 18.0), KitCore.up(m.at, 0.2), 5,
						KitCore.Look.of("minecraft:cloud").spread(0.3, 0.3, 0.3).count(2), 2.0));
				}
				if (m.left % 3 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:gust"),
						KitCore.up(m.at, 6.0 + m.left * 0.3), false);
				}
			}
			for (KitCore.Mark m : KitCore.tickMarks(h, PALETTE, marks)) {
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(1.2, 0.15);
				Vec3 from = KitCore.up(m.at, 8.0);
				for (LivingEntity e : KitCore.within(h, m.at, m.radius, 4.0)) {
					KitCore.land(h, e, from, blow);
				}
				KitCore.blast(h, KitCore.up(m.at, 0.3), WIND_BLAST);
				KitCore.stage(h, new KitCore.Shockwave(m.at, m.radius + 2.5, 7, KitCore.Look.of("minecraft:cloud").count(2))
					.trail(KitCore.Look.block("minecraft:tuff").count(2)));
				KitCore.puff(h, KitCore.Look.dust(SKY, 2.0f).spread(m.radius * 0.5, 0.2, m.radius * 0.5).count(20),
					KitCore.up(m.at, 0.3), true);
				KitCore.Debris.burst(h, "minecraft:tuff", m.at, 3, 0.45, 0.35f, rng);
				voices.play(m.at, BURST_HIT);
			}
			voices.tick(h.level());
			if (marks.isEmpty()) {
				after--;
				if (after <= 0) return true;
			}
			return false;
		}
	}

	// ---- Gale Crescents ----
	static final class GaleCrescents implements KitAttack {
		static final double WEDGE_WIDTH = 1.5;
		static final int CRESCENT_TICKS = 6;
		LivingEntity focus;
		Vec3 apex;
		final List<double[]> dirs = new ArrayList<>();
		final List<Double> offsets = new ArrayList<>();
		double reach;
		int left, t = -1;
		final List<Integer> struck = new ArrayList<>();
		float damage;
		final KitCore.Voices voices = new KitCore.Voices();

		static GaleCrescents start(KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			double reach = h.values().ranged("gale_crescents.range", 18.0, 4.0, 40.0);
			if (KitCore.aimAt(h, focus, reach * 1.6) == null) return null;
			GaleCrescents a = new GaleCrescents();
			if (enraged) {
				a.offsets.add(-1.65);
				a.offsets.add(0.0);
				a.offsets.add(1.65);
			} else a.offsets.add(0.0);
			a.focus = focus;
			a.apex = h.entity().position();
			a.reach = reach;
			a.left = KitCore.windup(rng, 17, 7, 0.25) + LOCK;
			a.damage = (float) h.values().ranged("gale_crescents.damage", 10.5, 0.0, 1000.0);
			a.voices.play(h.entity().getEyePosition(), CRESCENT_CALL);
			a.aim(h);
			return a;
		}

		void aim(KitHost h) {
			Vec3 me = h.entity().position();
			Vec3 target = KitCore.aimAt(h, focus, reach * 2.0);
			if (target == null) return;
			apex = ground(h, me);
			double[] toward = KitCore.flatDir(me, target);
			dirs.clear();
			for (double o : offsets) dirs.add(KitCore.turn(toward, o));
		}

		@Override
		public boolean tick(KitHost h) {
			if (left > 0) {
				if (left > LOCK) aim(h);
				for (double[] d : new ArrayList<>(dirs)) {
					PALETTE.draw(h, KitCore.wedge(KitCore.up(apex, 0.1), d, reach, WEDGE_WIDTH, 30), left);
				}
				left--;
				if (left == 0) {
					t = 0;
					voices.play(apex, CRESCENT_GO);
					for (double[] d : new ArrayList<>(dirs)) {
						double[] from = KitCore.turn(d, -WEDGE_WIDTH / 2.0);
						for (int k = 0; k < 3; k++) {
							KitCore.stage(h, new KitCore.Slash(KitCore.up(apex, 1.0 + k * 0.4), 3.0 + k * 4.0,
								from, WEDGE_WIDTH, 3 + k, KitCore.Look.of("minecraft:sweep_attack"), 1));
						}
					}
				}
			} else {
				double r0 = 1.0 + (reach - 1.0) * (t / (double) CRESCENT_TICKS);
				double r1 = 1.0 + (reach - 1.0) * ((t + 1) / (double) CRESCENT_TICKS);
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(1.4, 0.35);
				for (double[] d : new ArrayList<>(dirs)) {
					List<Vec3> arc = KitCore.arc(KitCore.up(apex, 0.6), r1, d, WEDGE_WIDTH, (int) (r1 * 1.2) + 5);
					KitCore.draw(h, KitCore.Look.of("minecraft:cloud").speed(0.01), arc, true);
					KitCore.draw(h, KitCore.Look.dust(SKY, 2.0f),
						KitCore.arc(KitCore.up(apex, 1.2), r1 - 0.4, d, WEDGE_WIDTH, (int) (r1 * 0.8) + 4), true);
					for (LivingEntity e : KitCore.within(h, apex, r1, 4.0)) {
						Vec3 at = e.position();
						double dist = KitCore.flatDist(at, apex);
						double[] to = KitCore.flatDir(apex, at);
						double off = Math.acos(Math.max(-1.0, Math.min(1.0, to[0] * d[0] + to[1] * d[1])));
						if (dist >= r0 - 0.5 && off <= WEDGE_WIDTH / 2.0 && !struck.contains(e.getId())) {
							struck.add(e.getId());
							KitCore.land(h, e, apex, blow);
						}
					}
				}
				t++;
				if (t >= CRESCENT_TICKS + 4) return true;
			}
			voices.tick(h.level());
			return false;
		}
	}

	// ---- Eye of the Storm ----
	static final class EyeOfTheStorm implements KitAttack {
		static final int RISE = 11;
		static final int STORM_TICKS = 46;
		static final double DRAG = 0.045;
		Vec3 ground;
		KitCore.Mark mark;
		int t;
		float damage;
		final KitCore.Voices voices = new KitCore.Voices();

		static EyeOfTheStorm start(KitHost h, Rng rng) {
			if (h.cx().fighters(32.0).isEmpty() && h.cx().target() == null) return null;
			EyeOfTheStorm a = new EyeOfTheStorm();
			a.ground = ground(h, h.entity().position());
			double radius = h.values().ranged("eye_of_the_storm.radius", 7.5, 2.0, 14.0);
			a.voices.play(KitCore.up(a.ground, 3.0), STORM_SCORE);
			a.mark = new KitCore.Mark(a.ground, radius, STORM_TICKS, 0);
			a.damage = (float) h.values().ranged("eye_of_the_storm.damage", 15.0, 0.0, 1000.0);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			int tt = t;
			t++;
			double height = 3.0 * KitCore.ease(Math.min(1.0, tt / (double) RISE));
			if (tt <= RISE + STORM_TICKS) {
				h.entity().teleportTo(ground.x, ground.y + height, ground.z);
			}
			if (tt >= RISE && mark.left > 0) {
				List<KitCore.Mark> one = new ArrayList<>();
				one.add(mark);
				List<KitCore.Mark> landed = KitCore.tickMarks(h, PALETTE, one);
				if (!one.isEmpty()) mark = one.get(0);
				if (tt % 2 == 0) {
					List<Vec3> funnel = KitCore.helix(ground, mark.radius * 1.4, 9.0, 3.0, tt * 0.3, 36);
					KitCore.draw(h, KitCore.Look.of("minecraft:cloud").count(1), funnel, true);
					List<Vec3> inner = KitCore.helix(ground, mark.radius * 0.7, 9.0, 3.0, -tt * 0.4, 20);
					KitCore.draw(h, KitCore.Look.dust(STORM, 1.8f), inner, true);
				}
				for (LivingEntity e : KitCore.within(h, ground, 20.0, 8.0)) {
					double[] toward = KitCore.flatDir(e.position(), ground);
					e.push(toward[0] * DRAG, 0.0, toward[1] * DRAG);
				}
				if (tt % 9 == 0) {
					double a = h.rng().unit() * KitCore.TAU;
					double r = mark.radius + 5.0 + h.rng().unit() * 4.0;
					Vec3 at = new Vec3(ground.x + r * Math.cos(a), ground.y, ground.z + r * Math.sin(a));
					KitCore.lightningVisual(h.level(), ground(h, at));
				}
				if (!landed.isEmpty()) {
					KitCore.Blow blow = new KitCore.Blow(damage, false).push(2.0, 0.6);
					KitCore.disc(h, ground, mark.radius, 6.0, blow, 0.5f);
					KitCore.blast(h, KitCore.up(ground, 1.0), new KitCore.Blast(8.5f, "minecraft:gust_emitter_large",
						"minecraft:entity.wind_charge.wind_burst", new Object[] {"minecraft:gust", 2},
						new Object[] {"minecraft:cloud", 3}, new Object[] {"minecraft:white_ash", 2}));
					KitCore.stage(h, new KitCore.Shockwave(ground, mark.radius + 8.0, 14,
						KitCore.Look.of("minecraft:cloud").count(3)).trail(KitCore.Look.of("minecraft:gust")));
					KitCore.stage(h, new KitCore.Shockwave(ground, mark.radius + 3.0, 9,
						KitCore.Look.dust(STORM, 1.8f)));
					KitCore.stage(h, new KitCore.Column(ground, 18.0, 1.2, 4, 10,
						KitCore.Look.of("minecraft:cloud").spread(0.4, 0.8, 0.4)));
					KitCore.Debris.burst(h, "minecraft:tuff", ground, 8, 0.8, 0.45f, h.rng());
					voices.play(ground, STORM_BURST);
				}
			}
			if (mark.left <= 0 && tt > RISE + STORM_TICKS) {
				double k = Math.min(1.0, (tt - RISE - STORM_TICKS) / 8.0);
				h.entity().teleportTo(ground.x, ground.y + 3.0 * (1.0 - k), ground.z);
				if (tt > RISE + STORM_TICKS + 18) return true;
			}
			voices.tick(h.level());
			return false;
		}
	}

	@Override
	public com.goodday360.justanotherbosses.core.Phases.Prelude prelude(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at) {
		return KitRites.breezePrelude();
	}

	@Override
	public KitRite riteShow(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at) {
		return KitRites.breezeRite();
	}

}
