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

/** Wailing Ghast (rust/src/bosses/ghast): five grief moves, tear presence, prelude and rite. */
public final class GhastKit implements Kit {
	static final int TEAR = 0x9AD8FF;
	static final int WHITE = 0xFFFFFF;
	static final int GHOST = 0x5C8FB8;
	static final int LOCK = 8;
	static final KitCore.Look AIM = KitCore.Look.dust(TEAR, 1.5f);
	static final KitCore.Look LOCKED = KitCore.Look.dust(WHITE, 1.8f);
	static final KitCore.Palette PALETTE = new KitCore.Palette(AIM, LOCKED, LOCK);
	static final KitCore.Blast TEAR_BLAST = new KitCore.Blast(3.0f, "minecraft:explosion", "minecraft:entity.ghast.shoot",
		new Object[] {"minecraft:soul", 3}, new Object[] {"minecraft:soul_fire_flame", 2},
		new Object[] {"minecraft:large_smoke", 1});
	static final KitCore.Blast GHOST_BLAST = new KitCore.Blast(2.4f, "minecraft:explosion", "minecraft:entity.ghast.ambient",
		new Object[] {"minecraft:soul", 2}, new Object[] {"minecraft:large_smoke", 2});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.ghast.ambient", 0.5f, 4.5f),
		KitCore.hit(0, "block.respawn_anchor.charge", 0.55f, 3.0f),
		KitCore.roll(4, "entity.ghast.ambient", 0.55f, 3.0f, 4, 5, 0.06f),
		KitCore.hit(26, "item.goat_horn.sound.1", 0.5f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.ghast.scream", 0.45f, 5.0f),
		KitCore.roll(0, "block.respawn_anchor.charge", 0.5f, 3.0f, 6, 7, 0.1f),
		KitCore.roll(8, "entity.ghast.ambient", 0.5f, 3.0f, 4, 8, 0.08f),
		KitCore.hit(46, "entity.ghast.shoot", 0.5f, 4.5f),
		KitCore.hit(46, "entity.lightning_bolt.thunder", 0.6f, 3.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.ghast.death", 0.5f, 5.0f),
		KitCore.hit(0, "block.glass.break", 0.6f, 4.0f),
		KitCore.roll(4, "entity.ghast.ambient", 0.6f, 3.0f, 4, 6, -0.07f),
		KitCore.hit(30, "block.respawn_anchor.deplete", 0.5f, 3.5f));

	static final KitCore.Note[] ECHO_OPEN = KitCore.score(
		KitCore.hit(0, "entity.ghast.scream", 0.55f, 4.5f),
		KitCore.hit(0, "entity.ghast.ambient", 0.5f, 3.0f),
		KitCore.roll(8, "entity.ghast.ambient", 0.55f, 3.0f, 3, 8, 0.05f));
	static final KitCore.Note[] ECHO_LAUNCH = KitCore.score(
		KitCore.hit(0, "entity.ghast.shoot", 0.55f, 4.0f),
		KitCore.hit(0, "entity.ender_eye.launch", 0.75f, 2.5f));
	static final KitCore.Note[] ECHO_BURST = KitCore.score(
		KitCore.hit(0, "entity.generic.explode", 0.6f, 3.5f),
		KitCore.hit(0, "entity.ghast.shoot", 0.6f, 3.0f),
		KitCore.hit(2, "entity.ghast.ambient", 0.7f, 2.5f));
	static final KitCore.Note[] ECHO_ECHO = KitCore.score(
		KitCore.hit(0, "entity.ghast.ambient", 0.6f, 4.0f),
		KitCore.hit(0, "block.respawn_anchor.deplete", 0.6f, 3.0f),
		KitCore.hit(2, "block.glass.break", 0.75f, 2.2f));
	static final KitCore.Note[] RAIN_OPEN = KitCore.score(
		KitCore.hit(0, "entity.ghast.ambient", 0.45f, 4.5f),
		KitCore.hit(0, "entity.ghast.warn", 0.6f, 3.0f),
		KitCore.roll(6, "entity.ghast.ambient", 0.6f, 2.8f, 3, 6, 0.08f));
	static final KitCore.Note[] RAIN_IMPACT = KitCore.score(
		KitCore.hit(0, "block.glass.break", 0.65f, 3.5f),
		KitCore.hit(0, "entity.ghast.shoot", 0.65f, 3.0f),
		KitCore.hit(2, "entity.ghast.ambient", 0.75f, 2.5f));
	static final KitCore.Note[] RAIN_SPLASH = KitCore.score(
		KitCore.hit(0, "block.glass.break", 0.9f, 1.8f),
		KitCore.hit(1, "block.pointed_dripstone.drip_water_into_cauldron", 0.8f, 1.6f));
	static final KitCore.Note[] PULL_OPEN = KitCore.score(
		KitCore.hit(0, "entity.ghast.scream", 0.45f, 5.0f),
		KitCore.roll(0, "entity.ghast.ambient", 0.5f, 3.5f, 4, 8, 0.07f),
		KitCore.roll(16, "block.respawn_anchor.charge", 0.55f, 2.5f, 3, 6, 0.08f));
	static final KitCore.Note[] PULL_RELEASE = KitCore.score(
		KitCore.hit(0, "entity.ghast.shoot", 0.45f, 5.0f),
		KitCore.hit(0, "entity.generic.explode", 0.55f, 4.0f),
		KitCore.hit(2, "entity.ghast.ambient", 0.6f, 3.5f));
	static final KitCore.Note[] WAIL_OPEN = KitCore.score(
		KitCore.hit(0, "entity.ghast.scream", 0.42f, 5.5f),
		KitCore.roll(4, "entity.ghast.ambient", 0.45f, 3.5f, 4, 8, 0.08f),
		KitCore.roll(14, "block.respawn_anchor.charge", 0.5f, 3.0f, 4, 6, 0.1f));
	static final KitCore.Note[] WAIL_BLAST = KitCore.score(
		KitCore.hit(0, "entity.ghast.scream", 0.5f, 5.5f),
		KitCore.hit(0, "entity.lightning_bolt.thunder", 0.55f, 4.5f),
		KitCore.hit(0, "entity.generic.explode", 0.5f, 5.0f),
		KitCore.roll(4, "entity.ghast.shoot", 0.55f, 3.0f, 2, 6, 0.1f));
	static final KitCore.Note[] WAIL_CRASH = KitCore.score(
		KitCore.hit(0, "entity.ghast.hurt", 0.5f, 5.0f),
		KitCore.hit(0, "item.mace.smash_ground_heavy", 0.55f, 4.5f),
		KitCore.hit(2, "block.anvil.land", 0.5f, 3.5f),
		KitCore.hit(4, "entity.ghast.ambient", 0.6f, 4.0f));
	static final KitCore.Note[] BLOOM_OPEN = KitCore.score(
		KitCore.hit(0, "entity.ghast.ambient", 0.65f, 4.0f),
		KitCore.roll(2, "block.pointed_dripstone.drip_water_into_cauldron", 1.3f, 2.2f, 4, 5, 0.06f),
		KitCore.hit(14, "entity.ghast.ambient", 0.75f, 3.0f));
	static final KitCore.Note[] BLOOM_DROP = KitCore.score(
		KitCore.hit(0, "block.glass.break", 0.7f, 3.0f),
		KitCore.hit(0, "entity.ghast.shoot", 0.7f, 2.5f));
	static final KitCore.Note[] BLOOM_PETALS = KitCore.score(
		KitCore.hit(0, "entity.ghast.ambient", 0.55f, 4.0f),
		KitCore.hit(0, "block.glass.break", 0.55f, 3.5f),
		KitCore.roll(2, "entity.ghast.shoot", 0.7f, 2.5f, 2, 4, 0.12f));

	private final List<KitCore.Prop> tears = new ArrayList<>();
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
		return 60;
	}

