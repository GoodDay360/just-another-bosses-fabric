package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.ConfigManager;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** The Iron Warden (rust/src/bosses/iron_golem): Ironhide plates, Shield Wall flanking, four moves. */
public final class IronWardenKit implements Kit {
	static final double REACH = 44.0;
	static final int AIM_RGB = 0x8E99A6;
	static final int LOCKED_RGB = 0xEEF2F7;
	static final int GLOW = 0xBFD0E0;
	static final int LOCK = 7;
	static final Identifier ARMOR_ID = Identifier.fromNamespaceAndPath(ConfigManager.MOD_ID, "ironhide_armor");
	static final KitCore.Look AIM = KitCore.Look.dust(AIM_RGB, 1.5f);
	static final KitCore.Look LOCKED = KitCore.Look.dust(LOCKED_RGB, 1.8f);
	static final KitCore.Blast IRON_BLAST = new KitCore.Blast(3.5f, "minecraft:explosion",
		"minecraft:entity.iron_golem.damage", new Object[] {"minecraft:crit", 3}, new Object[] {"minecraft:large_smoke", 2});
	static final KitCore.Blast PLATE_BLAST = new KitCore.Blast(4.0f, "minecraft:explosion_emitter",
		"minecraft:block.anvil.land", new Object[] {"minecraft:crit", 3},
		new Object[] {"minecraft:large_smoke", 3}, new Object[] {"minecraft:enchanted_hit", 2});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.iron_golem.attack", 0.5f, 4.5f),
		KitCore.hit(0, "block.metal.place", 0.6f, 4.0f),
		KitCore.roll(3, "entity.iron_golem.step", 0.5f, 3.5f, 3, 4, 0.04f),
		KitCore.hit(12, "item.goat_horn.sound.1", 0.55f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.iron_golem.damage", 0.5f, 4.0f),
		KitCore.hit(0, "item.goat_horn.sound.1", 0.55f, 4.5f),
		KitCore.roll(3, "block.anvil.land", 0.55f, 3.0f, 3, 6, 0.05f),
		KitCore.hit(38, "entity.iron_golem.attack", 0.55f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.iron_golem.death", 0.55f, 4.5f),
		KitCore.hit(0, "block.netherite_block.break", 0.55f, 4.0f),
		KitCore.roll(4, "block.anvil.land", 0.6f, 3.0f, 4, 5, -0.05f),
		KitCore.hit(18, "block.bell.resonate", 0.55f, 3.0f));
	static final KitCore.Note[] FIST_CUE = KitCore.score(
		KitCore.hit(0, "entity.iron_golem.attack", 0.55f, 4.0f),
		KitCore.hit(0, "block.metal.place", 0.7f, 3.0f),
		KitCore.roll(3, "entity.iron_golem.step", 0.5f, 3.0f, 2, 4, 0.05f));
	static final KitCore.Note[] FIST_SLAM = KitCore.score(
		KitCore.hit(0, "entity.iron_golem.attack", 0.6f, 3.5f),
		KitCore.hit(0, "block.anvil.land", 0.6f, 3.0f),
		KitCore.hit(1, "block.stone.break", 0.6f, 2.5f));
	static final KitCore.Note[] PLATE_CUE = KitCore.score(
		KitCore.hit(0, "entity.iron_golem.attack", 0.5f, 4.0f),
		KitCore.hit(0, "block.beacon.activate", 0.6f, 3.5f),
		KitCore.roll(3, "entity.iron_golem.step", 0.5f, 3.0f, 3, 4, 0.05f),
		KitCore.hit(12, "block.anvil.place", 0.6f, 3.5f));
	static final KitCore.Note[] PLATE_SLAM = KitCore.score(
		KitCore.hit(0, "item.mace.smash_ground_heavy", 0.5f, 4.5f),
		KitCore.hit(0, "block.anvil.land", 0.5f, 4.0f),
		KitCore.hit(1, "entity.generic.explode", 0.55f, 4.0f),
		KitCore.roll(3, "block.netherite_block.break", 0.55f, 3.0f, 3, 3, -0.04f));
	static final KitCore.Note[] WALL_CUE = KitCore.score(
		KitCore.hit(0, "entity.iron_golem.attack", 0.55f, 4.0f),
		KitCore.hit(0, "block.iron_trapdoor.close", 0.6f, 3.5f),
		KitCore.roll(3, "block.metal.place", 0.65f, 3.0f, 3, 4, 0.05f));
	static final KitCore.Note[] WALL_BURST = KitCore.score(
		KitCore.hit(0, "item.shield.block", 1.0f, 3.5f),
		KitCore.hit(0, "block.anvil.land", 0.55f, 3.5f),
		KitCore.hit(1, "entity.iron_golem.step", 0.5f, 3.5f));
	static final KitCore.Note[] WALL_DROP = KitCore.score(
		KitCore.hit(0, "block.iron_trapdoor.close", 0.55f, 3.0f),
		KitCore.hit(2, "block.metal.place", 0.7f, 2.5f));
	static final KitCore.Note[] VINE_CUE = KitCore.score(
		KitCore.hit(0, "entity.iron_golem.attack", 0.55f, 3.5f),
		KitCore.hit(0, "block.roots.place", 0.6f, 3.0f),
		KitCore.roll(3, "block.moss.place", 0.65f, 2.5f, 3, 4, 0.05f));
	static final KitCore.Note[] VINE_SNAP = KitCore.score(
		KitCore.hit(0, "block.roots.break", 0.6f, 3.5f),
		KitCore.hit(0, "block.wood.break", 0.6f, 3.0f),
		KitCore.hit(1, "entity.player.attack.knockback", 0.7f, 2.5f));

	static final class Plate {
		KitCore.Prop prop;
		double right, forward, up, yawFace;
	}

	private final List<Plate> plates = new ArrayList<>();
	private boolean started, shieldActive, enragedDone;
	private double k = 1.0, armorApplied, lastYaw, shieldYawDeg;
	private int gate, tick, flash, lastMove = -1;
	private float lastHealth;
	private LivingEntity lastTarget;
	private KitCore.Playing turnSound;

	@Override
	public boolean neutralBrain() {
		return true;
	}

	@Override
	public double rate(int phase, float frac) {
		boolean enr = phase > 0 || frac <= 0.5f;
		return enr ? 1.3 : 0.95;
	}

	@Override
	public boolean holdsFacing(KitHost h) {
		return shieldActive;
	}

	static double bulk(KitHost h) {
		return Math.max(0.6, Math.min(4.0, h.entity().getBbHeight() / 1.95));
	}

	static void danger(KitHost h, List<Vec3> pts, boolean locked) {
		KitCore.draw(h, locked ? LOCKED : AIM, pts, true);
	}

	static List<Vec3> discPoints(Vec3 center, double radius) {
		Vec3 g = KitCore.up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(KitCore.ring(g, radius, 28, 0.0));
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

	static List<Vec3> ringPoints(Vec3 center, double radius, double half) {
		Vec3 g = KitCore.up(center, 0.12);
		double inner = Math.max(0.2, radius - half);
		double outer = radius + half;
		List<Vec3> pts = new ArrayList<>(KitCore.ring(g, outer, 30, 0.0));
		pts.addAll(KitCore.ring(g, inner, 26, 0.0));
		return pts;
	}

	static void hitSparks(KitHost h, Vec3 at) {
		Vec3 mid = KitCore.up(at, 1.2);
		KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.3, 0.4, 0.3).speed(0.08).count(6), mid, true);
		KitCore.puff(h, KitCore.Look.of("minecraft:enchanted_hit").spread(0.25, 0.3, 0.25).speed(0.05).count(3), mid, true);
	}

