package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Cine;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import com.goodday360.justanotherbosses.core.Strikes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Cinder Blaze (rust/src/bosses/blaze): crown presence, four fire moves, prelude and rite. */
public final class BlazeKit implements Kit {
	static final int EMBER = 0xFF6A1A;
	static final int WHITE_HOT = 0xFFF2B0;
	static final int LOCK = 8;
	static final KitCore.Look AIM = KitCore.Look.dust(EMBER, 1.4f);
	static final KitCore.Look LOCKED = KitCore.Look.dust(WHITE_HOT, 1.7f);
	static final KitCore.Look FLAME = KitCore.Look.of("minecraft:flame");
	static final KitCore.Blast FIRE_BLAST = new KitCore.Blast(2.5f, "minecraft:explosion", "minecraft:entity.generic.explode",
		new Object[] {"minecraft:flame", 3}, new Object[] {"minecraft:lava", 1}, new Object[] {"minecraft:large_smoke", 1});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.blaze.ambient", 0.5f, 4.0f),
		KitCore.hit(0, "item.firecharge.use", 0.5f, 3.0f),
		KitCore.roll(2, "block.fire.ambient", 0.5f, 2.0f, 4, 3, 0.1f),
		KitCore.hit(6, "item.goat_horn.sound.1", 0.55f, 3.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.blaze.hurt", 0.5f, 4.0f),
		KitCore.roll(0, "block.respawn_anchor.charge", 0.5f, 3.0f, 5, 8, 0.12f),
		KitCore.roll(4, "block.fire.ambient", 0.5f, 3.0f, 10, 4, 0.05f),
		KitCore.hit(44, "item.goat_horn.sound.7", 0.5f, 4.0f),
		KitCore.hit(46, "entity.blaze.shoot", 0.5f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.blaze.death", 0.5f, 4.0f),
		KitCore.hit(0, "block.fire.extinguish", 0.5f, 4.0f),
		KitCore.roll(4, "block.lava.extinguish", 0.6f, 2.0f, 5, 6, -0.02f),
		KitCore.hit(18, "block.respawn_anchor.deplete", 0.5f, 3.0f));

	static final KitCore.Note[] ROD_THROW = KitCore.score(
		KitCore.hit(0, "entity.blaze.ambient", 0.6f, 3.0f),
		KitCore.hit(0, "block.chain.break", 0.5f, 2.0f),
		KitCore.roll(4, "block.fire.ambient", 0.6f, 2.0f, 3, 4, 0.15f));
	static final KitCore.Note[] ROD_LAUNCH = KitCore.score(
		KitCore.hit(0, "item.trident.throw", 0.6f, 3.0f), KitCore.hit(0, "entity.blaze.shoot", 0.7f, 2.0f));
	static final KitCore.Note[] ROD_STRIKE = KitCore.score(
		KitCore.hit(0, "item.trident.hit_ground", 0.5f, 3.0f),
		KitCore.hit(0, "block.anvil.land", 0.5f, 1.5f),
		KitCore.hit(1, "block.basalt.break", 0.5f, 2.0f));
	static final KitCore.Note[] ROD_BURST = KitCore.score(
		KitCore.hit(0, "item.firecharge.use", 0.5f, 3.0f),
		KitCore.hit(0, "entity.blaze.shoot", 0.5f, 3.0f),
		KitCore.hit(2, "block.fire.ambient", 0.5f, 3.0f));

	static final KitCore.Note[] LATTICE_CALL = KitCore.score(
		KitCore.hit(0, "entity.blaze.burn", 0.5f, 4.0f),
		KitCore.roll(0, "block.respawn_anchor.charge", 0.5f, 2.5f, 3, 7, 0.15f),
		KitCore.hit(4, "item.goat_horn.sound.2", 0.6f, 2.5f));
	static final KitCore.Note[] LATTICE_ERUPT = KitCore.score(
		KitCore.hit(0, "item.firecharge.use", 0.5f, 4.0f),
		KitCore.hit(0, "entity.blaze.shoot", 0.5f, 3.0f),
		KitCore.roll(2, "block.fire.ambient", 0.5f, 3.0f, 4, 2, 0.1f),
		KitCore.hit(3, "entity.generic.explode", 0.6f, 2.0f));

	static final KitCore.Note[] STEP_VANISH = KitCore.score(
		KitCore.hit(0, "block.fire.extinguish", 0.5f, 4.0f),
		KitCore.hit(0, "entity.blaze.hurt", 0.5f, 2.0f),
		KitCore.roll(3, "block.lava.pop", 0.5f, 2.0f, 4, 4, 0.1f));
	static final KitCore.Note[] STEP_KINDLE = KitCore.score(
		KitCore.roll(0, "block.fire.ambient", 0.6f, 3.0f, 5, 3, 0.12f),
		KitCore.hit(6, "block.respawn_anchor.charge", 0.7f, 2.0f));
	static final KitCore.Note[] STEP_BURST = KitCore.score(
		KitCore.hit(0, "entity.blaze.shoot", 0.5f, 4.0f),
		KitCore.hit(0, "item.firecharge.use", 0.5f, 3.0f),
		KitCore.hit(1, "block.basalt.break", 0.5f, 3.0f),
		KitCore.hit(2, "entity.blaze.ambient", 0.5f, 3.0f));

	static final KitCore.Note[] SUN_GATHER = KitCore.score(
		KitCore.hit(0, "entity.blaze.ambient", 0.5f, 4.0f),
		KitCore.hit(0, "item.goat_horn.sound.3", 0.5f, 4.0f),
		KitCore.roll(4, "block.fire.ambient", 0.5f, 3.0f, 12, 4, 0.05f),
		KitCore.roll(10, "block.respawn_anchor.charge", 0.5f, 3.0f, 5, 9, 0.14f),
		KitCore.roll(30, "block.beacon.ambient", 0.6f, 3.0f, 4, 6, 0.2f));
	static final KitCore.Note[] SUN_IMPACT = KitCore.score(
		KitCore.hit(0, "entity.generic.explode", 0.5f, 5.0f),
		KitCore.hit(0, "item.mace.smash_ground_heavy", 0.5f, 4.0f),
		KitCore.hit(1, "entity.lightning_bolt.thunder", 0.6f, 2.0f),
		KitCore.hit(3, "entity.blaze.death", 0.5f, 2.0f),
		KitCore.roll(6, "block.lava.extinguish", 0.6f, 2.5f, 4, 5, -0.03f));

	private final List<KitCore.Prop> crown = new ArrayList<>();
	private double spin;
	private boolean hot;
	private int crownTick;
	private double spread = 1.0;
	private KitCore.Playing turnSound;
	private boolean started;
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

	private double sizeOf(KitHost h, int phase) {
		return KitCore.scaleFor(h, "blaze", "phase_" + (phase + 1), 2.0);
	}

	private void ensure(KitHost h) {
		if (!started) {
			started = true;
			h.entity().setInvisible(false);
		}
		if (!crown.isEmpty() || crownTick % 20 != 0) return;
		Vec3 eyes = h.entity().getEyePosition();
		for (int i = 0; i < 5; i++) {
			KitCore.Pose pose = KitCore.Pose.blockCentred(0.32f, 0.32f, 0.32f)
				.turned(KitCore.quat(0f, 1f, 0f, (float) i));
			KitCore.Prop p = KitCore.spawnBlock(h, hot ? "minecraft:shroomlight" : "minecraft:magma_block",
				KitCore.up(eyes, 0.7), 0f, 0f, pose, KitCore.Style.glowing(EMBER).glide(2));
			if (p != null) crown.add(p);
		}
		spread = 1.0;
	}

	private void place(KitHost h, double radius, double lift) {
		Vec3 eyes = h.entity().getEyePosition();
		int n = Math.max(1, crown.size());
		for (int i = 0; i < crown.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(crownTick * 0.15 + i) * 0.08;
			crown.get(i).glide(h, new Vec3(eyes.x + radius * Math.cos(a), eyes.y + lift + bob,
				eyes.z + radius * Math.sin(a)));
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		ensure(h);
		Vec3 at = h.entity().position();
		KitCore.stage(h, KitCore.scoreEffect(at, ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(at, 7.0, 14, FLAME).trail(KitCore.Look.of("minecraft:large_smoke")));
		KitCore.stage(h, new KitCore.Column(at, 7.0, 0.6, 8, 10,
			FLAME.spread(0.15, 0.3, 0.15)));
		KitCore.blast(h, KitCore.up(at, 1.0), FIRE_BLAST);
		KitCore.Debris.burst(h, "minecraft:netherrack", at, 5, 0.5, 0.4f, h.rng());
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		ensure(h);
		crownTick++;
		spin += enraged ? 0.22 : 0.12;
		double size = sizeOf(h, phase);
		if (crownTick % 2 == 0 && turnSound == null) {
			place(h, (enraged ? 0.8 : 0.6) * size, 0.75 * size);
		}
		if (crownTick % 3 == 0) {
			Vec3 body = KitCore.up(h.entity().position(), 1.0 * size);
			KitCore.puff(h, KitCore.Look.of("minecraft:lava").spread(0.4, 0.5, 0.4).count(1), body, false);
			KitCore.puff(h, KitCore.Look.of("minecraft:white_ash").spread(1.2, 1.0, 1.2).count(4), body, false);
			if (enraged) {
				KitCore.puff(h, FLAME.spread(0.5, 0.8, 0.5).speed(0.02).count(3), body, false);
				if (h.rng().unit() < 0.25) {
					KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.3, 0.2, 0.3).speed(0.03).count(1),
						KitCore.up(body, 1.2), false);
				}
			}
		}
	}

	@Override
	public void enrageTick(KitHost h, int t, int total) {
		ensure(h);
		Vec3 at = h.entity().position();
		if (t == 0) {
			turnSound = new KitCore.Playing(TURN);
			KitCore.stage(h, new KitCore.Vortex(at, 8.0, 5.0, 40, 6, true, FLAME));
		}
		if (turnSound != null && !turnSound.tick(h.level(), KitCore.up(at, 1.0))) turnSound = null;
		spin += 0.3;
		crownTick++;
		if (t < 44) spread = 1.0 + 3.0 * KitCore.easeOut(t / 30.0);
		else spread = 1.0 + 3.0 * (1.0 - KitCore.easeIn((t - 44) / 6.0));
		if (t % 2 == 0) place(h, 0.6 * spread, 0.75 + 0.4 * (spread - 1.0));
		if (t % 3 == 0) {
			KitCore.puff(h, FLAME.spread(0.8 * spread, 0.8, 0.8 * spread).speed(0.04).count(10),
				KitCore.up(at, 1.4), true);
		}
		if (t == 44 && !hot) {
			hot = true;
			for (KitCore.Prop p : crown) p.setBlock(h, "minecraft:shroomlight");
		}
		if (t == 46) {
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", WHITE_HOT), KitCore.up(at, 1.5), true);
			KitCore.blast(h, KitCore.up(at, 1.0), new KitCore.Blast(5.0f, "minecraft:explosion_emitter",
				"minecraft:entity.generic.explode", new Object[] {"minecraft:flame", 3},
				new Object[] {"minecraft:lava", 1}, new Object[] {"minecraft:large_smoke", 1}));
			KitCore.stage(h, new KitCore.Shockwave(at, 12.0, 16, FLAME).trail(KitCore.Look.of("minecraft:lava")));
			KitCore.stage(h, new KitCore.Column(at, 12.0, 0.8, 6, 14, FLAME.spread(0.2, 0.4, 0.2)));
			KitCore.Debris.burst(h, "minecraft:magma_block", at, 6, 0.6, 0.45f, h.rng());
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 at = h.entity().position();
		for (KitCore.Prop p : new ArrayList<>(crown)) {
			Vec3 from = p.position(h);
			if (from != null) {
				Vec3 v = new Vec3(h.rng().range(-0.15, 0.15), 0.25, h.rng().range(-0.15, 0.15));
				KitCore.Debris.fling(h, "minecraft:magma_block", from, v, at.y, 0.32f, h.rng());
			}
			p.remove(h);
		}
		crown.clear();
		KitCore.stage(h, KitCore.scoreEffect(at, DEATH));
		KitCore.stage(h, new KitCore.Column(at, 16.0, 0.5, 30, 40,
			KitCore.Look.of("minecraft:campfire_signal_smoke").spread(0.2, 0.4, 0.2).speed(0.02)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(at, 1.0), 5.0, 6.0, 6, 90,
			KitCore.Look.of("minecraft:ash").count(3)));
		KitCore.blast(h, KitCore.up(at, 1.0), new KitCore.Blast(3.0f, "minecraft:explosion",
			"minecraft:block.fire.extinguish", new Object[] {"minecraft:large_smoke", 3},
			new Object[] {"minecraft:flame", 1}));
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, crown);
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
			case 0 -> CinderRods.start(h, h.rng(), focus, enraged);
			case 1 -> EmberLattice.start(h, h.rng(), focus, enraged);
			case 2 -> FlareStep.start(h, h.rng(), focus, enraged);
			case 3 -> Sunfall.start(h, h.rng());
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastAbility = index;
		return attack;
	}

	static void danger(KitHost h, List<Vec3> points, boolean locked) {
		KitCore.draw(h, locked ? LOCKED : AIM, points, true);
	}

	// ---- Cinder Rods ----
	static final class CinderRods implements KitAttack {
		static final double IMPACT_RADIUS = 2.1;
		static final double ARM = 5.5;
		static final double ARM_HALF = 0.9;
		static final int FLIGHT = 5;
		static final int SMOULDER = 15;

		static final class Rod {
			KitCore.Prop prop;
			Vec3 from, to;
			double[] dir = {0.0, 1.0};
			int mode; // 0 aim,1 air,2 stuck
			int left;
			int t;
		}

		double range;
		float damage, cross;
		int rodsCount;
		LivingEntity focus;
		final List<Rod> rods = new ArrayList<>();
		int thrown;
		boolean first = true;
		final KitCore.Voices voices = new KitCore.Voices();
		int ended;

		static CinderRods start(KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			ProfileConfig.Values v = h.values();
			String key = enraged ? "cinder_rods.rods_enraged" : "cinder_rods.rods";
			CinderRods a = new CinderRods();
			a.range = v.ranged("cinder_rods.range", 26.0, 4.0, 64.0);
			a.damage = (float) v.ranged("cinder_rods.damage", 14.0, 0.0, 1000.0);
			a.cross = (float) v.ranged("cinder_rods.cross_damage", 9.0, 0.0, 1000.0);
			a.rodsCount = (int) v.ranged(key, enraged ? 4.0 : 3.0, 1.0, 10.0);
			if (KitCore.aimAt(h, focus, a.range) == null) return null;
			a.focus = focus;
			a.voices.play(h.entity().getEyePosition(), ROD_THROW);
			return a;
		}

		void drawRod(KitHost h, Rng rng) {
			Vec3 eyes = h.entity().getEyePosition();
			Vec3 hand = KitCore.up(eyes, 0.8);
			int wind = first ? KitCore.windup(rng, 14, 9, 0.0) : KitCore.windup(rng, 8, 4, 0.3);
			first = false;
			Rod r = new Rod();
			r.prop = KitCore.spawnItem(h, "minecraft:blaze_rod", hand, 0f, 0f,
				KitCore.Pose.sized(2.2f).turned(KitCore.quat(0f, 0f, 1f, (float) (-Math.PI / 4))),
				KitCore.Style.glowing(EMBER).glide(2));
			r.from = hand;
			r.to = hand;
			r.mode = 0;
			r.left = wind + LOCK;
			rods.add(r);
			thrown++;
		}

		void aim(KitHost h, Rod r) {
			Vec3 target = KitCore.aimAt(h, focus, range * 1.4);
			if (target == null) return;
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(target, 0.5), 2.0, 6.0);
			Vec3 ground = g != null ? g : target;
			r.to = ground;
			r.dir = KitCore.flatDir(r.from, ground);
		}

		@Override
		public boolean tick(KitHost h) {
			boolean aiming = false;
			for (Rod r : rods) if (r.mode == 0 || r.mode == 1) aiming = true;
			if (!aiming && thrown < rodsCount) drawRod(h, h.rng());
			List<Object[]> sounds = new ArrayList<>();
			int i = 0;
			while (i < rods.size()) {
				Rod r = rods.get(i);
				boolean keep = true;
				if (r.mode == 0) {
					boolean locked = r.left <= LOCK;
					if (!locked) {
						r.from = KitCore.up(h.entity().getEyePosition(), 0.8);
						aim(h, r);
					}
					if (r.prop != null) {
						float yaw = KitCore.yawOf(r.dir);
						float pitch = locked ? 70.0f : 40.0f + (float) Math.sin(r.left * 0.9) * 6.0f;
						r.prop.glide(h, r.from, yaw, pitch, true);
					}
					double dist = KitCore.flatDist(r.from, r.to);
					List<Vec3> line = KitCore.line(KitCore.up(r.from, -1.0), KitCore.up(r.to, 0.1),
						(int) (dist / 1.2) + 2);
					line.removeIf(p -> KitCore.flatDist(p, r.to) <= IMPACT_RADIUS);
					line.addAll(KitCore.ring(KitCore.up(r.to, 0.1), IMPACT_RADIUS, 14, 0.0));
					danger(h, line, locked);
					if (r.left == LOCK) {
						KitCore.sound(h.level(), "block.respawn_anchor.charge", r.to, 1.5f, 1.2f);
					}
					if (r.left <= 1) {
						sounds.add(new Object[] {r.from, ROD_LAUNCH});
						r.mode = 1;
						r.t = 0;
					} else r.left--;
				} else if (r.mode == 1) {
					double k = (r.t + 1) / (double) FLIGHT;
					Vec3 at = r.from.add(KitCore.up(r.to, 0.6).subtract(r.from).scale(k));
					at = at.add(0, Math.sin(k * Math.PI) * 1.5, 0);
					if (r.prop != null) r.prop.glide(h, at, KitCore.yawOf(r.dir), 90.0f + 30.0f * (float) k, true);
					KitCore.puff(h, FLAME.spread(0.1, 0.1, 0.1).count(3), at, true);
					if (r.t + 1 >= FLIGHT) {
						KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.9, 0.45);
						KitCore.disc(h, r.to, IMPACT_RADIUS, 2.5, blow, 1.0f);
						KitCore.blast(h, KitCore.up(r.to, 0.3), FIRE_BLAST);
						KitCore.Debris.burst(h, "minecraft:netherrack", r.to, 3, 0.4, 0.3f, h.rng());
						KitCore.puff(h, KitCore.Look.block("minecraft:netherrack").spread(0.6, 0.2, 0.6).speed(0.2).count(16),
							r.to, true);
						sounds.add(new Object[] {r.to, ROD_STRIKE});
						if (r.prop != null) r.prop.glide(h, KitCore.up(r.to, 1.0), KitCore.yawOf(r.dir), 150.0f, true);
						r.mode = 2;
						r.left = SMOULDER;
					} else r.t++;
				} else {
					boolean locked = r.left <= LOCK;
					double[] across = KitCore.turn(r.dir, Math.PI / 2.0);
					List<Vec3> arms = new ArrayList<>(KitCore.strip(KitCore.ahead(r.to, r.dir, -ARM), r.dir, ARM * 2.0,
						ARM_HALF, 10, 3));
					arms.addAll(KitCore.strip(KitCore.ahead(r.to, across, -ARM), across, ARM * 2.0, ARM_HALF, 10, 3));
					for (int j = 0; j < arms.size(); j++) {
						Vec3 p = arms.get(j);
						arms.set(j, new Vec3(p.x, p.y + 0.1, p.z));
					}
					danger(h, arms, locked);
					if (r.left % 3 == 0) {
						KitCore.puff(h, KitCore.Look.of("minecraft:lava").spread(0.2, 0.3, 0.2),
							KitCore.up(r.to, 1.0), false);
					}
					if (r.left <= 1) {
						KitCore.Blow blow = new KitCore.Blow(cross, true).push(0.5, 0.5);
						for (double[] d : new double[][] {r.dir, across}) {
							Vec3 from = KitCore.ahead(r.to, d, -ARM);
							KitCore.lane(h, from, d, ARM * 2.0, ARM_HALF, 3.0, blow);
							for (int k = 0; k < 5; k++) {
								Vec3 at = KitCore.ahead(from, d, ARM * 2.0 * (k + 0.5) / 5.0);
								KitCore.stage(h, new KitCore.Column(at, 3.5, 0.35, 3, 5,
									FLAME.spread(0.1, 0.3, 0.1)));
							}
						}
						KitCore.blast(h, KitCore.up(r.to, 0.5), FIRE_BLAST);
						sounds.add(new Object[] {r.to, ROD_BURST});
						if (r.prop != null) r.prop.remove(h);
						keep = false;
					} else r.left--;
				}
				if (keep) i++;
				else rods.remove(i);
			}
			for (Object[] s : sounds) voices.play((Vec3) s[0], (KitCore.Note[]) s[1]);
			voices.tick(h.level());
			if (rods.isEmpty() && thrown >= rodsCount) {
				ended++;
				if (ended > 3) return true;
			}
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			for (Rod r : rods) if (r.prop != null) r.prop.remove(h);
			rods.clear();
		}
	}

	// ---- Ember Lattice ----
	static final class EmberLattice implements KitAttack {
		static final double LENGTH = 22.0, HALF = 1.15, SPACING = 3.6, SPACING_ENRAGED = 3.1;
		static final int SECOND_AFTER = 17, WALL_TICKS = 8;

		static final class Rod {
			int lane;
			KitCore.Prop prop;
			int hitbox = -1;
			boolean broken;
		}

		static final class Set {
			List<Vec3> starts = new ArrayList<>();
			double[] dir;
			int left, shown;
			boolean erupted;
			final List<Rod> rods = new ArrayList<>();
		}

		final List<Set> sets = new ArrayList<>();
		float damage;
		final KitCore.Voices voices = new KitCore.Voices();
		int after = 4;
		int tick;

		static EmberLattice start(KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			ProfileConfig.Values v = h.values();
			double range = v.ranged("ember_lattice.range", 28.0, 4.0, 64.0);
			int lanes = (int) (enraged ? v.ranged("ember_lattice.lanes_enraged", 4.0, 1.0, 9.0)
				: v.ranged("ember_lattice.lanes", 3.0, 1.0, 9.0));
			Vec3 target = KitCore.aimAt(h, focus, range);
			if (target == null) return null;
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(target, 0.5), 2.0, 6.0);
			Vec3 ground = g != null ? g : target;
			double spacing = enraged ? SPACING_ENRAGED : SPACING;
			double angle = rng.unit() * Math.PI;
			double[] first = {Math.cos(angle), Math.sin(angle)};
			double turn = enraged ? Math.PI / 4.0 * 1.5 : Math.PI / 2.0;
			double[] second = KitCore.turn(first, turn);
			int wind = KitCore.windup(rng, 22, 9, 0.0) + LOCK;
			double shift = lanes % 2 == 0 ? spacing / 2.0 : 0.0;
			EmberLattice a = new EmberLattice();
			a.sets.add(makeSet(ground, first, lanes, spacing, shift, wind, Integer.MAX_VALUE));
			a.sets.add(makeSet(ground, second, lanes, spacing, spacing / 2.0 + shift, wind + SECOND_AFTER,
				SECOND_AFTER + LOCK + 6));
			for (Set set : a.sets) {
				for (int i = 0; i < set.starts.size(); i++) {
					Vec3 at = KitCore.ahead(set.starts.get(i), set.dir, LENGTH * 0.5);
					Rod rod = plantRod(h, at, i);
					if (rod != null) {
						set.rods.add(rod);
						KitCore.puff(h, FLAME.spread(0.2, 0.3, 0.2).count(5), KitCore.up(at, 1.0), true);
					}
				}
			}
			a.damage = (float) v.ranged("ember_lattice.damage", 10.5, 0.0, 1000.0);
			a.voices.play(h.entity().getEyePosition(), LATTICE_CALL);
			return a;
		}

		static Set makeSet(Vec3 ground, double[] dir, int lanes, double spacing, double shift, int left, int shown) {
			Set s = new Set();
			s.dir = dir;
			s.left = left;
			s.shown = shown;
			double[] across = KitCore.turn(dir, Math.PI / 2.0);
			for (int i = 0; i < lanes; i++) {
				double off = (i - (lanes - 1) / 2.0) * spacing + shift;
				Vec3 mid = KitCore.ahead(ground, across, off);
				s.starts.add(KitCore.up(KitCore.ahead(mid, dir, -LENGTH / 2.0), 0.1));
			}
			return s;
		}

		static Rod plantRod(KitHost h, Vec3 at, int lane) {
			Rod r = new Rod();
			r.lane = lane;
			r.prop = KitCore.spawnItem(h, "minecraft:blaze_rod", KitCore.up(at, 1.1), 0f, 0f,
				KitCore.Pose.sized(1.7f), KitCore.Style.glowing(EMBER).glide(2));
			CompoundTag nbt = new CompoundTag();
			nbt.putFloat("width", 1.1f);
			nbt.putFloat("height", 1.9f);
			nbt.putByte("response", (byte) 1);
			ListTag tags = new ListTag();
			tags.add(StringTag.valueOf(Fx.FX_TAG));
			nbt.put("Tags", tags);
			Entity e = Fx.summonHelper(h.level(), "minecraft:interaction", KitCore.up(at, 0.95), nbt);
			if (e != null) {
				r.hitbox = e.getId();
				Strikes.watch(r.hitbox);
			}
			return r;
		}

		static void removeRod(KitHost h, Rod rod) {
			if (rod.prop != null) {
				rod.prop.remove(h);
				rod.prop = null;
			}
			if (rod.hitbox >= 0) {
				Strikes.forget(rod.hitbox);
				Entity e = h.level().getEntity(rod.hitbox);
				if (e != null) Fx.discardHelper(h.level(), e);
				rod.hitbox = -1;
			}
		}

		void shatter(KitHost h, Vec3 at) {
			Vec3 center = KitCore.up(at, 1.0);
			KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.5, 0.5, 0.5).speed(0.1).count(12), center, true);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.4, 0.5, 0.4).speed(0.05).count(8), center, true);
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", WHITE_HOT), center, true);
			KitCore.sound(h.level(), "entity.blaze.hurt", center, 2.0f, 0.8f);
			KitCore.sound(h.level(), "block.glass.break", center, 1.6f, 0.9f);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			List<Vec3> shattered = new ArrayList<>();
			List<Object[]> newSounds = new ArrayList<>();
			for (Set set : sets) {
				if (set.erupted) continue;
				for (Rod rod : set.rods) {
					if (rod.broken) continue;
					boolean struck = rod.hitbox >= 0 && Strikes.take(rod.hitbox);
					if (struck) {
						rod.broken = true;
						Vec3 at = rod.prop != null && rod.prop.position(h) != null ? rod.prop.position(h)
							: set.starts.get(rod.lane);
						shattered.add(at);
						removeRod(h, rod);
					}
				}
				if (set.left > set.shown) {
					set.left--;
					continue;
				}
				boolean locked = set.left <= LOCK;
				if (tick % 2 == 0 || locked) {
					for (int i = 0; i < set.starts.size(); i++) {
						boolean broken = false;
						for (Rod r : set.rods) if (r.lane == i && r.broken) broken = true;
						if (broken) continue;
						List<Vec3> lane = KitCore.strip(set.starts.get(i), set.dir, LENGTH, HALF, 18, 3);
						danger(h, lane, locked);
					}
				}
				if (set.left == LOCK) {
					KitCore.sound(h.level(), "block.respawn_anchor.set_spawn", set.starts.get(0), 2.0f, 0.6f);
				}
				set.left--;
				if (set.left <= 0) {
					set.erupted = true;
					KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.4, 0.7);
					for (int i = 0; i < set.starts.size(); i++) {
						boolean broken = false;
						for (Rod r : set.rods) if (r.lane == i && r.broken) broken = true;
						if (broken) continue;
						KitCore.lane(h, set.starts.get(i), set.dir, LENGTH, HALF, 3.5, blow);
						KitCore.stage(h, new FireWall(set.starts.get(i), set.dir));
					}
					for (Rod r : set.rods) removeRod(h, r);
					Vec3 mid = set.starts.get(set.starts.size() / 2);
					Vec3 centre = KitCore.ahead(mid, set.dir, LENGTH / 2.0);
					KitCore.blast(h, centre, FIRE_BLAST);
					newSounds.add(new Object[] {centre, LATTICE_ERUPT});
				}
			}
			for (Vec3 at : shattered) shatter(h, at);
			for (Object[] s : newSounds) voices.play((Vec3) s[0], (KitCore.Note[]) s[1]);
			voices.tick(h.level());
			boolean all = true;
			for (Set set : sets) if (!set.erupted) all = false;
			if (all) {
				after--;
				if (after <= 0) return true;
			}
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			for (Set set : sets) for (Rod r : set.rods) removeRod(h, r);
		}
	}

	static final class FireWall implements Cine.Effect {
		final Vec3 from;
		final double[] dir;
		int t;
		final Rng rng = new Rng(0xF11E);

		FireWall(Vec3 from, double[] dir) {
			this.from = from;
			this.dir = dir;
		}

		@Override
		public boolean tick(ServerLevel level, int age) {
			double rise = t < 3 ? (t + 1) / 3.0 : 1.0 - (t - 3) / (double) (EmberLattice.WALL_TICKS - 3);
			double height = 3.2 * Math.max(0.1, rise);
			List<Vec3> points = new ArrayList<>();
			for (int i = 0; i < 26; i++) {
				Vec3 along = KitCore.ahead(from, dir, rng.unit() * EmberLattice.LENGTH);
				double[] side = KitCore.turn(dir, Math.PI / 2.0);
				double off = rng.range(-EmberLattice.HALF, EmberLattice.HALF) * 0.7;
				points.add(new Vec3(along.x + side[0] * off, along.y + rng.unit() * height, along.z + side[1] * off));
			}
			KitCore.drawAt(level, FLAME.speed(0.02), points);
			if (t == 0) {
				List<Vec3> base = KitCore.line(from, KitCore.ahead(from, dir, EmberLattice.LENGTH), 14);
				for (int i = 0; i < base.size(); i++) {
					Vec3 p = base.get(i);
					base.set(i, new Vec3(p.x, p.y + 0.2, p.z));
				}
				KitCore.drawAt(level, KitCore.Look.of("minecraft:lava"), base);
			}
			if (t % 3 == 1) {
				Vec3 mid = KitCore.ahead(from, dir, rng.unit() * EmberLattice.LENGTH);
				KitCore.puffAt(level, KitCore.Look.of("minecraft:large_smoke").spread(0.3, 0.4, 0.3).speed(0.04).count(2),
					KitCore.up(mid, height));
			}
			t++;
			return t < EmberLattice.WALL_TICKS;
		}
	}

	// ---- Flare Step ----
	static final class FlareStep implements KitAttack {
		static final double BEHIND = 3.0;
		int bossId;
		LivingEntity focus;
		double range, radius;
		float damage;
		int stepsLeft;
		Vec3 at;
		boolean hidden;
		int hiddenLeft, hiddenTotal;
		int outLeft;
		final KitCore.Voices voices = new KitCore.Voices();

		static FlareStep start(KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			ProfileConfig.Values v = h.values();
			double range = v.ranged("flare_step.range", 24.0, 4.0, 64.0);
			if (KitCore.aimAt(h, focus, range) == null) return null;
			FlareStep a = new FlareStep();
			a.bossId = h.entity().getId();
			a.focus = focus;
			a.range = range;
			a.damage = (float) v.ranged("flare_step.damage", 11.0, 0.0, 1000.0);
			a.radius = v.ranged("flare_step.radius", 4.4, 1.0, 8.0);
			a.stepsLeft = enraged ? 2 : 1;
			a.at = h.entity().position();
			a.vanish(h, rng, 15);
			return a;
		}

		void vanish(KitHost h, Rng rng, int least) {
			Vec3 me = h.entity().position();
			Vec3 body = KitCore.up(me, 1.0);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.6, 0.9, 0.6).speed(0.05).count(40), body, true);
			KitCore.puff(h, KitCore.Look.of("minecraft:cloud").spread(0.4, 0.6, 0.4).speed(0.08).count(12), body, true);
			voices.play(body, STEP_VANISH);
			h.entity().setInvisible(true);
			hidden = true;
			Vec3 target = KitCore.aimAt(h, focus, range * 1.5);
			if (target != null) {
				double[] dir = KitCore.flatDir(me, target);
				Vec3 spot = KitCore.ahead(target, dir, BEHIND);
				Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(spot, 1.0), 3.0, 8.0);
				if (g == null) g = BossUtil.groundBelow(h.level(), KitCore.up(target, 0.5), 2.0, 6.0);
				at = g != null ? g : target;
			}
			voices.play(at, STEP_KINDLE);
			hiddenTotal = KitCore.windup(rng, least, 7, 0.2) + LOCK;
			hiddenLeft = hiddenTotal;
			stepsLeft--;
		}

		void burst(KitHost h, Rng rng) {
			h.entity().teleportTo(at.x, at.y + 0.2, at.z);
			h.entity().setInvisible(false);
			hidden = false;
			KitCore.Blow blow = new KitCore.Blow(damage, true).push(1.1, 0.5);
			KitCore.disc(h, at, radius, 3.0, blow, 0.5f);
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", WHITE_HOT), KitCore.up(at, 1.0), true);
			KitCore.blast(h, KitCore.up(at, 0.5), new KitCore.Blast(4.2f, "minecraft:explosion",
				"minecraft:entity.generic.explode", new Object[] {"minecraft:flame", 3},
				new Object[] {"minecraft:lava", 1}, new Object[] {"minecraft:large_smoke", 1}));
			KitCore.stage(h, new KitCore.Shockwave(at, radius + 1.5, 7, FLAME).trail(KitCore.Look.of("minecraft:lava")));
			KitCore.stage(h, new KitCore.Column(at, 5.0, 0.5, 4, 4, FLAME.spread(0.15, 0.3, 0.15)));
			KitCore.puff(h, KitCore.Look.block("minecraft:netherrack").spread(1.2, 0.2, 1.2).speed(0.25).count(24), at, true);
			voices.play(at, STEP_BURST);
		}

		@Override
		public boolean tick(KitHost h) {
			if (hidden) {
				boolean locked = hiddenLeft <= LOCK;
				Vec3 ground = KitCore.up(at, 0.1);
				List<Vec3> points = new ArrayList<>(KitCore.ring(ground, radius, 26, 0.0));
				double grow = 1.0 - Math.max(0, hiddenLeft - 1) / (double) Math.max(1, hiddenTotal);
				points.addAll(KitCore.ring(ground, Math.max(0.3, radius * grow), (int) (18.0 * grow) + 4, hiddenLeft * 0.2));
				danger(h, points, locked);
				if (hiddenLeft % 4 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:small_flame").spread(radius * 0.4, 0.05, radius * 0.4).count(6),
						ground, false);
				}
				if (hiddenLeft == LOCK) {
					KitCore.sound(h.level(), "block.respawn_anchor.set_spawn", ground, 2.0f, 0.8f);
				}
				if (hiddenLeft <= 1) {
					burst(h, h.rng());
					hidden = false;
					hiddenLeft = 0;
					outLeft = 6;
				} else hiddenLeft--;
			} else if (outLeft > 0) {
				if (outLeft <= 1) {
					if (stepsLeft > 0) vanish(h, h.rng(), 10);
					else {
						voices.tick(h.level());
						return true;
					}
				} else outLeft--;
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			if (hidden) h.entity().setInvisible(false);
			hidden = false;
		}
	}

	// ---- Sunfall ----
	static final class Sunfall implements KitAttack {
		static final int CLIMB = 14, GATHER = 38, FALL = 4, SPENT = 16;
		static final double HEIGHT = 6.0;
		int t;
		Vec3 ground;
		float damage;
		float edge;
		double radius;
		KitCore.Prop sun;
		final KitCore.Voices voices = new KitCore.Voices();

		Vec3 sunAt() {
			return KitCore.up(ground, HEIGHT + 3.2);
		}

		void hover(KitHost h, double height) {
			h.entity().teleportTo(ground.x, ground.y + height, ground.z);
		}

		static Sunfall start(KitHost h, Rng rng) {
			if (h.cx().fighters(32.0).isEmpty() && h.cx().target() == null) return null;
			ProfileConfig.Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(me, 0.5), 2.0, 12.0);
			Sunfall a = new Sunfall();
			a.ground = g != null ? g : me;
			a.damage = (float) v.ranged("sunfall.damage", 12.0, 0.0, 1000.0);
			a.edge = (float) v.ranged("sunfall.edge_share", 0.4, 0.0, 1.0);
			a.radius = v.ranged("sunfall.radius", 11.5, 3.0, 20.0);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			int tt = t;
			t++;
			Rng rng = h.rng();
			Vec3 ringGround = KitCore.up(ground, 0.15);
			int fallAt = CLIMB + GATHER;
			if (tt == 0) {
				voices.play(sunAt(), SUN_GATHER);
				KitCore.puff(h, FLAME.spread(0.5, 0.2, 0.5).speed(0.15).count(30), ringGround, true);
			}
			if (tt < CLIMB) hover(h, HEIGHT * KitCore.ease((tt + 1) / (double) CLIMB));
			else if (tt < fallAt) hover(h, HEIGHT + Math.sin(tt * 0.2) * 0.15);
			if (tt == 6) {
				sun = KitCore.spawnBlock(h, "minecraft:magma_block", sunAt(), 0f, 0f,
					KitCore.Pose.blockCentred(0.3f, 0.3f, 0.3f), KitCore.Style.glowing(EMBER).glide(3));
				KitCore.stage(h, new KitCore.Vortex(KitCore.up(ground, HEIGHT), 11.0, 5.0, GATHER + CLIMB - 8, 7, true, FLAME));
				KitCore.stage(h, new KitCore.Rain(ground, radius + 2.0, 8.0, 6, GATHER + CLIMB,
					KitCore.Look.of("minecraft:ash").count(2)));
			}
			if (tt == 9 && sun != null) {
				sun.pose(h, KitCore.Pose.blockCentred(2.8f, 2.8f, 2.8f)
					.turned(KitCore.quat(0.36f, 0.86f, 0.36f, 3.0f)), Math.min(59, fallAt - 9));
			}
			if (tt >= CLIMB && tt < fallAt) {
				int left = fallAt - tt;
				boolean locked = left <= LOCK;
				double grow = KitCore.easeIn(1.0 - left / (double) GATHER);
				List<Vec3> points = new ArrayList<>(KitCore.ring(ringGround, radius, 48, 0.0));
				if (tt % 2 == 0 || locked) {
					points.addAll(KitCore.ring(ringGround, Math.max(0.4, radius * grow), (int) (36.0 * grow) + 6, tt * 0.1));
				}
				danger(h, points, locked);
				if (left == LOCK) {
					KitCore.sound(h.level(), "block.respawn_anchor.set_spawn", ringGround, 3.0f, 0.5f);
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", WHITE_HOT), sunAt(), true);
				}
				if (tt % 3 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:lava").spread(1.0, 1.0, 1.0).count(2), sunAt(), false);
					KitCore.puff(h, KitCore.Look.dust(WHITE_HOT, 2.5f).spread(1.2, 1.2, 1.2).count(4), sunAt(), false);
				}
			}
			if (tt >= fallAt && tt < fallAt + FALL) {
				double k = KitCore.easeIn((tt - fallAt + 1) / (double) FALL);
				double height = HEIGHT * (1.0 - k);
				hover(h, height);
				if (sun != null) sun.glide(h, KitCore.up(ground, height + 3.2 * (1.0 - k) + 0.6));
				KitCore.puff(h, FLAME.spread(0.6, 1.0, 0.6).speed(0.05).count(12),
					KitCore.up(ground, height + 1.0), true);
			}
			if (tt == fallAt + FALL) {
				KitCore.Blow blow = new KitCore.Blow(damage, true).push(1.4, 0.7);
				KitCore.hitDisc(h, ground, radius, 4.0, ground, blow, edge);
				if (sun != null) {
					sun.remove(h);
					sun = null;
				}
				KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", WHITE_HOT), KitCore.up(ground, 1.0), true);
				KitCore.blast(h, KitCore.up(ground, 0.5), new KitCore.Blast(8.5f, "minecraft:explosion_emitter",
					"minecraft:entity.generic.explode", new Object[] {"minecraft:flame", 3},
					new Object[] {"minecraft:lava", 1}, new Object[] {"minecraft:large_smoke", 1}));
				KitCore.stage(h, new KitCore.Shockwave(ground, radius + 3.0, 14, FLAME)
					.trail(KitCore.Look.of("minecraft:lava")));
				KitCore.stage(h, new KitCore.Shockwave(ground, radius + 6.0, 22,
					KitCore.Look.of("minecraft:large_smoke").speed(0.02)));
				KitCore.stage(h, new KitCore.Column(ground, 16.0, 1.0, 5, 12, FLAME.spread(0.3, 0.6, 0.3)));
				KitCore.Debris.burst(h, "minecraft:magma_block", ground, 9, 0.75, 0.5f, rng);
				KitCore.Debris.burst(h, "minecraft:netherrack", ground, 6, 0.6, 0.45f, rng);
				KitCore.puff(h, KitCore.Look.block("minecraft:netherrack").spread(3.0, 0.3, 3.0).speed(0.3).count(60),
					ground, true);
				voices.play(ground, SUN_IMPACT);
			}
			if (tt > fallAt + FALL && tt % 4 == 0) {
				KitCore.puff(h, KitCore.Look.of("minecraft:small_flame").spread(radius * 0.4, 0.1, radius * 0.4).count(10),
					KitCore.up(ground, 0.2), false);
			}
			voices.tick(h.level());
			return tt >= fallAt + FALL + SPENT;
		}

		@Override
		public void cleanUp(KitHost h) {
			if (sun != null) {
				sun.remove(h);
				sun = null;
			}
		}
	}

	// ---- Prelude / Rite ----
	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.blazePrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.blazeRite();
	}
}
