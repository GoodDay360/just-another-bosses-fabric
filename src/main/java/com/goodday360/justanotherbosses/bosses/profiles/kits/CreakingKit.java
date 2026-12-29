package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Cine;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Pale Creaking (rust/src/bosses/creaking): the Watcher, heart soak and its four moves. */
public final class CreakingKit implements Kit {
	static final int BARK = 0xD9D4CC;
	static final int HEART = 0xFF8A2A;
	static final int LOCK = 8;
	static final KitCore.Palette PALETTE = new KitCore.Palette(KitCore.Look.dust(BARK, 1.4f),
		KitCore.Look.dust(HEART, 1.8f), LOCK);
	static final String LOG = "minecraft:pale_oak_log";
	static final String HEART_BLOCK = "minecraft:creaking_heart";
	static final KitCore.Blast SPLINTER = new KitCore.Blast(3.0f, "minecraft:explosion", "minecraft:block.wood.break",
		new Object[] {"minecraft:white_ash", 3}, new Object[] {"minecraft:large_smoke", 1},
		new Object[] {"minecraft:crit", 1});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.creaking.spawn", 0.5f, 4.0f),
		KitCore.hit(0, "block.creaking_heart.spawn", 0.5f, 3.0f),
		KitCore.roll(4, "entity.creaking.twitch", 0.6f, 2.5f, 4, 3, 0.05f),
		KitCore.hit(10, "item.goat_horn.sound.5", 0.6f, 3.0f));
	static final KitCore.Note[] BEAT = KitCore.score(
		KitCore.hit(0, "block.creaking_heart.idle", 0.5f, 3.0f),
		KitCore.hit(5, "block.creaking_heart.idle", 0.6f, 2.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.creaking.freeze", 0.5f, 4.0f),
		KitCore.roll(4, "entity.creaking.twitch", 0.5f, 3.0f, 10, 4, 0.04f),
		KitCore.roll(10, "block.creaking_heart.hurt", 0.5f, 3.0f, 3, 12, 0.1f),
		KitCore.hit(45, "entity.creaking.unfreeze", 0.5f, 5.0f),
		KitCore.hit(45, "item.goat_horn.sound.5", 0.5f, 5.0f));
	static final KitCore.Note[] HEART_BREAK = KitCore.score(
		KitCore.hit(0, "block.creaking_heart.break", 0.5f, 5.0f),
		KitCore.hit(0, "entity.creaking.death", 0.5f, 4.0f),
		KitCore.roll(4, "block.resin.break", 0.5f, 3.0f, 4, 3, 0.1f));
	static final KitCore.Note[] LAST_DEATH = KitCore.score(
		KitCore.hit(0, "entity.creaking.death", 0.5f, 5.0f),
		KitCore.roll(0, "block.wood.break", 0.5f, 3.0f, 8, 3, -0.02f),
		KitCore.hit(12, "block.creaking_heart.break", 0.5f, 3.0f),
		KitCore.roll(20, "entity.creaking.sway", 0.5f, 2.0f, 3, 10, -0.05f));

	static final KitCore.Note[] STILL = KitCore.score(
		KitCore.hit(0, "entity.creaking.freeze", 0.5f, 4.0f),
		KitCore.roll(2, "entity.creaking.twitch", 0.5f, 3.0f, 6, 4, 0.06f));
	static final KitCore.Note[] BREAK = KitCore.score(
		KitCore.hit(0, "entity.creaking.unfreeze", 0.5f, 5.0f),
		KitCore.hit(0, "entity.creaking.attack", 0.5f, 4.0f),
		KitCore.hit(2, "block.wood.break", 0.5f, 4.0f),
		KitCore.hit(3, "entity.player.attack.knockback", 0.5f, 3.0f));

	static final KitCore.Note[] ROOT_CALL = KitCore.score(
		KitCore.hit(0, "entity.creaking.ambient", 0.5f, 4.0f),
		KitCore.roll(0, "block.roots.place", 0.5f, 3.0f, 5, 4, 0.06f),
		KitCore.hit(8, "block.creaking_heart.idle", 0.5f, 3.0f));
	static final KitCore.Note[] ROOT_BURST = KitCore.score(
		KitCore.hit(0, "block.roots.break", 0.5f, 4.0f),
		KitCore.hit(0, "block.wood.break", 0.6f, 3.0f),
		KitCore.hit(1, "block.rooted_dirt.break", 0.5f, 3.0f));

	static final KitCore.Note[] TRUNK_CALL = KitCore.score(
		KitCore.hit(0, "entity.creaking.ambient", 0.5f, 4.0f),
		KitCore.roll(2, "block.wood.hit", 0.5f, 3.0f, 3, 4, 0.05f),
		KitCore.hit(10, "entity.creaking.attack", 0.5f, 3.5f));
	static final KitCore.Note[] TRUNK_HIT = KitCore.score(
		KitCore.hit(0, "block.wood.break", 0.5f, 4.5f),
		KitCore.hit(0, "block.creaking_heart.hurt", 0.5f, 4.0f),
		KitCore.hit(1, "block.roots.break", 0.5f, 3.5f),
		KitCore.roll(2, "entity.player.attack.knockback", 0.5f, 3.0f, 2, 3, -0.04f));

	static final KitCore.Note[] GROVE_CALL = KitCore.score(
		KitCore.hit(0, "entity.creaking.activate", 0.5f, 5.0f),
		KitCore.hit(0, "item.goat_horn.sound.5", 0.5f, 4.0f),
		KitCore.roll(6, "block.roots.break", 0.5f, 3.0f, 10, 7, 0.03f),
		KitCore.roll(10, "block.creaking_heart.idle", 0.5f, 3.0f, 5, 14, 0.05f));
	static final KitCore.Note[] TRUNK = KitCore.score(
		KitCore.hit(0, "block.wood.break", 0.5f, 4.0f),
		KitCore.hit(0, "block.rooted_dirt.break", 0.5f, 3.0f),
		KitCore.hit(2, "block.cherry_wood.place", 0.5f, 2.0f));

	private KitCore.Prop heart;
	private final List<KitCore.Prop> moss = new ArrayList<>();
	private int presentTick;
	private KitCore.Playing sound;
	private float lastHealth;
	private boolean watching;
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
		ensurePresence(h, phase);
		presentTick = 1;
		Vec3 at = h.entity().position();
		KitCore.stage(h, KitCore.scoreEffect(at, ARRIVE));
		KitCore.Spikes.erupt(h, LOG, KitCore.ring(at, 2.6, 7, h.rng().unit()), 3.0f, 0.6f, 5, 30, 12, h.rng());
		KitCore.stage(h, new KitCore.Shockwave(at, 8.0, 14,
			KitCore.Look.of("minecraft:pale_oak_leaves").count(3))
			.trail(KitCore.Look.of("minecraft:white_ash").count(2)));
		KitCore.blast(h, KitCore.up(at, 1.0), SPLINTER);
		KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", HEART), KitCore.up(at, 2.0), true);
	}

	private double sizeOf(KitHost h, int phase) {
		return KitCore.scaleFor(h, "creaking", "phase_" + (phase + 1), 2.59);
	}

	private void ensurePresence(KitHost h, int phase) {
		if (presentTick % 20 != 0) return;
		Vec3 at = h.entity().position();
		if (phase == 0 && heart == null) {
			heart = KitCore.spawnBlock(h, HEART_BLOCK, KitCore.up(at, 2.0), 0f, 0f,
				KitCore.Pose.blockCentred(0.5f, 0.5f, 0.5f), KitCore.Style.glowing(HEART).glide(2));
		}
		if (phase > 0 && moss.isEmpty()) {
			for (int i = 0; i < 3; i++) {
				KitCore.Prop p = KitCore.spawnBlock(h, "minecraft:pale_hanging_moss", KitCore.up(at, 3.0), 0f, 0f,
					KitCore.Pose.block(0.9f, 1.6f, 0.9f).moved(-0.45f, -1.6f, -0.45f),
					KitCore.Style.plain().glide(3));
				if (p != null) moss.add(p);
			}
		}
	}

	static boolean stared(KitHost h) {
		Vec3 bossEye = h.entity().getEyePosition();
		double cone = Math.cos(Math.toRadians(h.values().ranged("watcher.glare_cone_degrees", 50.0, 10.0, 170.0) * 0.5));
		double range = h.values().ranged("watcher.glare_range", 24.0, 4.0, 64.0);
		ServerLevel level = h.level();
		for (Player p : h.cx().fighters(40.0)) {
			Vec3 eye = p.getEyePosition();
			Vec3 d = bossEye.subtract(eye);
			double len = d.length();
			if (len > range || len < 1e-3) continue;
			Vec3 look = p.getViewVector(1.0f);
			double dot = look.dot(d.scale(1.0 / len));
			if (dot < cone) continue;
			if (KitCore.clearSight(level, eye, bossEye)) return true;
		}
		return false;
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		ensurePresence(h, phase);
		presentTick++;
		Vec3 at = h.entity().position();
		double size = sizeOf(h, phase);
		float health = h.entity().getHealth();
		boolean stared = stared(h);
		if (lastHealth <= 0.0f) lastHealth = health;
		if (health < lastHealth - 1e-3f) {
			float damage = lastHealth - health;
			if (phase == 0 && !stared) {
				float soak = (float) h.values().ranged("watcher.unobserved_soak", 0.5, 0.0, 1.0);
				if (soak > 0.0f) h.entity().heal(damage * soak);
			}
			lastHealth = h.entity().getHealth();
		} else {
			lastHealth = health;
		}
		if (stared && phase == 0) {
			if (!watching) {
				watching = true;
				if (heart != null) heart.pose(h, KitCore.Pose.blockCentred(0.78f, 0.78f, 0.78f), 6);
			}
			if (presentTick % 4 == 0) {
				KitCore.puff(h, KitCore.Look.dust(HEART, 1.9f).spread(0.3, 0.3, 0.3).count(6),
					KitCore.up(at, 1.45 * size), true);
			}
		} else if (watching) {
			watching = false;
			if (heart != null) heart.pose(h, KitCore.Pose.blockCentred(0.6f, 0.6f, 0.6f), 6);
		}
		if (heart != null) {
			if (presentTick % 2 == 0) {
				heart.glide(h, KitCore.up(at, 1.45 * size), presentTick * 3.0f, 0.0f, true);
			}
			int every = enraged ? 14 : 24;
			int beat = presentTick % every;
			if (beat == 0) {
				heart.pose(h, KitCore.Pose.blockCentred(0.66f, 0.66f, 0.66f), 3);
				KitCore.puff(h, KitCore.Look.dust(HEART, 1.6f).spread(0.3, 0.3, 0.3).count(8),
					KitCore.up(at, 1.45 * size), false);
				sound = new KitCore.Playing(BEAT);
			} else if (beat == 4) {
				heart.pose(h, KitCore.Pose.blockCentred(0.5f, 0.5f, 0.5f), 6);
			}
		}
		if (!moss.isEmpty() && presentTick % 3 == 0) {
			int n = moss.size();
			for (int i = 0; i < n; i++) {
				double a = presentTick * 0.04 + i / (double) n * KitCore.TAU;
				double sway = Math.sin(presentTick * 0.12 + i) * 0.2;
				moss.get(i).glide(h, new Vec3(at.x + (0.6 + sway) * Math.cos(a) * size,
					at.y + 2.9 * size, at.z + (0.6 + sway) * Math.sin(a) * size));
			}
		}
		if (sound != null && !sound.tick(h.level(), at)) sound = null;
		if (presentTick % 4 == 0) {
			KitCore.puff(h, KitCore.Look.of("minecraft:pale_oak_leaves").spread(1.2, 1.4, 1.2).count(2),
				KitCore.up(at, 2.0 * size), false);
		}
		if (phase > 0 && presentTick % 6 == 0) {
			KitCore.puff(h, KitCore.Look.of("minecraft:white_ash").spread(2.0, 1.5, 2.0).count(6),
				KitCore.up(at, 1.5), false);
		}
	}

	@Override
	public void enrageTick(KitHost h, int t, int total) {
		Vec3 at = h.entity().position();
		if (t == 0) {
			sound = new KitCore.Playing(TURN);
			KitCore.stage(h, new KitCore.Vortex(at, 9.0, 5.0, 44, 8, true,
				KitCore.Look.of("minecraft:pale_oak_leaves").count(2)));
		}
		if (sound != null && !sound.tick(h.level(), at)) sound = null;
		double[][] squares = {{2.5, 8}, {4.5, 20}, {6.5, 32}};
		for (double[] sq : squares) {
			double k = sq[0];
			int when = (int) sq[1];
			if (t == when) {
				double side = k * 2.0;
				int n = (int) (side * 1.2);
				List<Vec3> pts = new ArrayList<>();
				double[][] edges = {{-1, -1, 1, 0}, {1, -1, 0, 1}, {1, 1, -1, 0}, {-1, 1, 0, -1}};
				for (double[] e : edges) {
					for (int i = 0; i < n; i++) {
						double f = i / (double) n * side;
						pts.add(new Vec3(at.x + e[0] * k + e[2] * f, at.y, at.z + e[1] * k + e[3] * f));
					}
				}
				KitCore.Spikes.erupt(h, LOG, pts, (float) (2.0 + k * 0.4), 0.55f, 5, 44 - when, 12, h.rng());
			}
		}
		if (t == 45) {
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", HEART), KitCore.up(at, 2.0), true);
			KitCore.blast(h, KitCore.up(at, 1.0), new KitCore.Blast(6.0f, "minecraft:explosion_emitter",
				"minecraft:block.wood.break", new Object[] {"minecraft:white_ash", 3},
				new Object[] {"minecraft:large_smoke", 1}, new Object[] {"minecraft:crit", 1}));
			KitCore.stage(h, new KitCore.Shockwave(at, 13.0, 16,
				KitCore.Look.of("minecraft:pale_oak_leaves").count(3)).trail(KitCore.Look.dust(HEART, 1.8f)));
			KitCore.Debris.burst(h, LOG, at, 7, 0.6, 0.45f, h.rng());
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 at = h.entity().position();
		if (heart != null) {
			Vec3 from = heart.position(h);
			if (from != null) {
				KitCore.Debris.burst(h, HEART_BLOCK, from, 4, 0.5, 0.3f, h.rng());
				KitCore.puff(h, KitCore.Look.block("minecraft:resin_block").spread(0.5, 0.5, 0.5).speed(0.3).count(40),
					from, true);
				KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", HEART), from, true);
			}
			heart.remove(h);
			heart = null;
		}
		for (KitCore.Prop p : moss) {
			List<int[]> ticks = List.of(new int[] {20});
			List<KitCore.Pose> poses = List.of(KitCore.Pose.block(0.9f, 0.01f, 0.9f).moved(-0.45f, -0.1f, -0.45f));
			KitCore.stage(h, new KitCore.Keyframed(p, ticks, poses, 0));
		}
		moss.clear();
		if (last) {
			KitCore.stage(h, KitCore.scoreEffect(at, LAST_DEATH));
			KitCore.Debris.burst(h, LOG, KitCore.up(at, 1.5), 9, 0.5, 0.5f, h.rng());
			KitCore.stage(h, new KitCore.Rain(at, 6.0, 7.0, 8, 120,
				KitCore.Look.of("minecraft:pale_oak_leaves").count(2)));
			KitCore.stage(h, new Eyes(KitCore.up(at, 2.6), new double[] {0.0, 1.0}, 40));
			KitCore.blast(h, KitCore.up(at, 1.0), SPLINTER);
		} else {
			KitCore.stage(h, KitCore.scoreEffect(at, HEART_BREAK));
			KitCore.stage(h, new KitCore.Shockwave(at, 9.0, 12, KitCore.Look.dust(HEART, 1.8f))
				.trail(KitCore.Look.of("minecraft:pale_oak_leaves")));
		}
	}

	@Override
	public void clean(KitHost h) {
		if (heart != null) {
			heart.remove(h);
			heart = null;
		}
		KitCore.Prop.removeAll(h, moss);
	}

	static final class Eyes implements Cine.Effect {
		final Vec3 at;
		final double[] facing;
		final int ticks;
		int t;

		Eyes(Vec3 at, double[] facing, int ticks) {
			this.at = at;
			this.facing = facing;
			this.ticks = ticks;
		}

		@Override
		public boolean tick(ServerLevel level, int age) {
			if (t % 2 == 0) {
				double[] side = KitCore.turn(facing, Math.PI / 2.0);
				List<Vec3> pts = List.of(KitCore.ahead(at, side, 0.18), KitCore.ahead(at, side, -0.18));
				KitCore.drawAt(level, KitCore.Look.dust(HEART, 1.1f), pts);
			}
			t++;
			return t < ticks;
		}
	}

	// ---- Brain ----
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
			case 0 -> StillnessAdvance.start(h, h.rng(), focus, enraged);
			case 1 -> RootSnare.start(h, h.rng(), focus, enraged);
			case 2 -> TrunkSlam.start(h, h.rng(), focus);
			case 3 -> PaleGrove.start(h, h.rng());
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

	static double bulk(KitHost h) {
		return Math.max(0.6, Math.min(4.0, h.entity().getBbHeight() / 1.95));
	}

	static List<Vec3> squarePoints(Vec3 at, double[] dir, double half) {
		Vec3 from = KitCore.ahead(at, dir, -half);
		List<Vec3> pts = new ArrayList<>(KitCore.strip(KitCore.up(from, 0.12), dir, half * 2.0, half,
			(int) (half * 4.0) + 3, (int) (half * 4.0) + 3));
		double[] side = KitCore.turn(dir, Math.PI / 2.0);
		pts.addAll(KitCore.line(corner(at, dir, side, -half, -half), corner(at, dir, side, half, half),
			(int) (half * 3.0) + 3));
		pts.addAll(KitCore.line(corner(at, dir, side, -half, half), corner(at, dir, side, half, -half),
			(int) (half * 3.0) + 3));
		return pts;
	}

	static Vec3 corner(Vec3 at, double[] dir, double[] side, double a, double b) {
		Vec3 p = KitCore.ahead(KitCore.ahead(at, dir, a), side, b);
		return KitCore.up(p, 0.12);
	}

	// ---- Stillness Advance ----
	static final class StillnessAdvance implements KitAttack {
		static final double LUNGE_LENGTH = 12.5;
		static final double LUNGE_HALF = 1.65;
		static final int DASH = 4;
		LivingEntity focus;
		Vec3 from;
		double[] dir = {0.0, 1.0};
		int left, dash = -1, lunges;
		float damage;
		final KitCore.Voices voices = new KitCore.Voices();
		int tick;

		static StillnessAdvance start(KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			double range = h.values().ranged("stillness_advance.range", 18.0, 4.0, 48.0);
			if (KitCore.aimAt(h, focus, range * 1.5) == null) return null;
			StillnessAdvance a = new StillnessAdvance();
			a.focus = focus;
			a.from = h.entity().position();
			a.voices.play(h.entity().position(), STILL);
			a.left = KitCore.windup(rng, 15, 8, 0.3) + LOCK;
			a.lunges = enraged ? 2 : 1;
			a.damage = (float) h.values().ranged("stillness_advance.damage", 14.0, 0.0, 1000.0);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (left > 0) {
				if (left > LOCK) {
					Vec3 me = h.entity().position();
					Vec3 target = KitCore.aimAt(h, focus, 48.0);
					if (target != null) {
						from = ground(h, me);
						dir = KitCore.flatDir(me, target);
						float yaw = KitCore.yawOf(dir);
						h.entity().setYRot(yaw);
						h.entity().setYHeadRot(yaw);
						h.entity().setXRot(0.0f);
					}
				}
				PALETTE.draw(h, KitCore.strip(KitCore.up(from, 0.12), dir, LUNGE_LENGTH, LUNGE_HALF, 16, 4), left);
				if (left % 5 == 0) {
					KitCore.puff(h, KitCore.Look.dust(HEART, 1.4f).spread(0.2, 0.1, 0.2).count(4),
						KitCore.up(from, 2.6), true);
					KitCore.puff(h, KitCore.Look.block(LOG).spread(0.4, 0.8, 0.4).speed(0.1).count(4),
						KitCore.up(from, 1.5), false);
				}
				left--;
				if (left == 0) {
					dash = 0;
					voices.play(from, BREAK);
					KitCore.Blow blow = new KitCore.Blow(damage, false).push(1.3, 0.45);
					KitCore.lane(h, from, dir, LUNGE_LENGTH, LUNGE_HALF, 3.5, blow);
				}
			} else if (dash >= 0) {
				double k = KitCore.easeOut((dash + 1) / (double) DASH);
				Vec3 at = KitCore.ahead(from, dir, (LUNGE_LENGTH - 1.0) * k);
				Vec3 spot = ground(h, at);
				h.entity().teleportTo(spot.x, spot.y, spot.z);
				float yaw = KitCore.yawOf(dir);
				h.entity().setYRot(yaw);
				h.entity().setYHeadRot(yaw);
				KitCore.Prop p = KitCore.spawnBlock(h, "minecraft:pale_oak_wood", at, yaw, 0f,
					KitCore.Pose.block(0.8f, 2.6f, 0.5f), KitCore.Style.glowing(BARK));
				if (p != null) {
					KitCore.stage(h, new KitCore.Keyframed(p,
						List.of(new int[] {10}, new int[] {12}),
						List.of(KitCore.Pose.block(0.8f, 2.6f, 0.5f), KitCore.Pose.block(0.01f, 2.6f, 0.01f)), 0));
				}
				KitCore.puff(h, KitCore.Look.of("minecraft:pale_oak_leaves").spread(0.6, 1.0, 0.6).speed(0.1).count(10),
					KitCore.up(at, 1.2), true);
				KitCore.puff(h, KitCore.Look.block(LOG).spread(0.4, 0.2, 0.4).speed(0.2).count(8), at, true);
				dash++;
				if (dash >= DASH) {
					Vec3 end = KitCore.ahead(from, dir, LUNGE_LENGTH - 1.0);
					KitCore.blast(h, KitCore.up(end, 0.8), SPLINTER);
					KitCore.stage(h, new KitCore.Shockwave(end, 4.0, 6,
						KitCore.Look.of("minecraft:pale_oak_leaves").count(2)));
					dash = -1;
					lunges--;
					if (lunges > 0) {
						left = KitCore.windup(h.rng(), 9, 5, 0.3) + LOCK;
						voices.play(end, STILL);
					} else {
						left = -9;
					}
				}
			} else {
				left++;
				if (left >= 0) return true;
			}
			voices.tick(h.level());
			return false;
		}
	}

	// ---- Root Snare ----
	static final class RootSnare implements KitAttack {
		static final double SQUARE_HALF = 2.0;
		record Square(Vec3 at, double[] dir, int left) {
		}

		final List<Square> squares = new ArrayList<>();
		float damage;
		int snare;
		final KitCore.Voices voices = new KitCore.Voices();
		int after = 6;
		int tick;

		static RootSnare start(KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			double range = h.values().ranged("root_snare.range", 28.0, 4.0, 64.0);
			Vec3 first = KitCore.aimAt(h, focus, range);
			if (first == null) return null;
			int n = (int) (enraged ? h.values().ranged("root_snare.squares_enraged", 5.0, 1.0, 12.0)
				: h.values().ranged("root_snare.squares", 3.0, 1.0, 12.0));
			List<Vec3> spots = new ArrayList<>();
			spots.add(first);
			for (net.minecraft.server.level.ServerPlayer p : h.cx().fighters(range)) {
				if (KitCore.flatDist(p.position(), first) > SQUARE_HALF * 2.5) spots.add(p.position());
			}
			while (spots.size() < n) {
				double a = rng.unit() * KitCore.TAU;
				double r = rng.range(SQUARE_HALF * 2.5, SQUARE_HALF * 4.0);
				spots.add(new Vec3(first.x + r * Math.cos(a), first.y, first.z + r * Math.sin(a)));
			}
			if (spots.size() > n) spots = spots.subList(0, n);
			Vec3 me = h.entity().position();
			RootSnare a = new RootSnare();
			for (int i = 0; i < spots.size(); i++) {
				Vec3 p = spots.get(i);
				a.squares.add(new Square(ground(h, p), KitCore.flatDir(me, p),
					KitCore.windup(rng, 20, 5, 0.0) + LOCK + i * 5));
			}
			a.voices.play(me, ROOT_CALL);
			a.damage = (float) h.values().ranged("root_snare.damage", 10.0, 0.0, 1000.0);
			a.snare = (int) Math.round(h.values().ranged("root_snare.snare_seconds", 2.0, 0.0, 20.0) * 20.0);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Rng rng = h.rng();
			List<Square> burst = new ArrayList<>();
			List<Square> keep = new ArrayList<>();
			for (Square s : squares) {
				PALETTE.draw(h, squarePoints(s.at(), s.dir(), SQUARE_HALF), s.left());
				int nl = s.left() - 1;
				if (nl <= 0) burst.add(s);
				else keep.add(new Square(s.at(), s.dir(), nl));
			}
			squares.clear();
			squares.addAll(keep);
			for (Square s : burst) {
				Vec3 at = s.at();
				double[] dir = s.dir();
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.2, 0.4);
				List<LivingEntity> caught = KitCore.lane(h, KitCore.ahead(at, dir, -SQUARE_HALF), dir, SQUARE_HALF * 2.0,
					SQUARE_HALF, 3.5, blow);
				if (snare > 0) {
					for (LivingEntity v : caught) KitCore.applyEffect(v, "minecraft:slowness", snare, 3);
				}
				double[] side = KitCore.turn(dir, Math.PI / 2.0);
				List<Vec3> pts = new ArrayList<>();
				pts.add(at);
				double[][] offs = {{-0.7, -0.7}, {0.7, 0.7}, {-0.7, 0.7}, {0.7, -0.7}};
				for (double[] o : offs) {
					Vec3 p = KitCore.ahead(KitCore.ahead(at, dir, o[0] * SQUARE_HALF), side, o[1] * SQUARE_HALF);
					pts.add(p);
				}
				KitCore.Spikes.erupt(h, LOG, pts, 2.6f, 0.5f, 3, 22, 10, rng);
				KitCore.puff(h, KitCore.Look.block("minecraft:rooted_dirt").spread(1.0, 0.2, 1.0).speed(0.25).count(24),
					at, true);
				KitCore.puff(h, KitCore.Look.of("minecraft:pale_oak_leaves").spread(1.0, 1.0, 1.0).count(10),
					KitCore.up(at, 1.5), true);
				voices.play(at, ROOT_BURST);
			}
			voices.tick(h.level());
			if (squares.isEmpty()) {
				after--;
				if (after <= 0) return true;
			}
			return false;
		}
	}

	// ---- Trunk Slam ----
	static final class TrunkSlam implements KitAttack {
		LivingEntity focus;
		double k;
		boolean settle;
		int left;
		double[] dir;
		float damage;
		final KitCore.Voices voices = new KitCore.Voices();
		int tick;

		static TrunkSlam start(KitHost h, Rng rng, LivingEntity focus) {
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, 28.0);
			if (aim == null) return null;
			TrunkSlam a = new TrunkSlam();
			a.focus = focus;
			a.dir = KitCore.flatDir(me, aim);
			a.voices.play(me, TRUNK_CALL);
			a.k = bulk(h);
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, 20, 6, 0.25));
			a.damage = (float) h.values().ranged("trunk_slam.damage", 16.0, 0.0, 1000.0);
			return a;
		}

		private void cut(KitHost h, Rng rng, Vec3 me, double[] dir) {
			double len = h.values().ranged("trunk_slam.length", 3.5, 0.5, 10.0) * k;
			double half = h.values().ranged("trunk_slam.half_width", 1.5, 0.2, 5.0) * k;
			double push = h.values().ranged("trunk_slam.push", 0.9, 0.0, 10.0);
			double lift = h.values().ranged("trunk_slam.lift", 0.4, 0.0, 4.0);
			KitCore.Blow blow = new KitCore.Blow(damage, false).push(push, lift);
			KitCore.lane(h, me, dir, len, half, 3.5 * k, blow);
			Vec3 start = KitCore.ahead(me, dir, 0.4);
			int n = Math.max(3, (int) (len / 1.4));
			List<Vec3> roots = new ArrayList<>();
			for (int i = 0; i < n; i++) {
				roots.add(ground(h, KitCore.ahead(start, dir, len * (i + 0.5) / n)));
			}
			KitCore.Spikes.erupt(h, LOG, roots, 1.8f, 0.5f, 3, 16, 8, rng);
			List<Vec3> trail = KitCore.line(KitCore.up(me, 1.2 * k), KitCore.up(KitCore.ahead(me, dir, len), 0.8 * k), 10);
			KitCore.draw(h, KitCore.Look.of("minecraft:pale_oak_leaves").spread(0.25, 0.25, 0.25).count(3), trail, true);
			KitCore.puff(h, KitCore.Look.block("minecraft:rooted_dirt").spread(half * 0.7, 0.2, half * 0.7).speed(0.15)
				.count(18), KitCore.up(KitCore.ahead(me, dir, len * 0.8), 0.3), true);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(half * 0.5, 0.3, half * 0.5).speed(0.05)
				.count(10), KitCore.up(KitCore.ahead(me, dir, len * 0.8), 0.5), true);
			KitCore.blast(h, KitCore.up(KitCore.ahead(me, dir, len * 0.8), 0.5), new KitCore.Blast(2.5f,
				"minecraft:explosion", "minecraft:block.wood.break", new Object[] {"minecraft:white_ash", 3},
				new Object[] {"minecraft:large_smoke", 1}, new Object[] {"minecraft:crit", 1}));
			voices.play(KitCore.up(me, 0.8), TRUNK_HIT);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Vec3 me = h.entity().position();
			double len = h.values().ranged("trunk_slam.length", 3.5, 0.5, 10.0) * k;
			double half = h.values().ranged("trunk_slam.half_width", 1.5, 0.2, 5.0) * k;
			if (!settle) {
				if (left > LOCK) {
					Vec3 aim = KitCore.aimAt(h, focus, 28.0);
					if (aim != null) dir = KitCore.flatDir(me, aim);
				}
				PALETTE.draw(h, KitCore.strip(KitCore.up(me, 0.12), dir, len, half, 14, 4), left);
				if (left == LOCK) {
					KitCore.sound(h.level(), "entity.creaking.attack", KitCore.up(me, 1.6 * k), 2.0f, 0.6f);
				}
				if (left <= 1) {
					cut(h, h.rng(), me, dir);
					settle = true;
					left = 9;
				} else {
					left--;
				}
			} else {
				if (left % 4 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:white_ash").spread(0.6 * k, 0.2, 0.6 * k)
						.speed(0.02).count(2), KitCore.up(me, 0.4), false);
				}
				if (left <= 1) {
					voices.tick(h.level());
					return true;
				}
				left--;
			}
			voices.tick(h.level());
			return false;
		}
	}

	// ---- Pale Grove ----
	static final class PaleGrove implements KitAttack {
		static final int GROVE_TICKS = 58;
		static final double TRUNK_HALF = 1.5;
		record Square(Vec3 at, double[] dir, int left) {
		}

		Vec3 ground;
		final List<Square> squares = new ArrayList<>();
		int toPlace;
		int t;
		float damage;
		final KitCore.Voices voices = new KitCore.Voices();

		static PaleGrove start(KitHost h, Rng rng) {
			if (h.cx().fighters(28.0).isEmpty() && h.cx().target() == null) return null;
			PaleGrove a = new PaleGrove();
			a.ground = ground(h, h.entity().position());
			a.voices.play(a.ground, GROVE_CALL);
			KitCore.Spikes.erupt(h, LOG, KitCore.ring(a.ground, 1.6, 6, rng.unit()), 2.0f, 0.45f, 8,
				GROVE_TICKS + 20, 10, rng);
			a.toPlace = (int) h.values().ranged("pale_grove.trunks", 12.0, 1.0, 30.0);
			a.damage = (float) h.values().ranged("pale_grove.damage", 12.0, 0.0, 1000.0);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			t++;
			Rng rng = h.rng();
			int every = Math.max(3, GROVE_TICKS / (Math.max(1, toPlace) + 1));
			if (toPlace > 0 && t % every == 0) {
				toPlace--;
				List<Vec3> fighters = new ArrayList<>();
				for (net.minecraft.server.level.ServerPlayer p : h.cx().fighters(28.0)) fighters.add(p.position());
				Vec3 spot;
				if (!fighters.isEmpty() && rng.unit() < 0.5) {
					spot = fighters.get(((int) (rng.unit() * fighters.size())) % fighters.size());
				} else {
					double a = rng.unit() * KitCore.TAU;
					double r = rng.range(3.0, 13.0);
					spot = new Vec3(ground.x + r * Math.cos(a), ground.y, ground.z + r * Math.sin(a));
				}
				double a = rng.unit() * Math.PI;
				squares.add(new Square(ground(h, spot), new double[] {Math.cos(a), Math.sin(a)},
					KitCore.windup(rng, 17, 5, 0.0) + LOCK));
			}
			if (t % 4 == 0) {
				KitCore.puff(h, KitCore.Look.of("minecraft:pale_oak_leaves").spread(10.0, 3.0, 10.0).count(10),
					KitCore.up(ground, 4.0), false);
			}
			List<Square> burst = new ArrayList<>();
			List<Square> keep = new ArrayList<>();
			for (Square s : squares) {
				PALETTE.draw(h, squarePoints(s.at(), s.dir(), TRUNK_HALF), s.left());
				int nl = s.left() - 1;
				if (nl <= 0) burst.add(s);
				else keep.add(new Square(s.at(), s.dir(), nl));
			}
			squares.clear();
			squares.addAll(keep);
			for (Square s : burst) {
				Vec3 at = s.at();
				double[] dir = s.dir();
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.6, 0.8);
				KitCore.lane(h, KitCore.ahead(at, dir, -TRUNK_HALF), dir, TRUNK_HALF * 2.0, TRUNK_HALF, 4.0, blow);
				KitCore.Spikes.erupt(h, LOG, List.of(at), 5.5f, 1.3f, 3, 30, 14, rng);
				KitCore.blast(h, KitCore.up(at, 0.5), new KitCore.Blast(2.0f, "minecraft:explosion",
					"minecraft:block.wood.break", new Object[] {"minecraft:white_ash", 3},
					new Object[] {"minecraft:large_smoke", 1}, new Object[] {"minecraft:crit", 1}));
				KitCore.puff(h, KitCore.Look.of("minecraft:pale_oak_leaves").spread(1.2, 2.0, 1.2).count(14),
					KitCore.up(at, 4.5), true);
				KitCore.Debris.burst(h, "minecraft:rooted_dirt", at, 2, 0.4, 0.35f, rng);
				voices.play(at, TRUNK);
			}
			if (t % 20 == 0) {
				KitCore.sound(h.level(), "block.creaking_heart.idle", ground, 3.0f, 0.5f);
			}
			voices.tick(h.level());
			return toPlace <= 0 && squares.isEmpty();
		}
	}

	@Override
	public com.goodday360.justanotherbosses.core.Phases.Prelude prelude(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at) {
		return KitRites.creakingPrelude();
	}

	@Override
	public KitRite riteShow(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at) {
		return KitRites.creakingRite();
	}

}
