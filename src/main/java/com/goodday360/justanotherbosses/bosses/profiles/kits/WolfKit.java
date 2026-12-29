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

/** The Grey Alpha (rust/src/bosses/wolf): Pack Circle, Savage Bite, Alpha Howl, Pounce, Frenzy. */
public final class WolfKit implements Kit {
	static final double REACH = 40.0;
	static final int AIM_RGB = 0x9FB8D8;
	static final int LOCKED_RGB = 0xFF8A3A;
	static final int LOCK = 7;
	static final KitCore.Look AIM = KitCore.Look.dust(AIM_RGB, 1.5f);
	static final KitCore.Look LOCKED = KitCore.Look.dust(LOCKED_RGB, 1.9f);
	static final KitCore.Palette PALETTE = new KitCore.Palette(AIM, LOCKED, LOCK);
	static final KitCore.Blast TURN_BLAST = new KitCore.Blast(4.0f, "minecraft:explosion_emitter",
		"minecraft:entity.wolf.howl", new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:crit", 3});
	static final KitCore.Blast DEATH_BLAST = new KitCore.Blast(3.0f, "minecraft:explosion",
		"minecraft:entity.wolf.death", new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:large_smoke", 2});
	static final KitCore.Blast LAND_BLAST = new KitCore.Blast(3.2f, "minecraft:explosion",
		"minecraft:item.mace.smash_ground", new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:crit", 2});
	static final KitCore.Blast BITE_BLAST = new KitCore.Blast(2.4f, "minecraft:explosion",
		"minecraft:entity.wolf.attack", new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:crit", 3});
	static final KitCore.Blast FRENZY_BLAST = new KitCore.Blast(4.2f, "minecraft:explosion_emitter",
		"minecraft:entity.wolf.howl", new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:crit", 3});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.wolf.howl", 0.55f, 4.5f),
		KitCore.hit(0, "entity.wolf.growl", 0.6f, 4.0f),
		KitCore.roll(4, "entity.wolf.step", 0.55f, 3.0f, 5, 3, 0.08f),
		KitCore.hit(14, "item.goat_horn.sound.5", 0.55f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.wolf.hurt", 0.5f, 5.0f),
		KitCore.hit(0, "entity.wolf.howl", 0.7f, 4.5f),
		KitCore.roll(0, "entity.wolf.growl", 0.6f, 3.5f, 4, 4, 0.06f),
		KitCore.hit(18, "item.goat_horn.sound.7", 0.5f, 5.0f),
		KitCore.hit(22, "entity.generic.explode", 0.65f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.wolf.death", 0.5f, 5.0f),
		KitCore.hit(0, "entity.wolf.howl", 0.7f, 4.5f),
		KitCore.roll(2, "entity.wolf.whine", 0.7f, 3.5f, 3, 4, -0.06f),
		KitCore.hit(18, "item.goat_horn.sound.3", 0.6f, 4.0f));
	static final KitCore.Note[] CIRCLE_CALL = KitCore.score(
		KitCore.hit(0, "entity.wolf.growl", 0.55f, 4.0f),
		KitCore.roll(2, "entity.wolf.step", 0.6f, 3.0f, 6, 4, 0.05f),
		KitCore.hit(10, "entity.wolf.howl", 0.75f, 3.5f),
		KitCore.roll(14, "entity.wolf.pant", 0.8f, 3.0f, 3, 5, 0.06f));
	static final KitCore.Note[] CIRCLE_LUNGE = KitCore.score(
		KitCore.hit(0, "entity.wolf.growl", 0.5f, 5.0f),
		KitCore.hit(0, "entity.wolf.attack", 0.6f, 4.0f),
		KitCore.hit(1, "item.mace.smash_ground", 0.65f, 3.5f));
	static final KitCore.Note[] CIRCLE_DENY = KitCore.score(
		KitCore.hit(0, "entity.wolf.whine", 0.9f, 3.0f),
		KitCore.hit(1, "block.snow.break", 0.8f, 2.5f));
	static final KitCore.Note[] BITE_CALL = KitCore.score(
		KitCore.hit(0, "entity.wolf.growl", 0.6f, 3.5f),
		KitCore.hit(0, "entity.wolf.attack", 0.8f, 3.0f),
		KitCore.roll(3, "entity.wolf.pant", 0.9f, 2.5f, 3, 2, 0.1f),
		KitCore.hit(8, "entity.wolf.growl", 0.5f, 3.5f));
	static final KitCore.Note[] BITE_SNAP = KitCore.score(
		KitCore.hit(0, "entity.wolf.attack", 0.55f, 4.0f),
		KitCore.hit(1, "entity.wolf.growl", 1.1f, 3.5f));
	static final KitCore.Note[] HOWL_CALL = KitCore.score(
		KitCore.hit(0, "entity.wolf.howl", 0.8f, 4.5f),
		KitCore.hit(0, "entity.wolf.growl", 0.6f, 3.5f),
		KitCore.roll(4, "entity.wolf.pant", 0.9f, 2.5f, 3, 4, 0.04f),
		KitCore.hit(14, "item.goat_horn.sound.4", 0.55f, 3.5f));
	static final KitCore.Note[] HOWL_RELEASE = KitCore.score(
		KitCore.hit(0, "entity.wolf.howl", 0.5f, 5.0f),
		KitCore.hit(0, "entity.generic.explode", 0.7f, 4.0f),
		KitCore.hit(1, "entity.wolf.growl", 0.55f, 4.5f),
		KitCore.roll(3, "entity.wolf.attack", 0.6f, 4.0f, 3, 2, 0.08f));
	static final KitCore.Note[] POUNCE_CALL = KitCore.score(
		KitCore.hit(0, "entity.wolf.growl", 0.6f, 4.0f),
		KitCore.hit(0, "entity.wolf.step", 0.55f, 3.5f),
		KitCore.roll(3, "entity.wolf.pant", 0.85f, 3.0f, 4, 3, 0.08f),
		KitCore.hit(10, "entity.wolf.howl", 0.7f, 3.5f));
	static final KitCore.Note[] POUNCE_SPRING = KitCore.score(
		KitCore.hit(0, "entity.wolf.growl", 0.5f, 5.0f),
		KitCore.hit(0, "entity.wolf.attack", 0.6f, 4.0f),
		KitCore.hit(1, "entity.wolf.step", 0.5f, 4.0f));
	static final KitCore.Note[] POUNCE_LAND = KitCore.score(
		KitCore.hit(0, "item.mace.smash_ground", 0.6f, 4.5f),
		KitCore.hit(0, "entity.wolf.growl", 0.55f, 4.0f),
		KitCore.hit(1, "block.snow.break", 0.6f, 4.0f));
	static final KitCore.Note[] FRENZY_CALL_SCORE = KitCore.score(
		KitCore.hit(0, "entity.wolf.growl", 0.5f, 4.0f),
		KitCore.roll(0, "entity.wolf.step", 0.55f, 3.5f, 4, 2, 0.1f),
		KitCore.hit(6, "entity.wolf.attack", 0.85f, 3.5f),
		KitCore.hit(12, "entity.wolf.growl", 0.75f, 4.0f));
	static final KitCore.Note[] FRENZY_RELEASE = KitCore.score(
		KitCore.hit(0, "entity.wolf.howl", 0.55f, 4.5f),
		KitCore.hit(0, "item.goat_horn.sound.4", 0.6f, 4.0f),
		KitCore.roll(1, "entity.wolf.step", 0.55f, 4.0f, 4, 2, 0.06f),
		KitCore.hit(4, "entity.wolf.ambient", 0.8f, 4.0f));

	private final List<KitCore.Prop> pieces = new ArrayList<>();
	private final List<int[]> timedAdds = new ArrayList<>();
	private boolean enraged;
	private double spin;
	private int tick, turnT;
	private KitCore.Playing turnSound, introSound;
	private LivingEntity lastTarget;

	@Override
	public boolean neutralBrain() {
		return true;
	}

	@Override
	public double rate(int phase, float frac) {
		boolean enr = phase > 0 || frac <= 0.5f;
		return enr ? 1.35 : 1.0;
	}

	static Vec3 ground(KitHost h, Vec3 at) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(at, 1.0), 3.0, 8.0);
		return g != null ? g : at;
	}

	static List<Vec3> circlePoints(Vec3 at, double radius, int left, int total) {
		Vec3 g = KitCore.up(at, 0.12);
		int n = Math.max(12, Math.min(44, (int) (radius * 7.0)));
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

	static boolean pathClear(KitHost h, Vec3 from, Vec3 to) {
		double len = KitCore.flatDist(from, to);
		int steps = Math.max(1, (int) Math.ceil(len / 0.35));
		for (int i = 1; i < steps; i++) {
			double k = i / (double) steps;
			double x = from.x + (to.x - from.x) * k;
			double y = from.y + (to.y - from.y) * k + 0.9;
			double z = from.z + (to.z - from.z) * k;
			AABB body = new AABB(x - 0.12, y - 0.3, z - 0.12, x + 0.12, y + 0.3, z + 0.12);
			if (BossUtil.hasCollisions(h.level(), body)) return false;
		}
		return true;
	}

	static boolean watching(LivingEntity target, Vec3 from) {
		Vec3 at = target.position();
		Vec3 look = target.getViewVector(1.0f);
		double dx = from.x - at.x, dz = from.z - at.z;
		double len = Math.sqrt(dx * dx + dz * dz);
		if (len < 0.01) return true;
		return (look.x * dx + look.z * dz) / len > 0.25;
	}

	private void ensurePieces(KitHost h) {
		if (!pieces.isEmpty() || tick % 20 != 0) return;
		Vec3 eyes = h.entity().getEyePosition();
		double width = h.entity().getBbWidth(), height = h.entity().getBbHeight();
		for (int i = 0; i < 3; i++) {
			double a = i / 3.0 * KitCore.TAU;
			Vec3 at = new Vec3(eyes.x + width * 0.7 * Math.cos(a), eyes.y + height * 0.4,
				eyes.z + width * 0.7 * Math.sin(a));
			KitCore.Prop p = KitCore.spawnItem(h, "minecraft:bone", at, 0f, 0f,
				KitCore.Pose.sized(1.2f), KitCore.Style.glowing(enraged ? LOCKED_RGB : AIM_RGB).glide(3));
			if (p != null) pieces.add(p);
		}
	}

	private void placePieces(KitHost h) {
		Vec3 eyes = h.entity().getEyePosition();
		double width = h.entity().getBbWidth(), height = h.entity().getBbHeight();
		double radius = width * 0.9, lift = height * 0.6;
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(tick * 0.13 + i * 1.7) * 0.08;
			pieces.get(i).glide(h, new Vec3(eyes.x + radius * Math.cos(a), eyes.y + lift + bob,
				eyes.z + radius * Math.sin(a)), KitCore.yawOf(new double[] {Math.cos(a), Math.sin(a)}), 0f, true);
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		introSound = new KitCore.Playing(ARRIVE);
		ensurePieces(h);
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		KitCore.stage(h, new KitCore.Shockwave(g, 6.5, 12, KitCore.Look.dust(AIM_RGB, 1.4f))
			.trail(KitCore.Look.of("minecraft:poof")));
		KitCore.stage(h, new KitCore.Column(g, 8.0, 0.7, 8, 12,
			KitCore.Look.dust(AIM_RGB, 1.2f).spread(0.25, 0.4, 0.25).count(3)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(g, 0.0), 6.0, 6.0, 4, 46,
			KitCore.Look.of("minecraft:poof").count(2)));
		KitCore.blast(h, KitCore.up(g, 0.5), DEATH_BLAST);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enragedFlag, boolean attacking) {
		tick++;
		float frac = h.entity().getMaxHealth() <= 0 ? 0 : h.entity().getHealth() / h.entity().getMaxHealth();
		boolean enr = phase > 0 || frac <= 0.5f;
		if (h.enraged() != enr) h.setEnraged(enr);
		ensurePieces(h);
		spin += enr ? 0.22 : 0.11;
		if (tick % 2 == 0) placePieces(h);
		Vec3 eyes = h.entity().getEyePosition();
		if (introSound != null && !introSound.tick(h.level(), eyes)) introSound = null;
		if (turnSound != null && !turnSound.tick(h.level(), eyes)) turnSound = null;
		if (tick % 3 == 0) {
			Vec3 at = h.entity().position();
			KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.1f).spread(0.7, 0.1, 0.7).count(3),
				KitCore.up(at, 0.1), false);
			KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.4, 0.4, 0.4).count(2), eyes, false);
			if (enr) KitCore.puff(h, KitCore.Look.dust(LOCKED_RGB, 1.3f).spread(0.5, 0.6, 0.5).count(3), eyes, false);
		}
		if (!enraged && enr) {
			enraged = true;
			turnT = 28;
			turnSound = new KitCore.Playing(TURN);
			Vec3 g = ground(h, h.entity().position());
			KitCore.stage(h, new KitCore.Vortex(KitCore.up(g, 0.2), 7.0, 4.0, 24, 6, true,
				KitCore.Look.dust(LOCKED_RGB, 1.4f).count(2)));
		}
		if (turnT > 0) {
			turnT--;
			Vec3 g = ground(h, h.entity().position());
			if (turnT % 3 == 0) {
				double k = turnT / 28.0;
				KitCore.draw(h, KitCore.Look.dust(LOCKED_RGB, 1.5f),
					KitCore.ring(KitCore.up(g, 0.15), 6.5 * k + 0.6, 22, turnT * 0.2), true);
			}
			if (turnT == 14) {
				KitCore.stage(h, new KitCore.Shockwave(g, 7.0, 10, KitCore.Look.dust(LOCKED_RGB, 1.5f))
					.trail(KitCore.Look.of("minecraft:poof")));
				KitCore.blast(h, KitCore.up(g, 0.5), TURN_BLAST);
			}
		}
		for (int[] a : new ArrayList<>(timedAdds)) {
			a[1]--;
			boolean alive = a[1] > 0 && KitCore.isAlive(h, a[0]);
			if (!alive) {
				Entity e = h.level().getEntity(a[0]);
				if (e != null) {
					KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.3, 0.3, 0.3).count(6),
						KitCore.up(e.position(), 0.5), false);
					h.forgetAdd(a[0]);
				}
				timedAdds.remove(a);
			}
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
				KitCore.Debris.fling(h, "minecraft:bone_block", from,
					new Vec3(Math.cos(a) * 0.1, 0.24, Math.sin(a) * 0.1), g.y, 0.24f, h.rng());
			}
			p.remove(h);
		}
		pieces.clear();
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(g, 0.8), DEATH));
		KitCore.stage(h, new KitCore.Shockwave(g, 6.5, 12, KitCore.Look.dust(AIM_RGB, 1.4f))
			.trail(KitCore.Look.of("minecraft:poof")));
		KitCore.stage(h, new KitCore.Column(g, 10.0, 0.7, 10, 12,
			KitCore.Look.dust(AIM_RGB, 1.3f).spread(0.25, 0.4, 0.25).count(3)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(g, 0.0), 6.5, 7.0, 5, 60,
			KitCore.Look.of("minecraft:poof").count(2)));
		KitCore.blast(h, KitCore.up(g, 0.5), DEATH_BLAST);
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, pieces);
		for (int[] a : new ArrayList<>(timedAdds)) h.forgetAdd(a[0]);
		timedAdds.clear();
		KitCore.removeEffect(h.entity(), "minecraft:speed");
		turnSound = null;
		introSound = null;
		enraged = false;
		turnT = 0;
		tick = 0;
		spin = 0;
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
		boolean enr = phase > 0 || frac <= 0.5f;
		int[] idx = phase == 0 ? new int[] {0, 1, 2} : new int[] {0, 1, 2, 3, 4};
		double[] w = phase == 0 ? new double[] {1.3, 1.0, 0.9} : new double[] {1.3, 1.0, 0.9, 1.1, 1.0};
		double total = 0;
		for (double x : w) total += x;
		double roll = h.rng().unit() * total;
		int choice = idx[idx.length - 1];
		for (int i = 0; i < idx.length; i++) {
			roll -= w[i];
			if (roll < 0) { choice = idx[i]; break; }
		}
		KitAttack attack = switch (choice) {
			case 0 -> PackCircle.start(this, h, h.rng(), focus, enr);
			case 1 -> SavageBite.start(this, h, h.rng(), focus, enr);
			case 2 -> AlphaHowl.start(this, h, h.rng(), focus);
			case 3 -> Pounce.start(this, h, h.rng(), focus);
			case 4 -> Frenzy.start(this, h, h.rng(), enr);
			default -> null;
		};
		lastTarget = target;
		return attack;
	}

	static final class PackCircle implements KitAttack {
		final WolfKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		static final class Shadow {
			Vec3 from; double[] dir; double length; boolean lunges, struck;
		}
		LivingEntity focus;
		Vec3 center;
		double radius, half, range, angle, speed, damage;
		int left, total, passes, mode, tail, tick;
		final List<Shadow> shadows = new ArrayList<>();

		private PackCircle(WolfKit kit) { this.kit = kit; }

		static PackCircle start(WolfKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			if (focus == null) return null;
			Values v = h.values();
			PackCircle a = new PackCircle(kit);
			a.focus = focus;
			a.range = v.ranged("pack_circle.range", 34.0, 4.0, 64.0);
			a.center = ground(h, focus.position());
			int l = (int) Math.round(v.ranged("pack_circle.circle_seconds", 1.8, 0.5, 6.0) * 20.0);
			a.left = Math.max(12, l);
			a.total = a.left;
			a.radius = v.ranged("pack_circle.radius", 6.5, 2.5, 10.0);
			a.half = v.ranged("pack_circle.width", 1.5, 0.4, 3.0) * 0.5;
			a.damage = v.ranged("pack_circle.damage", 12.0, 0.0, 1000.0);
			a.angle = rng.unit() * KitCore.TAU;
			a.speed = enraged ? 0.085 : 0.06;
			a.passes = enraged ? 2 : 1;
			a.voices.play(h.entity().getEyePosition(), CIRCLE_CALL);
			return a;
		}

		Vec3 shadowPos(int k) {
			double a = angle + k / 3.0 * KitCore.TAU;
			return new Vec3(center.x + radius * Math.cos(a), center.y, center.z + radius * Math.sin(a));
		}

		void breakRing(KitHost h) {
			shadows.clear();
			if (focus == null || !focus.isAlive()) { mode = 2; return; }
			Vec3 preyAt = focus.position();
			if (!KitCore.hits(h, focus)) { mode = 2; tail = 4; return; }
			boolean any = false;
			for (int k = 0; k < 3; k++) {
				Vec3 from = shadowPos(k);
				boolean clear = pathClear(h, from, preyAt);
				boolean watched = watching(focus, from);
				boolean lunges = clear && !watched;
				Shadow s = new Shadow();
				s.from = from; s.lunges = lunges;
				s.dir = KitCore.flatDir(from, preyAt);
				s.length = KitCore.flatDist(from, preyAt) + half;
				shadows.add(s);
				if (lunges) any = true;
				else {
					Vec3 at = KitCore.up(from, 0.6);
					KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.3, 0.3, 0.3).count(8), at, true);
					KitCore.sound(h.level(), clear ? "entity.wolf.whine" : "block.snow.break", at, 1.8f, clear ? 1.0f : 0.7f);
				}
			}
			if (!any) voices.play(center, CIRCLE_DENY);
			left = 10;
			mode = 1;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Rng rng = h.rng();
			if (mode == 0) {
				if (focus != null && focus.isAlive()) {
					Vec3 aim = KitCore.aimAt(h, focus, range);
					if (aim != null) center = ground(h, aim);
				}
				angle += speed;
				KitCore.draw(h, KitCore.Look.dust(AIM_RGB, 1.0f),
					KitCore.ring(KitCore.up(center, 0.12), radius, 36, angle), true);
				double k = 1.0 - left / (double) Math.max(1, total);
				KitCore.draw(h, KitCore.Look.dust(AIM_RGB, 0.8f),
					KitCore.ring(KitCore.up(center, 0.12), radius * (1.0 - 0.25 * k), 24, -angle), false);
				for (int s = 0; s < 3; s++) {
					Vec3 from = shadowPos(s);
					KitCore.draw(h, KitCore.Look.dust(LOCKED_RGB, 1.4f),
						KitCore.ring(KitCore.up(from, 0.15), 0.85, 10, -angle * 2.0), true);
					if (tick % 2 == 0) {
						KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.25, 0.25, 0.25).count(2),
							KitCore.up(from, 0.6), false);
					}
				}
				left--;
				if (left <= 0 || focus == null || !focus.isAlive()) breakRing(h);
			} else if (mode == 1) {
				for (Shadow s : shadows) {
					if (s.lunges) {
						PALETTE.draw(h, lanePoints(s.from, s.dir, s.length, half), left);
					} else {
						KitCore.draw(h, KitCore.Look.dust(AIM_RGB, 1.0f),
							KitCore.ring(KitCore.up(s.from, 0.15), 0.85, 10, 0.0), false);
					}
				}
				if (left == LOCK) KitCore.sound(h.level(), "entity.wolf.howl", center, 2.8f, 1.05f);
				left--;
				if (left <= 0) {
					KitCore.Blow blow = new KitCore.Blow((float) damage, false).push(0.6, 0.25);
					for (Shadow s : shadows) {
						if (!s.lunges || s.struck) continue;
						Vec3 fromGround = ground(h, s.from);
						KitCore.lane(h, fromGround, s.dir, s.length, half, 2.6, blow);
						Vec3 tip = KitCore.ahead(KitCore.up(fromGround, 0.6), s.dir, s.length);
						KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.3, 0.3, 0.3).count(8),
							KitCore.up(fromGround, 0.6), true);
						KitCore.puff(h, KitCore.Look.dust(LOCKED_RGB, 1.5f).spread(0.3, 0.2, 0.3).count(10), tip, true);
						KitCore.blast(h, KitCore.up(fromGround, 0.4), BITE_BLAST);
						Vec3 endAt = KitCore.ahead(fromGround, s.dir, s.length);
						KitCore.stage(h, new KitCore.Shockwave(new Vec3(endAt.x, fromGround.y, endAt.z), 2.6, 6,
							KitCore.Look.of("minecraft:poof")));
						voices.play(KitCore.up(fromGround, 0.5), CIRCLE_LUNGE);
						s.struck = true;
					}
					if (passes > 1) {
						passes--;
						mode = 0; left = 24; total = 24;
						shadows.clear();
					} else { mode = 2; tail = 6; }
				}
			} else {
				tail--;
				return tail <= 0;
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class SavageBite implements KitAttack {
		final WolfKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		Vec3 apex;
		double[] dir;
		double range, half, damage;
		int left, total, bitesLeft, sweep, tail;
		boolean locked;
		final List<Integer> struck = new ArrayList<>();

		private SavageBite(WolfKit kit) { this.kit = kit; }

		static SavageBite start(WolfKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			SavageBite a = new SavageBite(kit);
			a.focus = focus;
			a.range = v.ranged("savage_bite.range", 5.25, 2.0, 9.0);
			Vec3 target = KitCore.aimAt(h, focus, a.range * 3.0);
			if (target == null) return null;
			a.apex = ground(h, h.entity().position());
			a.dir = KitCore.flatDir(a.apex, target);
			a.left = KitCore.windup(rng, 10, 5, 0.3) + LOCK;
			a.total = a.left;
			a.half = Math.toRadians(v.ranged("savage_bite.angle", 115.0, 30.0, 180.0)) * 0.5;
			a.damage = v.ranged("savage_bite.damage", 14.0, 0.0, 1000.0);
			a.bitesLeft = enraged ? 3 : 2;
			a.tail = 4;
			a.voices.play(h.entity().getEyePosition(), BITE_CALL);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			Rng rng = h.rng();
			if (sweep > 0) {
				KitCore.Blow blow = new KitCore.Blow((float) damage, false).push(0.45, 0.2);
				for (LivingEntity e : KitCore.within(h, apex, range, 3.0)) {
					if (struck.contains(e.getId())) continue;
					Vec3 at = e.position();
					double dx = at.x - apex.x, dz = at.z - apex.z;
					double d = Math.sqrt(dx * dx + dz * dz);
					boolean inArc = d < 0.7 || (dx * dir[0] + dz * dir[1]) / Math.max(0.01, d) >= Math.cos(half);
					if (d <= range && inArc && at.y >= apex.y - 1.0 && at.y <= apex.y + 3.0) {
						struck.add(e.getId());
						KitCore.land(h, e, apex, blow);
					}
				}
				double k = 1.0 - sweep / 3.0;
				double[] from = KitCore.turn(dir, -half);
				KitCore.stage(h, new KitCore.Slash(KitCore.up(apex, 0.9), range, from,
					Math.max(0.2, half * 2.0 * k), 3, KitCore.Look.dust(LOCKED_RGB, 1.5f).count(2), 2));
				sweep--;
				if (sweep == 0) {
					if (bitesLeft > 1) {
						bitesLeft--;
						struck.clear();
						left = KitCore.windup(rng, 7, 3, 0.25) + LOCK;
						total = left;
						locked = false;
						voices.play(KitCore.up(apex, 0.8), BITE_SNAP);
						Vec3 target = KitCore.aimAt(h, focus, range * 3.0);
						if (target != null) dir = KitCore.flatDir(apex, target);
					} else tail = 4;
				}
				voices.tick(h.level());
				return false;
			}
			if (left > 0) {
				apex = ground(h, h.entity().position());
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range * 3.0);
					if (target != null) dir = KitCore.flatDir(apex, target);
				}
				double close = 1.0 - left / (double) Math.max(1, total);
				Vec3 g = KitCore.up(apex, 0.12);
				List<Vec3> pts = new ArrayList<>(KitCore.wedge(g, dir, range, half * 2.0, 26));
				pts.addAll(KitCore.arc(g, range * Math.max(0.1, Math.min(1.0, close)), dir, half * 2.0, 10));
				PALETTE.draw(h, pts, left);
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "entity.wolf.growl", KitCore.up(apex, 0.8), 2.6f, 1.2f);
				}
				left--;
				if (left == 0) {
					sweep = 3;
					voices.play(KitCore.up(apex, 0.8), BITE_SNAP);
				}
			} else tail--;
			voices.tick(h.level());
			return left <= 0 && sweep <= 0 && tail <= 0;
		}
	}

	static final class AlphaHowl implements KitAttack {
		final WolfKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 center;
		double radius, damage;
		int left, total, rushLeft = 16, wolves, wolvesLow, speedTicks, mode, tail = 6;
		boolean locked;
		final List<Integer> struck = new ArrayList<>();

		private AlphaHowl(WolfKit kit) { this.kit = kit; }

		static AlphaHowl start(WolfKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			AlphaHowl a = new AlphaHowl(kit);
			a.center = ground(h, h.entity().position());
			a.left = KitCore.windup(rng, 19, 6, 0.1) + LOCK;
			a.total = a.left;
			a.radius = v.ranged("alpha_howl.radius", 8.8, 3.0, 12.0);
			a.damage = v.ranged("alpha_howl.damage", 12.0, 0.0, 1000.0);
			a.wolves = (int) v.ranged("alpha_howl.wolves", 2.0, 0.0, 5.0);
			a.wolvesLow = (int) v.ranged("alpha_howl.wolves_low", 3.0, 0.0, 5.0);
			a.speedTicks = (int) Math.round(v.ranged("alpha_howl.speed_seconds", 6.0, 0.0, 20.0) * 20.0);
			a.voices.play(h.entity().getEyePosition(), HOWL_CALL);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			Rng rng = h.rng();
			if (mode == 0) {
				center = ground(h, h.entity().position());
				double k = 1.0 - left / (double) Math.max(1, total);
				PALETTE.draw(h, KitCore.ring(KitCore.up(center, 0.12), radius, 40, left * 0.08), left);
				KitCore.draw(h, KitCore.Look.dust(AIM_RGB, 1.2f),
					KitCore.ring(KitCore.up(center, 0.12), Math.max(0.4, radius * k), 18, -left * 0.2), true);
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "entity.wolf.howl", KitCore.up(center, 1.0), 3.2f, 1.1f);
				}
				left--;
				if (left == 0) {
					mode = 1; rushLeft = 16;
					float frac = h.entity().getMaxHealth() <= 0 ? 1 : h.entity().getHealth() / h.entity().getMaxHealth();
					int count = frac <= 0.5f ? wolvesLow : wolves;
					for (int i = 0; i < count; i++) {
						double a = i / (double) Math.max(1, count) * KitCore.TAU + rng.unit();
						Vec3 flat = new Vec3(center.x + 4.0 * Math.cos(a), center.y, center.z + 4.0 * Math.sin(a));
						Vec3 spot = BossUtil.groundBelow(h.level(), new Vec3(flat.x, flat.y + 2.0, flat.z), 3.0, 6.0);
						if (spot == null) spot = flat;
						int id = h.spawnAdd("minecraft:wolf", spot);
						if (id >= 0) kit.timedAdds.add(new int[] {id, 260});
						KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.4, 0.5, 0.4).count(12),
							KitCore.up(spot, 0.6), true);
						KitCore.puff(h, KitCore.Look.dust(LOCKED_RGB, 1.4f).spread(0.3, 0.4, 0.3).count(8),
							KitCore.up(spot, 0.8), true);
					}
					KitCore.applyEffect(h.entity(), "minecraft:speed", speedTicks, 1);
					KitCore.stage(h, new KitCore.Vortex(KitCore.up(center, 0.2), radius, 3.0, 12, 6, false,
						KitCore.Look.dust(LOCKED_RGB, 1.4f).count(2)));
					voices.play(KitCore.up(center, 0.8), HOWL_RELEASE);
				}
			} else if (mode == 1) {
				double k = 1.0 - rushLeft / 16.0;
				double r = 0.8 + (radius - 0.8) * KitCore.easeOut(k);
				KitCore.draw(h, KitCore.Look.dust(LOCKED_RGB, 1.8f), KitCore.ring(KitCore.up(center, 0.14), r, 40, 0.0), true);
				KitCore.draw(h, KitCore.Look.dust(AIM_RGB, 1.2f), KitCore.ring(KitCore.up(center, 0.2), Math.max(0.2, r - 0.7), 24, 0.0), true);
				KitCore.Blow blow = new KitCore.Blow((float) damage, false).push(0.8, 0.3);
				for (LivingEntity e : KitCore.within(h, center, Math.min(r, radius), 3.0)) {
					if (struck.contains(e.getId())) continue;
					Vec3 at = e.position();
					double d = KitCore.flatDist(at, center);
					if (d <= r && d >= r - 1.0) {
						struck.add(e.getId());
						KitCore.land(h, e, center, blow);
					}
				}
				rushLeft--;
				if (rushLeft <= 0) { mode = 2; tail = 6; }
			} else {
				tail--;
				if (tail <= 0) { voices.tick(h.level()); return true; }
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			KitCore.removeEffect(h.entity(), "minecraft:speed");
		}
	}

	static final class Pounce implements KitAttack {
		final WolfKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		static final double LANE_HALF = 1.5;
		LivingEntity focus;
		Vec3 from, landing, leapFrom;
		double[] dir;
		double length, over, range, radius, laneDamage, landDamage;
		int left, total, leapLeft, tail, tick, mode;
		boolean locked;

		private Pounce(WolfKit kit) { this.kit = kit; }

		static Pounce start(WolfKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			Pounce a = new Pounce(kit);
			a.focus = focus;
			a.range = v.ranged("pounce.range", 30.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, a.range);
			if (target == null) return null;
			a.from = ground(h, h.entity().position());
			a.dir = KitCore.flatDir(a.from, target);
			a.over = v.ranged("pounce.over", 5.0, 2.0, 9.0);
			a.landing = landing(h, a.from, a.dir, target, a.over);
			a.length = KitCore.flatDist(a.from, a.landing);
			a.left = KitCore.windup(rng, 16, 6, 0.25) + LOCK;
			a.total = a.left;
			a.radius = v.ranged("pounce.radius", 3.6, 1.2, 6.0);
			a.laneDamage = v.ranged("pounce.lane_damage", 12.0, 0.0, 1000.0);
			a.landDamage = v.ranged("pounce.land_damage", 16.0, 0.0, 1000.0);
			a.leapFrom = a.from;
			a.tail = 6;
			a.voices.play(h.entity().getEyePosition(), POUNCE_CALL);
			return a;
		}

		static Vec3 landing(KitHost h, Vec3 from, double[] dir, Vec3 target, double over) {
			double d = KitCore.flatDist(from, target) + over;
			Vec3 flat = KitCore.ahead(from, dir, d);
			Vec3 g = BossUtil.groundBelow(h.level(), new Vec3(flat.x, flat.y + 2.0, flat.z), 4.0, 8.0);
			return g != null ? g : flat;
		}

		void telegraph(KitHost h, int left) {
			PALETTE.draw(h, lanePoints(from, dir, length, LANE_HALF), left);
			PALETTE.draw(h, circlePoints(landing, radius, Math.max(1, left), Math.max(1, total)), left);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (mode == 0) {
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range);
					if (target != null) {
						from = ground(h, h.entity().position());
						dir = KitCore.flatDir(from, target);
						landing = landing(h, from, dir, target, over);
						length = KitCore.flatDist(from, landing);
					}
				}
				telegraph(h, left);
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "entity.wolf.growl", KitCore.up(landing, 0.6), 2.6f, 1.15f);
				}
				left--;
				if (left == 0) {
					leapFrom = h.entity().position();
					leapLeft = 10;
					mode = 1;
					voices.play(KitCore.up(from, 0.6), POUNCE_SPRING);
				}
			} else if (mode == 1) {
				telegraph(h, 1);
				leapLeft--;
				double p = 1.0 - Math.max(0, leapLeft) / 10.0;
				Vec3 at = leapFrom.add(landing.subtract(leapFrom).scale(p));
				at = new Vec3(at.x, at.y + Math.sin(p * Math.PI) * 3.0, at.z);
				h.entity().teleportTo(at.x, at.y, at.z);
				if (tick % 2 == 0) {
					KitCore.puff(h, KitCore.Look.dust(LOCKED_RGB, 1.4f).spread(0.25, 0.2, 0.25).count(5), at, true);
				}
				if (leapLeft <= 0) {
					h.entity().teleportTo(landing.x, landing.y, landing.z);
					KitCore.lane(h, from, dir, length, LANE_HALF, 2.6,
						new KitCore.Blow((float) laneDamage, false).push(0.5, 0.2));
					KitCore.disc(h, landing, radius, 3.0,
						new KitCore.Blow((float) landDamage, false).push(0.8, 0.35), 0.6f);
					KitCore.blast(h, KitCore.up(landing, 0.6), LAND_BLAST);
					KitCore.stage(h, new KitCore.Shockwave(landing, radius + 2.0, 8, KitCore.Look.dust(LOCKED_RGB, 1.4f))
						.trail(KitCore.Look.of("minecraft:poof")));
					KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.6f).spread(0.8, 0.3, 0.8).speed(0.15).count(18),
						KitCore.up(landing, 0.4), true);
					KitCore.sound(h.level(), "item.mace.smash_ground", KitCore.up(landing, 0.3), 3.0f, 0.65f);
					voices.play(KitCore.up(landing, 0.4), POUNCE_LAND);
					mode = 2; tail = 6;
				}
			} else {
				tail--;
				if (tail <= 0) { voices.tick(h.level()); return true; }
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class Frenzy implements KitAttack {
		final WolfKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 center;
		double radius, damage;
		int left, total, buffTicks, tail = 6, mode;
		boolean locked;
		final List<Integer> buffed = new ArrayList<>();

		private Frenzy(WolfKit kit) { this.kit = kit; }

		static Frenzy start(WolfKit kit, KitHost h, Rng rng, boolean enraged) {
			if (!enraged) return null;
			Values v = h.values();
			Frenzy a = new Frenzy(kit);
			a.center = ground(h, h.entity().position());
			a.left = KitCore.windup(rng, 18, 5, 0.2) + LOCK;
			a.total = a.left;
			a.radius = v.ranged("frenzy.radius", 8.0, 2.0, 14.0);
			a.damage = v.ranged("frenzy.damage", 11.0, 0.0, 1000.0);
			a.buffTicks = (int) Math.round(v.ranged("frenzy.frenzy_seconds", 6.0, 1.0, 20.0) * 20.0);
			a.voices.play(h.entity().getEyePosition(), FRENZY_CALL_SCORE);
			return a;
		}

		void burst(KitHost h) {
			KitCore.Blow blow = new KitCore.Blow((float) damage, false).push(1.0, 0.35);
			KitCore.disc(h, center, radius, 3.5, blow, 0.65f);
			KitCore.blast(h, KitCore.up(center, 0.7), FRENZY_BLAST);
			KitCore.stage(h, new KitCore.Shockwave(KitCore.up(center, 0.08), radius + 1.4, 12, KitCore.Look.dust(LOCKED_RGB, 1.6f))
				.trail(KitCore.Look.of("minecraft:poof")));
			KitCore.stage(h, new KitCore.Vortex(KitCore.up(center, 0.2), radius * 0.7, 2.6, 18, 6, false,
				KitCore.Look.dust(LOCKED_RGB, 1.4f)));
			KitCore.puff(h, KitCore.Look.dust(LOCKED_RGB, 1.8f).spread(radius * 0.45, 0.5, radius * 0.45).speed(0.12).count(24),
				KitCore.up(center, 0.8), true);
			KitCore.sound(h.level(), "entity.wolf.howl", KitCore.up(center, 1.0), 3.2f, 0.9f);
			voices.play(KitCore.up(center, 0.8), FRENZY_RELEASE);
			KitCore.applyEffect(h.entity(), "minecraft:speed", buffTicks, 1);
			KitCore.applyEffect(h.entity(), "minecraft:strength", buffTicks, 0);
			AABB box = new AABB(center.x - 12, center.y - 4, center.z - 12, center.x + 12, center.y + 4, center.z + 12);
			for (Entity e : h.level().getEntities((Entity) null, box, e -> e instanceof LivingEntity)) {
				if (e == h.entity() || !BossUtil.kind(e).equals("minecraft:wolf")) continue;
				LivingEntity le = (LivingEntity) e;
				KitCore.applyEffect(le, "minecraft:speed", buffTicks, 1);
				KitCore.applyEffect(le, "minecraft:strength", buffTicks, 0);
				buffed.add(le.getId());
				KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.3, 0.4, 0.3).speed(0.08).count(6),
					KitCore.up(le.position(), 0.8), true);
			}
		}

		@Override
		public boolean tick(KitHost h) {
			if (mode == 0) {
				center = ground(h, h.entity().position());
				double k = 1.0 - left / (double) Math.max(1, total);
				PALETTE.draw(h, KitCore.ring(KitCore.up(center, 0.12), radius, 40, left * 0.08), left);
				KitCore.draw(h, KitCore.Look.dust(AIM_RGB, 1.2f),
					KitCore.ring(KitCore.up(center, 0.12), Math.max(0.4, radius * k), 18, -left * 0.2), true);
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "entity.wolf.howl", KitCore.up(center, 1.0), 3.2f, 1.1f);
				}
				left--;
				if (left <= 0) { burst(h); mode = 1; tail = 6; }
			} else {
				tail--;
				if (tail <= 0) { voices.tick(h.level()); return true; }
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			KitCore.removeEffect(h.entity(), "minecraft:speed");
			KitCore.removeEffect(h.entity(), "minecraft:strength");
			for (int id : buffed) {
				Entity e = h.level().getEntity(id);
				if (e instanceof LivingEntity le) {
					KitCore.removeEffect(le, "minecraft:speed");
					KitCore.removeEffect(le, "minecraft:strength");
				}
			}
			buffed.clear();
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.wolfPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.wolfRite();
	}
}