	static List<LivingEntity> laneStruck(KitHost h, Vec3 from, double[] dir, double length, double half, double height, KitCore.Blow blow) {
		Vec3 mid = KitCore.ahead(from, dir, length / 2.0);
		List<LivingEntity> struck = new ArrayList<>();
		for (LivingEntity e : KitCore.within(h, mid, length / 2.0 + half, height)) {
			Vec3 at = e.position();
			if (!KitCore.onLane(from, dir, length, half, at) || at.y < from.y - 1.0 || at.y > from.y + height) continue;
			if (KitCore.land(h, e, from, blow)) { hitSparks(h, at); struck.add(e); }
		}
		return struck;
	}

	private int plateCount(KitHost h) {
		return Math.min(4, (int) h.values().ranged("ironhide.plates", 4.0, 1.0, 8.0));
	}

	private double armorPerPlate(KitHost h) {
		return h.values().ranged("ironhide.armor_per_plate", 3.0, 0.0, 20.0);
	}

	private double facingOf(KitHost h) {
		return Math.toRadians(h.entity().getYRot());
	}

	private KitCore.Pose platePose(Plate p, double facing) {
		float kk = (float) Math.max(0.5, k);
		return KitCore.Pose.blockCentred(0.55f * kk, 0.62f * kk, 0.16f * kk)
			.turned(KitCore.quat(0.0f, 1.0f, 0.0f, -(float) facing - (float) p.yawFace));
	}