	private double baseScale(KitHost h) {
		return KitCore.scaleFor(h, "ghast", "phase_1", 1.75);
	}

	private double k(KitHost h) {
		return baseScale(h) / 1.75;
	}

	// ---- Helpers ----
	static Vec3 landing(KitHost h, Vec3 target) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(target, 0.5), 2.0, 6.0);
		return g != null ? g : target;
	}

	static List<Vec3> markPoints(Vec3 at, double radius, int left, int total) {
		Vec3 ground = KitCore.up(at, 0.12);
		int n = Math.max(12, Math.min(56, (int) (radius * 8.0)));
		List<Vec3> points = new ArrayList<>(KitCore.ring(ground, radius, n, 0.0));
		double grow = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
		double inner = Math.max(0.22, radius * grow);
		points.addAll(KitCore.ring(ground, inner, (int) (n * grow) + 4, left * 0.15));
		return points;
	}

	static List<Vec3> echoPoints(Vec3 at, double radius, int left, int total) {
		List<Vec3> points = new ArrayList<>(markPoints(at, radius, left, total));
		Vec3 ground = KitCore.up(at, 0.12);
		for (int i = 0; i < 4; i++) {
			double a = i * Math.PI / 2.0 + left * 0.03;
			points.add(new Vec3(ground.x + radius * 0.45 * Math.cos(a), ground.y,
				ground.z + radius * 0.45 * Math.sin(a)));
		}
		return points;
	}

	static List<LivingEntity> hitDisc(KitHost h, Vec3 center, double radius, double height,
			KitCore.Blow blow, float edge) {
		List<LivingEntity> struck = new ArrayList<>();
		for (LivingEntity e : KitCore.within(h, center, radius, height)) {
			double d = KitCore.flatDist(e.position(), center);
			float kk = 1.0f - (1.0f - edge) * (float) (d / Math.max(0.01, radius));
			if (KitCore.land(h, e, center, blow.scale(kk))) struck.add(e);
		}
		return struck;
	}

	static boolean solidAt(KitHost h, Vec3 at, double half) {
		return BossUtil.hasCollisions(h.level(), new AABB(at.x - half, at.y - half, at.z - half,
			at.x + half, at.y + half, at.z + half));
	}

	static boolean clearLine(KitHost h, Vec3 from, Vec3 to) {
		Vec3 delta = to.subtract(from);
		double len = delta.length();
		if (len < 0.3) return true;
		int steps = (int) Math.ceil(len / 1.0);
		for (int i = 1; i < steps; i++) {
			Vec3 p = from.add(delta.scale(i / (double) steps));
			if (solidAt(h, p, 0.12)) return false;
		}
		return true;
	}

	static Double coverAbove(KitHost h, Vec3 at, double height) {
		double hh = 1.8;
		while (hh <= height) {
			if (solidAt(h, new Vec3(at.x, at.y + hh, at.z), 0.18)) return hh;
			hh += 0.5;
		}
		return null;
	}

	static Vec3 groundingSpot(KitHost h, Vec3 from) {
		List<Vec3> spots = new ArrayList<>();
		spots.add(from);
		for (double ring : new double[] {4.0, 7.0, 10.0}) {
			for (int i = 0; i < 8; i++) {
				double a = i / 8.0 * KitCore.TAU;
				spots.add(new Vec3(from.x + ring * Math.cos(a), from.y, from.z + ring * Math.sin(a)));
			}
		}
		for (Vec3 spot : spots) {
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(spot, 0.5), 0.5, 48.0);
			if (g == null) continue;
			boolean clear = !BossUtil.hasCollisions(h.level(), new AABB(g.x - 3.3, g.y + 0.15, g.z - 3.3,
				g.x + 3.3, g.y + 3.2, g.z + 3.3));
			if (clear) return g;
		}
		Vec3 g = BossUtil.groundBelow(h.level(), from, 0.5, 48.0);
		return g != null ? g : from;
	}

	static KitCore.Prop tearProp(KitHost h, Vec3 at, float scale, int glow) {
		return KitCore.spawnItem(h, "minecraft:ghast_tear", at, 0f, 0f,
			KitCore.Pose.sized(scale), KitCore.Style.glowing(glow).glide(3));
	}

	// ---- Presence ----
	private void ensure(KitHost h) {
		if (!tears.isEmpty() || tick % 10 != 0) return;
		Vec3 feet = h.entity().position();
		double size = baseScale(h);
		int glow = hot ? 0xAA55FF : WHITE;
		for (int i = 0; i < 3; i++) {
			double a = i / 3.0 * KitCore.TAU;
			Vec3 at = new Vec3(feet.x + 2.6 * size * Math.cos(a), feet.y + 2.2 * size,
				feet.z + 2.6 * size * Math.sin(a));
			KitCore.Prop p = tearProp(h, at, (float) (1.3 * size), glow);
			if (p != null) tears.add(p);
		}
		spread = 1.0;
	}

	private void place(KitHost h, double radius, double lift) {
		Vec3 feet = h.entity().position();
		double size = baseScale(h);
		int n = tears.size();
		if (n > 0) {
			for (int i = 0; i < n; i++) {
				double a = spin + i / (double) n * KitCore.TAU;
				double bob = Math.sin(tick * 0.15 + i) * 0.1 * size;
				tears.get(i).glide(h, new Vec3(feet.x + radius * Math.cos(a), feet.y + lift + bob,
					feet.z + radius * Math.sin(a)));
			}
		}
		int m = extra.size();
		for (int i = 0; i < m; i++) {
			double a = -spin * 1.4 + i / (double) Math.max(1, m) * KitCore.TAU;
			extra.get(i).glide(h, new Vec3(feet.x + radius * 1.45 * Math.cos(a), feet.y + lift * 0.75,
				feet.z + radius * 1.45 * Math.sin(a)));
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		ensure(h);
		tick = 1;
		Vec3 feet = h.entity().position();
		double size = baseScale(h);
		Vec3 at = KitCore.up(feet, 0.1);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.6 * size), ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(at, 7.0 * size, 16, KitCore.Look.dust(TEAR, 1.7f))
			.trail(KitCore.Look.of("minecraft:soul")));
		KitCore.stage(h, new KitCore.Column(at, 5.0 * size, 0.8 * size, 12, 18,
			KitCore.Look.of("minecraft:soul").spread(0.2, 0.35, 0.2)));
		KitCore.puff(h, KitCore.Look.of("minecraft:cloud").spread(1.2 * size, 0.8, 1.2 * size).count(18),
			KitCore.up(feet, 1.2 * size), true);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		ensure(h);
		tick++;
		spin += enraged ? 0.16 : 0.08;
		double size = KitCore.scaleFor(h, "ghast", "phase_" + (phase + 1), 1.75);
		if (tick % 2 == 0) {
			double radius = (enraged ? 3.0 : 2.6) * size * spread;
			place(h, radius, 2.2 * size);
		}
		if (tick % 4 == 0) {
			Vec3 eyes = h.entity().getEyePosition();
			KitCore.puff(h, KitCore.Look.dust(TEAR, 1.2f).spread(0.8 * size, 0.5, 0.8 * size).count(1), eyes, false);
			if (h.rng().unit() < 0.35) {
				KitCore.puff(h, KitCore.Look.of("minecraft:soul").spread(0.9, 0.5, 0.9).count(1),
					KitCore.up(eyes, -1.0 * size), false);
			}
		}
	}

	@Override
	public void enrageTick(KitHost h, int t, int total) {
		ensure(h);
		Vec3 feet = h.entity().position();
		double size = baseScale(h);
		Vec3 at = KitCore.up(feet, 0.1);
		if (t == 0) {
			turnSound = new KitCore.Playing(TURN);
			KitCore.stage(h, new KitCore.Vortex(feet, 10.0 * size, 6.0 * size, 46, 7, true,
				KitCore.Look.dust(GHOST, 1.5f)));
		}
		if (turnSound != null && !turnSound.tick(h.level(), KitCore.up(feet, 1.6 * size))) turnSound = null;
		spin += 0.28;
		tick++;
		if (t < 44) spread = 1.0 + 2.2 * KitCore.easeOut(t / 30.0);
		else spread = 1.0 + 2.2 * (1.0 - KitCore.easeIn((t - 44) / 6.0));
		if (t % 2 == 0) place(h, 2.6 * size * spread, 2.2 * size + 0.5 * (spread - 1.0));
		if (t % 3 == 0) {
			KitCore.puff(h, KitCore.Look.of("minecraft:soul").spread(1.0 * spread, 0.8, 1.0 * spread).count(8),
				KitCore.up(feet, 2.0 * size), true);
		}
		if (t == 42 && extra.isEmpty()) {
			hot = true;
			for (int i = 0; i < 3; i++) {
				double a = i / 3.0 * KitCore.TAU;
				Vec3 spot = new Vec3(feet.x + 3.8 * size * Math.cos(a), feet.y + 1.7 * size,
					feet.z + 3.8 * size * Math.sin(a));
				KitCore.Prop p = tearProp(h, spot, (float) (1.0 * size), 0xAA55FF);
				if (p != null) extra.add(p);
			}
			place(h, 3.0 * size, 2.2 * size);
		}
		if (t == 44) {
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", WHITE), KitCore.up(feet, 2.0 * size), true);
			KitCore.blast(h, KitCore.up(feet, 1.2), new KitCore.Blast(6.0f, "minecraft:explosion_emitter",
				"minecraft:entity.ghast.shoot", new Object[] {"minecraft:soul", 3},
				new Object[] {"minecraft:soul_fire_flame", 2}, new Object[] {"minecraft:large_smoke", 1}));
			KitCore.stage(h, new KitCore.Shockwave(at, 15.0 * size, 18, KitCore.Look.dust(TEAR, 1.8f))
				.trail(KitCore.Look.of("minecraft:soul_fire_flame")));
			KitCore.stage(h, new KitCore.Column(at, 12.0 * size, 0.9 * size, 6, 16,
				KitCore.Look.of("minecraft:soul").spread(0.2, 0.4, 0.2)));
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 feet = h.entity().position();
		double size = baseScale(h);
		Vec3 at = KitCore.up(feet, 0.1);
		for (KitCore.Prop p : new ArrayList<>(extra)) {
			Vec3 from = p.position(h);
			if (from != null) {
				Vec3 v = new Vec3(h.rng().range(-0.15, 0.15), 0.25, h.rng().range(-0.15, 0.15));
				KitCore.Debris.fling(h, "minecraft:crying_obsidian", from, v, at.y, 0.26f, h.rng());
			}
			p.remove(h);
		}
		extra.clear();
		KitCore.Prop.removeAll(h, tears);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.6 * size), DEATH));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(feet, 0.5), 5.0 * size, 8.0 * size, 6, last ? 90 : 50,
			KitCore.Look.of("minecraft:soul").count(2)));
		KitCore.stage(h, new KitCore.Column(at, 9.0 * size, 0.7 * size, 18, 34,
			KitCore.Look.of("minecraft:soul").spread(0.2, 0.4, 0.2)));
		KitCore.stage(h, new KitCore.Shockwave(at, last ? 12.0 * size : 6.0 * size, 20,
			KitCore.Look.dust(TEAR, 1.8f)).trail(KitCore.Look.of("minecraft:cloud")));
		KitCore.blast(h, KitCore.up(feet, 1.4), new KitCore.Blast(last ? 5.5f : 3.0f, "minecraft:explosion",
			"minecraft:entity.ghast.death", new Object[] {"minecraft:soul", 3},
			new Object[] {"minecraft:soul_fire_flame", 2}, new Object[] {"minecraft:large_smoke", 1}));
		if (last) KitCore.Debris.burst(h, "minecraft:crying_obsidian", at, 6, 0.55, 0.26f, h.rng());
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, tears);
		KitCore.Prop.removeAll(h, extra);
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
			case 0 -> WailEcho.start(this, h, h.rng(), focus, enraged);
			case 1 -> SorrowRain.start(this, h, h.rng(), focus, enraged);
			case 2 -> MourningPull.start(this, h, h.rng(), focus, enraged);
			case 3 -> GroundedWail.start(this, h, h.rng(), focus, enraged);
			case 4 -> SorrowBloom.start(this, h, h.rng(), focus, enraged);
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastAbility = index;
		return attack;
	}

	static final class WailEcho implements KitAttack {
		static final class Aim {
			Vec3 at;
			int left, total;
			boolean warned;
		}
		static final class Flight {
			KitCore.Prop prop;
			Vec3 from, at;
			int left, total, markTotal;
		}
		static final class Echo {
			Vec3 at;
			int left, total;
			boolean warned;
		}
		final GhastKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double range, radius, k, echoRadius;
		float damage, echoDamage;
		int shots, echoLag, echoDelay, flightTicks, remaining, gap;
		Aim aim;
		final List<Flight> flights = new ArrayList<>();
		final List<Echo> echoes = new ArrayList<>();
		final List<Vec3> history = new ArrayList<>();

		private WailEcho(GhastKit kit) {
			this.kit = kit;
		}

		static WailEcho start(GhastKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			WailEcho a = new WailEcho(kit);
			a.range = v.ranged("wail_echo.range", 44.0, 8.0, 64.0);
			Vec3 t0 = KitCore.aimAt(h, focus, a.range * 1.5);
			if (t0 == null) return null;
			a.radius = v.ranged("wail_echo.radius", 4.0, 1.0, 8.0);
			a.damage = (float) v.ranged("wail_echo.damage", 10.5, 0.0, 1000.0);
			a.echoRadius = v.ranged("wail_echo.echo_radius", 3.1, 0.8, 8.0);
			a.echoDamage = (float) v.ranged("wail_echo.echo_damage", 8.0, 0.0, 1000.0);
			a.echoLag = Math.max(2, (int) Math.round(v.ranged("wail_echo.echo_lag_seconds", 1.0, 0.05, 20.0) * 20.0));
			a.echoDelay = Math.max(4, (int) Math.round(v.ranged("wail_echo.echo_delay_seconds", 0.5, 0.05, 20.0) * 20.0));
			a.flightTicks = Math.max(LOCK + 4, (int) Math.round(v.ranged("wail_echo.flight_seconds", 0.65, 0.05, 20.0) * 20.0));
			a.shots = (int) v.ranged(enraged ? "wail_echo.shots_enraged" : "wail_echo.shots",
				enraged ? 4.0 : 3.0, 1.0, 8.0);
			a.remaining = a.shots;
			a.k = kit.k(h);
			a.focus = focus;
			Vec3 at = landing(h, t0);
			for (int i = 0; i < 48; i++) a.history.add(at);
			a.voices.play(h.entity().getEyePosition(), ECHO_OPEN);
			return a;
		}

		void beginAim(KitHost h, Rng rng) {
			Vec3 target = KitCore.aimAt(h, focus, range * 1.5);
			if (target == null) return;
			Aim a = new Aim();
			a.at = landing(h, target);
			int least = shots > 3 ? 9 : 11;
			a.left = Math.max(6, KitCore.windup(rng, least, 8, 0.25));
			a.total = a.left + flightTicks;
			aim = a;
			remaining--;
		}

		void launch(KitHost h, Aim a) {
			Vec3 mouth = h.entity().getEyePosition();
			KitCore.Prop prop = tearProp(h, mouth, (float) (2.1 * k), TEAR);
			voices.play(mouth, ECHO_LAUNCH);
			int len = history.size();
			int pick = Math.max(0, len - 1 - echoLag);
			Vec3 echoAt = pick < len ? history.get(pick) : a.at;
			int fuse = flightTicks + echoDelay;
			Echo e = new Echo();
			e.at = echoAt;
			e.left = fuse;
			e.total = fuse;
			echoes.add(e);
			Flight f = new Flight();
			f.prop = prop;
			f.from = mouth;
			f.at = a.at;
			f.left = flightTicks;
			f.total = flightTicks;
			f.markTotal = Math.max(a.total, flightTicks);
			flights.add(f);
			gap = 4;
		}

		void burst(KitHost h, Vec3 at, double radius, float damage, float edge) {
			KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.5, 0.4);
			hitDisc(h, at, radius, 3.5 * k, blow, edge);
			KitCore.blast(h, KitCore.up(at, 0.5), new KitCore.Blast((float) (radius * 0.8), "minecraft:explosion",
				"minecraft:entity.ghast.shoot", new Object[] {"minecraft:soul", 3},
				new Object[] {"minecraft:soul_fire_flame", 2}, new Object[] {"minecraft:large_smoke", 1}));
			KitCore.stage(h, new KitCore.Shockwave(KitCore.up(at, 0.08), radius + 1.6, 9,
				KitCore.Look.dust(TEAR, 1.8f)).trail(KitCore.Look.of("minecraft:soul")));
			KitCore.stage(h, new KitCore.Column(KitCore.up(at, 0.05), radius * 1.4, 0.5 * k, 4, 6,
				KitCore.Look.of("minecraft:soul").spread(0.15, 0.35, 0.15)));
			voices.play(KitCore.up(at, 0.6), ECHO_BURST);
		}

		void echoBurst(KitHost h, Vec3 at) {
			double radius = echoRadius * k;
			KitCore.Blow blow = new KitCore.Blow(echoDamage, true).push(0.3, 0.35);
			hitDisc(h, at, radius, 3.2 * k, blow, 0.6f);
			KitCore.puff(h, KitCore.Look.dust(TEAR, 1.6f).spread(radius * 0.5, 0.4, radius * 0.5).count(14),
				KitCore.up(at, 0.4), true);
			KitCore.puff(h, KitCore.Look.of("minecraft:soul").spread(radius * 0.4, 0.4, radius * 0.4).count(12),
				KitCore.up(at, 0.5), true);
			KitCore.blast(h, KitCore.up(at, 0.4), GHOST_BLAST);
			KitCore.stage(h, new KitCore.Shockwave(KitCore.up(at, 0.08), radius + 1.2, 8,
				KitCore.Look.dust(GHOST, 1.5f)));
			voices.play(KitCore.up(at, 0.5), ECHO_ECHO);
		}

		@Override
		public boolean tick(KitHost h) {
			Vec3 target = KitCore.aimAt(h, focus, range * 1.5);
			if (target != null) {
				history.add(landing(h, target));
				if (history.size() > 64) history.remove(0);
			}
			if (aim == null && remaining > 0) {
				if (gap > 0) gap--;
				else beginAim(h, h.rng());
			}
			double rad = radius * k;
			Aim fire = null;
			if (aim != null) {
				int toImpact = aim.left + flightTicks;
				if (toImpact > LOCK) {
					Vec3 tg = KitCore.aimAt(h, focus, range * 1.5);
					if (tg != null) aim.at = landing(h, tg);
				}
				PALETTE.draw(h, markPoints(aim.at, rad, toImpact, aim.total), toImpact);
				if (!aim.warned && toImpact <= LOCK) {
					aim.warned = true;
					KitCore.sound(h.level(), "minecraft:entity.ghast.warn", KitCore.up(aim.at, 0.8), 1.5f, 1.4f);
				}
				if (aim.left <= 1) {
					fire = aim;
					aim = null;
				} else aim.left--;
			}
			if (fire != null) launch(h, fire);
			int i = 0;
			while (i < flights.size()) {
				Flight f = flights.get(i);
				if (f.left > LOCK) {
					Vec3 tg = KitCore.aimAt(h, focus, range * 1.5);
					if (tg != null) f.at = landing(h, tg);
				}
				double progress = 1.0 - Math.max(0, f.left - 1) / (double) Math.max(1, f.total);
				Vec3 at = f.from.add(KitCore.up(f.at, 0.4).subtract(f.from).scale(progress));
				at = new Vec3(at.x, at.y + Math.sin(progress * Math.PI) * 2.0 * k, at.z);
				if (f.prop != null) f.prop.glide(h, at);
				if (f.left % 2 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:soul").spread(0.15, 0.15, 0.15).count(1), at, false);
				}
				PALETTE.draw(h, markPoints(f.at, rad, f.left, f.markTotal), f.left);
				if (f.left <= 1) {
					if (f.prop != null) f.prop.remove(h);
					flights.remove(i);
					burst(h, f.at, rad, damage, 0.5f);
				} else {
					f.left--;
					i++;
				}
			}
			double eRad = echoRadius * k;
			int j = 0;
			while (j < echoes.size()) {
				Echo e = echoes.get(j);
				List<Vec3> points = echoPoints(e.at, eRad, e.left, e.total);
				KitCore.Look look = e.left <= LOCK ? LOCKED : KitCore.Look.dust(GHOST, 1.3f);
				KitCore.draw(h, look, points, true);
				if (!e.warned && e.left <= LOCK) {
					e.warned = true;
					KitCore.sound(h.level(), "minecraft:entity.ghast.ambient", KitCore.up(e.at, 0.8), 1.4f, 0.85f);
				}
				if (e.left <= 1) {
					echoes.remove(j);
					echoBurst(h, e.at);
				} else {
					e.left--;
					j++;
				}
			}
			voices.tick(h.level());
			boolean waiting = remaining > 0 || aim != null || gap > 0;
			return !waiting && flights.isEmpty() && echoes.isEmpty();
		}

		@Override
		public void cleanUp(KitHost h) {
			for (Flight f : flights) if (f.prop != null) f.prop.remove(h);
			flights.clear();
		}
	}

	static final class SorrowRain implements KitAttack {
		static final class Drop {
			Vec3 at;
			int left, total;
			KitCore.Prop prop;
			Double roof;
			boolean warned;
		}
		final GhastKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double range, radius, k, height;
		float damage;
		int tears, remaining, fall, gap;
		final List<Drop> drops = new ArrayList<>();
		boolean opened;

		private SorrowRain(GhastKit kit) {
			this.kit = kit;
		}

		static SorrowRain start(GhastKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			SorrowRain a = new SorrowRain(kit);
			a.range = v.ranged("sorrow_rain.range", 44.0, 8.0, 64.0);
			if (KitCore.aimAt(h, focus, a.range * 1.5) == null) return null;
			a.tears = (int) v.ranged(enraged ? "sorrow_rain.tears_enraged" : "sorrow_rain.tears",
				enraged ? 6.0 : 5.0, 1.0, 12.0);
			a.remaining = a.tears;
			a.radius = v.ranged("sorrow_rain.radius", 3.3, 1.0, 8.0);
			a.damage = (float) v.ranged("sorrow_rain.damage", 10.0, 0.0, 1000.0);
			a.fall = (int) Math.round(v.ranged("sorrow_rain.fall_seconds", 1.1, 0.3, 6.0) * 20.0);
			a.height = v.ranged("sorrow_rain.drop_height", 24.0, 8.0, 48.0);
			a.interval = (int) Math.round(v.ranged("sorrow_rain.interval_seconds", 0.4, 0.1, 5.0) * 20.0);
			a.k = kit.k(h);
			a.focus = focus;
			return a;
		}

		int interval;

		void spawn(KitHost h, Rng rng) {
			Vec3 target = KitCore.aimAt(h, focus, range * 1.5);
			if (target == null) return;
			Vec3 at = landing(h, target);
			int total = Math.max(LOCK + 4, fall + (int) (rng.unit() * 6.0));
			Double roof = coverAbove(h, at, height);
			Drop d = new Drop();
			d.at = at;
			d.left = total;
			d.total = total;
			d.roof = roof;
			d.prop = roof != null
				? tearProp(h, new Vec3(at.x, at.y + roof + 6.0, at.z), (float) (1.5 * k), 0xBFE9FF)
				: tearProp(h, new Vec3(at.x, at.y + height, at.z), (float) (2.0 * k), WHITE);
			drops.add(d);
			remaining--;
			gap = interval;
			if (!opened) {
				opened = true;
				voices.play(h.entity().getEyePosition(), RAIN_OPEN);
			}
		}

		@Override
		public boolean tick(KitHost h) {
			if (remaining > 0) {
				if (gap > 0) gap--;
				else spawn(h, h.rng());
			}
			double rad = radius * k;
			int i = 0;
			while (i < drops.size()) {
				Drop d = drops.get(i);
				int left = d.left;
				double progress = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, d.total);
				if (d.roof != null) {
					Vec3 sky = new Vec3(d.at.x, d.at.y + d.roof + 6.0, d.at.z);
					Vec3 ground = new Vec3(d.at.x, d.at.y + d.roof + 0.6, d.at.z);
					double fallK = KitCore.ease(Math.min(1.0, progress));
					if (d.prop != null) d.prop.glide(h, sky.add(ground.subtract(sky).scale(fallK)));
					if (left <= 1) {
						if (d.prop != null) d.prop.remove(h);
						KitCore.puff(h, KitCore.Look.of("minecraft:splash").spread(0.5, 0.2, 0.5).speed(0.08).count(14),
							ground, true);
						KitCore.puff(h, KitCore.Look.dust(TEAR, 1.4f).spread(0.6, 0.2, 0.6).count(8), ground, true);
						voices.play(ground, RAIN_SPLASH);
						drops.remove(i);
						continue;
					}
				} else {
					Vec3 sky = new Vec3(d.at.x, d.at.y + height, d.at.z);
					Vec3 ground = new Vec3(d.at.x, d.at.y + 0.5, d.at.z);
					double fallK = KitCore.ease(Math.min(1.0, progress));
					if (d.prop != null) d.prop.glide(h, sky.add(ground.subtract(sky).scale(fallK)));
					PALETTE.draw(h, markPoints(d.at, rad, left, d.total), left);
					if (!d.warned && left <= LOCK) {
						d.warned = true;
						KitCore.sound(h.level(), "minecraft:entity.ghast.warn", KitCore.up(d.at, 0.8), 1.5f, 1.5f);
					}
					if (left <= 1) {
						if (d.prop != null) d.prop.remove(h);
						KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.35, 0.3);
						hitDisc(h, d.at, rad, 3.2 * k, blow, 0.5f);
						KitCore.blast(h, KitCore.up(d.at, 0.4), new KitCore.Blast((float) (rad * 0.9),
							"minecraft:explosion", "minecraft:entity.ghast.shoot",
							new Object[] {"minecraft:soul", 3}, new Object[] {"minecraft:soul_fire_flame", 2},
							new Object[] {"minecraft:large_smoke", 1}));
						KitCore.stage(h, new KitCore.Shockwave(KitCore.up(d.at, 0.08), rad + 1.4, 8,
							KitCore.Look.dust(TEAR, 1.7f)).trail(KitCore.Look.of("minecraft:soul")));
						KitCore.stage(h, new KitCore.Column(KitCore.up(d.at, 0.05), 4.5 * k, 0.4 * k, 4, 5,
							KitCore.Look.of("minecraft:soul_fire_flame").spread(0.1, 0.3, 0.1)));
						voices.play(KitCore.up(d.at, 0.6), RAIN_IMPACT);
						drops.remove(i);
						continue;
					}
				}
				d.left = left - 1;
				i++;
			}
			voices.tick(h.level());
			return remaining <= 0 && drops.isEmpty();
		}

		@Override
		public void cleanUp(KitHost h) {
			for (Drop d : drops) if (d.prop != null) d.prop.remove(h);
			drops.clear();
		}
	}

	static final class MourningPull implements KitAttack {
		final GhastKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double range, pullRadius, burstRadius, k, strength, lift;
		float damage, edge;
		Vec3 center;
		int left, total, tick, mode; // 0 pull,1 settle,2 done
		int subLeft;
		boolean warned;

		private MourningPull(GhastKit kit) {
			this.kit = kit;
		}

		static MourningPull start(GhastKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			MourningPull a = new MourningPull(kit);
			a.range = v.ranged("mourning_pull.range", 44.0, 8.0, 64.0);
			if (KitCore.aimAt(h, focus, a.range * 1.5) == null) return null;
			a.pullRadius = v.ranged("mourning_pull.pull_radius", 15.0, 4.0, 32.0);
			a.burstRadius = v.ranged("mourning_pull.burst_radius", 6.8, 1.5, 16.0);
			a.damage = (float) v.ranged("mourning_pull.damage", 12.0, 0.0, 1000.0);
			a.edge = (float) v.ranged("mourning_pull.edge_share", 0.4, 0.0, 1.0);
			int pull = (int) Math.round(v.ranged("mourning_pull.pull_seconds", 1.25, 0.4, 8.0) * 20.0);
			a.strength = v.ranged("mourning_pull.pull_strength", 0.14, 0.0, 1.0);
			a.lift = v.ranged("mourning_pull.pull_lift", 0.06, 0.0, 1.0);
			a.k = kit.k(h);
			a.focus = focus;
			Vec3 feet = h.entity().position();
			Vec3 g = BossUtil.groundBelow(h.level(), feet, 0.5, 30.0);
			a.center = g != null ? g : feet;
			a.total = Math.max(LOCK + 6, pull + (int) (rng.unit() * 10.0));
			a.left = a.total;
			a.voices.play(h.entity().getEyePosition(), PULL_OPEN);
			KitCore.stage(h, new KitCore.Vortex(feet, a.pullRadius * a.k * 0.7, 5.0 * a.k, a.total, 6, true,
				KitCore.Look.dust(GHOST, 1.5f)));
			return a;
		}

		void inhale(KitHost h) {
			Vec3 from = h.entity().position();
			Vec3 mouth = h.entity().getEyePosition();
			double reach = pullRadius * k;
			for (ServerPlayer p : h.cx().fighters(64.0)) {
				Vec3 at = p.position();
				double d = KitCore.flatDist(at, new Vec3(from.x, at.y, from.z));
				if (d > reach || d < 1.6) continue;
				if (Math.abs(at.y - from.y) > 14.0) continue;
				Vec3 torso = KitCore.up(at, 1.0);
				if (!clearLine(h, mouth, torso)) continue;
				if (tick % 2 == 0) {
					double[] dir = KitCore.flatDir(at, new Vec3(from.x, at.y, from.z));
					p.push(dir[0] * strength, lift, dir[1] * strength);
				}
				if (tick % 3 == 0) {
					Vec3 mid = at.add(mouth.subtract(at).scale(0.45));
					KitCore.puff(h, KitCore.Look.of("minecraft:soul").spread(0.25, 0.25, 0.25).count(1), mid, false);
				}
			}
		}

		void burst(KitHost h) {
			double rad = burstRadius * k;
			KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.8, 0.6);
			hitDisc(h, center, rad, 9.0 * k, blow, edge);
			Vec3 top = h.entity().position();
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", WHITE), KitCore.up(center, 1.2), true);
			KitCore.blast(h, KitCore.up(center, 0.5), new KitCore.Blast((float) (rad * 0.9), "minecraft:explosion",
				"minecraft:entity.ghast.shoot", new Object[] {"minecraft:soul", 3},
				new Object[] {"minecraft:soul_fire_flame", 2}, new Object[] {"minecraft:large_smoke", 1}));
			KitCore.stage(h, new KitCore.Shockwave(KitCore.up(center, 0.08), rad + 2.5, 12,
				KitCore.Look.dust(TEAR, 1.8f)).trail(KitCore.Look.of("minecraft:soul_fire_flame")));
			KitCore.stage(h, new KitCore.Column(KitCore.up(center, 0.05), 8.0 * k, 0.9 * k, 5, 8,
				KitCore.Look.of("minecraft:soul").spread(0.2, 0.4, 0.2)));
			KitCore.puff(h, KitCore.Look.of("minecraft:cloud").spread(rad * 0.5, 0.4, rad * 0.5).count(16),
				KitCore.up(center, 0.6), true);
			voices.play(KitCore.up(top, 1.0), PULL_RELEASE);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (mode == 0) {
				inhale(h);
				double rad = burstRadius * k;
				PALETTE.draw(h, markPoints(center, rad, left, total), left);
				if (tick % 2 == 0) {
					List<Vec3> reach = KitCore.ring(KitCore.up(center, 0.1), pullRadius * k, 30, tick * 0.05);
					KitCore.draw(h, KitCore.Look.dust(GHOST, 1.1f), reach, true);
				}
				if (!warned && left <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "minecraft:entity.ghast.warn", KitCore.up(center, 0.8), 1.7f, 1.3f);
				}
				if (left <= 1) {
					burst(h);
					mode = 1;
					subLeft = 6;
				} else left--;
			} else if (mode == 1) {
				if (subLeft % 2 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:soul").spread(0.5, 0.3, 0.5).count(3),
						KitCore.up(center, 0.6), false);
				}
				if (subLeft <= 1) mode = 2;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 2;
		}
	}

	static final class GroundedWail implements KitAttack {
		final GhastKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double range, radius, k;
		float damage, edge, interrupt;
		int channel, grounded, mode; // 0 wail,1 grounded,2 settle,3 done
		int left, total, subLeft, tick;
		Vec3 center;
		float startHealth;
		boolean warned;

		private GroundedWail(GhastKit kit) {
			this.kit = kit;
		}

		static GroundedWail start(GhastKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			GroundedWail a = new GroundedWail(kit);
			a.range = v.ranged("grounded_wail.range", 44.0, 8.0, 64.0);
			if (KitCore.aimAt(h, focus, a.range * 1.5) == null) return null;
			a.radius = v.ranged("grounded_wail.radius", 12.0, 3.0, 24.0);
			a.damage = (float) v.ranged("grounded_wail.damage", 12.0, 0.0, 1000.0);
			a.edge = (float) v.ranged("grounded_wail.edge_share", 0.4, 0.0, 1.0);
			int ch = (int) Math.round(v.ranged("grounded_wail.channel_seconds", 2.1, 0.2, 20.0) * 20.0);
			a.channel = enraged ? (int) Math.round(ch * 0.82) : ch;
			a.grounded = Math.max(10, (int) Math.round(v.ranged("grounded_wail.grounded_seconds", 2.5, 0.2, 20.0) * 20.0));
			a.interrupt = (float) v.ranged("grounded_wail.interrupt_share", 0.07, 0.005, 0.5);
			a.k = kit.k(h);
			a.focus = focus;
			Vec3 feet = h.entity().position();
			Vec3 g = BossUtil.groundBelow(h.level(), feet, 0.5, 30.0);
			a.center = g != null ? g : feet;
			a.total = Math.max(LOCK + 5, KitCore.windup(rng, Math.max(a.channel - 6, LOCK + 8), 10, 0.25));
			a.left = a.total;
			a.voices.play(h.entity().getEyePosition(), WAIL_OPEN);
			KitCore.stage(h, new KitCore.Vortex(feet, a.radius * a.k * 0.8, 6.0 * a.k, a.total, 7, true,
				KitCore.Look.dust(TEAR, 1.5f)));
			a.startHealth = h.entity().getMaxHealth() <= 0 ? 1.0f : h.entity().getHealth() / h.entity().getMaxHealth();
			return a;
		}

		float frac(KitHost h) {
			return h.entity().getMaxHealth() <= 0 ? 1.0f : h.entity().getHealth() / h.entity().getMaxHealth();
		}

		void crash(KitHost h) {
			Vec3 from = h.entity().position();
			Vec3 spot = groundingSpot(h, from);
			Vec3 p = KitCore.up(spot, 0.05);
			h.entity().teleportTo(p.x, p.y, p.z);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(2.0 * k, 0.5, 2.0 * k)
				.speed(0.08).count(34), KitCore.up(spot, 0.6), true);
			KitCore.puff(h, KitCore.Look.of("minecraft:cloud").spread(1.8 * k, 0.4, 1.8 * k).count(18),
				KitCore.up(spot, 0.4), true);
			KitCore.stage(h, new KitCore.Shockwave(KitCore.up(spot, 0.08), 5.0 * k, 10,
				KitCore.Look.dust(TEAR, 1.5f)));
			KitCore.Spikes.erupt(h, "minecraft:crying_obsidian", List.of(
				new Vec3(spot.x + 2.4 * k, spot.y, spot.z),
				new Vec3(spot.x - 2.4 * k, spot.y, spot.z + 0.8),
				new Vec3(spot.x, spot.y, spot.z - 2.3 * k)),
				(float) (1.2 * k), (float) (0.8 * k), 3, 14, 10, h.rng());
			voices.play(KitCore.up(spot, 1.0), WAIL_CRASH);
			mode = 1;
			subLeft = grounded;
		}

		void blast(KitHost h) {
			double rad = radius * k;
			KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.9, 0.7);
			hitDisc(h, center, rad, 9.0 * k, blow, edge);
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", WHITE), KitCore.up(center, 1.5), true);
			KitCore.blast(h, KitCore.up(center, 0.8), new KitCore.Blast(8.0f, "minecraft:explosion_emitter",
				"minecraft:entity.ghast.shoot", new Object[] {"minecraft:soul", 3},
				new Object[] {"minecraft:soul_fire_flame", 2}, new Object[] {"minecraft:large_smoke", 1}));
			KitCore.stage(h, new KitCore.Shockwave(KitCore.up(center, 0.08), rad + 2.0, 16,
				KitCore.Look.dust(TEAR, 1.8f)).trail(KitCore.Look.of("minecraft:soul_fire_flame")));
			KitCore.stage(h, new KitCore.Column(KitCore.up(center, 0.05), 12.0 * k, 1.2 * k, 6, 12,
				KitCore.Look.of("minecraft:soul").spread(0.25, 0.45, 0.25)));
			for (int i = 0; i < 4; i++) {
				double a = i / 4.0 * KitCore.TAU + 0.4;
				Vec3 at = new Vec3(center.x + rad * 0.55 * Math.cos(a), center.y,
					center.z + rad * 0.55 * Math.sin(a));
				KitCore.stage(h, new KitCore.Column(at, 6.0 * k, 0.6 * k, 5, 8,
					KitCore.Look.of("minecraft:soul_fire_flame").spread(0.2, 0.4, 0.2)));
			}
			KitCore.puff(h, KitCore.Look.of("minecraft:cloud").spread(rad * 0.5, 0.5, rad * 0.5).count(26),
				KitCore.up(center, 0.8), true);
			Vec3 top = h.entity().position();
			voices.play(KitCore.up(top, 1.2), WAIL_BLAST);
			mode = 2;
			subLeft = 10;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (mode == 0) {
				if (frac(h) < startHealth - interrupt) {
					crash(h);
				} else {
					double rad = radius * k;
					PALETTE.draw(h, markPoints(center, rad, left, total), left);
					if (left % 3 == 0) {
						Vec3 eyes = h.entity().getEyePosition();
						KitCore.puff(h, KitCore.Look.dust(TEAR, 1.5f).spread(0.8 * k, 0.4, 0.8 * k).speed(0.05).count(4),
							KitCore.up(eyes, -0.5 * k), false);
						KitCore.puff(h, KitCore.Look.of("minecraft:soul").spread(0.7 * k, 0.4, 0.7 * k).count(2),
							KitCore.up(eyes, -1.2 * k), false);
					}
					if (left % 10 == 0) {
						Vec3 top = h.entity().position();
						KitCore.sound(h.level(), "minecraft:entity.ghast.warn", KitCore.up(top, 1.2 * k), 2.0f,
							(float) (0.8 + (1.0 - left / (float) total) * 0.5));
					}
					if (!warned && left <= LOCK) {
						warned = true;
						KitCore.sound(h.level(), "minecraft:entity.ghast.scream", KitCore.up(center, 1.2), 2.0f, 1.3f);
					}
					if (left <= 1) blast(h);
					else left--;
				}
			} else if (mode == 1) {
				if (subLeft % 3 == 0) {
					Vec3 eyes = h.entity().getEyePosition();
					List<Vec3> ring = KitCore.ring(KitCore.up(eyes, 0.3 * k), 0.9 * k, 8, subLeft * 0.3);
					KitCore.draw(h, KitCore.Look.tinted("minecraft:entity_effect", TEAR).sized(1.6f), ring, true);
					KitCore.puff(h, KitCore.Look.of("minecraft:cloud").spread(1.6 * k, 0.2, 1.6 * k)
						.speed(0.01).count(2), KitCore.up(eyes, -1.0 * k), false);
				}
				if (subLeft <= 1) mode = 3;
				else subLeft--;
			} else if (mode == 2) {
				if (subLeft % 3 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:soul").spread(0.6, 0.3, 0.6).count(3),
						KitCore.up(center, 0.7), false);
				}
				if (subLeft <= 1) mode = 3;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 3;
		}
	}

	static final class SorrowBloom implements KitAttack {
		static final class Drop {
			Vec3 at;
			int left, total;
			KitCore.Prop prop;
			boolean warned;
		}
		static final class Bloom {
			Vec3 at;
			double angle;
			int phase; // 0 beat, 1 petals
			int left, petalLeft;
			boolean warned;
		}
		final GhastKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double range, radius, k, petalRing, petalRadius;
		float damage, petalDamage;
		int dropsTotal, petals, beat, petalFuse, fall, interval, remaining, gap;
		final List<Drop> drops = new ArrayList<>();
		final List<Bloom> blooms = new ArrayList<>();
		boolean opened;

		private SorrowBloom(GhastKit kit) {
			this.kit = kit;
		}

		static SorrowBloom start(GhastKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			SorrowBloom a = new SorrowBloom(kit);
			a.range = v.ranged("sorrow_bloom.range", 44.0, 8.0, 64.0);
			if (KitCore.aimAt(h, focus, a.range * 1.5) == null) return null;
			a.dropsTotal = (int) v.ranged(enraged ? "sorrow_bloom.drops_enraged" : "sorrow_bloom.drops",
				enraged ? 4.0 : 3.0, 1.0, 8.0);
			a.remaining = a.dropsTotal;
			a.radius = v.ranged("sorrow_bloom.radius", 2.2, 0.8, 6.0);
			a.damage = (float) v.ranged("sorrow_bloom.damage", 8.5, 0.0, 1000.0);
			a.petals = (int) v.ranged("sorrow_bloom.petals", 8.0, 3.0, 16.0);
			a.petalRing = v.ranged("sorrow_bloom.petal_ring", 4.0, 1.5, 8.0);
			a.petalRadius = v.ranged("sorrow_bloom.petal_radius", 1.35, 0.4, 4.0);
			a.petalDamage = (float) v.ranged("sorrow_bloom.petal_damage", 8.0, 0.0, 1000.0);
			a.beat = (int) Math.round(v.ranged("sorrow_bloom.beat_seconds", 0.4, 0.1, 5.0) * 20.0);
			a.petalFuse = Math.max(LOCK + 4, (int) Math.round(v.ranged("sorrow_bloom.petal_fuse_seconds", 0.6, 0.1, 5.0) * 20.0));
			a.fall = Math.max(LOCK + 4, (int) Math.round(v.ranged("sorrow_bloom.fall_seconds", 0.75, 0.2, 5.0) * 20.0));
			a.interval = (int) Math.round(v.ranged("sorrow_bloom.interval_seconds", 0.38, 0.05, 5.0) * 20.0);
			a.k = kit.k(h);
			a.focus = focus;
			return a;
		}

		void spawn(KitHost h, Rng rng) {
			Vec3 target = KitCore.aimAt(h, focus, range * 1.5);
			if (target == null) return;
			Vec3 at = landing(h, target);
			int index = dropsTotal - remaining;
			if (index > 0) {
				double a = rng.range(0.0, KitCore.TAU);
				double r = rng.range(2.4, 4.2) * k;
				Vec3 spot = new Vec3(at.x + r * Math.cos(a), at.y, at.z + r * Math.sin(a));
				Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(spot, 1.5), 2.5, 6.0);
				at = g != null ? g : spot;
			}
			int total = fall + (int) (rng.unit() * 5.0);
			Vec3 sky = new Vec3(at.x, at.y + 12.0 * k, at.z);
			Drop d = new Drop();
			d.at = at;
			d.left = total;
			d.total = total;
			d.prop = tearProp(h, sky, (float) (1.8 * k), WHITE);
			drops.add(d);
			remaining--;
			gap = dropsTotal > 3 ? Math.max(2, interval * 3 / 4) : interval;
			if (!opened) {
				opened = true;
				voices.play(h.entity().getEyePosition(), BLOOM_OPEN);
			}
		}

		List<Vec3> petalCenters(Vec3 at, double angle) {
			double ring = petalRing * k;
			int n = Math.max(1, petals);
			List<Vec3> out = new ArrayList<>();
			for (int i = 0; i < n; i++) {
				double a = angle + i / (double) n * KitCore.TAU;
				out.add(new Vec3(at.x + ring * Math.cos(a), at.y, at.z + ring * Math.sin(a)));
			}
			return out;
		}

		void bloom(KitHost h, Vec3 at, double angle) {
			double rad = petalRadius * k;
			List<Vec3> centers = petalCenters(at, angle);
			KitCore.Blow blow = new KitCore.Blow(petalDamage, true).push(0.3, 0.4);
			for (Vec3 p : centers) {
				hitDisc(h, p, rad, 2.6 * k, blow, 0.7f);
				KitCore.puff(h, KitCore.Look.of("minecraft:soul_fire_flame").spread(0.25, 0.35, 0.25)
					.speed(0.04).count(4), KitCore.up(p, 0.4), true);
				KitCore.puff(h, KitCore.Look.dust(TEAR, 1.6f).spread(0.3, 0.3, 0.3).count(3),
					KitCore.up(p, 0.3), true);
			}
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", WHITE), KitCore.up(at, 0.8), true);
			KitCore.stage(h, new KitCore.Shockwave(KitCore.up(at, 0.08), (petalRing + rad) * k, 10,
				KitCore.Look.dust(TEAR, 1.6f)));
			voices.play(KitCore.up(at, 0.6), BLOOM_PETALS);
		}

		@Override
		public boolean tick(KitHost h) {
			if (remaining > 0) {
				if (gap > 0) gap--;
				else spawn(h, h.rng());
			}
			double dropRadius = radius * k;
			int i = 0;
			while (i < drops.size()) {
				Drop d = drops.get(i);
				int left = d.left;
				double py = d.at.y + 12.0 * k;
				double progress = Math.min(1.0, 1.0 - Math.max(0, left - 1) / (double) Math.max(1, d.total));
				double fallK = KitCore.ease(progress);
				if (d.prop != null) d.prop.glide(h, new Vec3(d.at.x, py + (d.at.y + 0.4 - py) * fallK, d.at.z));
				PALETTE.draw(h, markPoints(d.at, dropRadius, left, d.total), left);
				if (!d.warned && left <= LOCK) {
					d.warned = true;
					KitCore.sound(h.level(), "minecraft:entity.ghast.warn", KitCore.up(d.at, 0.8), 1.4f, 1.5f);
				}
				if (left <= 1) {
					if (d.prop != null) d.prop.remove(h);
					KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.3, 0.35);
					hitDisc(h, d.at, dropRadius, 3.0 * k, blow, 0.5f);
					KitCore.blast(h, KitCore.up(d.at, 0.4), new KitCore.Blast((float) (dropRadius * 0.9),
						"minecraft:explosion", "minecraft:entity.ghast.shoot",
						new Object[] {"minecraft:soul", 3}, new Object[] {"minecraft:soul_fire_flame", 2},
						new Object[] {"minecraft:large_smoke", 1}));
					KitCore.puff(h, KitCore.Look.of("minecraft:soul")
						.spread(dropRadius * 0.5, 0.35, dropRadius * 0.5).count(12), KitCore.up(d.at, 0.4), true);
					voices.play(KitCore.up(d.at, 0.6), BLOOM_DROP);
					Bloom b = new Bloom();
					b.at = d.at;
					b.angle = h.rng().range(0.0, KitCore.TAU);
					b.phase = 0;
					b.left = beat;
					blooms.add(b);
					drops.remove(i);
					continue;
				}
				d.left = left - 1;
				i++;
			}
			double petalRad = petalRadius * k;
			int j = 0;
			while (j < blooms.size()) {
				Bloom b = blooms.get(j);
				if (b.phase == 0) {
					if (b.left % 2 == 0) {
						double ringR = petalRing * k;
						List<Vec3> ring = KitCore.ring(KitCore.up(b.at, 0.12), ringR,
							Math.max(12, Math.min(40, petals * 3)), b.angle);
						KitCore.draw(h, KitCore.Look.dust(GHOST, 1.2f), ring, true);
					}
					if (b.left <= 1) {
						b.phase = 1;
						b.petalLeft = petalFuse;
						b.warned = false;
					} else b.left--;
				} else {
					List<Vec3> centers = petalCenters(b.at, b.angle);
					for (Vec3 p : centers) {
						PALETTE.draw(h, markPoints(p, petalRad, b.petalLeft, petalFuse), b.petalLeft);
					}
					if (!b.warned && b.petalLeft <= LOCK) {
						b.warned = true;
						KitCore.sound(h.level(), "minecraft:entity.ghast.ambient", KitCore.up(b.at, 0.8), 1.6f, 1.25f);
					}
					if (b.petalLeft <= 1) {
						bloom(h, b.at, b.angle);
						blooms.remove(j);
						continue;
					}
					b.petalLeft--;
				}
				j++;
			}
			voices.tick(h.level());
			return remaining <= 0 && drops.isEmpty() && blooms.isEmpty();
		}

		@Override
		public void cleanUp(KitHost h) {
			for (Drop d : drops) if (d.prop != null) d.prop.remove(h);
			drops.clear();
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.ghastPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.ghastRite();
	}
}
