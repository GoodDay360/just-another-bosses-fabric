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

/** Night Phantom (rust/src/bosses/phantom): Sky Ambush, Sleepless Stare, Night Echo, Perch, Gale. */
public final class PhantomKit implements Kit {
	static final double REACH = 40.0;
	static final double HOVER = 2.4;
	static final double SOAR = 12.0;
	static final int DUSK = 0x6C63FF;
	static final int MOON = 0xEDEFFF;
	static final int SHADE = 0x2A2140;
	static final int LOCK = 8;
	static final KitCore.Palette PALETTE = new KitCore.Palette(KitCore.Look.dust(DUSK, 1.5f),
		KitCore.Look.dust(MOON, 1.8f), LOCK);
	static final KitCore.Blast NIGHT_BLAST = new KitCore.Blast(2.6f, "minecraft:explosion", "minecraft:entity.phantom.swoop",
		new Object[] {"minecraft:large_smoke", 3}, new Object[] {"minecraft:ash", 2},
		new Object[] {"minecraft:crit", 1});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.phantom.ambient", 0.6f, 4.5f),
		KitCore.hit(0, "entity.phantom.flap", 0.55f, 3.5f),
		KitCore.roll(4, "entity.phantom.swoop", 0.7f, 3.0f, 3, 6, 0.06f),
		KitCore.hit(26, "entity.phantom.swoop", 0.55f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.phantom.ambient", 0.45f, 5.0f),
		KitCore.roll(0, "entity.phantom.flap", 0.5f, 3.5f, 5, 7, 0.08f),
		KitCore.roll(6, "entity.phantom.swoop", 0.65f, 3.0f, 3, 8, 0.07f),
		KitCore.hit(40, "entity.phantom.swoop", 0.45f, 5.0f),
		KitCore.hit(42, "entity.phantom.bite", 0.5f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.phantom.death", 0.5f, 5.0f),
		KitCore.hit(0, "entity.phantom.swoop", 0.55f, 4.5f),
		KitCore.roll(4, "entity.phantom.flap", 0.55f, 3.0f, 4, 6, -0.06f),
		KitCore.hit(28, "entity.phantom.ambient", 0.7f, 3.0f));

	static final KitCore.Note[] DIVE_OPEN = KitCore.score(
		KitCore.hit(0, "entity.phantom.swoop", 0.55f, 4.5f),
		KitCore.hit(0, "entity.phantom.ambient", 0.6f, 3.0f),
		KitCore.roll(6, "entity.phantom.flap", 0.65f, 2.5f, 3, 6, 0.06f));
	static final KitCore.Note[] DIVE_IMPACT = KitCore.score(
		KitCore.hit(0, "entity.phantom.swoop", 0.5f, 5.0f),
		KitCore.hit(0, "entity.phantom.bite", 0.6f, 4.0f),
		KitCore.hit(1, "entity.phantom.hurt", 0.75f, 3.0f));
	static final KitCore.Note[] KNOCK = KitCore.score(
		KitCore.hit(0, "entity.phantom.hurt", 0.5f, 4.5f),
		KitCore.hit(0, "item.mace.smash_ground", 0.6f, 3.5f),
		KitCore.hit(2, "entity.phantom.death", 0.9f, 2.5f));
	static final KitCore.Note[] STARE_OPEN = KitCore.score(
		KitCore.hit(0, "entity.phantom.ambient", 0.6f, 3.2f),
		KitCore.hit(2, "entity.enderman.stare", 0.55f, 3.0f),
		KitCore.roll(6, "entity.phantom.flap", 0.5f, 3.0f, 2, 6, 0.05f));
	static final KitCore.Note[] STARE_PULSE = KitCore.score(
		KitCore.hit(0, "entity.enderman.stare", 0.65f, 4.5f),
		KitCore.hit(0, "entity.phantom.swoop", 0.55f, 4.0f),
		KitCore.hit(2, "item.goat_horn.sound.1", 0.6f, 3.5f));
	static final KitCore.Note[] ECHO_OPEN = KitCore.score(
		KitCore.hit(0, "entity.phantom.ambient", 0.55f, 4.5f),
		KitCore.roll(4, "entity.phantom.flap", 0.6f, 3.0f, 3, 4, 0.06f),
		KitCore.hit(16, "entity.phantom.swoop", 0.9f, 3.0f));
	static final KitCore.Note[] ECHO_IMPACT = KitCore.score(
		KitCore.hit(0, "entity.phantom.bite", 0.55f, 4.5f),
		KitCore.hit(0, "entity.phantom.swoop", 0.6f, 4.5f),
		KitCore.hit(1, "entity.generic.explode", 0.9f, 2.5f));
	static final KitCore.Note[] PERCH_OPEN = KitCore.score(
		KitCore.hit(0, "entity.phantom.ambient", 0.7f, 4.0f),
		KitCore.hit(0, "entity.phantom.flap", 0.8f, 3.0f),
		KitCore.hit(4, "entity.phantom.bite", 0.8f, 2.0f));
	static final KitCore.Note[] PERCH_SHRIEK = KitCore.score(
		KitCore.hit(0, "entity.phantom.swoop", 0.6f, 4.5f),
		KitCore.hit(0, "entity.phantom.bite", 0.55f, 4.0f),
		KitCore.hit(2, "item.goat_horn.sound.3", 0.7f, 2.5f),
		KitCore.hit(4, "entity.phantom.ambient", 0.8f, 3.0f));
	static final KitCore.Note[] GALE_OPEN = KitCore.score(
		KitCore.hit(0, "entity.phantom.flap", 0.45f, 5.0f),
		KitCore.roll(5, "entity.phantom.flap", 0.55f, 3.5f, 4, 5, 0.06f),
		KitCore.hit(6, "entity.phantom.ambient", 0.6f, 3.0f));
	static final KitCore.Note[] GALE_GUST = KitCore.score(
		KitCore.hit(0, "entity.phantom.flap", 0.5f, 5.0f),
		KitCore.hit(0, "item.goat_horn.sound.3", 0.6f, 3.0f),
		KitCore.hit(1, "entity.generic.explode", 0.8f, 3.0f),
		KitCore.hit(3, "entity.phantom.swoop", 0.6f, 4.0f));

	private final List<KitCore.Prop> props = new ArrayList<>();
	private final List<KitCore.Prop> extra = new ArrayList<>();
	private double spin, spread = 1.0;
	private int tick;
	private boolean hot;
	private KitCore.Playing turnSound;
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

	private double k(KitHost h) {
		return KitCore.scaleFor(h, "phantom", "phase_1", 5.0) / 5.0;
	}

	// ---- Helpers ----
	static Vec3 landing(KitHost h, Vec3 target) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(target, 0.5), 2.0, 6.0);
		return g != null ? g : target;
	}

	static List<Vec3> markPoints(Vec3 at, double radius, int left, int total) {
		Vec3 ground = KitCore.up(at, 0.12);
		int n = Math.max(12, Math.min(52, (int) (radius * 8.0)));
		List<Vec3> points = new ArrayList<>(KitCore.ring(ground, radius, n, 0.0));
		double grow = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
		double inner = Math.max(0.22, radius * grow);
		points.addAll(KitCore.ring(ground, inner, (int) (n * grow) + 4, left * 0.15));
		return points;
	}

	static List<LivingEntity> hitDisc(KitHost h, Vec3 center, double radius, double height, Vec3 from,
			KitCore.Blow blow, float edge) {
		List<LivingEntity> struck = new ArrayList<>();
		for (LivingEntity e : KitCore.within(h, center, radius, height)) {
			double d = KitCore.flatDist(e.position(), center);
			float kk = 1.0f - (1.0f - edge) * (float) (d / Math.max(0.01, radius));
			if (KitCore.land(h, e, from, blow.scale(kk))) struck.add(e);
		}
		return struck;
	}

	static boolean struck(KitHost h, float start) {
		return h.entity().getHealth() < start - 0.001f;
	}

	static void makeInvisible(KitHost h, boolean invisible) {
		h.entity().setInvisible(invisible);
	}

	static void descend(KitHost h, Vec3 at) {
		h.entity().setInvisible(false);
		h.entity().teleportTo(at.x, at.y, at.z);
	}

	static void soar(KitHost h, Vec3 from) {
		h.entity().setInvisible(false);
		Vec3 top = from;
		for (double dy : new double[] {SOAR, 9.0, 6.0, 3.0}) {
			Vec3 p = KitCore.up(from, dy);
			boolean coll = BossUtil.hasCollisions(h.level(), new AABB(p.x - 2.2, p.y + 0.05, p.z - 2.2,
				p.x + 2.2, p.y + 2.5, p.z + 2.2));
			if (!coll) {
				top = p;
				break;
			}
		}
		h.entity().teleportTo(top.x, top.y, top.z);
		KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.8, 0.6, 0.8).speed(0.05).count(16),
			KitCore.up(from, 0.6), true);
		KitCore.puff(h, KitCore.Look.of("minecraft:ash").spread(0.6, 0.4, 0.6).count(10),
			KitCore.up(from, 0.8), true);
	}

	static Vec3 knockDown(KitHost h, Rng rng) {
		Vec3 from = h.entity().position();
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(from, 0.6), 1.5, 8.0);
		Vec3 at = g != null ? g : new Vec3(from.x, from.y - HOVER, from.z);
		h.entity().setInvisible(false);
		Vec3 p = KitCore.up(at, 0.05);
		h.entity().teleportTo(p.x, p.y, p.z);
		KitCore.blast(h, KitCore.up(at, 0.5), new KitCore.Blast(2.2f, "minecraft:explosion",
			"minecraft:item.mace.smash_ground", new Object[] {"minecraft:large_smoke", 3},
			new Object[] {"minecraft:ash", 3}, new Object[] {"minecraft:crit", 2}));
		KitCore.stage(h, new KitCore.Shockwave(KitCore.up(at, 0.08), 4.0, 9, KitCore.Look.dust(DUSK, 1.6f))
			.trail(KitCore.Look.of("minecraft:ash")));
		KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(1.2, 0.4, 1.2).speed(0.06).count(20),
			KitCore.up(at, 0.5), true);
		KitCore.Debris.burst(h, "minecraft:black_wool", KitCore.up(at, 0.4), 4, 0.4, 0.2f, rng);
		return at;
	}

	static void daze(KitHost h, int left) {
		if (left % 3 != 0) return;
		Vec3 feet = h.entity().position();
		List<Vec3> ring = KitCore.ring(KitCore.up(feet, 1.1), 0.8, 8, left * 0.3);
		KitCore.draw(h, KitCore.Look.tinted("minecraft:entity_effect", MOON).sized(1.5f), ring, true);
		KitCore.puff(h, KitCore.Look.of("minecraft:ash").spread(0.7, 0.2, 0.7).count(2),
			KitCore.up(feet, 0.7), false);
	}

	static KitCore.Prop membrane(KitHost h, Vec3 at, float scale, int glow) {
		return KitCore.spawnItem(h, "minecraft:phantom_membrane", at, 0f, 0f,
			KitCore.Pose.sized(scale), KitCore.Style.glowing(glow).glide(2));
	}

	// ---- Presence ----
	private void ensure(KitHost h) {
		if (!props.isEmpty() || tick % 10 != 0) return;
		Vec3 feet = h.entity().position();
		int glow = hot ? 0xFF4D6D : DUSK;
		for (int i = 0; i < 3; i++) {
			double a = i / 3.0 * KitCore.TAU;
			Vec3 at = new Vec3(feet.x + 2.0 * Math.cos(a), feet.y + 1.4, feet.z + 2.0 * Math.sin(a));
			KitCore.Prop p = membrane(h, at, 1.25f, glow);
			if (p != null) props.add(p);
		}
		spread = 1.0;
	}

	private void place(KitHost h, double radius, double lift) {
		Vec3 feet = h.entity().position();
		int n = props.size();
		for (int i = 0; i < n; i++) {
			double a = spin + i / (double) Math.max(1, n) * KitCore.TAU;
			double bob = Math.sin(tick * 0.16 + i) * 0.1;
			props.get(i).glide(h, new Vec3(feet.x + radius * Math.cos(a), feet.y + lift + bob,
				feet.z + radius * Math.sin(a)), KitCore.yawOf(new double[] {Math.cos(a), Math.sin(a)}), 0f, true);
		}
		int m = extra.size();
		for (int i = 0; i < m; i++) {
			double a = -spin * 1.3 + i / (double) Math.max(1, m) * KitCore.TAU;
			extra.get(i).glide(h, new Vec3(feet.x + radius * 1.6 * Math.cos(a), feet.y + lift * 0.8,
				feet.z + radius * 1.6 * Math.sin(a)));
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		ensure(h);
		tick = 1;
		Vec3 feet = h.entity().position();
		Vec3 at = KitCore.up(feet, 0.1);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.4), ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(at, 6.5, 16, KitCore.Look.dust(DUSK, 1.7f))
			.trail(KitCore.Look.of("minecraft:ash")));
		KitCore.stage(h, new KitCore.Column(at, 4.2, 0.7, 12, 18,
			KitCore.Look.of("minecraft:ash").spread(0.25, 0.35, 0.25)));
		KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(1.2, 0.5, 1.2).count(22),
			KitCore.up(feet, 0.8), true);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		ensure(h);
		tick++;
		spin += enraged ? 0.22 : 0.11;
		if (tick % 2 == 0) place(h, (enraged ? 2.4 : 2.0) * spread, 1.4);
		if (tick % 4 == 0) {
			Vec3 feet = h.entity().position();
			KitCore.puff(h, KitCore.Look.dust(DUSK, 1.2f).spread(0.9, 0.5, 0.9).count(1),
				KitCore.up(feet, 0.8), false);
			if (h.rng().unit() < 0.4) {
				KitCore.puff(h, KitCore.Look.of("minecraft:ash").spread(0.8, 0.5, 0.8).count(2),
					KitCore.up(feet, 1.0), false);
			}
		}
	}

	@Override
	public void enrageTick(KitHost h, int t, int total) {
		ensure(h);
		Vec3 feet = h.entity().position();
		Vec3 at = KitCore.up(feet, 0.1);
		if (t == 0) {
			turnSound = new KitCore.Playing(TURN);
			KitCore.stage(h, new KitCore.Vortex(feet, 9.0, 5.0, 40, 6, true,
				KitCore.Look.of("minecraft:ash")));
		}
		if (turnSound != null && !turnSound.tick(h.level(), KitCore.up(feet, 1.2))) turnSound = null;
		spin += 0.3;
		tick++;
		if (t < 40) spread = 1.0 + 2.4 * KitCore.easeOut(t / 28.0);
		else spread = 1.0 + 2.4 * (1.0 - KitCore.easeIn((t - 40) / 6.0));
		if (t % 2 == 0) place(h, 2.0 * spread, 1.4 + 0.4 * (spread - 1.0));
		if (t % 3 == 0) {
			KitCore.puff(h, KitCore.Look.of("minecraft:ash").spread(1.0 * spread, 0.8, 1.0 * spread).count(8),
				KitCore.up(feet, 1.4), true);
		}
		if (t == 40 && extra.isEmpty()) {
			hot = true;
			for (int i = 0; i < 3; i++) {
				double a = i / 3.0 * KitCore.TAU;
				Vec3 spot = new Vec3(feet.x + 3.2 * Math.cos(a), feet.y + 1.1, feet.z + 3.2 * Math.sin(a));
				KitCore.Prop p = membrane(h, spot, 1.0f, 0xFF4D6D);
				if (p != null) extra.add(p);
			}
			place(h, 2.4, 1.4);
		}
		if (t == 42) {
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", MOON), KitCore.up(feet, 1.4), true);
			KitCore.blast(h, KitCore.up(feet, 1.0), new KitCore.Blast(5.5f, "minecraft:explosion_emitter",
				"minecraft:entity.phantom.swoop", new Object[] {"minecraft:large_smoke", 3},
				new Object[] {"minecraft:ash", 2}, new Object[] {"minecraft:crit", 1}));
			KitCore.stage(h, new KitCore.Shockwave(at, 13.0, 16, KitCore.Look.dust(DUSK, 1.8f))
				.trail(KitCore.Look.of("minecraft:ash")));
			KitCore.stage(h, new KitCore.Column(at, 10.0, 0.8, 6, 14,
				KitCore.Look.of("minecraft:large_smoke").spread(0.2, 0.4, 0.2)));
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 feet = h.entity().position();
		Vec3 at = KitCore.up(feet, 0.1);
		for (KitCore.Prop p : new ArrayList<>(extra)) {
			Vec3 from = p.position(h);
			if (from != null) {
				Vec3 v = new Vec3(h.rng().range(-0.15, 0.15), 0.25, h.rng().range(-0.15, 0.15));
				KitCore.Debris.fling(h, "minecraft:black_wool", from, v, at.y, 0.22f, h.rng());
			}
			p.remove(h);
		}
		extra.clear();
		KitCore.Prop.removeAll(h, props);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.4), DEATH));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(feet, 0.5), 5.0, 7.0, 6, last ? 80 : 50,
			KitCore.Look.of("minecraft:ash").count(2)));
		KitCore.stage(h, new KitCore.Column(at, 8.0, 0.7, 18, 32,
			KitCore.Look.of("minecraft:large_smoke").spread(0.2, 0.4, 0.2)));
		KitCore.stage(h, new KitCore.Shockwave(at, last ? 11.0 : 6.0, 18, KitCore.Look.dust(DUSK, 1.8f))
			.trail(KitCore.Look.of("minecraft:ash")));
		KitCore.blast(h, KitCore.up(feet, 1.2), new KitCore.Blast(last ? 5.0f : 3.0f, "minecraft:explosion",
			"minecraft:entity.phantom.death", new Object[] {"minecraft:large_smoke", 3},
			new Object[] {"minecraft:ash", 3}, new Object[] {"minecraft:crit", 1}));
		if (last) KitCore.Debris.burst(h, "minecraft:black_wool", KitCore.up(feet, 0.5), 6, 0.5, 0.22f, h.rng());
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, props);
		KitCore.Prop.removeAll(h, extra);
		h.entity().setInvisible(false);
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
		if (h.profile().phases.size() > 1 && phase == 0 && h.profile().phase1Pool.length > 0) {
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
		boolean enraged = h.enraged();
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		KitAttack attack = switch (index) {
			case 0 -> ShadowDive.start(this, h, h.rng(), focus, enraged);
			case 1 -> SleeplessStare.start(this, h, h.rng(), focus, enraged);
			case 2 -> NightEcho.start(this, h, h.rng(), focus, enraged);
			case 3 -> Perch.start(this, h, h.rng(), focus, enraged);
			case 4 -> WingGale.start(this, h, h.rng(), focus, enraged);
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastAbility = index;
		return attack;
	}

	static final class ShadowDive implements KitAttack {
		static final int DOWN_TICKS = 44;
		final PhantomKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double range, radius, edge, speed, k;
		float damage;
		int fuse, hover, divesLeft, mode; // 0 sky,1 hover,2 down,3 settle,4 done
		int left, total, subLeft, tick;
		Vec3 at, hideFrom;
		boolean hidden, warned;
		float startHealth;

		private ShadowDive(PhantomKit kit) {
			this.kit = kit;
		}

		static ShadowDive start(PhantomKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			ShadowDive a = new ShadowDive(kit);
			a.range = v.ranged("shadow_dive.range", 44.0, 8.0, 64.0);
			Vec3 t0 = KitCore.aimAt(h, focus, a.range * 1.5);
			if (t0 == null) return null;
			a.radius = v.ranged("shadow_dive.radius", 3.8, 1.0, 10.0);
			a.damage = (float) v.ranged("shadow_dive.damage", 15.0, 0.0, 1000.0);
			a.edge = v.ranged("shadow_dive.edge_share", 0.4, 0.0, 1.0);
			a.speed = v.ranged("shadow_dive.shadow_speed", 6.2, 1.0, 20.0);
			int fuse = (int) Math.round(v.ranged("shadow_dive.fuse_seconds", 1.35, 0.1, 20.0) * 20.0);
			a.fuse = enraged ? (int) Math.round(fuse * 0.82) : fuse;
			a.hover = Math.max(8, (int) Math.round(v.ranged("shadow_dive.hover_seconds", 0.75, 0.1, 20.0) * 20.0));
			a.divesLeft = enraged ? 2 : 1;
			a.k = kit.k(h);
			a.focus = focus;
			a.at = landing(h, t0);
			a.total = Math.max(LOCK + 6, KitCore.windup(rng, Math.max(a.fuse - 8, LOCK + 8), 8, 0.25));
			a.left = a.total;
			a.voices.play(h.entity().getEyePosition(), DIVE_OPEN);
			Vec3 from = h.entity().position();
			h.entity().setInvisible(true);
			a.hidden = true;
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.9, 0.7, 0.9).speed(0.05).count(22),
				KitCore.up(from, 1.0), true);
			KitCore.puff(h, KitCore.Look.of("minecraft:ash").spread(0.7, 0.5, 0.7).count(14),
				KitCore.up(from, 1.2), true);
			return a;
		}

		void beginDive(KitHost h, int total, Vec3 fromAt) {
			if (!hidden) {
				h.entity().setInvisible(true);
				hidden = true;
				Vec3 pos = h.entity().position();
				KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.8, 0.6, 0.8).speed(0.05).count(16),
					KitCore.up(pos, 1.0), true);
			}
			voices.play(h.entity().getEyePosition(), DIVE_OPEN);
			mode = 0;
			left = total;
			this.total = total;
			at = fromAt;
			warned = false;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (mode == 0) {
				double rad = radius * k;
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range * 1.5);
					if (target != null) {
						Vec3 to = landing(h, target);
						double d = KitCore.flatDist(at, to);
						if (d > 0.01) {
							double[] dir = KitCore.flatDir(at, to);
							double step = Math.min(speed / 20.0 * k, d);
							Vec3 moved = new Vec3(at.x + dir[0] * step, at.y, at.z + dir[1] * step);
							Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(moved, 1.0), 2.0, 6.0);
							at = g != null ? g : moved;
						}
					}
				}
				List<Vec3> shade = KitCore.ring(KitCore.up(at, 0.1), rad * 0.82, 20, left * 0.03);
				KitCore.draw(h, KitCore.Look.dust(SHADE, 2.2f), shade, true);
				PALETTE.draw(h, markPoints(at, rad, left, total), left);
				if (left % 4 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:ash").spread(rad * 0.4, 0.05, rad * 0.4).count(2),
						KitCore.up(at, 0.2), false);
				}
				if (!warned && left <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "minecraft:entity.phantom.swoop", KitCore.up(at, 0.8), 1.9f, 1.3f);
				}
				if (left <= 1) {
					KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.5, 0.45);
					hitDisc(h, at, rad, 3.4 * k, KitCore.up(at, 10.0), blow, (float) edge);
					KitCore.draw(h, KitCore.Look.dust(MOON, 1.6f),
						KitCore.line(KitCore.up(at, 1.0), KitCore.up(at, 15.0), 15), true);
					hidden = false;
					descend(h, KitCore.up(at, HOVER));
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", MOON), KitCore.up(at, 1.0), true);
					KitCore.blast(h, KitCore.up(at, 0.5), NIGHT_BLAST);
					KitCore.stage(h, new KitCore.Shockwave(KitCore.up(at, 0.08), rad + 1.8, 9,
						KitCore.Look.dust(DUSK, 1.8f)).trail(KitCore.Look.of("minecraft:ash")));
					KitCore.stage(h, new KitCore.Column(KitCore.up(at, 0.05), 7.0 * k, 0.5 * k, 4, 6,
						KitCore.Look.of("minecraft:ash").spread(0.15, 0.35, 0.15)));
					KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(rad * 0.5, 0.5, rad * 0.5)
						.speed(0.05).count(20), KitCore.up(at, 0.6), true);
					voices.play(KitCore.up(at, 0.8), DIVE_IMPACT);
					startHealth = h.entity().getHealth();
					divesLeft--;
					mode = 1;
					subLeft = hover;
				} else left--;
			} else if (mode == 1) {
				if (struck(h, startHealth)) {
					Vec3 landed = knockDown(h, h.rng());
					voices.play(KitCore.up(landed, 0.6), KNOCK);
					divesLeft = 0;
					mode = 2;
					subLeft = DOWN_TICKS;
				} else if (subLeft <= 1) {
					if (divesLeft > 0) {
						beginDive(h, 24, at);
					} else {
						soar(h, h.entity().position());
						mode = 3;
						subLeft = 6;
					}
				} else {
					List<Vec3> ring = KitCore.ring(KitCore.up(at, 0.12), 1.6 * k, 14, subLeft * 0.1);
					KitCore.draw(h, KitCore.Look.dust(SHADE, 1.8f), ring, false);
					subLeft--;
				}
			} else if (mode == 2) {
				daze(h, subLeft);
				if (subLeft <= 1) {
					soar(h, h.entity().position());
					mode = 4;
				} else subLeft--;
			} else if (mode == 3) {
				if (subLeft <= 1) mode = 4;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 4;
		}

		@Override
		public void cleanUp(KitHost h) {
			if (hidden) h.entity().setInvisible(false);
			hidden = false;
		}
	}

	static final class SleeplessStare implements KitAttack {
		static final int DOWN_TICKS = 44;
		final PhantomKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double range, gazeDist, coneCos, k;
		float damage;
		int blind, windup, hoverTicks, pulses, mode; // 0 gather,1 hover,2 down,3 settle,4 done
		int left, total, subLeft, pulseLeft;
		Vec3 center;
		float startHealth;
		boolean warned;

		private SleeplessStare(PhantomKit kit) {
			this.kit = kit;
		}

		static SleeplessStare start(PhantomKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			SleeplessStare a = new SleeplessStare(kit);
			a.range = v.ranged("sleepless_stare.range", 44.0, 8.0, 64.0);
			Vec3 t0 = KitCore.aimAt(h, focus, a.range * 1.5);
			if (t0 == null) return null;
			a.gazeDist = v.ranged("sleepless_stare.gaze_range", 14.0, 4.0, 32.0);
			double coneDeg = v.ranged("sleepless_stare.gaze_cone_degrees", 55.0, 10.0, 170.0);
			a.coneCos = Math.cos(Math.toRadians(coneDeg * 0.5));
			a.damage = (float) v.ranged("sleepless_stare.damage", 11.0, 0.0, 1000.0);
			a.blind = (int) Math.round(v.ranged("sleepless_stare.blind_seconds", 4.0, 0.1, 20.0) * 20.0);
			int wind = (int) Math.round(v.ranged("sleepless_stare.windup_seconds", 1.35, 0.1, 20.0) * 20.0);
			a.windup = enraged ? (int) Math.round(wind * 0.82) : wind;
			a.hoverTicks = Math.max(8, (int) Math.round(v.ranged("sleepless_stare.hover_seconds", 0.9, 0.1, 20.0) * 20.0));
			a.pulses = enraged ? 2 : 1;
			a.k = kit.k(h);
			a.focus = focus;
			a.center = landing(h, t0);
			a.total = Math.max(LOCK + 5, KitCore.windup(rng, Math.max(a.windup - 8, LOCK + 6), 8, 0.25));
			a.left = a.total;
			descend(h, KitCore.up(a.center, HOVER));
			a.voices.play(h.entity().getEyePosition(), STARE_OPEN);
			a.startHealth = h.entity().getHealth();
			return a;
		}

		void pulse(KitHost h, Vec3 center) {
			double gaze = gazeDist * k;
			Vec3 bossEye = h.entity().getEyePosition();
			List<ServerPlayer> watched = new ArrayList<>();
			for (ServerPlayer p : h.cx().fighters(gaze + 2.0)) {
				Vec3 eye = p.getEyePosition();
				Vec3 d = bossEye.subtract(eye);
				double len = d.length();
				if (len > gaze || len < 1e-3) continue;
				Vec3 look = p.getViewVector(1.0f);
				double dot = look.dot(d) / len;
				if (dot < coneCos) continue;
				if (!BossUtil.lineOfSight(h.level(), eye, bossEye)) continue;
				watched.add(p);
			}
			for (ServerPlayer p : watched) {
				KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.0, 0.0);
				KitCore.land(h, p, bossEye, blow);
				KitCore.applyEffect(p, "minecraft:blindness", Math.max(1, blind), 0);
				KitCore.puff(h, KitCore.Look.dust(MOON, 1.8f).spread(0.4, 0.5, 0.4).count(8),
					KitCore.up(p.position(), 1.0), true);
			}
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", MOON), bossEye, true);
			KitCore.puff(h, KitCore.Look.of("minecraft:ash").spread(gaze * 0.5, 0.4, gaze * 0.5).count(10),
				KitCore.up(center, 0.6), true);
			KitCore.stage(h, new KitCore.Shockwave(KitCore.up(center, 0.08), gaze, 12,
				KitCore.Look.dust(DUSK, 1.8f)).trail(KitCore.Look.of("minecraft:ash")));
			voices.play(KitCore.up(center, 0.8), STARE_PULSE);
		}

		@Override
		public boolean tick(KitHost h) {
			if (mode == 0) {
				if (struck(h, startHealth)) {
					Vec3 landed = knockDown(h, h.rng());
					voices.play(KitCore.up(landed, 0.6), KNOCK);
					mode = 2;
					subLeft = DOWN_TICKS;
				} else {
					double gaze = gazeDist * k;
					PALETTE.draw(h, markPoints(center, gaze, left, total), left);
					List<Vec3> inner = KitCore.ring(KitCore.up(center, 0.12), 1.8 * k, 14, -left * 0.18);
					KitCore.draw(h, KitCore.Look.dust(SHADE, 1.8f), inner, false);
					if (left % 4 == 0) {
						KitCore.puff(h, KitCore.Look.of("minecraft:ash").spread(gaze * 0.35, 0.2, gaze * 0.35).count(3),
							KitCore.up(center, 0.4), false);
					}
					if (!warned && left <= LOCK) {
						warned = true;
						KitCore.sound(h.level(), "minecraft:entity.enderman.stare", KitCore.up(center, 0.8), 1.9f, 1.25f);
					}
					if (left <= 1) {
						pulse(h, center);
						startHealth = h.entity().getHealth();
						if (pulses > 1) {
							pulses--;
							left = 12;
							total = 12;
							warned = false;
						} else {
							mode = 1;
							subLeft = hoverTicks;
						}
					} else left--;
				}
			} else if (mode == 1) {
				if (struck(h, startHealth)) {
					Vec3 landed = knockDown(h, h.rng());
					voices.play(KitCore.up(landed, 0.6), KNOCK);
					mode = 2;
					subLeft = DOWN_TICKS;
				} else if (subLeft <= 1) {
					soar(h, KitCore.up(center, HOVER));
					mode = 3;
					subLeft = 8;
				} else {
					List<Vec3> ring = KitCore.ring(KitCore.up(center, 0.12), 1.6 * k, 14, subLeft * 0.1);
					KitCore.draw(h, KitCore.Look.dust(SHADE, 1.8f), ring, false);
					subLeft--;
				}
			} else if (mode == 2) {
				daze(h, subLeft);
				if (subLeft <= 1) {
					soar(h, h.entity().position());
					mode = 4;
				} else subLeft--;
			} else if (mode == 3) {
				if (subLeft <= 1) mode = 4;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 4;
		}
	}

	static final class NightEcho implements KitAttack {
		static final int DOWN_TICKS = 42;
		static final class Mark {
			Vec3 at;
			boolean tracks;
		}
		final PhantomKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double range, radius, edge, offset, k;
		float damage;
		int windup, hoverTicks, marksCount, mode; // 0 aim,1 hover,2 down,3 settle,4 done
		int left, total, subLeft;
		final List<Mark> marks = new ArrayList<>();
		final List<KitCore.Prop> echoes = new ArrayList<>();
		Vec3 at;
		float startHealth;
		boolean warned;

		private NightEcho(PhantomKit kit) {
			this.kit = kit;
		}

		static NightEcho start(PhantomKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			NightEcho a = new NightEcho(kit);
			a.range = v.ranged("night_echo.range", 44.0, 8.0, 64.0);
			Vec3 t0 = KitCore.aimAt(h, focus, a.range * 1.5);
			if (t0 == null) return null;
			Vec3 target = landing(h, t0);
			Vec3 from = h.entity().position();
			a.radius = v.ranged("night_echo.radius", 3.0, 0.8, 8.0);
			a.damage = (float) v.ranged("night_echo.damage", 11.5, 0.0, 1000.0);
			a.edge = v.ranged("night_echo.edge_share", 0.5, 0.0, 1.0);
			int wind = (int) Math.round(v.ranged("night_echo.windup_seconds", 1.25, 0.1, 20.0) * 20.0);
			a.windup = enraged ? (int) Math.round(wind * 0.84) : wind;
			a.hoverTicks = Math.max(8, (int) Math.round(v.ranged("night_echo.hover_seconds", 0.6, 0.1, 20.0) * 20.0));
			a.offset = v.ranged("night_echo.offset", 4.0, 1.5, 8.0);
			a.marksCount = enraged ? 4 : 3;
			a.k = kit.k(h);
			a.focus = focus;
			double[] fwd = KitCore.flatDir(from, target);
			double[] side = KitCore.turn(fwd, Math.PI / 2.0);
			double off = a.offset * a.k;
			Mark m0 = new Mark();
			m0.at = target;
			m0.tracks = true;
			a.marks.add(m0);
			Vec3[] rawSpots = {KitCore.ahead(target, side, off), KitCore.ahead(target, side, -off),
				KitCore.ahead(target, fwd, off)};
			for (int i = 0; i < rawSpots.length && 1 + i < a.marksCount; i++) {
				Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(rawSpots[i], 1.5), 2.5, 7.0);
				Mark m = new Mark();
				m.at = g != null ? g : rawSpots[i];
				m.tracks = false;
				a.marks.add(m);
			}
			for (Mark m : a.marks) {
				if (!m.tracks) {
					KitCore.Prop p = membrane(h, KitCore.up(m.at, 6.0), (float) (1.7 * a.k), DUSK);
					if (p != null) a.echoes.add(p);
				}
			}
			a.total = Math.max(LOCK + 4, KitCore.windup(rng, Math.max(a.windup - 6, LOCK + 4), 6, 0.25));
			a.left = a.total;
			a.voices.play(h.entity().getEyePosition(), ECHO_OPEN);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			if (mode == 0) {
				double rad = radius * k;
				if (left > LOCK) {
					Vec3 target0 = KitCore.aimAt(h, focus, range * 1.5);
					if (target0 != null) {
						Vec3 ground = landing(h, target0);
						for (Mark m : marks) if (m.tracks) m.at = ground;
					}
				}
				for (int i = 0; i < marks.size(); i++) {
					Mark m = marks.get(i);
					PALETTE.draw(h, markPoints(m.at, rad, left, total), left);
					if (i > 0 && i - 1 < echoes.size()) {
						double bob = Math.sin(left * 0.2 + i) * 0.3;
						echoes.get(i - 1).glide(h, KitCore.up(m.at, 6.0 + bob));
					}
				}
				if (!warned && left <= LOCK && !marks.isEmpty()) {
					warned = true;
					KitCore.sound(h.level(), "minecraft:entity.phantom.swoop",
						KitCore.up(marks.get(0).at, 0.8), 1.8f, 1.4f);
				}
				if (left <= 1) {
					Vec3 center = marks.isEmpty() ? h.entity().position() : marks.get(0).at;
					KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.4, 0.45);
					for (Mark m : marks) {
						hitDisc(h, m.at, rad, 3.4 * k, KitCore.up(m.at, 10.0), blow, (float) edge);
						KitCore.draw(h, KitCore.Look.dust(MOON, 1.5f),
							KitCore.line(KitCore.up(m.at, 1.0), KitCore.up(m.at, 12.0), 12), true);
						KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke")
							.spread(rad * 0.5, 0.45, rad * 0.5).speed(0.05).count(16), KitCore.up(m.at, 0.5), true);
					}
					for (KitCore.Prop p : new ArrayList<>(echoes)) {
						Vec3 pos = p.position(h);
						if (pos != null) {
							KitCore.puff(h, KitCore.Look.of("minecraft:ash").spread(0.4, 0.4, 0.4).count(10),
								KitCore.up(pos, -1.0), true);
						}
						p.remove(h);
					}
					echoes.clear();
					descend(h, KitCore.up(center, HOVER));
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", MOON), KitCore.up(center, 1.0), true);
					KitCore.blast(h, KitCore.up(center, 0.5), NIGHT_BLAST);
					KitCore.stage(h, new KitCore.Shockwave(KitCore.up(center, 0.08), rad + 2.0, 9,
						KitCore.Look.dust(DUSK, 1.8f)).trail(KitCore.Look.of("minecraft:ash")));
					voices.play(KitCore.up(center, 0.8), ECHO_IMPACT);
					at = center;
					startHealth = h.entity().getHealth();
					mode = 1;
					subLeft = hoverTicks;
				} else left--;
			} else if (mode == 1) {
				if (struck(h, startHealth)) {
					Vec3 landed = knockDown(h, h.rng());
					voices.play(KitCore.up(landed, 0.6), KNOCK);
					mode = 2;
					subLeft = DOWN_TICKS;
				} else if (subLeft <= 1) {
					soar(h, h.entity().position());
					mode = 3;
					subLeft = 6;
				} else {
					List<Vec3> ring = KitCore.ring(KitCore.up(at, 0.12), 1.6 * k, 14, subLeft * 0.1);
					KitCore.draw(h, KitCore.Look.dust(SHADE, 1.8f), ring, false);
					subLeft--;
				}
			} else if (mode == 2) {
				daze(h, subLeft);
				if (subLeft <= 1) {
					soar(h, h.entity().position());
					mode = 4;
				} else subLeft--;
			} else if (mode == 3) {
				if (subLeft <= 1) mode = 4;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 4;
		}

		@Override
		public void cleanUp(KitHost h) {
			for (KitCore.Prop p : echoes) p.remove(h);
			echoes.clear();
		}
	}

	static final class Perch implements KitAttack {
		static final int SHRIEK_LEAD = 15;
		static final int DOWN_TICKS = 44;
		final PhantomKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double range, radius, diveRadius, k;
		float damage, diveDamage;
		int perchTicks, hoverTicks, diveFuse, mode; // 0 hover,1 dive,2 down,3 settle,4 done
		int left, total, subLeft;
		Vec3 at;
		float startHealth;
		boolean warned, hidden;

		private Perch(PhantomKit kit) {
			this.kit = kit;
		}

		static Perch start(PhantomKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			Perch a = new Perch(kit);
			a.range = v.ranged("perch.range", 44.0, 8.0, 64.0);
			Vec3 t0 = KitCore.aimAt(h, focus, a.range * 1.5);
			if (t0 == null) return null;
			a.radius = v.ranged("perch.radius", 3.8, 1.0, 8.0);
			a.damage = (float) v.ranged("perch.damage", 10.0, 0.0, 1000.0);
			a.diveRadius = v.ranged("perch.dive_radius", 3.4, 1.0, 8.0);
			a.diveDamage = (float) v.ranged("perch.dive_damage", 13.0, 0.0, 1000.0);
			int perch = (int) Math.round(v.ranged("perch.perch_seconds", 2.3, 0.1, 20.0) * 20.0);
			a.perchTicks = enraged ? (int) Math.round(perch * 0.82) : perch;
			a.diveFuse = Math.max(LOCK + 6, (int) Math.round(v.ranged("perch.dive_fuse_seconds", 1.05, 0.1, 20.0) * 20.0));
			a.k = kit.k(h);
			a.focus = focus;
			a.at = landing(h, t0);
			a.total = Math.max(LOCK + 6, KitCore.windup(rng, Math.max(a.perchTicks - 8, LOCK + 8), 6, 0.25));
			a.left = a.total;
			descend(h, KitCore.up(a.at, HOVER));
			a.voices.play(h.entity().getEyePosition(), PERCH_OPEN);
			a.startHealth = h.entity().getHealth();
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			if (mode == 0) {
				if (struck(h, startHealth)) {
					Vec3 landed = knockDown(h, h.rng());
					voices.play(KitCore.up(landed, 0.6), KNOCK);
					mode = 2;
					subLeft = DOWN_TICKS;
				} else {
					double rad = radius * k;
					List<Vec3> soft = KitCore.ring(KitCore.up(at, 0.12), 1.8 * k, 16, left * 0.08);
					KitCore.draw(h, KitCore.Look.dust(SHADE, 1.8f), soft, false);
					if (left <= SHRIEK_LEAD) {
						int shrink = Math.max(1, left);
						PALETTE.draw(h, markPoints(at, rad, shrink, SHRIEK_LEAD), shrink);
					}
					if (!warned && left <= LOCK) {
						warned = true;
						KitCore.sound(h.level(), "minecraft:entity.phantom.bite", KitCore.up(at, 0.8), 1.7f, 1.5f);
					}
					if (left <= 1) {
						KitCore.Blow blow = new KitCore.Blow(damage, false).push(1.0, 0.4);
						hitDisc(h, at, rad, 4.0 * k, KitCore.up(at, 8.0), blow, 0.5f);
						KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", MOON), KitCore.up(at, 1.0), true);
						KitCore.blast(h, KitCore.up(at, 0.5), NIGHT_BLAST);
						KitCore.stage(h, new KitCore.Shockwave(KitCore.up(at, 0.08), rad + 1.6, 9,
							KitCore.Look.dust(DUSK, 1.8f)).trail(KitCore.Look.of("minecraft:ash")));
						KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.8, 0.5, 0.8)
							.speed(0.06).count(18), KitCore.up(at, 1.0), true);
						voices.play(KitCore.up(at, 0.8), PERCH_SHRIEK);
						Vec3 pos = h.entity().position();
						h.entity().setInvisible(true);
						hidden = true;
						KitCore.puff(h, KitCore.Look.of("minecraft:ash").spread(0.7, 0.5, 0.7).count(12),
							KitCore.up(pos, 0.5), true);
						Vec3 t0 = KitCore.aimAt(h, focus, range * 1.5);
						at = t0 != null ? landing(h, t0) : at;
						mode = 1;
						left = diveFuse;
						total = diveFuse;
						warned = false;
					} else left--;
				}
			} else if (mode == 1) {
				double rad = diveRadius * k;
				if (left > LOCK) {
					Vec3 t0 = KitCore.aimAt(h, focus, range * 1.5);
					if (t0 != null) {
						Vec3 to = landing(h, t0);
						double d = KitCore.flatDist(at, to);
						if (d > 0.01) {
							double[] dir = KitCore.flatDir(at, to);
							double step = Math.min(6.0 / 20.0 * k, d);
							Vec3 moved = new Vec3(at.x + dir[0] * step, at.y, at.z + dir[1] * step);
							Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(moved, 1.0), 2.0, 6.0);
							at = g != null ? g : moved;
						}
					}
				}
				List<Vec3> shade = KitCore.ring(KitCore.up(at, 0.1), rad * 0.82, 18, left * 0.03);
				KitCore.draw(h, KitCore.Look.dust(SHADE, 2.1f), shade, true);
				PALETTE.draw(h, markPoints(at, rad, left, total), left);
				if (!warned && left <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "minecraft:entity.phantom.swoop", KitCore.up(at, 0.8), 1.8f, 1.35f);
				}
				if (left <= 1) {
					KitCore.Blow blow = new KitCore.Blow(diveDamage, false).push(0.5, 0.45);
					hitDisc(h, at, rad, 3.4 * k, KitCore.up(at, 10.0), blow, 0.45f);
					KitCore.draw(h, KitCore.Look.dust(MOON, 1.6f),
						KitCore.line(KitCore.up(at, 1.0), KitCore.up(at, 13.0), 13), true);
					hidden = false;
					descend(h, KitCore.up(at, HOVER));
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", MOON), KitCore.up(at, 1.0), true);
					KitCore.blast(h, KitCore.up(at, 0.5), NIGHT_BLAST);
					KitCore.stage(h, new KitCore.Shockwave(KitCore.up(at, 0.08), rad + 1.6, 9,
						KitCore.Look.dust(DUSK, 1.8f)).trail(KitCore.Look.of("minecraft:ash")));
					voices.play(KitCore.up(at, 0.8), DIVE_IMPACT);
					mode = 3;
					subLeft = 7;
				} else left--;
			} else if (mode == 2) {
				daze(h, subLeft);
				if (subLeft <= 1) {
					soar(h, h.entity().position());
					mode = 4;
				} else subLeft--;
			} else if (mode == 3) {
				if (subLeft <= 1) {
					soar(h, h.entity().position());
					mode = 4;
				} else subLeft--;
			}
			voices.tick(h.level());
			return mode == 4;
		}

		@Override
		public void cleanUp(KitHost h) {
			if (hidden) h.entity().setInvisible(false);
			hidden = false;
		}
	}

	static final class WingGale implements KitAttack {
		static final int DOWN_TICKS = 44;
		final PhantomKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double range, inner, outer, gapHalf, k;
		float damage;
		int windup, mode; // 0 gather,1 down,2 settle,3 done
		int left, total, subLeft;
		Vec3 center;
		double[] gap;
		float startHealth;
		boolean warned;

		private WingGale(PhantomKit kit) {
			this.kit = kit;
		}

		static WingGale start(PhantomKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			WingGale a = new WingGale(kit);
			a.range = v.ranged("wing_gale.range", 44.0, 8.0, 64.0);
			Vec3 t0 = KitCore.aimAt(h, focus, a.range * 1.5);
			if (t0 == null) return null;
			a.inner = v.ranged("wing_gale.inner_radius", 2.6, 0.5, 12.0);
			a.outer = v.ranged("wing_gale.outer_radius", 7.2, 2.0, 16.0);
			a.gapHalf = Math.toRadians(v.ranged("wing_gale.gap_degrees", 90.0, 20.0, 180.0) * 0.5);
			a.damage = (float) v.ranged("wing_gale.damage", 12.0, 0.0, 1000.0);
			int wind = (int) Math.round(v.ranged("wing_gale.windup_seconds", 1.25, 0.2, 5.0) * 20.0);
			a.windup = enraged ? (int) Math.round(wind * 0.82) : wind;
			a.k = kit.k(h);
			a.focus = focus;
			a.center = landing(h, t0);
			a.total = Math.max(LOCK + 5, KitCore.windup(rng, Math.max(a.windup - 8, LOCK + 6), 8, 0.25));
			a.left = a.total;
			descend(h, KitCore.up(a.center, HOVER));
			a.voices.play(h.entity().getEyePosition(), GALE_OPEN);
			KitCore.stage(h, new KitCore.Vortex(KitCore.up(a.center, 0.4), a.outer * a.k, 3.5 * a.k, a.total, 7,
				true, KitCore.Look.dust(DUSK, 1.4f)));
			double ga = rng.unit() * KitCore.TAU;
			a.gap = new double[] {Math.cos(ga), Math.sin(ga)};
			a.startHealth = h.entity().getHealth();
			return a;
		}

		static List<Vec3> gapArc(Vec3 center, double radius, double[] gap, double halfGap, int n) {
			return KitCore.arc(KitCore.up(center, 0.12), radius, new double[] {-gap[0], -gap[1]},
				KitCore.TAU - 2.0 * halfGap, n);
		}

		@Override
		public boolean tick(KitHost h) {
			if (mode == 0) {
				if (struck(h, startHealth)) {
					Vec3 landed = knockDown(h, h.rng());
					voices.play(KitCore.up(landed, 0.6), KNOCK);
					mode = 1;
					subLeft = DOWN_TICKS;
				} else {
					double in = inner * k, out = outer * k;
					double grow = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
					double between = in + (out - in) * grow;
					List<Vec3> pts = new ArrayList<>(gapArc(center, out, gap, gapHalf, 44));
					pts.addAll(gapArc(center, in, gap, gapHalf, 26));
					pts.addAll(gapArc(center, between, gap, gapHalf, 32));
					PALETTE.draw(h, pts, left);
					if (left % 3 == 0) {
						double mid = in + (out - in) * 0.5;
						List<Vec3> door = KitCore.line(KitCore.up(KitCore.ahead(center, gap, mid), 0.2),
							KitCore.up(KitCore.ahead(center, gap, mid), 1.6), 5);
						KitCore.draw(h, KitCore.Look.dust(MOON, 1.3f), door, false);
						List<Vec3> band = gapArc(center, in + (out - in) * 0.5, gap, gapHalf, 24);
						KitCore.draw(h, KitCore.Look.of("minecraft:ash").spread(0.2, 0.1, 0.2).count(1), band, false);
					}
					if (!warned && left <= LOCK) {
						warned = true;
						KitCore.sound(h.level(), "minecraft:entity.phantom.swoop", KitCore.up(center, 0.8), 1.8f, 1.35f);
					}
					if (left <= 1) {
						double cosGap = Math.cos(gapHalf);
						KitCore.Blow blow = new KitCore.Blow(damage, false).push(1.0, 0.4);
						for (LivingEntity e : KitCore.within(h, center, out, 4.0 * k)) {
							Vec3 pos = e.position();
							double d = KitCore.flatDist(pos, center);
							if (d < in || d > out) continue;
							if (d > 0.05) {
								double[] dir = KitCore.flatDir(center, pos);
								if (dir[0] * gap[0] + dir[1] * gap[1] >= cosGap) continue;
							}
							KitCore.land(h, e, center, blow);
						}
						KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", MOON), KitCore.up(center, 1.0), true);
						KitCore.stage(h, new KitCore.Shockwave(KitCore.up(center, 0.08), out + 1.6, 10,
							KitCore.Look.dust(DUSK, 1.8f)).trail(KitCore.Look.of("minecraft:ash")));
						List<Vec3> gust = new ArrayList<>(gapArc(center, out, gap, gapHalf, 40));
						gust.addAll(gapArc(center, in, gap, gapHalf, 24));
						for (int i = 0; i < gust.size(); i++) gust.set(i, KitCore.up(gust.get(i), 0.38));
						KitCore.draw(h, KitCore.Look.of("minecraft:large_smoke").spread(0.25, 0.3, 0.25).count(2),
							gust, true);
						voices.play(KitCore.up(center, 0.8), GALE_GUST);
						mode = 2;
						subLeft = 14;
					} else left--;
				}
			} else if (mode == 1) {
				daze(h, subLeft);
				if (subLeft <= 1) {
					soar(h, h.entity().position());
					mode = 3;
				} else subLeft--;
			} else if (mode == 2) {
				if (subLeft <= 1) {
					soar(h, h.entity().position());
					mode = 3;
				} else subLeft--;
			}
			voices.tick(h.level());
			return mode == 3;
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.phantomPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.phantomRite();
	}
}