	private Vec3 plateAt(Vec3 feet, double facing, Plate p) {
		double fx = -Math.sin(facing), fz = Math.cos(facing);
		double rx = Math.cos(facing), rz = Math.sin(facing);
		double kk = Math.max(0.5, k);
		return new Vec3(feet.x + (fx * p.forward + rx * p.right) * kk, feet.y + p.up * kk,
			feet.z + (fz * p.forward + rz * p.right) * kk);
	}

	private void applyArmor(KitHost h, double amount) {
		if (Math.abs(armorApplied - amount) < 1e-6) return;
		armorApplied = amount;
		AttributeInstance inst = h.entity().getAttribute(Attributes.ARMOR);
		if (inst == null) return;
		if (amount <= 0) inst.removeModifier(ARMOR_ID);
		else inst.addOrUpdateTransientModifier(new AttributeModifier(ARMOR_ID, amount, AttributeModifier.Operation.ADD_VALUE));
	}

	private void ensure(KitHost h) {
		if (started) return;
		started = true;
		k = bulk(h);
		Vec3 feet = h.entity().position();
		double facing = facingOf(h);
		lastYaw = facing;
		double[][] layout = {{0.0, 0.62, 2.6, 0.0}, {0.0, -0.62, 2.6, Math.PI},
			{0.95, 0.04, 3.5, Math.PI / 2}, {-0.95, 0.04, 3.5, -Math.PI / 2}};
		int count = plateCount(h);
		for (int i = 0; i < count; i++) {
			double[] l = layout[i];
			Plate p = new Plate();
			p.right = l[0]; p.forward = l[1]; p.up = l[2]; p.yawFace = l[3];
			p.prop = KitCore.spawnBlock(h, "minecraft:iron_block", plateAt(feet, facing, p), 0f, 0f,
				platePose(p, facing), KitCore.Style.glowing(GLOW).glide(3));
			if (p.prop != null) plates.add(p);
		}
		applyArmor(h, plates.size() * armorPerPlate(h));
		lastHealth = h.entity().getHealth();
	}

