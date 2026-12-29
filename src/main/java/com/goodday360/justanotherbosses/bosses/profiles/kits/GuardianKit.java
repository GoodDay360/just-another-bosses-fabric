package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Tide Guardian (rust/src/bosses/guardian): the Watchful Eye gate and its five moves. */
public final class GuardianKit implements Kit {
	static final int TIDE = 0x18C8E8;
	static final int CORAL = 0xFF8A5C;
	static final int GLINT = 0x8FFFF0;
	static final int LOCK = 8;
	static final KitCore.Palette PALETTE = new KitCore.Palette(KitCore.Look.dust(TIDE, 1.5f),
		KitCore.Look.dust(CORAL, 1.8f), LOCK);
	static final KitCore.Blast TIDE_BLAST = new KitCore.Blast(2.6f, "minecraft:explosion", "minecraft:entity.guardian.attack",
		new Object[] {"minecraft:splash", 3}, new Object[] {"minecraft:bubble", 2},
		new Object[] {"minecraft:large_smoke", 1});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.guardian.ambient", 0.55f, 4.5f),
		KitCore.hit(0, "block.conduit.activate", 0.55f, 3.5f),
		KitCore.roll(4, "block.bubble_column.upwards_inside", 0.6f, 3.0f, 4, 5, 0.05f),
		KitCore.hit(26, "entity.guardian.attack", 0.65f, 3.5f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.guardian.hurt", 0.5f, 5.0f),
		KitCore.roll(0, "block.conduit.activate", 0.5f, 3.5f, 5, 7, 0.09f),
		KitCore.roll(4, "block.bubble_column.whirlpool_inside", 0.55f, 3.5f, 4, 8, 0.06f),
		KitCore.hit(42, "entity.guardian.death", 0.55f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.guardian.death", 0.5f, 5.0f),
		KitCore.hit(0, "block.conduit.deactivate", 0.55f, 4.0f),
		KitCore.roll(4, "entity.guardian.ambient", 0.55f, 3.0f, 4, 6, -0.07f),
		KitCore.hit(26, "block.glass.break", 0.8f, 3.0f));

	static final KitCore.Note[] BEAM_OPEN = KitCore.score(
		KitCore.hit(0, "entity.guardian.attack", 0.55f, 4.5f),
		KitCore.hit(0, "block.conduit.activate", 0.6f, 3.0f),
		KitCore.roll(6, "entity.guardian.ambient", 0.7f, 3.0f, 3, 6, 0.06f));
	static final KitCore.Note[] BEAM_FIRE = KitCore.score(
		KitCore.hit(0, "entity.guardian.attack", 0.5f, 5.0f),
		KitCore.hit(0, "block.conduit.attack.target", 0.6f, 4.0f),
		KitCore.hit(1, "entity.generic.explode", 0.8f, 2.5f));

	static final KitCore.Note[] FLASH_OPEN = KitCore.score(
		KitCore.hit(0, "entity.guardian.ambient", 0.8f, 4.0f),
		KitCore.hit(0, "block.conduit.activate", 1.3f, 2.5f),
		KitCore.roll(4, "entity.guardian.ambient", 1.0f, 2.5f, 2, 4, 0.08f));
	static final KitCore.Note[] FLASH_FIRE = KitCore.score(
		KitCore.hit(0, "entity.guardian.hurt", 0.7f, 4.0f),
		KitCore.hit(0, "block.conduit.deactivate", 0.8f, 3.5f),
		KitCore.hit(1, "block.glass.break", 0.85f, 2.5f));

	static final KitCore.Note[] TAIL_OPEN = KitCore.score(
		KitCore.hit(0, "entity.guardian.ambient", 0.6f, 4.0f),
		KitCore.hit(0, "block.bubble_column.upwards_inside", 0.8f, 2.5f),
		KitCore.roll(4, "entity.guardian.attack", 0.9f, 2.5f, 2, 4, 0.08f));
	static final KitCore.Note[] TAIL_LASH = KitCore.score(
		KitCore.hit(0, "entity.guardian.attack", 0.55f, 4.5f),
		KitCore.hit(0, "entity.player.attack.sweep", 0.8f, 4.0f),
		KitCore.hit(1, "entity.guardian.hurt", 0.75f, 3.0f));

	static final KitCore.Note[] RING_OPEN = KitCore.score(
		KitCore.hit(0, "block.conduit.ambient", 0.6f, 3.5f),
		KitCore.hit(0, "entity.guardian.ambient", 0.6f, 3.0f),
		KitCore.roll(4, "block.bubble_column.upwards_inside", 0.6f, 3.0f, 2, 4, 0.06f));
	static final KitCore.Note[] RING_ERUPT = KitCore.score(
		KitCore.hit(0, "entity.guardian.attack", 0.6f, 4.5f),
		KitCore.hit(0, "item.mace.smash_ground", 0.7f, 3.0f),
		KitCore.hit(1, "block.stone.break", 0.65f, 3.0f));

	static final KitCore.Note[] RETREAT_OPEN = KitCore.score(
		KitCore.hit(0, "entity.guardian.ambient", 0.75f, 3.5f),
		KitCore.hit(0, "block.bubble_column.whirlpool_inside", 0.7f, 3.0f),
		KitCore.hit(2, "entity.guardian.hurt", 0.8f, 2.5f));
	static final KitCore.Note[] RETREAT_MOVE = KitCore.score(
		KitCore.hit(0, "block.bubble_column.upwards_inside", 0.7f, 3.5f),
		KitCore.hit(0, "entity.guardian.ambient", 0.6f, 3.5f));

	static final class Eye {
		boolean open;
	}

	final Eye eye = new Eye();
	private final List<KitCore.Prop> crystals = new ArrayList<>();
	private final List<KitCore.Prop> extra = new ArrayList<>();
	private KitCore.Prop eyeProp;
	private double spin;
	private int shellTick;
	private boolean hot;
	private double spread = 1.0;
	private KitCore.Playing turnSound;
	private int lastAbility = -1;
	private LivingEntity lastTarget;

	@Override
	public boolean handlesEnrage() {
		return true;
	}

	@Override
	public int enrageTicks(KitHost h) {
		return 50;
	}

	private void ensureCrystals(KitHost h) {
		if (!crystals.isEmpty() || shellTick % 10 != 0) return;
		Vec3 feet = h.entity().position();
		int glow = hot ? 0xFF8A5C : 0x33FFFF;
		for (int i = 0; i < 3; i++) {
			double a = i / 3.0 * KitCore.TAU;
			Vec3 at = new Vec3(feet.x + 1.7 * Math.cos(a), feet.y + 1.3, feet.z + 1.7 * Math.sin(a));
			KitCore.Prop p = crystal(h, at, 1.1f, glow);
			if (p != null) crystals.add(p);
		}
		spread = 1.0;
	}

	private static KitCore.Prop crystal(KitHost h, Vec3 at, float scale, int glow) {
		return KitCore.spawnItem(h, "minecraft:prismarine_crystals", at, 0f, 0f, KitCore.Pose.sized(scale),
			KitCore.Style.glowing(glow).glide(2));
	}

	private void place(KitHost h, double radius, double lift) {
		Vec3 feet = h.entity().position();
		int n = Math.max(1, crystals.size());
		for (int i = 0; i < crystals.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(shellTick * 0.16 + i) * 0.1;
			crystals.get(i).glide(h, new Vec3(feet.x + radius * Math.cos(a), feet.y + lift + bob,
				feet.z + radius * Math.sin(a)));
		}
		int m = Math.max(1, extra.size());
		for (int i = 0; i < extra.size(); i++) {
			double a = -spin * 1.35 + i / (double) m * KitCore.TAU;
			extra.get(i).glide(h, new Vec3(feet.x + radius * 1.55 * Math.cos(a), feet.y + lift * 0.8,
				feet.z + radius * 1.55 * Math.sin(a)));
		}
	}

	private void syncEye(KitHost h) {
		boolean open = eye.open;
		if (open && eyeProp == null) {
			Vec3 eyes = h.entity().getEyePosition();
			eyeProp = KitCore.spawnItem(h, "minecraft:ender_eye", eyes, 0f, 0f, KitCore.Pose.sized(1.0f),
				KitCore.Style.glowing(GLINT).glide(2));
		} else if (!open && eyeProp != null) {
			eyeProp.remove(h);
			eyeProp = null;
		}
		if (open && eyeProp != null) eyeProp.glide(h, h.entity().getEyePosition());
	}

	@Override
	public void enter(KitHost h, int phase) {
		eye.open = false;
		ensureCrystals(h);
		shellTick = 1;
		Vec3 feet = h.entity().position();
		Vec3 at = KitCore.up(feet, 0.1);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.3), ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(at, 6.0, 16, KitCore.Look.dust(TIDE, 1.7f))
			.trail(KitCore.Look.of("minecraft:bubble")));
		KitCore.stage(h, new KitCore.Column(at, 4.2, 0.7, 14, 24,
			KitCore.Look.of("minecraft:bubble").spread(0.2, 0.35, 0.2)));
		KitCore.sound(h.level(), "block.conduit.activate", KitCore.up(feet, 1.0), 3.0f, 0.7f);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		syncEye(h);
		if (enraged && !hot) {
			hot = true;
			for (KitCore.Prop p : crystals) p.remove(h);
			crystals.clear();
			shellTick = 0;
		}
		ensureCrystals(h);
		shellTick++;
		spin += hot ? 0.22 : 0.1;
		if (shellTick % 2 == 0) place(h, (enraged ? 2.1 : 1.7) * spread, 1.3);
		if (shellTick % 4 == 0) {
			Vec3 feet = h.entity().position();
			KitCore.puff(h, KitCore.Look.of("minecraft:bubble").spread(0.6, 0.4, 0.6).count(1),
				KitCore.up(feet, 1.0), false);
			if (h.rng().unit() < 0.3) {
				KitCore.puff(h, KitCore.Look.dust(TIDE, 1.1f).spread(0.5, 0.4, 0.5).count(1),
					KitCore.up(feet, 0.8), false);
			}
		}
	}

	@Override
	public void enrageTick(KitHost h, int t, int total) {
		ensureCrystals(h);
		Vec3 feet = h.entity().position();
		Vec3 at = KitCore.up(feet, 0.1);
		if (t == 0) {
			turnSound = new KitCore.Playing(TURN);
			KitCore.stage(h, new KitCore.Vortex(feet, 8.0, 5.0, 42, 6, true, KitCore.Look.of("minecraft:bubble")));
		}
		if (turnSound != null && !turnSound.tick(h.level(), KitCore.up(feet, 1.2))) turnSound = null;
		shellTick++;
		if (t < 38) spread = 1.0 + 2.2 * KitCore.easeOut(t / 28.0);
		else spread = 1.0 + 2.2 * (1.0 - KitCore.easeIn((t - 38) / 6.0));
		if (t % 2 == 0) place(h, 1.7 * spread, 1.3 + 0.4 * (spread - 1.0));
		if (t == 38 && extra.isEmpty()) {
			hot = true;
			for (int i = 0; i < 3; i++) {
				double a = i / 3.0 * KitCore.TAU;
				Vec3 spot = new Vec3(feet.x + 2.8 * Math.cos(a), feet.y + 1.0, feet.z + 2.8 * Math.sin(a));
				KitCore.Prop p = crystal(h, spot, 0.85f, 0xFF8A5C);
				if (p != null) extra.add(p);
			}
		}
		if (t == 42) {
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", GLINT), KitCore.up(feet, 1.4), true);
			KitCore.blast(h, KitCore.up(feet, 1.0), new KitCore.Blast(5.5f, "minecraft:explosion_emitter",
				"minecraft:entity.guardian.attack", new Object[] {"minecraft:splash", 3},
				new Object[] {"minecraft:bubble", 2}, new Object[] {"minecraft:large_smoke", 1}));
			KitCore.stage(h, new KitCore.Shockwave(at, 12.0, 16, KitCore.Look.dust(TIDE, 1.8f))
				.trail(KitCore.Look.of("minecraft:bubble")));
			KitCore.stage(h, new KitCore.Column(at, 9.0, 0.8, 6, 14,
				KitCore.Look.of("minecraft:bubble").spread(0.2, 0.4, 0.2)));
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 feet = h.entity().position();
		Vec3 at = KitCore.up(feet, 0.1);
		KitCore.Prop.removeAll(h, crystals);
		KitCore.Prop.removeAll(h, extra);
		if (eyeProp != null) {
			eyeProp.remove(h);
			eyeProp = null;
		}
		eye.open = false;
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.4), DEATH));
		KitCore.stage(h, new KitCore.Column(at, 8.0, 0.7, 18, 34,
			KitCore.Look.of("minecraft:bubble").spread(0.2, 0.4, 0.2)));
		KitCore.stage(h, new KitCore.Shockwave(at, last ? 11.0 : 5.0, 18, KitCore.Look.dust(TIDE, 1.8f))
			.trail(KitCore.Look.of("minecraft:splash")));
		KitCore.blast(h, KitCore.up(feet, 1.2), new KitCore.Blast(last ? 5.0f : 2.5f, "minecraft:explosion",
			"minecraft:entity.guardian.death", new Object[] {"minecraft:splash", 3},
			new Object[] {"minecraft:bubble", 3}, new Object[] {"minecraft:large_smoke", 1}));
		if (last) KitCore.Debris.burst(h, "minecraft:prismarine_bricks", at, 6, 0.5, 0.22f, h.rng());
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, crystals);
		KitCore.Prop.removeAll(h, extra);
		if (eyeProp != null) {
			eyeProp.remove(h);
			eyeProp = null;
		}
		eye.open = false;
	}

	@Override
	public boolean shields(KitHost h) {
		return !eye.open;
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
			pool.add(3);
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
		double k = KitCore.scaleFor(h, "guardian", "phase_1", 3.6) / 3.6;
		boolean enraged = h.enraged();
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		KitAttack attack = switch (index) {
			case 0 -> WatchfulBeam.start(h, h.rng(), focus, enraged, k, eye);
			case 1 -> BlindingFlash.start(h, h.rng(), focus, enraged, k, eye);
			case 2 -> TailSweep.start(h, h.rng(), focus, enraged, k, eye);
			case 3 -> SpikeRing.start(h, h.rng(), focus, enraged, k, eye);
			case 4 -> Retreat.start(h, h.rng(), focus, enraged, k, eye);
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastAbility = index;
		return attack;
	}

	static void glint(KitHost h, double k, int tick) {
		Vec3 eyes = h.entity().getEyePosition();
		List<Vec3> ring = KitCore.ring(eyes, 0.8 * k, 10, tick * 0.25);
		KitCore.draw(h, KitCore.Look.dust(GLINT, 1.6f), ring, true);
		KitCore.puff(h, KitCore.Look.tinted("minecraft:glow", GLINT).spread(0.3 * k, 0.3 * k, 0.3 * k).count(2),
			eyes, true);
	}

	// ---- Watchful Beam ----
	static final class WatchfulBeam implements KitAttack {
		record Settings(double range, double length, double half, float damage, float edge, int window, int recoil) {
		}

		Settings s;
		double k;
		LivingEntity focus;
		Eye eye;
		int tick;
		int phase; // 0 charge,1 recoil,2 done
		int left, total;
		double[] dir;
		boolean warned;
		int recoilLeft;
		final KitCore.Voices voices = new KitCore.Voices();

		static WatchfulBeam start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k, Eye eye) {
			com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values v = h.values();
			int window = (int) Math.round(v.ranged("watchful_beam.window_seconds", 1.2, 0.1, 20.0) * 20.0);
			if (enraged) window = (int) Math.round(window * 0.84);
			WatchfulBeam a = new WatchfulBeam();
			a.s = new Settings(v.ranged("watchful_beam.range", 40.0, 8.0, 64.0),
				v.ranged("watchful_beam.length", 16.5, 4.0, 30.0),
				Math.toRadians(v.ranged("watchful_beam.half_angle_degrees", 64.0, 15.0, 120.0)),
				(float) v.ranged("watchful_beam.damage", 12.0, 0.0, 1000.0),
				(float) v.ranged("watchful_beam.edge_share", 0.6, 0.0, 1.0), window,
				(int) Math.round(v.ranged("watchful_beam.recoil_seconds", 1.1, 0.1, 20.0) * 20.0));
			Vec3 target0 = KitCore.aimAt(h, focus, a.s.range * 1.5);
			if (target0 == null) return null;
			Vec3 target = KitCore.landing(h, target0);
			Vec3 from = h.entity().position();
			a.dir = KitCore.flatDir(from, target);
			a.total = Math.max(KitCore.windup(rng, Math.max(a.s.window - 6, LOCK + 6), 8, 0.25), LOCK + 5);
			a.left = a.total;
			eye.open = true;
			a.k = k;
			a.focus = focus;
			a.eye = eye;
			a.voices.play(h.entity().getEyePosition(), BEAM_OPEN);
			return a;
		}

		List<Vec3> wedge(Vec3 apex, double[] dir, int left, int total) {
			double len = s.length * k;
			double half = s.half;
			Vec3 ground = KitCore.up(apex, 0.12);
			List<Vec3> points = new ArrayList<>();
			for (double[] d : new double[][] {KitCore.turn(dir, half), KitCore.turn(dir, -half)}) {
				points.addAll(KitCore.line(ground, KitCore.ahead(ground, d, len), 10));
			}
			for (double frac : new double[] {0.5, 0.75, 1.0}) {
				double r = len * frac;
				for (int j = 0; j < 9; j++) {
					double a = -half + 2.0 * half * j / 8.0;
					points.add(KitCore.ahead(ground, KitCore.turn(dir, a), r));
				}
			}
			double grow = Math.max(0.05, Math.min(1.0, 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total)));
			for (int j = 0; j < 9; j++) {
				double a = -half + 2.0 * half * j / 8.0;
				points.add(KitCore.ahead(ground, KitCore.turn(dir, a), len * 0.25 + len * 0.75 * grow));
			}
			return points;
		}

		void fire(KitHost h, double[] dir) {
			Vec3 apex = h.entity().position();
			double len = s.length * k;
			double half = s.half;
			double cosHalf = Math.cos(half);
			for (Player p : h.cx().fighters(64.0)) {
				Vec3 at = p.position();
				double dx = at.x - apex.x, dz = at.z - apex.z;
				double d = Math.sqrt(dx * dx + dz * dz);
				if (d > len || d < 0.15) continue;
				if ((dx / d) * dir[0] + (dz / d) * dir[1] < cosHalf) continue;
				if (at.y < apex.y - 2.5 * k || at.y > apex.y + 4.0 * k) continue;
				float fall = (float) (1.0 - (1.0 - s.edge) * (d / len));
				KitCore.Blow blow = new KitCore.Blow(s.damage * fall, true).push(0.6, 0.4);
				KitCore.land(h, p, apex, blow);
			}
			Vec3 ground = KitCore.up(apex, 0.9 * k);
			List<Vec3> points = new ArrayList<>();
			for (int j = 0; j < 7; j++) {
				double a = -half + 2.0 * half * j / 6.0;
				double[] d = KitCore.turn(dir, a);
				points.addAll(KitCore.line(ground, KitCore.ahead(ground, d, len), 8));
			}
			KitCore.draw(h, KitCore.Look.dust(GLINT, 1.8f), points, true);
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", GLINT), ground, true);
			Vec3 mid = KitCore.ahead(KitCore.up(apex, 0.3), dir, len * 0.55);
			KitCore.blast(h, mid, TIDE_BLAST);
			KitCore.stage(h, new KitCore.Shockwave(mid, 4.0 * k, 9, KitCore.Look.dust(TIDE, 1.7f))
				.trail(KitCore.Look.of("minecraft:bubble")));
			voices.play(ground, BEAM_FIRE);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (phase == 0) {
				Vec3 apex = h.entity().position();
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, s.range * 1.5);
					if (target != null) dir = KitCore.flatDir(apex, KitCore.landing(h, target));
				}
				PALETTE.draw(h, wedge(apex, dir, left, total), left);
				if (tick % 2 == 0) glint(h, k, tick);
				if (!warned && left <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "entity.guardian.attack", KitCore.up(apex, 0.8), 1.9f, 1.4f);
				}
				if (left <= 1) {
					fire(h, dir);
					recoilLeft = s.recoil;
					phase = 1;
				} else {
					left--;
				}
			} else if (phase == 1) {
				glint(h, k, tick);
				KitCore.puff(h, KitCore.Look.of("minecraft:bubble").spread(0.4 * k, 0.3 * k, 0.4 * k).count(2),
					h.entity().getEyePosition(), false);
				if (recoilLeft <= 1) phase = 2;
				else recoilLeft--;
			}
			voices.tick(h.level());
			return phase == 2;
		}

		@Override
		public void cleanUp(KitHost h) {
			eye.open = false;
		}
	}

	// ---- Blinding Flash ----
	static final class BlindingFlash implements KitAttack {
		record Settings(double range, double length, double half, float damage, float edge, int window, int blind,
			int after) {
		}

		Settings s;
		double k;
		LivingEntity focus;
		Eye eye;
		int tick;
		int phase; // 0 charge,1 after,2 done
		int left, total;
		double[] dir;
		boolean warned;
		int afterLeft;
		final KitCore.Voices voices = new KitCore.Voices();

		static BlindingFlash start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k, Eye eye) {
			com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values v = h.values();
			int window = (int) Math.round(v.ranged("blinding_flash.window_seconds", 0.65, 0.05, 20.0) * 20.0);
			if (enraged) window = (int) Math.round(window * 0.84);
			BlindingFlash a = new BlindingFlash();
			a.s = new Settings(v.ranged("blinding_flash.range", 40.0, 8.0, 64.0),
				v.ranged("blinding_flash.length", 9.5, 2.0, 20.0),
				Math.toRadians(v.ranged("blinding_flash.half_angle_degrees", 48.0, 10.0, 100.0)),
				(float) v.ranged("blinding_flash.damage", 9.0, 0.0, 1000.0),
				(float) v.ranged("blinding_flash.edge_share", 0.7, 0.0, 1.0), window,
				(int) Math.round(v.ranged("blinding_flash.blind_seconds", 3.0, 0.05, 20.0) * 20.0),
				(int) Math.round(v.ranged("blinding_flash.after_seconds", 0.4, 0.05, 20.0) * 20.0));
			Vec3 target0 = KitCore.aimAt(h, focus, a.s.range * 1.5);
			if (target0 == null) return null;
			Vec3 target = KitCore.landing(h, target0);
			Vec3 from = h.entity().position();
			a.dir = KitCore.flatDir(from, target);
			a.total = Math.max(KitCore.windup(rng, Math.max(a.s.window - 4, LOCK + 4), 6, 0.25), LOCK + 4);
			a.left = a.total;
			eye.open = true;
			a.k = k;
			a.focus = focus;
			a.eye = eye;
			a.voices.play(h.entity().getEyePosition(), FLASH_OPEN);
			return a;
		}

		List<Vec3> cone(Vec3 apex, double[] dir, int left, int total) {
			double len = s.length * k;
			double half = s.half;
			Vec3 ground = KitCore.up(apex, 0.12);
			List<Vec3> points = new ArrayList<>();
			for (double[] d : new double[][] {KitCore.turn(dir, half), KitCore.turn(dir, -half)}) {
				points.addAll(KitCore.line(ground, KitCore.ahead(ground, d, len), 7));
			}
			for (double frac : new double[] {0.5, 1.0}) {
				double r = len * frac;
				for (int j = 0; j < 7; j++) {
					double a = -half + 2.0 * half * j / 6.0;
					points.add(KitCore.ahead(ground, KitCore.turn(dir, a), r));
				}
			}
			double grow = Math.max(0.05, Math.min(1.0, 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total)));
			for (int j = 0; j < 7; j++) {
				double a = -half + 2.0 * half * j / 6.0;
				points.add(KitCore.ahead(ground, KitCore.turn(dir, a), len * 0.2 + len * 0.8 * grow));
			}
			return points;
		}

		void flash(KitHost h, double[] dir) {
			Vec3 apex = h.entity().position();
			double len = s.length * k;
			double half = s.half;
			double cosHalf = Math.cos(half);
			List<LivingEntity> struck = new ArrayList<>();
			for (Player p : h.cx().fighters(64.0)) {
				Vec3 at = p.position();
				double dx = at.x - apex.x, dz = at.z - apex.z;
				double d = Math.sqrt(dx * dx + dz * dz);
				if (d > len || d < 0.15) continue;
				if ((dx / d) * dir[0] + (dz / d) * dir[1] < cosHalf) continue;
				if (at.y < apex.y - 2.5 * k || at.y > apex.y + 4.0 * k) continue;
				float fall = (float) (1.0 - (1.0 - s.edge) * (d / len));
				KitCore.Blow blow = new KitCore.Blow(s.damage * fall, true).push(0.3, 0.3);
				if (KitCore.land(h, p, apex, blow)) struck.add(p);
			}
			for (LivingEntity e : struck) KitCore.applyEffect(e, "minecraft:blindness", s.blind, 0);
			Vec3 eyes = h.entity().getEyePosition();
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", GLINT), eyes, true);
			List<Vec3> rays = new ArrayList<>();
			for (int j = 0; j < 5; j++) {
				double a = -half + 2.0 * half * j / 4.0;
				rays.add(KitCore.ahead(KitCore.up(apex, 0.7 * k), KitCore.turn(dir, a), len));
			}
			KitCore.draw(h, KitCore.Look.dust(GLINT, 1.8f), rays, true);
			KitCore.draw(h, KitCore.Look.of("minecraft:glow").spread(0.25, 0.25, 0.25).count(2), rays, true);
			voices.play(eyes, FLASH_FIRE);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (phase == 0) {
				Vec3 apex = h.entity().position();
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, s.range * 1.5);
					if (target != null) dir = KitCore.flatDir(apex, KitCore.landing(h, target));
				}
				PALETTE.draw(h, cone(apex, dir, left, total), left);
				if (tick % 2 == 0) glint(h, k, tick);
				if (!warned && left <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "entity.guardian.ambient", KitCore.up(apex, 0.8), 1.8f, 1.5f);
				}
				if (left <= 1) {
					flash(h, dir);
					afterLeft = s.after;
					phase = 1;
				} else {
					left--;
				}
			} else if (phase == 1) {
				glint(h, k, tick);
				if (afterLeft <= 1) phase = 2;
				else afterLeft--;
			}
			voices.tick(h.level());
			return phase == 2;
		}

		@Override
		public void cleanUp(KitHost h) {
			eye.open = false;
		}
	}

	// ---- Tail Sweep ----
	static final class TailSweep implements KitAttack {
		record Settings(double range, double inner, double outer, double arc, float damage, int windup, int open) {
		}

		Settings s;
		double k;
		LivingEntity focus;
		Eye eye;
		Vec3 center;
		int tick;
		int phase; // 0 aim,1 open,2 done
		int left, total;
		double[] dir;
		boolean warned;
		int openLeft;
		final KitCore.Voices voices = new KitCore.Voices();

		static TailSweep start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k, Eye eye) {
			com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values v = h.values();
			int windup = (int) Math.round(v.ranged("tail_sweep.windup_seconds", 0.95, 0.05, 20.0) * 20.0);
			if (enraged) windup = (int) Math.round(windup * 0.84);
			TailSweep a = new TailSweep();
			a.s = new Settings(v.ranged("tail_sweep.range", 40.0, 8.0, 64.0),
				v.ranged("tail_sweep.inner", 3.0, 1.0, 10.0),
				v.ranged("tail_sweep.outer", 5.8, 1.5, 12.0),
				Math.toRadians(v.ranged("tail_sweep.arc_degrees", 220.0, 40.0, 360.0)),
				(float) v.ranged("tail_sweep.damage", 12.0, 0.0, 1000.0), windup,
				(int) Math.round(v.ranged("tail_sweep.open_seconds", 0.7, 0.05, 20.0) * 20.0));
			Vec3 target0 = KitCore.aimAt(h, focus, a.s.range * 1.5);
			if (target0 == null) return null;
			Vec3 target = KitCore.landing(h, target0);
			a.center = KitCore.aimGround(h, h.entity().position());
			a.dir = KitCore.flatDir(a.center, target);
			a.total = Math.max(KitCore.windup(rng, Math.max(a.s.windup - 6, LOCK + 4), 8, 0.25), LOCK + 4);
			a.left = a.total;
			eye.open = false;
			a.k = k;
			a.focus = focus;
			a.eye = eye;
			a.voices.play(h.entity().getEyePosition(), TAIL_OPEN);
			return a;
		}

		double half() {
			return s.arc * 0.5;
		}

		List<Vec3> arcPoints(double[] dir) {
			double inner = s.inner * k, outer = s.outer * k, half = half();
			Vec3 ground = KitCore.up(center, 0.12);
			List<Vec3> points = new ArrayList<>(KitCore.arc(ground, inner, dir, s.arc, 13));
			points.addAll(KitCore.arc(ground, outer, dir, s.arc, 14));
			for (double side : new double[] {half, -half}) {
				double[] d = KitCore.turn(dir, side);
				points.addAll(KitCore.line(KitCore.ahead(ground, d, inner), KitCore.ahead(ground, d, outer), 3));
			}
			return points;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (phase == 0) {
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, s.range * 1.5);
					if (target != null) dir = KitCore.flatDir(center, KitCore.landing(h, target));
				}
				PALETTE.draw(h, arcPoints(dir), left);
				if (!warned && left <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "entity.guardian.attack", KitCore.up(center, 0.8), 1.8f, 1.4f);
				}
				if (left <= 1) {
					double inner = s.inner * k, outer = s.outer * k, half = half();
					double cosHalf = Math.cos(half);
					KitCore.Blow blow = new KitCore.Blow(s.damage, false).push(1.2, 0.5);
					for (LivingEntity e : KitCore.within(h, center, outer, 4.5 * k)) {
						Vec3 at = e.position();
						double d = KitCore.flatDist(at, center);
						if (d < inner || d > outer) continue;
						double[] bearing = KitCore.flatDir(center, at);
						if (bearing[0] * dir[0] + bearing[1] * dir[1] < cosHalf) continue;
						KitCore.land(h, e, center, blow);
					}
					double midR = (inner + outer) * 0.5;
					KitCore.stage(h, new KitCore.Slash(KitCore.up(center, 0.35), midR, KitCore.turn(dir, -half),
						s.arc, 6, KitCore.Look.dust(CORAL, 1.8f), 3));
					List<Vec3> puffs = new ArrayList<>();
					for (int j = 0; j < 12; j++) {
						double me = (j / 11.0 - 0.5) * s.arc;
						puffs.add(KitCore.up(KitCore.ahead(center, KitCore.turn(dir, me), midR), 0.4));
					}
					KitCore.draw(h, KitCore.Look.of("minecraft:splash").spread(0.2, 0.2, 0.2).count(2), puffs, true);
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", CORAL), KitCore.up(center, 0.9), true);
					voices.play(KitCore.up(center, 0.7), TAIL_LASH);
					eye.open = true;
					openLeft = s.open;
					phase = 1;
				} else {
					left--;
				}
			} else if (phase == 1) {
				glint(h, k, tick);
				if (openLeft <= 1) phase = 2;
				else openLeft--;
			}
			voices.tick(h.level());
			return phase == 2;
		}

		@Override
		public void cleanUp(KitHost h) {
			eye.open = false;
		}
	}

	// ---- Spike Ring ----
	static final class SpikeRing implements KitAttack {
		record Settings(double inner, double outer, float damage, int windup, int open) {
		}

		Settings s;
		double k;
		Eye eye;
		Vec3 center;
		int tick;
		int phase; // 0 aim,1 peek,2 done
		int left, total;
		boolean warned;
		int peekLeft;
		final KitCore.Voices voices = new KitCore.Voices();

		static SpikeRing start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k, Eye eye) {
			com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values v = h.values();
			int windup = (int) Math.round(v.ranged("spike_ring.windup_seconds", 1.0, 0.05, 20.0) * 20.0);
			if (enraged) windup = (int) Math.round(windup * 0.84);
			SpikeRing a = new SpikeRing();
			a.s = new Settings(v.ranged("spike_ring.inner", 3.0, 1.0, 10.0),
				v.ranged("spike_ring.outer", 5.2, 1.5, 12.0),
				(float) v.ranged("spike_ring.damage", 11.5, 0.0, 1000.0), windup,
				(int) Math.round(v.ranged("spike_ring.open_seconds", 0.7, 0.05, 20.0) * 20.0));
			a.center = KitCore.aimGround(h, h.entity().position());
			a.total = Math.max(KitCore.windup(rng, Math.max(a.s.windup - 6, LOCK + 4), 8, 0.25), LOCK + 4);
			a.left = a.total;
			eye.open = false;
			a.k = k;
			a.eye = eye;
			a.voices.play(h.entity().getEyePosition(), RING_OPEN);
			return a;
		}

		List<Vec3> rings(int left, int total) {
			double inner = s.inner * k, outer = s.outer * k;
			double grow = Math.max(0.05, Math.min(1.0, 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total)));
			double mid = inner + (outer - inner) * grow;
			Vec3 ground = KitCore.up(center, 0.12);
			List<Vec3> points = new ArrayList<>(KitCore.ring(ground, outer, 28, 0.0));
			points.addAll(KitCore.ring(ground, inner, 22, 0.0));
			points.addAll(KitCore.ring(ground, mid, 18, left * 0.12));
			return points;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (phase == 0) {
				PALETTE.draw(h, rings(left, total), left);
				if (!warned && left <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "entity.guardian.ambient", KitCore.up(center, 0.8), 1.8f, 1.4f);
				}
				if (left <= 1) {
					double inner = s.inner * k, outer = s.outer * k;
					KitCore.Blow blow = new KitCore.Blow(s.damage, false).push(0.5, 0.55);
					KitCore.band(h, center, inner, outer, 4.0 * k, blow);
					double mid = (inner + outer) * 0.5;
					List<Vec3> spikes = new ArrayList<>();
					for (int j = 0; j < 12; j++) {
						double a = j / 12.0 * KitCore.TAU + left * 0.1;
						spikes.add(new Vec3(center.x + mid * Math.cos(a), center.y, center.z + mid * Math.sin(a)));
					}
					KitCore.Spikes.erupt(h, "minecraft:prismarine_bricks", spikes, (float) (2.6 * k), (float) (1.0 * k),
						3, 10, 10, h.rng());
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", CORAL), KitCore.up(center, 0.8), true);
					KitCore.stage(h, new KitCore.Shockwave(KitCore.up(center, 0.08), outer + 1.6, 9,
						KitCore.Look.dust(TIDE, 1.7f)).trail(KitCore.Look.of("minecraft:bubble")));
					KitCore.draw(h, KitCore.Look.of("minecraft:splash").spread(0.2, 0.25, 0.2).count(2),
						KitCore.ring(KitCore.up(center, 0.3), mid, 16, 0.0), true);
					voices.play(KitCore.up(center, 0.7), RING_ERUPT);
					eye.open = true;
					peekLeft = s.open;
					phase = 1;
				} else {
					left--;
				}
			} else if (phase == 1) {
				glint(h, k, tick);
				if (peekLeft <= 1) phase = 2;
				else peekLeft--;
			}
			voices.tick(h.level());
			return phase == 2;
		}

		@Override
		public void cleanUp(KitHost h) {
			eye.open = false;
		}
	}

	// ---- Retreat ----
	static final class Retreat implements KitAttack {
		record Settings(double range, double distance, int ticks) {
		}

		Settings s;
		double k;
		Eye eye;
		Vec3 dest;
		int tick;
		int left;
		boolean moved;
		boolean done;
		final KitCore.Voices voices = new KitCore.Voices();

		static Retreat start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k, Eye eye) {
			com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values v = h.values();
			Retreat a = new Retreat();
			a.s = new Settings(v.ranged("retreat.range", 40.0, 8.0, 64.0),
				v.ranged("retreat.distance", 8.0, 2.0, 24.0),
				Math.max(6, (int) Math.round(v.ranged("retreat.seconds", 0.65, 0.1, 5.0) * 20.0)));
			Vec3 target0 = KitCore.aimAt(h, focus, a.s.range * 1.5);
			if (target0 == null) return null;
			Vec3 target = KitCore.landing(h, target0);
			Vec3 from = h.entity().position();
			double[] away = KitCore.flatDir(target, from);
			Vec3 raw = KitCore.ahead(from, away, a.s.distance * k);
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(raw, 2.0), 3.0, 10.0);
			a.dest = g != null ? g : new Vec3(raw.x, from.y, raw.z);
			eye.open = false;
			a.k = k;
			a.eye = eye;
			a.voices.play(h.entity().getEyePosition(), RETREAT_OPEN);
			KitCore.puff(h, KitCore.Look.of("minecraft:bubble").spread(0.5 * k, 0.5 * k, 0.5 * k).speed(0.06).count(14),
				from, true);
			a.left = a.s.ticks;
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (!moved && left * 2 <= s.ticks) {
				moved = true;
				Vec3 from = h.entity().position();
				KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.6 * k, 0.5 * k, 0.6 * k)
					.speed(0.05).count(16), KitCore.up(from, 0.9 * k), true);
				KitCore.puff(h, KitCore.Look.of("minecraft:splash").spread(0.6 * k, 0.4 * k, 0.6 * k).count(14),
					KitCore.up(from, 0.6 * k), true);
				h.entity().teleportTo(dest.x, dest.y + 0.05, dest.z);
				KitCore.puff(h, KitCore.Look.of("minecraft:bubble").spread(0.7 * k, 0.6 * k, 0.7 * k)
					.speed(0.06).count(18), KitCore.up(dest, 0.8 * k), true);
				KitCore.stage(h, new KitCore.Shockwave(KitCore.up(dest, 0.08), 3.4 * k, 8, KitCore.Look.dust(TIDE, 1.6f))
					.trail(KitCore.Look.of("minecraft:bubble")));
				voices.play(KitCore.up(dest, 0.7), RETREAT_MOVE);
			}
			if (left <= 1) done = true;
			else left--;
			voices.tick(h.level());
			return done;
		}

		@Override
		public void cleanUp(KitHost h) {
			eye.open = false;
		}
	}

	@Override
	public com.goodday360.justanotherbosses.core.Phases.Prelude prelude(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at) {
		return KitRites.guardianPrelude();
	}

	@Override
	public KitRite riteShow(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at) {
		return KitRites.guardianRite();
	}

}
