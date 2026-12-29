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

/** The Snow Guardian (rust/src/bosses/snow_golem): Whiteout, volley, lance, avalanche, sentinels. */
public final class SnowGolemKit implements Kit {
	static final double REACH = 38.0;
	static final int AIM_RGB = 0xE8F4FF;
	static final int LOCKED_RGB = 0x5CC8FF;
	static final int LOCK = 8;
	static final KitCore.Look AIM = KitCore.Look.dust(AIM_RGB, 1.5f);
	static final KitCore.Look LOCKED = KitCore.Look.dust(LOCKED_RGB, 1.9f);
	static final KitCore.Palette PALETTE = new KitCore.Palette(AIM, LOCKED, LOCK);
	static final KitCore.Blast BURST_BLAST = new KitCore.Blast(4.0f, "minecraft:explosion_emitter",
		"minecraft:item.mace.smash_ground", new Object[] {"minecraft:snowflake", 5}, new Object[] {"minecraft:poof", 3});
	static final KitCore.Blast SENTINEL_BLAST = new KitCore.Blast(3.2f, "minecraft:explosion",
		"minecraft:block.snow.break", new Object[] {"minecraft:snowflake", 5}, new Object[] {"minecraft:poof", 3});
	static final KitCore.Blast STORM_BLAST = new KitCore.Blast(3.0f, "minecraft:explosion",
		"minecraft:block.snow.break", new Object[] {"minecraft:snowflake", 5}, new Object[] {"minecraft:poof", 3});
	static final KitCore.Blast TURN_BLAST = new KitCore.Blast(4.0f, "minecraft:explosion_emitter",
		"minecraft:block.snow.break", new Object[] {"minecraft:snowflake", 5}, new Object[] {"minecraft:poof", 3});
	static final KitCore.Blast DEATH_BLAST = new KitCore.Blast(3.0f, "minecraft:explosion",
		"minecraft:block.snow.break", new Object[] {"minecraft:snowflake", 5}, new Object[] {"minecraft:poof", 3});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.snow_golem.ambient", 0.5f, 4.5f),
		KitCore.hit(0, "block.snow.place", 0.55f, 3.5f),
		KitCore.roll(4, "block.powder_snow.place", 0.6f, 3.0f, 5, 3, 0.07f),
		KitCore.hit(14, "item.goat_horn.sound.2", 0.55f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.snow_golem.hurt", 0.55f, 5.0f),
		KitCore.hit(0, "entity.snow_golem.ambient", 0.45f, 4.5f),
		KitCore.roll(0, "block.powder_snow.place", 0.55f, 3.5f, 6, 3, 0.07f),
		KitCore.hit(20, "item.goat_horn.sound.7", 0.5f, 5.0f),
		KitCore.hit(24, "entity.generic.explode", 0.65f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.snow_golem.death", 0.5f, 5.0f),
		KitCore.hit(0, "block.snow.break", 0.55f, 4.5f),
		KitCore.roll(2, "block.powder_snow.break", 0.6f, 3.5f, 5, 3, -0.03f),
		KitCore.hit(18, "item.goat_horn.sound.3", 0.6f, 4.0f));
	static final KitCore.Note[] WHITEOUT_CALL = KitCore.score(
		KitCore.hit(0, "entity.snow_golem.ambient", 0.55f, 4.5f),
		KitCore.roll(0, "block.powder_snow.place", 0.55f, 3.5f, 6, 3, 0.06f),
		KitCore.hit(12, "item.goat_horn.sound.2", 0.5f, 4.0f));
	static final KitCore.Note[] HOWL = KitCore.score(
		KitCore.hit(0, "entity.snow_golem.ambient", 0.45f, 5.0f),
		KitCore.hit(0, "block.powder_snow.place", 0.5f, 4.0f),
		KitCore.roll(4, "entity.snow_golem.ambient", 0.7f, 3.5f, 4, 8, 0.04f),
		KitCore.roll(6, "block.powder_snow.place", 0.6f, 3.5f, 8, 4, 0.04f),
		KitCore.hit(20, "item.goat_horn.sound.3", 0.5f, 4.5f));
	static final KitCore.Note[] DECOY = KitCore.score(
		KitCore.hit(0, "entity.snow_golem.ambient", 0.7f, 2.4f),
		KitCore.roll(2, "entity.snowball.throw", 0.8f, 2.4f, 2, 3, 0.06f));
	static final KitCore.Note[] THROW = KitCore.score(
		KitCore.hit(0, "entity.snowball.throw", 0.55f, 4.5f),
		KitCore.hit(0, "entity.snow_golem.ambient", 0.55f, 4.0f),
		KitCore.roll(2, "entity.snowball.throw", 0.7f, 3.5f, 3, 2, 0.07f));
	static final KitCore.Note[] FALL = KitCore.score(
		KitCore.hit(0, "block.snow.break", 0.6f, 4.0f),
		KitCore.hit(0, "entity.snowball.throw", 0.8f, 3.0f));
	static final KitCore.Note[] VOLLEY_CALL = KitCore.score(
		KitCore.hit(0, "entity.snow_golem.ambient", 0.6f, 4.0f),
		KitCore.hit(0, "entity.snowball.throw", 0.55f, 3.5f),
		KitCore.roll(3, "entity.snowball.throw", 0.65f, 3.0f, 5, 2, 0.07f),
		KitCore.hit(12, "item.goat_horn.sound.4", 0.55f, 3.5f));
	static final KitCore.Note[] VOLLEY_FALL = KitCore.score(
		KitCore.hit(0, "block.snow.break", 0.65f, 3.5f),
		KitCore.hit(0, "entity.snowball.throw", 0.85f, 2.5f),
		KitCore.hit(1, "block.powder_snow.break", 0.7f, 2.5f));
	static final KitCore.Note[] LANCE_CALL = KitCore.score(
		KitCore.hit(0, "block.glass.place", 0.5f, 4.0f),
		KitCore.hit(0, "entity.snow_golem.ambient", 0.55f, 4.0f),
		KitCore.roll(4, "block.snow.place", 0.55f, 3.0f, 5, 3, 0.09f),
		KitCore.hit(14, "item.goat_horn.sound.1", 0.55f, 3.5f));
	static final KitCore.Note[] LANCE_FIRE = KitCore.score(
		KitCore.hit(0, "block.glass.break", 0.5f, 5.0f),
		KitCore.roll(0, "block.snow.break", 0.55f, 4.0f, 6, 2, 0.07f),
		KitCore.hit(1, "entity.snow_golem.ambient", 0.6f, 4.0f));
	static final KitCore.Note[] AVALANCHE_CALL = KitCore.score(
		KitCore.hit(0, "block.snow.break", 0.6f, 4.5f),
		KitCore.hit(0, "block.powder_snow.place", 0.6f, 3.5f),
		KitCore.roll(3, "block.snow.step", 0.65f, 3.0f, 4, 4, 0.06f),
		KitCore.hit(12, "item.goat_horn.sound.6", 0.55f, 4.0f));
	static final KitCore.Note[] AVALANCHE_BURST = KitCore.score(
		KitCore.hit(0, "item.mace.smash_ground", 0.55f, 4.5f),
		KitCore.hit(0, "block.snow.break", 0.6f, 4.5f),
		KitCore.hit(1, "entity.generic.explode", 0.65f, 3.5f),
		KitCore.roll(3, "block.powder_snow.break", 0.6f, 3.0f, 4, 3, -0.05f));
	static final KitCore.Note[] SENTINEL_CALL = KitCore.score(
		KitCore.hit(0, "entity.snow_golem.ambient", 0.6f, 4.0f),
		KitCore.hit(0, "block.snow.place", 0.6f, 3.5f),
		KitCore.roll(4, "block.powder_snow.place", 0.6f, 3.0f, 5, 3, 0.08f),
		KitCore.hit(14, "item.goat_horn.sound.5", 0.55f, 3.5f));
	static final KitCore.Note[] SENTINEL_BURST = KitCore.score(
		KitCore.hit(0, "block.snow.break", 0.55f, 4.5f),
		KitCore.hit(0, "entity.snowball.throw", 0.9f, 3.5f),
		KitCore.roll(1, "block.glass.break", 0.55f, 4.0f, 3, 2, 0.08f));

	private final List<KitCore.Prop> pieces = new ArrayList<>();
	private double spin;
	private int tick;
	private KitCore.Playing turnSound, introSound;
	private LivingEntity lastTarget;
	private int lastAbility = -1;

	@Override
	public boolean handlesEnrage() {
		return true;
	}

	@Override
	public int enrageTicks(KitHost h) {
		return 50;
	}

	static Vec3 ground(KitHost h, Vec3 at) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(at, 1.0), 3.0, 8.0);
		return g != null ? g : at;
	}

	static List<Vec3> circlePoints(Vec3 at, double radius, int left, int total) {
		Vec3 g = KitCore.up(at, 0.12);
		int n = Math.max(12, Math.min(48, (int) (radius * 7.0)));
		List<Vec3> pts = new ArrayList<>(KitCore.ring(g, radius, n, 0.0));
		double grow = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
		double inner = Math.max(0.25, radius * grow);
		pts.addAll(KitCore.ring(g, inner, (int) (n * grow) + 4, left * 0.12));
		return pts;
	}

	static List<Vec3> lanePoints(Vec3 from, double[] dir, double length, double half) {
		List<Vec3> pts = new ArrayList<>(KitCore.strip(KitCore.up(from, 0.12), dir, length, half, 18, 3));
		double d = 0.9;
		while (d < length) {
			pts.add(KitCore.up(KitCore.ahead(from, dir, d), 0.12));
			d += 1.5;
		}
		return pts;
	}

	static double laneCover(KitHost h, Vec3 from, double[] dir, double max, double height) {
		double d = 0.5;
		while (d <= max) {
			Vec3 p = KitCore.ahead(from, dir, d);
			AABB box = new AABB(p.x - 0.15, p.y + 0.25, p.z - 0.15, p.x + 0.15, p.y + height, p.z + 0.15);
			if (BossUtil.hasCollisions(h.level(), box)) return Math.max(0.5, Math.min(max, d - 0.5));
			d += 0.5;
		}
		return max;
	}

	static boolean openAt(KitHost h, Vec3 at, double height) {
		AABB box = new AABB(at.x - 0.4, at.y + 0.1, at.z - 0.4, at.x + 0.4, at.y + height, at.z + 0.4);
		return !BossUtil.hasCollisions(h.level(), box);
	}

	static final class Mark {
		Vec3 at;
		double radius;
		int left, total;
		Mark(Vec3 at, double radius, int left) {
			this.at = at;
			this.radius = radius;
			this.left = left;
			this.total = left;
		}
	}

	static List<Mark> tickMarks(KitHost h, List<Mark> marks) {
		List<Mark> landed = new ArrayList<>();
		for (Mark m : marks) {
			PALETTE.draw(h, circlePoints(m.at, m.radius, Math.max(1, m.left), Math.max(1, m.total)), m.left);
			if (m.left <= 1) landed.add(m);
			else m.left--;
		}
		marks.removeAll(landed);
		return landed;
	}

	private void ensure(KitHost h) {
		if (!pieces.isEmpty() || tick % 20 != 0) return;
		Vec3 eyes = h.entity().getEyePosition();
		for (int i = 0; i < 3; i++) {
			double a = i / 3.0 * KitCore.TAU;
			Vec3 at = new Vec3(eyes.x + 0.8 * Math.cos(a), eyes.y + 0.4, eyes.z + 0.8 * Math.sin(a));
			KitCore.Prop p = KitCore.spawnBlock(h, "minecraft:snow_block", at, 0f, 0f,
				KitCore.Pose.blockCentred(0.22f, 0.22f, 0.22f), KitCore.Style.glowing(AIM_RGB).glide(3));
			if (p != null) pieces.add(p);
		}
	}

	private void place(KitHost h) {
		Vec3 eyes = h.entity().getEyePosition();
		double width = h.entity().getBbWidth(), height = h.entity().getBbHeight();
		double radius = width * 0.9, lift = height * 0.55;
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(tick * 0.12 + i * 1.6) * 0.1;
			pieces.get(i).glide(h, new Vec3(eyes.x + radius * Math.cos(a),
				eyes.y + lift + bob - height * 0.5, eyes.z + radius * Math.sin(a)));
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		introSound = new KitCore.Playing(ARRIVE);
		ensure(h);
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		KitCore.stage(h, new KitCore.Shockwave(g, 7.0, 12, KitCore.Look.of("minecraft:snowflake").count(2))
			.trail(KitCore.Look.of("minecraft:poof")));
		KitCore.stage(h, new KitCore.Column(g, 8.0, 0.7, 8, 10,
			KitCore.Look.of("minecraft:snowflake").spread(0.25, 0.4, 0.25).count(3)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(g, 0.0), 6.0, 6.0, 4, 46,
			KitCore.Look.of("minecraft:snowflake").count(2)));
		KitCore.Debris.burst(h, "minecraft:snow_block", KitCore.up(g, 0.5), 5, 0.5, 0.3f, h.rng());
		KitCore.blast(h, KitCore.up(g, 0.6), DEATH_BLAST);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		tick++;
		ensure(h);
		spin += enraged ? 0.22 : 0.11;
		if (tick % 2 == 0) place(h);
		Vec3 eyes = h.entity().getEyePosition();
		if (introSound != null && !introSound.tick(h.level(), eyes)) introSound = null;
		if (turnSound != null && !turnSound.tick(h.level(), eyes)) turnSound = null;
		if (tick % 3 == 0) {
			Vec3 at = h.entity().position();
			KitCore.puff(h, KitCore.Look.of("minecraft:snowflake").spread(0.5, 0.8, 0.5).speed(0.02).count(3), eyes, false);
			KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.1f).spread(0.7, 0.08, 0.7).count(3),
				KitCore.up(at, 0.15), false);
			if (enraged) KitCore.puff(h, KitCore.Look.dust(LOCKED_RGB, 1.3f).spread(0.5, 0.7, 0.5).count(3), eyes, false);
		}
	}

	@Override
	public void enrageTick(KitHost h, int t, int total) {
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		if (t == 0) {
			turnSound = new KitCore.Playing(TURN);
			KitCore.stage(h, new KitCore.Vortex(KitCore.up(g, 0.2), 7.0, 4.0, 30, 6, true,
				KitCore.Look.of("minecraft:snowflake").count(2)));
		}
		if (t < 34 && t % 3 == 0) {
			double k = t / 34.0;
			List<Vec3> pts = KitCore.ring(KitCore.up(g, 0.15), 6.5 * (1.0 - k) + 0.6, 22, t * 0.2);
			KitCore.draw(h, KitCore.Look.dust(LOCKED_RGB, 1.5f), pts, true);
		}
		if (t == 34) {
			List<Vec3> ring = KitCore.ring(KitCore.up(g, 0.0), 2.6, 8, 0.0);
			KitCore.Spikes.erupt(h, "minecraft:packed_ice", ring, 1.8f, 0.6f, 2, 18, 8, h.rng());
			KitCore.Debris.burst(h, "minecraft:snow_block", KitCore.up(g, 0.5), 8, 0.6, 0.3f, h.rng());
			KitCore.stage(h, new KitCore.Shockwave(g, 7.5, 10, KitCore.Look.of("minecraft:snowflake").count(2))
				.trail(KitCore.Look.of("minecraft:poof")));
			KitCore.blast(h, KitCore.up(g, 0.6), TURN_BLAST);
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			KitCore.Prop p = pieces.get(i);
			Vec3 from = p.position(h);
			if (from != null) {
				double a = i / (double) n * KitCore.TAU;
				KitCore.Debris.fling(h, "minecraft:snow_block", from,
					new Vec3(Math.cos(a) * 0.1, 0.24, Math.sin(a) * 0.1), g.y, 0.26f, h.rng());
			}
			p.remove(h);
		}
		pieces.clear();
		KitCore.Debris.burst(h, "minecraft:snow_block", KitCore.up(g, 0.5), 8, 0.6, 0.3f, h.rng());
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(g, 0.8), DEATH));
		KitCore.stage(h, new KitCore.Shockwave(g, 7.0, 12, KitCore.Look.of("minecraft:snowflake").count(2))
			.trail(KitCore.Look.of("minecraft:poof")));
		KitCore.stage(h, new KitCore.Column(g, 10.0, 0.7, 10, 12,
			KitCore.Look.of("minecraft:snowflake").spread(0.25, 0.4, 0.25).count(3)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(g, 0.0), 6.5, 7.0, 5, 60,
			KitCore.Look.of("minecraft:snowflake").count(2)));
		KitCore.blast(h, KitCore.up(g, 0.6), DEATH_BLAST);
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, pieces);
		turnSound = null;
		introSound = null;
		tick = 0;
		spin = 0;
	}

	@Override
	public KitAttack pick(KitHost h, int phase, boolean enraged, float frac) {
		LivingEntity target = h.cx().target();
		if (target == null || !target.isAlive()) {
			List<ServerPlayer> fighters = h.cx().fighters(h.profile().reach);
			target = fighters.isEmpty() ? null : fighters.get(0);
			if (target != null && h.mob() != null) h.mob().setTarget(target);
		}
		if (target == null) return null;
		List<Integer> pool = new ArrayList<>();
		if (phase == 0 && h.profile().phase1Pool.length > 0) {
			for (int i : h.profile().phase1Pool) pool.add(i);
		} else if (phase == 0 && frac > 0.5f && h.profile().halfPool.length > 0) {
			for (int i : h.profile().halfPool) pool.add(i);
		} else {
			for (int i = 0; i < 5; i++) pool.add(i);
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
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		boolean enr = enraged || h.enraged();
		KitAttack attack = switch (index) {
			case 0 -> Whiteout.start(this, h, h.rng(), focus, enr);
			case 1 -> Volley.start(this, h, h.rng(), focus, enr);
			case 2 -> IceLance.start(this, h, h.rng(), focus, enr);
			case 3 -> Avalanche.start(this, h, h.rng());
			case 4 -> Sentinels.start(this, h, h.rng(), focus, enr);
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastAbility = index;
		return attack;
	}

	static final class Volley implements KitAttack {
		final SnowGolemKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		final List<Mark> marks = new ArrayList<>();
		double radius;
		float damage;
		int tail = 4;

		private Volley(SnowGolemKit kit) { this.kit = kit; }

		static Volley start(SnowGolemKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			double range = v.ranged("snowball_volley.range", 30.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, range);
			if (target == null) return null;
			Volley a = new Volley(kit);
			Vec3 centre = ground(h, target);
			a.radius = v.ranged("snowball_volley.radius", 2.1, 0.8, 5.0);
			int count = (int) v.ranged(enraged ? "snowball_volley.count_low" : "snowball_volley.count", enraged ? 9.0 : 6.0, 1.0, 16.0);
			int base = KitCore.windup(rng, 17, 5, 0.2) + LOCK;
			a.voices.play(h.entity().getEyePosition(), VOLLEY_CALL);
			for (int i = 0; i < count; i++) {
				double ang = i * 2.399963 + rng.unit() * 0.4;
				double r = i == 0 ? 0.0 : a.radius * 1.35 * Math.sqrt(i);
				Vec3 at = ground(h, new Vec3(centre.x + r * Math.cos(ang), centre.y, centre.z + r * Math.sin(ang)));
				a.marks.add(new Mark(at, a.radius, base + i * 5));
			}
			a.damage = (float) v.ranged("snowball_volley.damage", 7.5, 0.0, 1000.0);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			for (Mark m : tickMarks(h, marks)) {
				Vec3 from = KitCore.up(m.at, 8.0);
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.3, 0.15);
				for (LivingEntity e : KitCore.within(h, m.at, radius, 3.0)) KitCore.land(h, e, from, blow);
				KitCore.puff(h, KitCore.Look.of("minecraft:item_snowball").spread(0.5, 0.3, 0.5).speed(0.15).count(12),
					KitCore.up(m.at, 0.4), true);
				KitCore.puff(h, KitCore.Look.of("minecraft:snowflake").spread(0.4, 0.3, 0.4).count(8),
					KitCore.up(m.at, 0.5), true);
				KitCore.stage(h, new KitCore.Shockwave(m.at, radius + 0.6, 4, KitCore.Look.of("minecraft:snowflake").count(1)));
				KitCore.sound(h.level(), "block.snow.break", KitCore.up(m.at, 0.4), 2.4f, 0.85f);
				voices.play(KitCore.up(m.at, 0.4), VOLLEY_FALL);
			}
			voices.tick(h.level());
			if (marks.isEmpty()) {
				tail--;
				return tail <= 0;
			}
			return false;
		}
	}

	static final class IceLance implements KitAttack {
		final SnowGolemKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		Vec3 from;
		double[] dir;
		double length, half, damage, maxLen, range;
		int left, tail;
		double[] offsets;
		boolean locked, done;

		private IceLance(SnowGolemKit kit) { this.kit = kit; }

		static IceLance start(SnowGolemKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			IceLance a = new IceLance(kit);
			a.focus = focus;
			a.range = v.ranged("ice_lance.range", 28.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, a.range);
			if (target == null) return null;
			a.from = ground(h, h.entity().position());
			a.dir = KitCore.flatDir(a.from, target);
			a.maxLen = v.ranged("ice_lance.length", 15.0, 4.0, 26.0);
			a.length = Math.max(3.0, laneCover(h, a.from, a.dir, a.maxLen, 2.2));
			a.left = KitCore.windup(rng, 18, 6, 0.2) + LOCK;
			a.half = v.ranged("ice_lance.width", 2.0, 0.6, 4.0) * 0.5;
			a.damage = (float) v.ranged("ice_lance.damage", 12.5, 0.0, 1000.0);
			a.offsets = enraged ? new double[] {-1.9, 1.9} : new double[] {0.0};
			a.tail = 6;
			a.voices.play(h.entity().getEyePosition(), LANCE_CALL);
			return a;
		}

		List<Vec3> laneStarts() {
			double[] side = new double[] {-dir[1], dir[0]};
			List<Vec3> out = new ArrayList<>();
			for (double o : offsets) out.add(new Vec3(from.x + side[0] * o, from.y, from.z + side[1] * o));
			return out;
		}

		@Override
		public boolean tick(KitHost h) {
			Rng rng = h.rng();
			if (done) {
				tail--;
				voices.tick(h.level());
				return tail <= 0;
			}
			if (left > 0) {
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range);
					if (target != null) {
						from = ground(h, h.entity().position());
						dir = KitCore.flatDir(from, target);
						length = Math.max(3.0, laneCover(h, from, dir, maxLen, 2.2));
					}
				}
				for (Vec3 start : laneStarts()) PALETTE.draw(h, lanePoints(start, dir, length, half), left);
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "block.glass.place", KitCore.up(from, 0.8), 2.8f, 1.3f);
				}
				left--;
				if (left <= 0) {
					done = true;
					tail = 6;
					KitCore.Blow blow = new KitCore.Blow((float) damage, false).push(0.8, 0.4);
					for (Vec3 start : laneStarts()) {
						KitCore.lane(h, start, dir, length, half, 2.6, blow);
						double d = 0.8;
						int i = 0;
						while (d < length) {
							Vec3 at = KitCore.ahead(start, dir, d);
							if (i % 2 == 0) {
								List<Vec3> one = new ArrayList<>();
								one.add(at);
								KitCore.Spikes.erupt(h, i % 4 == 0 ? "minecraft:packed_ice" : "minecraft:blue_ice",
									one, 1.7f, 0.5f, 2, 14, 8, rng);
							}
							KitCore.puff(h, KitCore.Look.of("minecraft:snowflake").spread(0.3, 0.2, 0.3).count(3),
								KitCore.up(at, 0.4), false);
							d += 1.1;
							i++;
						}
						KitCore.puff(h, KitCore.Look.dust(LOCKED_RGB, 1.6f).spread(length * 0.4, 0.3, half).count(16),
							KitCore.up(KitCore.ahead(start, dir, length * 0.5), 0.4), true);
						KitCore.sound(h.level(), "block.glass.break", KitCore.up(start, 0.5), 3.2f, 0.65f);
						KitCore.sound(h.level(), "block.snow.break", KitCore.up(start, 0.5), 3.0f, 0.7f);
						voices.play(KitCore.up(start, 0.5), LANCE_FIRE);
					}
				}
			} else tail--;
			voices.tick(h.level());
			return done && tail <= 0;
		}
	}

	static final class Avalanche implements KitAttack {
		final SnowGolemKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 center;
		double radius, inner;
		float damage;
		double push, lift;
		int left, total, tick, settle;
		boolean warned, settlePhase;

		private Avalanche(SnowGolemKit kit) { this.kit = kit; }

		static Avalanche start(SnowGolemKit kit, KitHost h, Rng rng) {
			Values v = h.values();
			Avalanche a = new Avalanche(kit);
			a.center = ground(h, h.entity().position());
			a.radius = v.ranged("avalanche.radius", 7.8, 3.0, 14.0);
			a.inner = Math.min(v.ranged("avalanche.inner", 2.8, 0.8, 6.0), a.radius - 1.0);
			a.damage = (float) v.ranged("avalanche.damage", 13.0, 0.0, 1000.0);
			a.push = v.ranged("avalanche.push", 1.6, 0.0, 10.0);
			a.lift = v.ranged("avalanche.lift", 0.45, 0.0, 4.0);
			int wind = (int) v.ranged("avalanche.wind_up_ticks", 30.0, 4.0, 200.0);
			int jitter = (int) v.ranged("avalanche.wind_up_jitter", 8.0, 0.0, 100.0);
			a.total = KitCore.windup(rng, wind, jitter, 0.2) + LOCK;
			a.left = a.total;
			a.voices.play(h.entity().getEyePosition(), AVALANCHE_CALL);
			return a;
		}

		static List<Vec3> bandPoints(Vec3 center, double inner, double outer) {
			Vec3 g = KitCore.up(center, 0.12);
			double mid = (inner + outer) * 0.5;
			List<Vec3> pts = new ArrayList<>(KitCore.ring(g, outer, 40, 0.0));
			pts.addAll(KitCore.ring(g, inner, 22, 0.0));
			pts.addAll(KitCore.ring(g, mid, 30, 0.0));
			for (int i = 0; i < 12; i++) {
				double a = i / 12.0 * KitCore.TAU;
				double[] dir = new double[] {Math.cos(a), Math.sin(a)};
				pts.add(KitCore.up(KitCore.ahead(center, dir, inner), 0.12));
				pts.add(KitCore.up(KitCore.ahead(center, dir, mid), 0.12));
				pts.add(KitCore.up(KitCore.ahead(center, dir, outer), 0.12));
			}
			return pts;
		}

		void burst(KitHost h, Rng rng) {
			KitCore.Blow blow = new KitCore.Blow(damage, false, push, lift);
			for (LivingEntity e : KitCore.within(h, center, radius, 3.0)) {
				Vec3 at = e.position();
				if (KitCore.flatDist(at, center) < inner) continue;
				KitCore.land(h, e, center, blow);
			}
			Vec3 burstAt = KitCore.up(center, 0.7);
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", LOCKED_RGB), burstAt, true);
			KitCore.blast(h, KitCore.up(center, 0.5), BURST_BLAST);
			KitCore.stage(h, new KitCore.Shockwave(KitCore.up(center, 0.08), radius + 2.0, 10,
				KitCore.Look.of("minecraft:snowflake").count(2)).trail(KitCore.Look.of("minecraft:poof")));
			for (int k = 0; k < 12; k++) {
				double a = k / 12.0 * KitCore.TAU;
				Vec3 at = KitCore.ahead(center, new double[] {Math.cos(a), Math.sin(a)}, radius * 0.82);
				KitCore.puff(h, KitCore.Look.block("minecraft:snow_block").spread(0.6, 0.3, 0.6).speed(0.15).count(8),
					KitCore.up(at, 0.5), true);
			}
			List<Vec3> ring = new ArrayList<>();
			for (int k = 0; k < 10; k++) {
				double a = k / 10.0 * KitCore.TAU;
				ring.add(KitCore.ahead(center, new double[] {Math.cos(a), Math.sin(a)}, radius * 0.62));
			}
			KitCore.Spikes.erupt(h, "minecraft:snow_block", ring, 1.8f, 0.65f, 2, 14, 9, rng);
			KitCore.Debris.burst(h, "minecraft:snow_block", KitCore.up(center, 0.4), 8, 0.6, 0.3f, rng);
			KitCore.sound(h.level(), "item.mace.smash_ground", burstAt, 3.4f, 0.6f);
			KitCore.sound(h.level(), "block.snow.break", burstAt, 3.2f, 0.65f);
			voices.play(burstAt, AVALANCHE_BURST);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (!settlePhase) {
				center = ground(h, h.entity().position());
				PALETTE.draw(h, bandPoints(center, inner, radius), left);
				if (left % 3 == 0) {
					List<Vec3> ring = KitCore.ring(KitCore.up(center, 0.15), inner, 18, left * 0.1);
					KitCore.draw(h, KitCore.Look.of("minecraft:snowflake").count(1), ring, false);
					KitCore.puff(h, KitCore.Look.block("minecraft:snow_block").spread(radius * 0.6, 0.15, radius * 0.6)
						.speed(0.06).count(4), KitCore.up(center, 0.3), false);
				}
				if (!warned && left <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "entity.snow_golem.ambient", KitCore.up(center, 1.0), 3.0f, 0.55f);
				}
				if (left <= 1) {
					burst(h, h.rng());
					settlePhase = true;
					settle = 10;
				} else left--;
			} else {
				voices.tick(h.level());
				if (settle <= 1) return true;
				settle--;
				return false;
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class Sentinels implements KitAttack {
		final SnowGolemKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		static final class Sentinel {
			Vec3 spot;
			Mark mark;
			KitCore.Prop body, head;
			boolean grown, burst;
		}
		final List<Sentinel> sentinels = new ArrayList<>();
		double radius;
		float damage;
		int tail = 6, tick;

		private Sentinels(SnowGolemKit kit) { this.kit = kit; }

		static Sentinels start(SnowGolemKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			double range = v.ranged("snowbound_sentinels.range", 30.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, range);
			if (target == null) return null;
			Sentinels a = new Sentinels(kit);
			Vec3 centre = ground(h, target);
			a.radius = v.ranged("snowbound_sentinels.radius", 3.1, 1.2, 6.0);
			int count = (int) v.ranged(enraged ? "snowbound_sentinels.count_low" : "snowbound_sentinels.count", enraged ? 4.0 : 3.0, 1.0, 6.0);
			int base = KitCore.windup(rng, 20, 5, 0.1) + LOCK;
			a.voices.play(h.entity().getEyePosition(), SENTINEL_CALL);
			for (int i = 0; i < count; i++) {
				double ang = i / (double) Math.max(1, count) * KitCore.TAU;
				Vec3 at = ground(h, new Vec3(centre.x + 5.0 * Math.cos(ang), centre.y, centre.z + 5.0 * Math.sin(ang)));
				Sentinel s = new Sentinel();
				s.spot = at;
				float yaw = (float) rng.range(0.0, 360.0);
				s.body = KitCore.spawnBlock(h, "minecraft:snow_block", KitCore.up(at, 0.1), yaw, 0f,
					KitCore.Pose.blockCentred(0.2f, 0.2f, 0.2f).moved(0f, 0.65f, 0f), KitCore.Style.glowing(LOCKED_RGB).glide(2));
				s.head = KitCore.spawnBlock(h, "minecraft:carved_pumpkin", KitCore.up(at, 1.6), yaw, 0f,
					KitCore.Pose.blockCentred(0.15f, 0.15f, 0.15f), KitCore.Style.glowing(LOCKED_RGB).glide(2));
				s.mark = new Mark(at, a.radius, base + i * 5);
				a.sentinels.add(s);
			}
			a.damage = (float) v.ranged("snowbound_sentinels.damage", 9.5, 0.0, 1000.0);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Rng rng = h.rng();
			List<Sentinel> bursts = new ArrayList<>();
			for (Sentinel s : sentinels) {
				if (s.burst) continue;
				if (!s.grown) {
					s.grown = true;
					int total = Math.min(s.mark.total, 59);
					if (s.body != null) s.body.poseDirect(h.level(), KitCore.Pose.blockCentred(0.8f, 1.3f, 0.8f).moved(0f, 0.65f, 0f), total);
					if (s.head != null) s.head.poseDirect(h.level(), KitCore.Pose.blockCentred(0.55f, 0.55f, 0.55f), total);
				}
				List<Mark> one = new ArrayList<>();
				one.add(s.mark);
				List<Mark> landed = tickMarks(h, one);
				if (!one.isEmpty()) s.mark = one.get(0);
				if (!landed.isEmpty()) bursts.add(s);
				else if (s.mark.left % 3 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:snowflake").spread(0.4, 0.6, 0.4).count(3),
						KitCore.up(s.spot, 1.0), false);
				}
			}
			for (Sentinel s : bursts) {
				s.burst = true;
				if (s.body != null) { s.body.remove(h); s.body = null; }
				if (s.head != null) { s.head.remove(h); s.head = null; }
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.5, 0.25);
				for (LivingEntity e : KitCore.within(h, s.spot, radius, 3.0)) KitCore.land(h, e, s.spot, blow);
				KitCore.blast(h, KitCore.up(s.spot, 0.6), SENTINEL_BLAST);
				KitCore.stage(h, new KitCore.Shockwave(s.spot, radius + 1.4, 7, KitCore.Look.of("minecraft:snowflake").count(2))
					.trail(KitCore.Look.of("minecraft:poof")));
				List<Vec3> ring = KitCore.ring(KitCore.up(s.spot, 0.0), radius * 0.55, 5, 0.0);
				KitCore.Spikes.erupt(h, "minecraft:snow_block", ring, 1.3f, 0.55f, 2, 10, 7, rng);
				KitCore.sound(h.level(), "block.snow.break", KitCore.up(s.spot, 0.5), 2.8f, 0.8f);
				voices.play(KitCore.up(s.spot, 0.5), SENTINEL_BURST);
			}
			voices.tick(h.level());
			boolean all = true;
			for (Sentinel s : sentinels) if (!s.burst) { all = false; break; }
			if (all) {
				tail--;
				return tail <= 0;
			}
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			for (Sentinel s : sentinels) {
				if (s.body != null) s.body.remove(h);
				if (s.head != null) s.head.remove(h);
			}
		}
	}

	static final class Whiteout implements KitAttack {
		final SnowGolemKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		final KitCore.Voices decoyVoices = new KitCore.Voices();
		static final class Decoy { Vec3 at; final List<KitCore.Prop> props = new ArrayList<>(); }
		final List<Mark> marks = new ArrayList<>();
		final List<Decoy> decoys = new ArrayList<>();
		LivingEntity focus;
		Vec3 center, home;
		double blindRadius, radius, range = 40.0;
		float damage;
		int left, total, duration, blizzard, volleyIn, volleysLeft, tail = 8, tick, mode; // 0 windup,1 storm,2 tail
		boolean warned;

		private Whiteout(SnowGolemKit kit) { this.kit = kit; }

		static Whiteout start(SnowGolemKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			Whiteout a = new Whiteout(kit);
			a.focus = focus;
			a.center = ground(h, h.entity().position());
			a.left = KitCore.windup(rng, 14, 4, 0.0) + LOCK;
			a.total = a.left;
			a.blindRadius = v.ranged("whiteout.blind_radius", 20.0, 8.0, 40.0);
			a.radius = v.ranged("whiteout.radius", 2.75, 1.2, 5.0);
			a.damage = (float) v.ranged("whiteout.damage", 9.5, 0.0, 1000.0);
			a.duration = (int) Math.round(v.ranged("whiteout.seconds", 6.0, 2.0, 16.0) * 20.0);
			a.volleysLeft = (int) v.ranged(enraged ? "whiteout.volleys_low" : "whiteout.volleys", enraged ? 3.0 : 2.0, 0.0, 6.0);
			a.voices.play(h.entity().getEyePosition(), WHITEOUT_CALL);
			return a;
		}

		Vec3 decoyAt(KitHost h, Rng rng) {
			if (!decoys.isEmpty() && rng.unit() < 0.75) {
				int i = (int) (rng.unit() * decoys.size()) % decoys.size();
				return decoys.get(i).at;
			}
			double a = rng.unit() * KitCore.TAU;
			double r = 4.0 + rng.unit() * 6.0;
			return KitCore.up(KitCore.ahead(center, new double[] {Math.cos(a), Math.sin(a)}, r), 1.2);
		}

		void storm(KitHost h, Rng rng) {
			center = ground(h, h.entity().position());
			home = center;
			Vec3 dest = home;
			for (int k = 0; k < 5; k++) {
				double a = 1.3 + k * 1.26;
				Vec3 flat = KitCore.ahead(home, new double[] {Math.cos(a), Math.sin(a)}, 6.5);
				Vec3 at = BossUtil.groundBelow(h.level(), new Vec3(flat.x, flat.y + 2.0, flat.z), 3.0, 6.0);
				if (at != null && openAt(h, at, 2.4) && Math.abs(at.y - home.y) < 2.5) {
					dest = at;
					break;
				}
			}
			h.entity().teleportTo(dest.x, dest.y, dest.z);
			KitCore.puff(h, KitCore.Look.of("minecraft:snowflake").spread(1.0, 1.0, 1.0).count(24), KitCore.up(home, 1.0), true);
			KitCore.puff(h, KitCore.Look.of("minecraft:snowflake").spread(1.0, 1.0, 1.0).count(24), KitCore.up(dest, 1.0), true);
			KitCore.sound(h.level(), "block.snow.break", KitCore.up(home, 0.8), 3.0f, 0.7f);
			for (int k = 0; k < 2; k++) {
				double a = 0.4 + k * 2.6;
				Vec3 flat = KitCore.ahead(home, new double[] {Math.cos(a), Math.sin(a)}, 5.5);
				Vec3 at = BossUtil.groundBelow(h.level(), new Vec3(flat.x, flat.y + 2.0, flat.z), 3.0, 6.0);
				if (at == null) at = flat;
				Decoy d = new Decoy();
				KitCore.Prop body = KitCore.spawnBlock(h, "minecraft:snow_block", KitCore.up(at, 0.7), 0f, 0f,
					KitCore.Pose.blockCentred(0.85f, 1.35f, 0.85f), KitCore.Style.glowing(AIM_RGB).glide(2));
				if (body != null) d.props.add(body);
				KitCore.Prop head = KitCore.spawnBlock(h, "minecraft:carved_pumpkin", KitCore.up(at, 1.6), 0f, 0f,
					KitCore.Pose.blockCentred(0.6f, 0.6f, 0.6f), KitCore.Style.glowing(AIM_RGB).glide(2));
				if (head != null) d.props.add(head);
				KitCore.puff(h, KitCore.Look.of("minecraft:snowflake").spread(0.8, 0.8, 0.8).count(14), KitCore.up(at, 0.8), true);
				d.at = KitCore.up(at, 1.0);
				decoys.add(d);
			}
			center = dest;
			KitCore.stage(h, new KitCore.Rain(KitCore.up(home, 0.0), 16.0, 7.0, 8, duration,
				KitCore.Look.of("minecraft:snowflake").count(2)));
			KitCore.stage(h, new KitCore.Rain(KitCore.up(home, 0.0), 14.0, 5.0, 5, duration,
				KitCore.Look.of("minecraft:white_ash").count(2)));
			KitCore.stage(h, new KitCore.Column(KitCore.up(home, 0.0), 10.0, 1.0, 10, 20,
				KitCore.Look.of("minecraft:snowflake").spread(0.8, 0.8, 0.8).count(2)));
			KitCore.blast(h, KitCore.up(dest, 0.6), STORM_BLAST);
			voices.play(KitCore.up(dest, 1.0), HOWL);
			KitCore.sound(h.level(), "entity.snow_golem.ambient", KitCore.up(dest, 1.0), 4.0f, 0.5f);
			KitCore.sound(h.level(), "entity.phantom.flap", KitCore.up(dest, 1.0), 3.0f, 0.5f);
			blizzard = Math.max(1, duration);
			volleyIn = 22;
			for (LivingEntity e : KitCore.within(h, center, blindRadius, 3.0)) {
				KitCore.applyEffect(e, "minecraft:blindness", 36, 0);
			}
			mode = 1;
		}

		void landMarks(KitHost h) {
			for (Mark m : tickMarks(h, marks)) {
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.3, 0.15);
				Vec3 from = KitCore.up(m.at, 8.0);
				for (LivingEntity e : KitCore.within(h, m.at, radius, 3.0)) KitCore.land(h, e, from, blow);
				KitCore.puff(h, KitCore.Look.of("minecraft:snowflake").spread(0.6, 0.3, 0.6).speed(0.15).count(14),
					KitCore.up(m.at, 0.5), true);
				KitCore.sound(h.level(), "block.snow.break", KitCore.up(m.at, 0.4), 2.4f, 0.8f);
				voices.play(KitCore.up(m.at, 0.4), FALL);
			}
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Rng rng = h.rng();
			if (mode == 0) {
				center = ground(h, h.entity().position());
				double k = 1.0 - left / (double) Math.max(1, total);
				PALETTE.draw(h, circlePoints(center, 1.5 + 3.0 * k, left, total), left);
				if (tick % 3 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:snowflake").spread(2.0 + 2.0 * k, 0.6, 2.0 + 2.0 * k).count(4),
						KitCore.up(center, 1.5), false);
				}
				if (left == LOCK) {
					KitCore.sound(h.level(), "entity.snow_golem.ambient", KitCore.up(center, 1.0), 3.2f, 0.6f);
				}
				left--;
				if (left <= 0) storm(h, rng);
			} else if (mode == 1) {
				if (blizzard % 15 == 0) {
					for (LivingEntity e : KitCore.within(h, center, blindRadius, 3.0)) {
						KitCore.applyEffect(e, "minecraft:blindness", 36, 0);
					}
				}
				if (tick % 15 == 7) {
					Vec3 at = decoyAt(h, rng);
					decoyVoices.play(at, DECOY);
					KitCore.puff(h, KitCore.Look.of("minecraft:snowflake").spread(0.3, 0.3, 0.3).count(4), at, false);
				}
				volleyIn--;
				if (volleyIn <= 0 && volleysLeft > 0) {
					volleysLeft--;
					volleyIn = 30;
					voices.play(h.entity().getEyePosition(), THROW);
					Vec3 target = KitCore.aimAt(h, focus, range);
					if (target == null) target = KitCore.up(center, 0.0);
					for (int i = 0; i < 3; i++) {
						double a = i / 3.0 * KitCore.TAU + rng.unit() * 0.7;
						double r = i == 0 ? 0.0 : radius * 1.7;
						Vec3 at = ground(h, new Vec3(target.x + r * Math.cos(a), target.y, target.z + r * Math.sin(a)));
						int wind = KitCore.windup(rng, 11, 4, 0.2) + LOCK + i * 4;
						marks.add(new Mark(at, radius, wind));
					}
				}
				landMarks(h);
				blizzard--;
				if (blizzard <= 0) {
					for (Decoy d : decoys) {
						for (KitCore.Prop p : d.props) p.remove(h);
						d.props.clear();
						KitCore.puff(h, KitCore.Look.of("minecraft:snowflake").spread(0.5, 0.8, 0.5).count(14), d.at, true);
						KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.4, 0.6, 0.4).count(8), d.at, true);
						KitCore.sound(h.level(), "block.snow.break", d.at, 2.4f, 0.75f);
					}
					decoys.clear();
					mode = 2;
					tail = 10;
				}
			} else {
				landMarks(h);
				tail--;
				if (tail <= 0 && marks.isEmpty()) {
					voices.tick(h.level());
					decoyVoices.tick(h.level());
					return true;
				}
			}
			voices.tick(h.level());
			decoyVoices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			for (Decoy d : decoys) for (KitCore.Prop p : d.props) p.remove(h);
			decoys.clear();
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.snowGolemPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.snowGolemRite();
	}
}