	private void dropPlate(KitHost h, Rng rng) {
		if (plates.isEmpty()) return;
		Plate p = plates.remove(plates.size() - 1);
		Vec3 feet = h.entity().position();
		Vec3 at = p.prop == null ? null : p.prop.position(h);
		if (at == null) at = feet;
		KitCore.Debris.fling(h, "minecraft:iron_block", at,
			new Vec3(rng.range(-0.2, 0.2), 0.26, rng.range(-0.2, 0.2)), feet.y, 0.3f, rng);
		KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.4, 0.4, 0.4).speed(0.08).count(12), at, true);
		KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.4, 0.4, 0.4).speed(0.05).count(8), at, true);
		KitCore.sound(h.level(), "block.anvil.land", at, 1.8f, 1.1f);
		KitCore.sound(h.level(), "block.metal.place", at, 1.4f, 0.8f);
		if (plates.isEmpty()) {
			KitCore.sound(h.level(), "block.bell.resonate", KitCore.up(feet, 2.0), 2.0f, 0.55f);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(1.2, 1.2, 1.2).speed(0.05).count(20),
				KitCore.up(feet, 3.0), true);
		}
		if (p.prop != null) p.prop.remove(h);
		applyArmor(h, plates.size() * armorPerPlate(h));
		flash = 8;
	}

	private boolean frontal(KitHost h, double yawRad) {
		Vec3 feet = h.entity().position();
		double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);
		double kk = bulk(h);
		boolean front = false, back = false;
		for (ServerPlayer p : h.cx().fighters(REACH)) {
			double dx = p.getX() - feet.x, dz = p.getZ() - feet.z;
			double d = Math.sqrt(dx * dx + dz * dz);
			if (d > 4.0 * kk || d < 0.01) continue;
			if (dx * fx + dz * fz >= 0.0) front = true; else back = true;
		}
		return front && !back;
	}

	private void clang(KitHost h, double yawRad) {
		Vec3 feet = h.entity().position();
		double kk = Math.max(0.5, k);
		Vec3 at = new Vec3(feet.x - Math.sin(yawRad) * 1.2 * kk, feet.y + 2.8 * kk,
			feet.z + Math.cos(yawRad) * 1.2 * kk);
		KitCore.sound(h.level(), "item.shield.block", at, 2.0f, 0.8f);
		KitCore.sound(h.level(), "block.anvil.use", at, 1.4f, 0.9f);
		KitCore.puff(h, KitCore.Look.of("minecraft:enchanted_hit").spread(0.5, 0.7, 0.5).speed(0.08).count(10), at, true);
	}

	@Override
	public void enter(KitHost h, int phase) {
		ensure(h);
		Vec3 feet = h.entity().position();
		double kk = Math.max(0.5, k);
		Vec3 chest = KitCore.up(feet, 2.6 * kk);
		KitCore.stage(h, KitCore.scoreEffect(chest, ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(feet, 8.0, 14, AIM));
		KitCore.blast(h, chest, IRON_BLAST);
		KitCore.Debris.burst(h, "minecraft:iron_block", feet, 4, 0.45, 0.25f, h.rng());
		KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(1.0 * kk, 0.8 * kk, 1.0 * kk).speed(0.05).count(16),
			chest, true);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		ensure(h);
		tick++;
		float frac = h.entity().getMaxHealth() <= 0 ? 0 : h.entity().getHealth() / h.entity().getMaxHealth();
		boolean enr = phase > 0 || frac <= 0.5f;
		if (h.enraged() != enr) h.setEnraged(enr);
		double kk = Math.max(0.5, k);
		Vec3 feet = h.entity().position();
		double facing = facingOf(h);
		double[] gates = {0.75, 0.5, 0.25};
		while (gate < gates.length && frac <= gates[gate] + 1e-4 && !plates.isEmpty()) {
			dropPlate(h, h.rng());
			gate++;
		}
		float health = h.entity().getHealth();
		if (lastHealth > 0 && health < lastHealth - 0.001f) {
			if (shieldActive && frontal(h, Math.toRadians(shieldYawDeg))) {
				h.entity().heal(lastHealth - health);
				clang(h, Math.toRadians(shieldYawDeg));
			}
			lastHealth = h.entity().getHealth();
		} else lastHealth = health;
		boolean turned = Math.abs(facing - lastYaw) > 0.12;
		if (tick % 2 == 0) {
			for (Plate p : plates) if (p.prop != null) p.prop.glide(h, plateAt(feet, facing, p));
		}
		if (turned && tick % 4 == 0) {
			for (Plate p : plates) if (p.prop != null) p.prop.poseDirect(h.level(), platePose(p, facing), 6);
			lastYaw = facing;
		}
		if (tick % 5 == 0) {
			KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.6 * kk, 0.2, 0.6 * kk).speed(0.02).count(2),
				KitCore.up(feet, 0.3), false);
		}
		if (flash > 0) {
			flash--;
			if (tick % 2 == 0) {
				KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.6 * kk, 1.0 * kk, 0.6 * kk).speed(0.06).count(4),
					KitCore.up(feet, 2.6 * kk), true);
			}
		}
		if (turnSound != null && !turnSound.tick(h.level(), KitCore.up(feet, 2.6 * kk))) turnSound = null;
		if (enr && !enragedDone) {
			enragedDone = true;
			Vec3 chest = KitCore.up(feet, 2.6 * kk);
			turnSound = new KitCore.Playing(TURN);
			KitCore.stage(h, new KitCore.Shockwave(feet, 9.0, 14, AIM));
			KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(1.0 * kk, 1.0 * kk, 1.0 * kk).speed(0.05).count(20), chest, true);
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 feet = h.entity().position();
		double kk = Math.max(0.5, k);
		Vec3 chest = KitCore.up(feet, 2.6 * kk);
		for (Plate p : new ArrayList<>(plates)) {
			if (p.prop != null) {
				Vec3 at = p.prop.position(h);
				if (at != null) {
					KitCore.Debris.fling(h, "minecraft:iron_block", at,
						new Vec3(h.rng().range(-0.18, 0.18), 0.25, h.rng().range(-0.18, 0.18)), feet.y, 0.28f, h.rng());
				}
				p.prop.remove(h);
			}
		}
		plates.clear();
		applyArmor(h, 0.0);
		KitCore.stage(h, KitCore.scoreEffect(chest, DEATH));
		KitCore.stage(h, new KitCore.Vortex(chest, 5.0, 3.0, 30, 5, true, KitCore.Look.of("minecraft:large_smoke")));
		KitCore.blast(h, chest, IRON_BLAST);
		KitCore.Debris.burst(h, "minecraft:iron_block", feet, 8, 0.6, 0.28f, h.rng());
	}

	@Override
	public void clean(KitHost h) {
		for (Plate p : plates) if (p.prop != null) p.prop.remove(h);
		plates.clear();
		applyArmor(h, 0.0);
		started = false;
		shieldActive = false;
		shieldYawDeg = 0;
		enragedDone = false;
		gate = 0;
		flash = 0;
		tick = 0;
		lastMove = -1;
		turnSound = null;
	}

	private boolean exposed(KitHost h, boolean enr) {
		return plates.isEmpty() || enr;
	}

	@Override
	public KitAttack pick(KitHost h, int phase, boolean enraged, float frac) {
		ensure(h);
		LivingEntity target = h.cx().target();
		if (target == null || !target.isAlive()) {
			List<ServerPlayer> fighters = h.cx().fighters(h.profile().reach);
			target = fighters.isEmpty() ? null : fighters.get(0);
			if (target != null && h.mob() != null) h.mob().setTarget(target);
		}
		if (target == null) return null;
		int[] idx = phase == 0 ? new int[] {0, 1} : new int[] {0, 1, 2, 3};
		double[] w = phase == 0 ? new double[] {1.1, 1.1} : new double[] {1.1, 1.1, 1.0, 1.0};
		double total = 0;
		for (double x : w) total += x;
		double roll = h.rng().unit() * total;
		int choice = idx[idx.length - 1];
		for (int i = 0; i < idx.length; i++) {
			roll -= w[i];
			if (roll < 0) { choice = idx[i]; break; }
		}
		boolean enr = phase > 0 || frac <= 0.5f;
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		boolean exp = exposed(h, enr);
		KitAttack a = switch (choice) {
			case 0 -> FistSlam.start(this, h, h.rng(), focus, exp);
			case 1 -> PlateBreak.start(this, h, h.rng(), focus, exp);
			case 2 -> ShieldWall.start(this, h, h.rng(), exp);
			case 3 -> VineGrasp.start(this, h, h.rng(), focus);
			default -> null;
		};
		lastTarget = target;
		if (a != null) lastMove = choice;
		return a;
	}

	static final class FistSlam implements KitAttack {
		final IronWardenKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double[] dir;
		double k, damage, push, lift, length, halfWidth;
		int left, wind, jitter, beat, mode, leaveLeft, tick;
		boolean exposed, locked;

		private FistSlam(IronWardenKit kit) { this.kit = kit; }

		static FistSlam start(IronWardenKit kit, KitHost h, Rng rng, LivingEntity focus, boolean exposed) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			FistSlam a = new FistSlam(kit);
			a.focus = focus; a.exposed = exposed; a.k = bulk(h);
			a.damage = v.ranged("fist_slam.damage", 17.0, 0.0, 1000.0);
			a.push = v.ranged("fist_slam.push", 0.8, 0.0, 10.0);
			a.lift = v.ranged("fist_slam.lift", 0.3, 0.0, 4.0);
			a.length = v.ranged("fist_slam.length", 2.5, 0.5, 8.0) * a.k;
			a.halfWidth = v.ranged("fist_slam.half_width", 1.35, 0.2, 6.0) * a.k;
			a.wind = (int) v.ranged("fist_slam.wind_up_ticks", 11.0, 4.0, 100.0);
			a.jitter = (int) v.ranged("fist_slam.wind_up_jitter", 3.0, 0.0, 50.0);
			int wind = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, 0.2));
			if (exposed) wind = Math.max(LOCK + 2, wind * 3 / 4);
			a.left = wind;
			a.dir = KitCore.flatDir(me, aim);
			a.voices.play(KitCore.up(me, 1.6 * a.k), FIST_CUE);
			return a;
		}

		void cut(KitHost h, Vec3 me, double[] dir) {
			KitCore.Blow blow = new KitCore.Blow((float) damage, false).push(push, lift);
			laneStruck(h, me, dir, length, halfWidth, 2.6 * k, blow);
			Vec3 start = KitCore.up(KitCore.ahead(me, dir, 0.4), 1.2 * k);
			Vec3 end = KitCore.up(KitCore.ahead(me, dir, length), 0.6 * k);
			KitCore.draw(h, KitCore.Look.of("minecraft:enchanted_hit").spread(0.2, 0.2, 0.2).count(2),
				KitCore.line(start, end, 10), true);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(halfWidth * 0.6, 0.25, halfWidth * 0.6).speed(0.05).count(8),
				KitCore.up(KitCore.ahead(me, dir, length * 0.7), 0.4), true);
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xEEF2F7),
				KitCore.up(KitCore.ahead(me, dir, length * 0.7), 0.5), true);
			voices.play(KitCore.up(me, 1.4 * k), FIST_SLAM);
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
				danger(h, lanePoints(me, dir, length, halfWidth), locked);
				if (left == LOCK) KitCore.sound(h.level(), "block.anvil.place", KitCore.up(me, 1.4 * k), 1.8f, 0.6f);
				if (left <= 1) {
					cut(h, me, dir);
					beat++;
					boolean twice = exposed || h.rng().unit() < 0.6;
					if (beat == 1 && twice) left = Math.max(LOCK + 1, exposed ? 6 : 8);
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

	static final class PlateBreak implements KitAttack {
		final IronWardenKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		KitCore.Prop prop;
		Vec3 spot;
		double k, damage, push, lift, radius;
		int wind, jitter, settle, left, total, mode, leaveLeft, tick;
		boolean exposed, locked;

		private PlateBreak(IronWardenKit kit) { this.kit = kit; }

		static PlateBreak start(IronWardenKit kit, KitHost h, Rng rng, LivingEntity focus, boolean exposed) {
			Values v = h.values();
			if (KitCore.aimAt(h, focus, REACH) == null) return null;
			PlateBreak a = new PlateBreak(kit);
			a.focus = focus; a.exposed = exposed; a.k = bulk(h);
			a.damage = v.ranged("plate_break.damage", 14.0, 0.0, 1000.0);
			a.push = v.ranged("plate_break.push", 1.0, 0.0, 10.0);
			a.lift = v.ranged("plate_break.lift", 0.5, 0.0, 4.0);
			a.radius = v.ranged("plate_break.radius", 2.5, 0.5, 8.0) * a.k;
			a.wind = (int) v.ranged("plate_break.wind_up_ticks", 22.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("plate_break.wind_up_jitter", 6.0, 0.0, 100.0);
			a.settle = (int) v.ranged("plate_break.settle_ticks", 11.0, 2.0, 80.0);
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(aim, 0.6), 2.0, 8.0);
			a.spot = g != null ? g : aim;
			int wind = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, 0.2));
			if (exposed) wind = Math.max(LOCK + 2, wind * 3 / 4);
			a.left = wind;
			a.voices.play(KitCore.up(aim, 1.4 * a.k), PLATE_CUE);
			return a;
		}

		void trackProp(KitHost h, Vec3 s, int left) {
			if (prop == null) {
				KitCore.Pose pose = KitCore.Pose.blockCentred((float) (1.5 * k), (float) (0.9 * k), (float) (1.5 * k))
					.turned(KitCore.quat(0.2f, 1.0f, 0.1f, 0.5f));
				prop = KitCore.spawnBlock(h, "minecraft:iron_block", KitCore.up(s, 6.0 * k), 0f, 0f, pose,
					KitCore.Style.glowing(GLOW).glide(3));
			}
			if (prop != null) {
				double drop = Math.max(0.0, Math.min(1.0, left / (double) Math.max(1, total)));
				double bob = Math.sin(tick * 0.2) * 0.1;
				prop.glide(h, KitCore.up(s, 2.0 * k + 4.0 * k * drop + bob));
			}
		}

		void removeProp(KitHost h) {
			if (prop != null) { prop.remove(h); prop = null; }
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) {
						Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(aim, 0.6), 2.0, 8.0);
						spot = g != null ? g : aim;
					}
				}
				total = wind + jitter;
				trackProp(h, spot, left);
				danger(h, discPoints(spot, radius), locked);
				if (left == LOCK) KitCore.sound(h.level(), "block.beacon.power_select", KitCore.up(spot, 1.0), 2.0f, 0.6f);
				if (left <= 1) {
					KitCore.Blow blow = new KitCore.Blow((float) damage, true).push(push, lift);
					for (LivingEntity e : KitCore.within(h, spot, radius, 2.8 * k)) {
						if (KitCore.land(h, e, spot, blow)) hitSparks(h, e.position());
					}
					if (prop != null) prop.glide(h, KitCore.up(spot, 0.45 * k), 20f, 0f, true);
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xEEF2F7), KitCore.up(spot, 0.8), true);
					KitCore.blast(h, KitCore.up(spot, 0.6), PLATE_BLAST);
					KitCore.stage(h, new KitCore.Shockwave(spot, radius + 3.0, 14, AIM));
					KitCore.Debris.burst(h, "minecraft:iron_block", KitCore.up(spot, 0.5), 5, 0.5, 0.28f, h.rng());
					KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(radius * 0.6, 0.5, radius * 0.6)
						.speed(0.06).count(16), KitCore.up(spot, 0.5), true);
					voices.play(KitCore.up(spot, 0.5), PLATE_SLAM);
					mode = 1; leaveLeft = Math.max(2, settle);
				} else left--;
			} else {
				if (leaveLeft <= 1) {
					removeProp(h);
					voices.tick(h.level());
					return true;
				}
				leaveLeft--;
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) { removeProp(h); }
	}

	static final class ShieldWall implements KitAttack {
		final IronWardenKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 me;
		double k, damage, push, lift, radius, band, yawDeg;
		int wind, guard, left, mode, tick;
		boolean exposed, locked;

		private ShieldWall(IronWardenKit kit) { this.kit = kit; }

		static ShieldWall start(IronWardenKit kit, KitHost h, Rng rng, boolean exposed) {
			Values v = h.values();
			ShieldWall a = new ShieldWall(kit);
			a.me = h.entity().position();
			a.k = bulk(h);
			a.exposed = exposed;
			a.damage = v.ranged("shield_wall.damage", 11.0, 0.0, 500.0);
			a.push = v.ranged("shield_wall.push", 1.6, 0.0, 10.0);
			a.lift = v.ranged("shield_wall.lift", 0.3, 0.0, 4.0);
			a.radius = v.ranged("shield_wall.radius", 2.75, 0.5, 8.0) * a.k;
			a.band = v.ranged("shield_wall.band", 0.75, 0.1, 3.0) * a.k;
			a.wind = (int) v.ranged("shield_wall.wind_up_ticks", 14.0, 4.0, 100.0);
			a.guard = (int) v.ranged("shield_wall.guard_ticks", 50.0, 10.0, 200.0);
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, 3, 0.2));
			a.voices.play(KitCore.up(a.me, 1.6 * a.k), WALL_CUE);
			return a;
		}

		void burst(KitHost h) {
			KitCore.Blow blow = new KitCore.Blow((float) damage, false).push(push, lift);
			for (LivingEntity e : KitCore.within(h, me, radius + band, 2.6 * k)) {
				Vec3 at = e.position();
				double d = KitCore.flatDist(at, me);
				if (Math.abs(d - radius) > band) continue;
				if (KitCore.land(h, e, me, blow)) hitSparks(h, at);
			}
			Vec3 center = KitCore.up(me, 0.8);
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xEEF2F7), center, true);
			KitCore.puff(h, KitCore.Look.of("minecraft:enchanted_hit").spread(radius * 0.7, 0.4, radius * 0.7)
				.speed(0.06).count(16), center, true);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(radius * 0.5, 0.3, radius * 0.5)
				.speed(0.04).count(8), KitCore.up(me, 0.3), true);
			voices.play(KitCore.up(me, 1.4 * k), WALL_BURST);
			yawDeg = h.entity().getYRot();
			kit.shieldActive = true;
			kit.shieldYawDeg = yawDeg;
			int hold = exposed ? Math.max(10, guard * 4 / 5) : Math.max(10, guard);
			mode = 1; left = hold;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (mode == 0) {
				boolean locked = left <= LOCK;
				danger(h, ringPoints(me, radius, band), locked);
				if (left == LOCK) KitCore.sound(h.level(), "block.chain.place", KitCore.up(me, 1.2 * k), 2.0f, 0.6f);
				if (left <= 1) burst(h);
				else left--;
			} else if (mode == 1) {
				double rad = Math.toRadians(yawDeg);
				double[] forward = new double[] {-Math.sin(rad), Math.cos(rad)};
				Vec3 ground = KitCore.up(me, 0.16);
				KitCore.draw(h, LOCKED, KitCore.arc(ground, radius * 0.8, forward, 2.6, 16), true);
				KitCore.draw(h, AIM, KitCore.arc(ground, radius * 0.5, forward, 2.2, 10), false);
				if (tick % 5 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:glow").spread(radius * 0.4, 0.8 * k, radius * 0.4)
						.speed(0.02).count(3), KitCore.up(me, 1.4 * k), false);
				}
				if (left <= 1) {
					kit.shieldActive = false;
					voices.play(KitCore.up(me, 1.4 * k), WALL_DROP);
					mode = 2; left = 8;
				} else left--;
			} else {
				if (left <= 1) {
					kit.shieldActive = false;
					voices.tick(h.level());
					return true;
				}
				left--;
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) { kit.shieldActive = false; }
	}

	static final class VineGrasp implements KitAttack {
		final IronWardenKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double[] dir;
		double k, damage, pull, length, halfWidth;
		int slowness, wind, jitter, left, mode, leaveLeft, tick;
		boolean locked;

		private VineGrasp(IronWardenKit kit) { this.kit = kit; }

		static VineGrasp start(IronWardenKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			VineGrasp a = new VineGrasp(kit);
			a.focus = focus; a.k = bulk(h);
			a.damage = v.ranged("vine_grasp.damage", 13.0, 0.0, 1000.0);
			a.pull = v.ranged("vine_grasp.pull", 1.2, 0.0, 10.0);
			a.slowness = (int) Math.round(v.ranged("vine_grasp.slowness_seconds", 3.0, 0.0, 30.0) * 20.0);
			a.length = v.ranged("vine_grasp.length", 5.6, 1.0, 12.0) * a.k;
			a.halfWidth = v.ranged("vine_grasp.half_width", 0.75, 0.15, 4.0) * a.k;
			a.wind = (int) v.ranged("vine_grasp.wind_up_ticks", 15.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("vine_grasp.wind_up_jitter", 4.0, 0.0, 100.0);
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, 0.2));
			a.dir = KitCore.flatDir(me, aim);
			a.voices.play(KitCore.up(me, 1.2 * a.k), VINE_CUE);
			return a;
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
				danger(h, lanePoints(me, dir, length, halfWidth), locked);
				if (tick % 3 == 0) {
					int n = Math.max(4, (int) (length / 0.8));
					for (int i = 0; i < n; i++) {
						double f = (i + 0.5) / n;
						Vec3 at = KitCore.up(KitCore.ahead(me, dir, length * f), 0.2);
						double sway = Math.sin(tick * 0.3 + i) * halfWidth * 0.25;
						Vec3 side = new Vec3(-dir[1] * sway, 0.0, dir[0] * sway);
						KitCore.puff(h, KitCore.Look.of("minecraft:spore_blossom_air").spread(0.15, 0.2, 0.15).count(1),
							at.add(side), false);
					}
				}
				if (left == LOCK) KitCore.sound(h.level(), "block.roots.place", KitCore.up(me, 1.0 * k), 1.8f, 0.6f);
				if (left <= 1) {
					KitCore.Blow blow = new KitCore.Blow((float) damage, false);
					List<LivingEntity> struck = laneStruck(h, me, dir, length, halfWidth, 2.6 * k, blow);
					for (LivingEntity victim : struck) {
						Vec3 pos = victim.position();
						double[] to = KitCore.flatDir(pos, me);
						victim.push(to[0] * pull, 0.12, to[1] * pull);
						if (slowness > 0) KitCore.applyEffect(victim, "minecraft:slowness", slowness, 0);
					}
					int n = Math.max(5, (int) (length / 0.6));
					List<Vec3> pts = new ArrayList<>();
					for (int i = 0; i < n; i++) {
						pts.add(KitCore.up(KitCore.ahead(me, dir, length * i / (double) (n - 1)), 0.4));
					}
					KitCore.draw(h, KitCore.Look.of("minecraft:spore_blossom_air").spread(0.2, 0.2, 0.2).count(2), pts, true);
					KitCore.puff(h, KitCore.Look.block("minecraft:moss_block").spread(halfWidth, 0.2, halfWidth).speed(0.08).count(12),
						KitCore.up(KitCore.ahead(me, dir, length * 0.8), 0.3), true);
					voices.play(KitCore.up(me, 1.2 * k), VINE_SNAP);
					mode = 1; leaveLeft = 8;
				} else left--;
			} else {
				if (leaveLeft <= 1) { voices.tick(h.level()); return true; }
				leaveLeft--;
			}
			voices.tick(h.level());
			return false;
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.ironWardenPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.ironWardenRite();
	}
}
