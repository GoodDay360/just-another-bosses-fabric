package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Copper Timekeeper (rust/src/bosses/copper_golem): Clockwork Storm, five moves, dial. */
public final class CopperGolemKit implements Kit {
	static final int AIM = 0xD08A52;
	static final int LOCKED = 0xFFE45C;
	static final int LOCK = 8;
	static final int PULSE_GAP = 12;
	static final int RING_TICKS = 9;
	static final KitCore.Palette PALETTE = new KitCore.Palette(KitCore.Look.dust(AIM, 1.5f),
		KitCore.Look.dust(LOCKED, 1.9f), LOCK);

	static final KitCore.Blast ARC_BLAST = new KitCore.Blast(3.4f, "minecraft:explosion_emitter",
		"minecraft:entity.lightning_bolt.impact", new Object[] {"minecraft:electric_spark", 5},
		new Object[] {"minecraft:large_smoke", 2});
	static final KitCore.Blast TURN_BLAST = new KitCore.Blast(4.0f, "minecraft:explosion_emitter",
		"minecraft:entity.lightning_bolt.thunder", new Object[] {"minecraft:electric_spark", 5},
		new Object[] {"minecraft:large_smoke", 2});
	static final KitCore.Blast DEATH_BLAST = new KitCore.Blast(3.0f, "minecraft:explosion",
		"minecraft:block.copper_bulb.break", new Object[] {"minecraft:electric_spark", 4},
		new Object[] {"minecraft:large_smoke", 2});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "block.copper_bulb.turn_on", 0.6f, 4.5f),
		KitCore.hit(0, "block.bell.use", 0.55f, 4.0f),
		KitCore.roll(4, "block.copper_bulb.turn_on", 0.7f, 3.0f, 4, 3, 0.1f),
		KitCore.hit(14, "item.goat_horn.sound.2", 0.55f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.lightning_bolt.impact", 0.5f, 5.0f),
		KitCore.hit(0, "block.bell.resonate", 0.6f, 4.5f),
		KitCore.roll(0, "block.copper_bulb.turn_on", 0.6f, 3.5f, 4, 3, 0.1f),
		KitCore.hit(20, "item.goat_horn.sound.7", 0.5f, 5.0f),
		KitCore.hit(24, "entity.lightning_bolt.thunder", 0.6f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "block.copper_bulb.break", 0.5f, 5.0f),
		KitCore.hit(0, "block.bell.use", 0.55f, 4.5f),
		KitCore.roll(2, "block.copper_grate.break", 0.6f, 3.5f, 5, 3, -0.03f),
		KitCore.hit(18, "item.goat_horn.sound.3", 0.6f, 4.0f));

	static final KitCore.Note[] BELL_CALL = KitCore.score(
		KitCore.hit(0, "block.bell.use", 0.55f, 4.5f),
		KitCore.hit(0, "block.copper_bulb.turn_on", 0.6f, 3.5f),
		KitCore.roll(2, "block.bell.resonate", 0.6f, 3.5f, 3, 4, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.1", 0.55f, 3.5f));
	static final KitCore.Note[] BELL_STROKE = KitCore.score(
		KitCore.hit(0, "block.bell.use", 0.5f, 4.5f),
		KitCore.hit(0, "block.bell.resonate", 0.6f, 3.5f),
		KitCore.hit(1, "entity.lightning_bolt.impact", 0.75f, 3.0f));

	static final KitCore.Note[] RODS_CALL = KitCore.score(
		KitCore.hit(0, "block.copper_bulb.turn_on", 0.6f, 4.0f),
		KitCore.hit(0, "entity.lightning_bolt.thunder", 0.6f, 3.5f),
		KitCore.roll(3, "block.copper_grate.place", 0.65f, 3.0f, 4, 3, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.4", 0.55f, 3.5f));
	static final KitCore.Note[] RODS_PLANT = KitCore.score(
		KitCore.hit(0, "block.copper_grate.place", 0.6f, 4.0f),
		KitCore.hit(0, "entity.lightning_bolt.impact", 0.7f, 3.5f),
		KitCore.roll(2, "block.copper_bulb.turn_on", 0.7f, 3.0f, 3, 2, 0.1f));

	static final KitCore.Note[] ARC_CALL = KitCore.score(
		KitCore.hit(0, "block.copper_bulb.turn_on", 0.5f, 4.0f),
		KitCore.hit(0, "entity.lightning_bolt.impact", 0.7f, 3.5f),
		KitCore.roll(3, "block.copper_grate.break", 0.6f, 3.0f, 4, 2, 0.08f),
		KitCore.hit(10, "item.goat_horn.sound.3", 0.55f, 3.5f));
	static final KitCore.Note[] ARC_ZAP = KitCore.score(
		KitCore.hit(0, "entity.lightning_bolt.impact", 0.55f, 5.0f),
		KitCore.hit(0, "block.copper_bulb.break", 0.6f, 4.0f),
		KitCore.roll(1, "block.copper_grate.hit", 0.7f, 3.5f, 3, 2, 0.08f));

	static final KitCore.Note[] PULL_CALL = KitCore.score(
		KitCore.hit(0, "block.beacon.activate", 0.45f, 4.0f),
		KitCore.hit(0, "entity.warden.sonic_charge", 0.65f, 3.5f),
		KitCore.roll(4, "block.copper_bulb.turn_on", 0.6f, 3.0f, 4, 3, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.0", 0.55f, 3.5f));
	static final KitCore.Note[] PULL_PULL = KitCore.score(
		KitCore.hit(0, "entity.warden.sonic_charge", 0.5f, 5.0f),
		KitCore.roll(0, "block.beacon.hum", 0.6f, 3.5f, 4, 3, 0.05f),
		KitCore.hit(1, "block.copper_bulb.turn_off", 0.65f, 3.5f));

	static final KitCore.Note[] HAND_CALL = KitCore.score(
		KitCore.hit(0, "block.bell.resonate", 0.6f, 4.0f),
		KitCore.hit(0, "block.copper_bulb.turn_on", 0.6f, 3.5f),
		KitCore.roll(3, "block.copper_grate.place", 0.65f, 3.0f, 4, 3, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.5", 0.55f, 3.5f));
	static final KitCore.Note[] HAND_SWING = KitCore.score(
		KitCore.hit(0, "entity.player.attack.sweep", 0.5f, 5.0f),
		KitCore.hit(0, "block.bell.resonate", 0.65f, 4.0f),
		KitCore.roll(1, "block.copper_grate.hit", 0.7f, 4.0f, 3, 2, 0.08f));

	// ---- Presence / storm ----
	private final List<KitCore.Prop> pieces = new ArrayList<>();
	private double spin;
	private int tick;
	private KitCore.Playing turnSound;
	private KitCore.Playing introSound;
	private boolean stormInit;
	private int tollIn;
	private boolean marked;
	private int quick;
	private final List<Rod> rods = new ArrayList<>();
	private final List<StormMark> marks = new ArrayList<>();
	private LivingEntity lastTarget;
	private int lastAbility = -1;

	static final class Rod {
		Vec3 at;
		KitCore.Prop prop;
		int hitbox = -1;
		int left;
	}

	static final class StormMark {
		Vec3 at;
		double radius;
		int left;
		int total;
	}

	@Override
	public boolean handlesEnrage() {
		return true;
	}

	@Override
	public int enrageTicks(KitHost h) {
		return 44;
	}

	@Override
	public void init(KitHost h) {
		try {
			CompoundTag patch = new CompoundTag();
			patch.putLong("next_weather_age", Long.MAX_VALUE / 2);
			Fx.mergeEntityNbt(h.level().getServer(), h.entity(), patch);
		} catch (Throwable ignored) {
		}
	}

	@Override
	public double rate(int phase, float frac) {
		if (phase == 0) return 0.75;
		if (frac > 0.5f) return 0.85;
		return 1.25;
	}

	private int beatTicks(KitHost h) {
		return Math.max(12, (int) Math.round(h.values().ranged("storm.beat_seconds", 1.75, 0.5, 8.0) * 20.0));
	}

	private double beatRadius(KitHost h) {
		return h.values().ranged("storm.beat_radius", 2.75, 1.0, 5.0);
	}

	private float beatDamage(KitHost h) {
		return (float) h.values().ranged("storm.beat_damage", 8.5, 0.0, 1000.0);
	}

	private int rodTicks(KitHost h) {
		return (int) Math.round(h.values().ranged("storm.rod_seconds", 10.0, 2.0, 60.0) * 20.0);
	}

	private double rodRadius(KitHost h) {
		return h.values().ranged("storm.rod_radius", 2.95, 1.0, 5.0);
	}

	private void stormEnsure(KitHost h) {
		if (!stormInit) {
			stormInit = true;
			tollIn = beatTicks(h);
			marked = false;
			quick = 0;
		}
	}

	private void hasten(KitHost h, int n) {
		stormEnsure(h);
		quick += n;
	}

	private boolean plantRod(KitHost h, Vec3 at) {
		stormEnsure(h);
		int active = 0;
		for (Rod r : rods) if (r.hitbox >= 0) active++;
		if (active >= 8) return false;
		Rod rod = new Rod();
		rod.at = at;
		rod.prop = KitCore.spawnBlock(h, "minecraft:lightning_rod", KitCore.up(at, 0.5), 0f, 0f,
			KitCore.Pose.blockCentred(0.5f, 1.6f, 0.5f), KitCore.Style.glowing(LOCKED).glide(2));
		CompoundTag nbt = new CompoundTag();
		nbt.putFloat("width", 1.1f);
		nbt.putFloat("height", 1.9f);
		nbt.putByte("response", (byte) 1);
		ListTag tags = new ListTag();
		tags.add(StringTag.valueOf(Fx.FX_TAG));
		nbt.put("Tags", tags);
		Entity hit = Fx.summonHelper(h.level(), "minecraft:interaction", at, nbt);
		if (hit != null) {
			rod.hitbox = hit.getId();
			Strikes.watch(rod.hitbox);
		}
		rod.left = Math.max(20, rodTicks(h));
		rods.add(rod);
		return true;
	}

	private void stormTick(KitHost h, int tick) {
		stormEnsure(h);
		for (Rod rod : rods) {
			boolean broken = rod.hitbox >= 0 && Strikes.take(rod.hitbox);
			if (broken) {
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
				Vec3 at = KitCore.up(rod.at, 0.8);
				KitCore.puff(h, KitCore.Look.dust(AIM, 1.5f).spread(0.4, 0.7, 0.4).count(12), at, true);
				KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.3, 0.5, 0.3).count(8), at, true);
				KitCore.sound(h.level(), "minecraft:block.copper_grate.break", at, 2.6f, 0.9f);
				KitCore.sound(h.level(), "minecraft:block.copper_bulb.break", at, 2.2f, 0.8f);
				rod.left = 0;
				continue;
			}
			if (rod.hitbox < 0) continue;
			rod.left--;
			if (rod.left <= 0) {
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
				KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.3, 0.6, 0.3).count(8),
					KitCore.up(rod.at, 0.8), true);
			}
		}
		rods.removeIf(r -> r.hitbox < 0);
		int base = beatTicks(h);
		if (!marked && tollIn <= base / 2) {
			marked = true;
			Vec3 bossAt = h.entity().position();
			List<StormMark> fresh = new ArrayList<>();
			for (LivingEntity e : near(h, bossAt, 24.0)) {
				StormMark m = new StormMark();
				m.at = ground(h, e.position());
				m.radius = beatRadius(h);
				m.left = Math.max(1, tollIn);
				m.total = m.left;
				fresh.add(m);
			}
			for (Rod rod : rods) {
				if (rod.hitbox >= 0) {
					StormMark m = new StormMark();
					m.at = ground(h, rod.at);
					m.radius = rodRadius(h);
					m.left = Math.max(1, tollIn);
					m.total = m.left;
					fresh.add(m);
				}
			}
			marks.clear();
			marks.addAll(fresh);
			if (!marks.isEmpty()) {
				Vec3 g2 = ground(h, bossAt);
				KitCore.sound(h.level(), "minecraft:block.bell.resonate", KitCore.up(g2, 1.2), 2.0f, 0.8f);
			}
		}
		for (StormMark m : marks) {
			m.left--;
			int left = Math.max(1, m.left);
			PALETTE.draw(h, circlePoints(m.at, m.radius, left, m.total), left);
			if (tick % 3 == 0) {
				KitCore.puff(h, KitCore.Look.of("minecraft:electric_spark").spread(0.3, 0.1, 0.3).count(1),
					KitCore.up(m.at, 0.2), false);
			}
		}
		tollIn--;
		if (tollIn <= 0) {
			List<StormMark> struck = new ArrayList<>(marks);
			marks.clear();
			if (!struck.isEmpty()) {
				Vec3 bossAt = h.entity().position();
				Vec3 g3 = ground(h, bossAt);
				KitCore.sound(h.level(), "minecraft:block.bell.use", KitCore.up(g3, 1.5), 4.0f, 0.7f);
				KitCore.sound(h.level(), "minecraft:entity.lightning_bolt.thunder", KitCore.up(g3, 1.5), 2.5f, 0.6f);
				for (StormMark m : struck) {
					Vec3 at = m.at;
					double radius = m.radius;
					Vec3 g = ground(h, at);
					Vec3 strikePos = KitCore.up(g, 0.0);
					KitCore.lightningVisual(h.level(), strikePos);
					KitCore.Blow blow = new KitCore.Blow(beatDamage(h), true).push(0.4, 0.2);
					for (LivingEntity e : near(h, g, radius)) KitCore.land(h, e, g, blow);
					KitCore.puff(h, KitCore.Look.of("minecraft:electric_spark").spread(0.6, 0.4, 0.6).count(10),
						KitCore.up(g, 0.4), true);
					KitCore.stage(h, new KitCore.Shockwave(g, radius + 0.8, 5,
						KitCore.Look.of("minecraft:electric_spark").count(1)));
					KitCore.sound(h.level(), "minecraft:entity.lightning_bolt.impact", KitCore.up(g, 0.4), 2.6f, 0.8f);
				}
			}
			marked = false;
			tollIn = base;
			if (quick > 0) {
				quick--;
				tollIn = Math.max(10, base / 2);
			}
		}
	}

	private void stormRemove(KitHost h) {
		for (Rod r : rods) {
			if (r.prop != null) r.prop.remove(h);
			if (r.hitbox >= 0) {
				Strikes.forget(r.hitbox);
				Entity e = h.level().getEntity(r.hitbox);
				if (e != null) Fx.discardHelper(h.level(), e);
			}
		}
		rods.clear();
		marks.clear();
	}

	private void ensurePieces(KitHost h) {
		if (!pieces.isEmpty() || tick % 20 != 0) return;
		Vec3 eyes = h.entity().getEyePosition();
		for (int i = 0; i < 3; i++) {
			double a = i / 3.0 * KitCore.TAU;
			KitCore.Prop p = KitCore.spawnBlock(h, "minecraft:copper_bulb",
				new Vec3(eyes.x + 0.8 * Math.cos(a), eyes.y + 0.3, eyes.z + 0.8 * Math.sin(a)), 0f, 0f,
				KitCore.Pose.blockCentred(0.22f, 0.22f, 0.22f), KitCore.Style.glowing(AIM).glide(3));
			if (p != null) pieces.add(p);
		}
	}

	private void place(KitHost h) {
		Vec3 eyes = h.entity().getEyePosition();
		double width = h.entity().getBbWidth(), height = h.entity().getBbHeight();
		double radius = width * 0.8;
		double lift = height * 0.45;
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(tick * 0.12 + i * 1.6) * 0.08;
			pieces.get(i).glide(h, new Vec3(eyes.x + radius * Math.cos(a), eyes.y + lift + bob,
				eyes.z + radius * Math.sin(a)));
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		stormEnsure(h);
		introSound = new KitCore.Playing(ARRIVE);
		ensurePieces(h);
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		KitCore.stage(h, new KitCore.Shockwave(g, 6.5, 12, KitCore.Look.of("minecraft:electric_spark").count(2))
			.trail(KitCore.Look.of("minecraft:large_smoke")));
		KitCore.stage(h, new KitCore.Column(g, 8.0, 0.7, 8, 10,
			KitCore.Look.of("minecraft:electric_spark").spread(0.25, 0.4, 0.25).count(2)));
		KitCore.Debris.burst(h, "minecraft:copper_block", KitCore.up(g, 0.5), 5, 0.5, 0.28f, h.rng());
		KitCore.blast(h, KitCore.up(g, 0.6), DEATH_BLAST);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		tick++;
		stormEnsure(h);
		stormTick(h, tick);
		ensurePieces(h);
		spin += 0.12;
		if (tick % 2 == 0) place(h);
		Vec3 eyes = h.entity().getEyePosition();
		if (introSound != null && !introSound.tick(h.level(), eyes)) introSound = null;
		if (turnSound != null && !turnSound.tick(h.level(), eyes)) turnSound = null;
		if (tick % 3 == 0) {
			Vec3 at = h.entity().position();
			KitCore.puff(h, KitCore.Look.of("minecraft:electric_spark").spread(0.5, 0.6, 0.5).count(2), eyes, false);
			KitCore.puff(h, KitCore.Look.dust(AIM, 1.1f).spread(0.7, 0.08, 0.7).count(3),
				KitCore.up(at, 0.15), false);
		}
	}

	@Override
	public void enrageTick(KitHost h, int t, int total) {
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		if (t == 0) {
			turnSound = new KitCore.Playing(TURN);
			KitCore.stage(h, new KitCore.Vortex(KitCore.up(g, 0.2), 7.0, 4.0, 28, 6, true,
				KitCore.Look.of("minecraft:electric_spark").count(2)));
		}
		if (t < 32 && t % 3 == 0) {
			double k = t / 32.0;
			List<Vec3> pts = KitCore.ring(KitCore.up(g, 0.15), 6.5 * (1.0 - k) + 0.6, 22, t * 0.2);
			KitCore.draw(h, KitCore.Look.dust(LOCKED, 1.5f), pts, true);
		}
		if (t == 32) {
			hasten(h, 2);
			List<Vec3> ring = KitCore.ring(KitCore.up(g, 0.0), 2.6, 8, 0.0);
			KitCore.Spikes.erupt(h, "minecraft:copper_block", ring, 1.8f, 0.6f, 2, 18, 8, h.rng());
			KitCore.stage(h, new KitCore.Shockwave(g, 7.5, 10, KitCore.Look.of("minecraft:electric_spark").count(2))
				.trail(KitCore.Look.of("minecraft:large_smoke")));
			KitCore.blast(h, KitCore.up(g, 0.6), TURN_BLAST);
			KitCore.lightningVisual(h.level(), KitCore.up(g, 0.0));
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		for (KitCore.Prop p : new ArrayList<>(pieces)) {
			Vec3 from = p.position(h);
			if (from != null) {
				Vec3 v = new Vec3(h.rng().range(-0.1, 0.1), 0.24, h.rng().range(-0.1, 0.1));
				KitCore.Debris.fling(h, "minecraft:copper_block", from, v, g.y, 0.22f, h.rng());
			}
			p.remove(h);
		}
		pieces.clear();
		KitCore.Debris.burst(h, "minecraft:copper_block", KitCore.up(g, 0.5), 8, 0.6, 0.28f, h.rng());
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(g, 0.8), DEATH));
		KitCore.stage(h, new KitCore.Shockwave(g, 7.0, 12, KitCore.Look.of("minecraft:electric_spark").count(2))
			.trail(KitCore.Look.of("minecraft:large_smoke")));
		KitCore.stage(h, new KitCore.Column(g, 10.0, 0.7, 10, 12,
			KitCore.Look.of("minecraft:electric_spark").spread(0.25, 0.4, 0.25).count(2)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(g, 0.0), 6.5, 7.0, 5, 60,
			KitCore.Look.of("minecraft:electric_spark").count(2)));
		KitCore.blast(h, KitCore.up(g, 0.6), DEATH_BLAST);
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, pieces);
		stormRemove(h);
		stormInit = false;
		turnSound = null;
		introSound = null;
	}

	// ---- Aim helpers ----
	static Vec3 ground(KitHost h, Vec3 at) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(at, 1.0), 3.0, 8.0);
		return g != null ? g : at;
	}

	static List<Vec3> circlePoints(Vec3 at, double radius, int left, int total) {
		Vec3 g = KitCore.up(at, 0.12);
		int n = Math.max(12, Math.min(48, (int) (radius * 7.0)));
		List<Vec3> pts = new ArrayList<>(KitCore.ring(g, radius, n, 0.0));
		double grow = 1.0 - Math.max(left - 1, 0) / (double) Math.max(1, total);
		double inner = Math.max(radius * grow, 0.25);
		pts.addAll(KitCore.ring(g, inner, (int) (n * grow) + 4, left * 0.12));
		return pts;
	}

	static List<Vec3> sectorPoints(Vec3 apex, double[] dir, double radius, double width) {
		return KitCore.wedge(KitCore.up(apex, 0.12), dir, radius, width, 30);
	}

	static List<LivingEntity> near(KitHost h, Vec3 at, double radius) {
		AABB box = new AABB(at.x - radius, at.y - 1.0, at.z - radius, at.x + radius, at.y + 3.0, at.z + radius);
		List<LivingEntity> out = new ArrayList<>();
		for (Entity e : h.level().getEntities((Entity) null, box, e -> true)) {
			if (e instanceof LivingEntity le && KitCore.hits(h, le)
				&& KitCore.flatDist(le.position(), at) <= radius) out.add(le);
		}
		LivingEntity target = h.cx().target();
		if (target != null && target.isAlive() && KitCore.hits(h, target) && !out.contains(target)
			&& KitCore.flatDist(target.position(), at) <= radius) out.add(target);
		return out;
	}

	// ---- Brain ----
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
		if (pool.isEmpty()) return null;
		String[] sections = {"bell_toll", "rod_grid", "arc_discharge", "magnet_pull", "hour_hand"};
		Values v = h.values();
		double total = 0;
		double[] weights = new double[pool.size()];
		for (int i = 0; i < pool.size(); i++) {
			double w = v.ranged(sections[pool.get(i)] + ".weight", 1.0, 0.0, 100.0);
			if (pool.get(i) == lastAbility && pool.size() > 1) w *= 0.35;
			weights[i] = Math.max(0.0, w);
			total += weights[i];
		}
		if (total <= 0) return null;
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
			case 0 -> new BellToll(h, h.rng());
			case 1 -> new RodGrid().start(h, h.rng(), focus);
			case 2 -> ArcDischarge.start(h, h.rng(), enraged);
			case 3 -> MagnetPull.start(h, h.rng());
			case 4 -> HourHand.start(h, h.rng(), focus);
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastAbility = index;
		return attack;
	}

	// ---- Bell Toll ----
	final class BellToll implements KitAttack {
		Vec3 center;
		double radius;
		float damage;
		int strokes;
		int left, total;
		int phase;
		int stroke, t, gap;
		final List<Integer> struck = new ArrayList<>();
		boolean locked;
		final KitCore.Voices voices = new KitCore.Voices();
		int tail = 6;

		BellToll(KitHost h, Rng rng) {
			Values v = h.values();
			center = ground(h, h.entity().position());
			left = KitCore.windup(rng, 18, 5, 0.15) + LOCK;
			total = left;
			voices.play(KitCore.up(center, 1.0), BELL_CALL);
			radius = v.ranged("bell_toll.radius", 7.8, 3.0, 12.0);
			damage = (float) v.ranged("bell_toll.damage", 12.5, 0.0, 1000.0);
			strokes = (int) v.ranged("bell_toll.strokes", 3.0, 1.0, 5.0);
		}

		@Override
		public boolean tick(KitHost h) {
			if (phase == 0) {
				center = ground(h, h.entity().position());
				double k = 1.0 - left / (double) Math.max(1, total);
				PALETTE.draw(h, circlePoints(center, 1.4 + 2.6 * k, left, total), left);
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "minecraft:block.bell.resonate", KitCore.up(center, 1.2), 3.0f, 0.8f);
				}
				left--;
				if (left <= 0) {
					hasten(h, strokes);
					phase = 1;
					stroke = 0;
					t = 0;
					gap = 0;
				}
			} else if (phase == 1) {
				if (gap > 0) {
					gap--;
					voices.tick(h.level());
					return false;
				}
				double r = 1.4 + (radius - 1.4) * KitCore.easeOut(t / (double) RING_TICKS);
				if (t == 0) {
					struck.clear();
					voices.play(KitCore.up(center, 1.0), BELL_STROKE);
					KitCore.sound(h.level(), "minecraft:block.bell.use", KitCore.up(center, 1.2), 3.4f,
						0.9f + stroke * 0.12f);
				}
				List<Vec3> ring = KitCore.ring(KitCore.up(center, 0.14), r, 34, 0.0);
				KitCore.draw(h, KitCore.Look.dust(LOCKED, 1.7f), ring, true);
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.8, 0.3);
				for (LivingEntity e : near(h, center, r)) {
					if (struck.contains(e.getId())) continue;
					double d = KitCore.flatDist(e.position(), center);
					if (d >= r - 1.0 && d <= r) {
						struck.add(e.getId());
						KitCore.land(h, e, center, blow);
					}
				}
				int nextT = t + 1;
				if (nextT > RING_TICKS) {
					if (stroke + 1 < strokes) {
						stroke++;
						t = 0;
						gap = 5;
					} else {
						KitCore.stage(h, new KitCore.Shockwave(center, radius + 2.0, 9,
							KitCore.Look.dust(LOCKED, 1.4f)));
						phase = 2;
						tail = 6;
					}
				} else {
					t = nextT;
				}
			} else {
				tail--;
				if (tail <= 0) return true;
			}
			voices.tick(h.level());
			return false;
		}
	}

	// ---- Rod Grid ----
	final class RodGrid implements KitAttack {
		final List<Vec3> spots = new ArrayList<>();
		double markRadius;
		float damage;
		int left, total;
		boolean planted, locked;
		final KitCore.Voices voices = new KitCore.Voices();
		int tail = 6;
		int tick;

		RodGrid start(KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			double range = v.ranged("rod_grid.range", 30.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, range);
			if (target == null) return null;
			Vec3 centre = ground(h, target);
			double ring = v.ranged("rod_grid.ring", 4.4, 2.0, 8.0);
			int count = (int) v.ranged("rod_grid.count", 4.0, 1.0, 6.0);
			for (int i = 0; i < count; i++) {
				double ang = i / (double) Math.max(1, count) * KitCore.TAU + rng.unit() * 0.4;
				spots.add(ground(h, new Vec3(centre.x + ring * Math.cos(ang), centre.y, centre.z + ring * Math.sin(ang))));
			}
			left = KitCore.windup(rng, (int) v.ranged("rod_grid.wind_up_ticks", 18.0, 4.0, 200.0),
				(int) v.ranged("rod_grid.wind_up_jitter", 5.0, 0.0, 100.0), 0.15) + LOCK;
			total = left;
			voices.play(h.entity().getEyePosition(), RODS_CALL);
			markRadius = v.ranged("rod_grid.spark_radius", 2.0, 0.8, 6.0);
			damage = (float) v.ranged("rod_grid.damage", 8.5, 0.0, 1000.0);
			return this;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (!planted) {
				if (left > 0) {
					for (Vec3 at : spots) {
						PALETTE.draw(h, circlePoints(at, markRadius, left, total), left);
					}
					if (left == LOCK && !locked) {
						locked = true;
						Vec3 here = ground(h, h.entity().position());
						KitCore.sound(h.level(), "minecraft:block.copper_bulb.turn_on", KitCore.up(here, 1.0), 3.0f, 1.2f);
					}
					left--;
					if (left <= 0) {
						planted = true;
						for (Vec3 at : spots) {
							plantRod(h, at);
							KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.5, 0.25);
							for (LivingEntity e : near(h, at, markRadius)) KitCore.land(h, e, at, blow);
							KitCore.puff(h, KitCore.Look.of("minecraft:electric_spark").spread(0.4, 0.6, 0.4).count(14),
								KitCore.up(at, 0.8), true);
							KitCore.stage(h, new KitCore.Shockwave(at, 2.4, 6,
								KitCore.Look.of("minecraft:electric_spark").count(1)));
							KitCore.sound(h.level(), "minecraft:entity.lightning_bolt.impact", KitCore.up(at, 0.8), 2.6f, 0.9f);
							KitCore.sound(h.level(), "minecraft:block.copper_grate.place", KitCore.up(at, 0.5), 2.6f, 0.8f);
							voices.play(KitCore.up(at, 0.8), RODS_PLANT);
						}
					}
				}
			} else {
				tail--;
				if (tail <= 0) {
					voices.tick(h.level());
					return true;
				}
			}
			voices.tick(h.level());
			return false;
		}
	}

	// ---- Arc Discharge ----
	static final class ArcDischarge implements KitAttack {
		Vec3 center;
		double radius;
		float damage;
		int pulsesLeft;
		int left, total;
		int phase; // 0 windup, 1 between, 2 tail
		int betweenLeft;
		boolean locked;
		final KitCore.Voices voices = new KitCore.Voices();
		int tail = 6;
		int tick;

		static ArcDischarge start(KitHost h, Rng rng, boolean enraged) {
			Values v = h.values();
			ArcDischarge a = new ArcDischarge();
			a.center = ground(h, h.entity().position());
			a.left = KitCore.windup(rng, 16, 5, 0.2) + LOCK;
			a.total = a.left;
			a.voices.play(KitCore.up(a.center, 1.0), ARC_CALL);
			a.radius = v.ranged("arc_discharge.radius", 6.2, 2.0, 10.0);
			a.damage = (float) v.ranged("arc_discharge.damage", 10.5, 0.0, 1000.0);
			a.pulsesLeft = (int) v.ranged("arc_discharge.pulses", 2.0, 1.0, 4.0);
			a.phase = 0;
			return a;
		}

		void pulse(KitHost h, Rng rng) {
			KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.8, 0.35);
			KitCore.disc(h, center, radius, 3.2, blow, 0.65f);
			KitCore.blast(h, KitCore.up(center, 0.8), ARC_BLAST);
			KitCore.stage(h, new KitCore.Shockwave(center, radius + 1.5, 9,
				KitCore.Look.of("minecraft:electric_spark").count(2))
				.trail(KitCore.Look.of("minecraft:large_smoke")));
			for (int k = 0; k < 7; k++) {
				double a = k / 7.0 * KitCore.TAU + rng.unit() * 0.4;
				double[] dir = {Math.cos(a), Math.sin(a)};
				Vec3 from = KitCore.up(center, 0.8);
				Vec3 to = KitCore.ahead(from, dir, radius * rng.range(0.7, 1.0));
				KitCore.stage(h, new KitCore.Beam(from, to, 3,
					KitCore.Look.of("minecraft:electric_spark").count(2), 2.5));
			}
			KitCore.sound(h.level(), "minecraft:entity.lightning_bolt.impact", KitCore.up(center, 0.8), 3.4f, 0.7f);
			KitCore.sound(h.level(), "minecraft:block.copper_bulb.break", KitCore.up(center, 0.8), 3.0f, 0.8f);
			voices.play(KitCore.up(center, 0.8), ARC_ZAP);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (phase == 0) {
				center = ground(h, h.entity().position());
				PALETTE.draw(h, circlePoints(center, radius, left, total), left);
				if (tick % 3 == 0) {
					List<Vec3> pts = KitCore.ring(KitCore.up(center, 0.15),
						0.8 + 0.3 * Math.sin(tick * 0.4), 10, 0.0);
					KitCore.draw(h, KitCore.Look.of("minecraft:electric_spark"), pts, false);
				}
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "minecraft:block.copper_bulb.turn_on", KitCore.up(center, 0.8), 3.0f, 1.3f);
				}
				left--;
				if (left <= 0) {
					pulse(h, h.rng());
					pulsesLeft = Math.max(0, pulsesLeft - 1);
					if (pulsesLeft > 0) {
						phase = 1;
						betweenLeft = PULSE_GAP;
					} else {
						phase = 2;
						tail = 6;
					}
				}
			} else if (phase == 1) {
				center = ground(h, h.entity().position());
				int shown = Math.max(1, betweenLeft);
				PALETTE.draw(h, circlePoints(center, radius, shown, PULSE_GAP), shown);
				if (betweenLeft <= 1) {
					pulse(h, h.rng());
					pulsesLeft = Math.max(0, pulsesLeft - 1);
					if (pulsesLeft > 0) {
						phase = 1;
						betweenLeft = PULSE_GAP;
					} else {
						phase = 2;
						tail = 6;
					}
				} else {
					betweenLeft--;
				}
			} else {
				tail--;
				if (tail <= 0) {
					voices.tick(h.level());
					return true;
				}
			}
			voices.tick(h.level());
			return false;
		}
	}

	// ---- Magnet Pull ----
	static final class MagnetPull implements KitAttack {
		Vec3 center;
		double radius, strength;
		int left, total;
		int phase; // 0 charge, 1 pull, 2 tail
		int pullLeft, pullTotal;
		boolean locked;
		final KitCore.Voices voices = new KitCore.Voices();
		int tail = 5;
		int tick;

		static MagnetPull start(KitHost h, Rng rng) {
			Values v = h.values();
			MagnetPull a = new MagnetPull();
			a.center = ground(h, h.entity().position());
			a.left = KitCore.windup(rng, 18, 5, 0.15) + LOCK;
			a.total = a.left;
			a.voices.play(KitCore.up(a.center, 1.0), PULL_CALL);
			int pull = (int) Math.round(v.ranged("magnet_pull.pull_seconds", 0.85, 0.2, 3.0) * 20.0);
			a.radius = v.ranged("magnet_pull.radius", 9.5, 3.0, 14.0);
			a.strength = v.ranged("magnet_pull.pull_strength", 0.32, 0.0, 2.0);
			a.pullTotal = Math.max(4, pull);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (phase == 0) {
				center = ground(h, h.entity().position());
				double k = 1.0 - left / (double) Math.max(1, total);
				List<Vec3> outer = KitCore.ring(KitCore.up(center, 0.12), radius, 36, left * 0.1);
				PALETTE.draw(h, outer, left);
				for (int j = 0; j < 3; j++) {
					double r = radius * (1.0 - 0.28 * j) * (0.35 + 0.65 * k);
					List<Vec3> pts = KitCore.ring(KitCore.up(center, 0.15), Math.max(r, 0.5), 20,
						-left * (0.15 + 0.05 * j));
					KitCore.draw(h, KitCore.Look.dust(AIM, 1.1f), pts, false);
				}
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "minecraft:entity.warden.sonic_charge", KitCore.up(center, 0.8), 3.0f, 0.9f);
				}
				left--;
				if (left <= 0) {
					phase = 1;
					pullLeft = pullTotal;
					KitCore.stage(h, new KitCore.Vortex(KitCore.up(center, 0.2), radius, 2.4, pullTotal + 2, 7,
						true, KitCore.Look.of("minecraft:electric_spark").count(2)));
					voices.play(KitCore.up(center, 0.8), PULL_PULL);
				}
			} else if (phase == 1) {
				center = ground(h, h.entity().position());
				List<Vec3> ring = KitCore.ring(KitCore.up(center, 0.12), radius, 34, pullLeft * 0.2);
				KitCore.draw(h, KitCore.Look.dust(LOCKED, 1.5f), ring, true);
				for (LivingEntity e : near(h, center, radius)) {
					Vec3 at = e.position();
					double d = KitCore.flatDist(at, center);
					if (d < 1.2) continue;
					double[] dir = KitCore.flatDir(at, center);
					double k = strength * (0.55 + 0.45 * Math.max(0.0, Math.min(1.0, 1.0 - d / radius)));
					e.push(dir[0] * k, 0.015, dir[1] * k);
					if (tick % 2 == 0) {
						List<Vec3> trail = KitCore.line(KitCore.up(at, 0.7),
							KitCore.up(KitCore.ahead(at, dir, 1.6), 0.7), 5);
						KitCore.draw(h, KitCore.Look.dust(LOCKED, 1.1f), trail, false);
					}
				}
				pullLeft--;
				if (pullLeft <= 0) {
					phase = 2;
					tail = 5;
				}
			} else {
				tail--;
				if (tail <= 0) {
					voices.tick(h.level());
					return true;
				}
			}
			voices.tick(h.level());
			return false;
		}
	}

	// ---- Hour Hand ----
	static final class HourHand implements KitAttack {
		Vec3 center;
		double[] dir;
		double radius, halfWidth, range;
		float damage;
		LivingEntity focus;
		int left;
		int phase; // 0 aim, 1 sweep, 2 tail
		int sweepT, sweepTotal;
		final List<Integer> struck = new ArrayList<>();
		boolean locked;
		final KitCore.Voices voices = new KitCore.Voices();
		int tail = 6;
		int tick;

		static HourHand start(KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			double range = v.ranged("hour_hand.range", 26.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, range);
			if (target == null) return null;
			HourHand a = new HourHand();
			a.center = ground(h, h.entity().position());
			a.dir = KitCore.flatDir(a.center, target);
			a.left = KitCore.windup(rng, 18, 5, 0.15) + LOCK;
			a.voices.play(h.entity().getEyePosition(), HAND_CALL);
			int sweep = (int) Math.round(v.ranged("hour_hand.sweep_seconds", 1.15, 0.4, 4.0) * 20.0);
			a.range = range;
			a.focus = focus;
			a.radius = v.ranged("hour_hand.radius", 8.0, 3.0, 12.0);
			a.halfWidth = v.ranged("hour_hand.half_width", 0.9, 0.2, 4.0);
			a.damage = (float) v.ranged("hour_hand.damage", 12.5, 0.0, 1000.0);
			a.sweepTotal = Math.max(8, sweep);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (phase == 0) {
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range);
					if (target != null) {
						center = ground(h, h.entity().position());
						dir = KitCore.flatDir(center, target);
					}
				}
				PALETTE.draw(h, sectorPoints(center, dir, radius, Math.PI), left);
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "minecraft:block.copper_bell.resonate", KitCore.up(center, 1.0), 3.0f, 0.9f);
				}
				left--;
				if (left <= 0) {
					phase = 1;
					sweepT = 0;
					voices.play(KitCore.up(center, 1.0), HAND_SWING);
				}
			} else if (phase == 1) {
				double base = Math.atan2(dir[1], dir[0]);
				double half = Math.PI / 2.0;
				double prev = base - half + Math.PI * sweepT / sweepTotal;
				double next = base - half + Math.PI * (sweepT + 1) / sweepTotal;
				KitCore.draw(h, KitCore.Look.dust(AIM, 1.0f),
					KitCore.ring(KitCore.up(center, 0.1), radius * 0.35, 10, 0.0), false);
				KitCore.draw(h, KitCore.Look.dust(AIM, 1.1f),
					KitCore.ring(KitCore.up(center, 0.1), radius, 28, 0.0), false);
				double[] handDir = {Math.cos(next), Math.sin(next)};
				double[] perp = {-handDir[1], handDir[0]};
				Vec3 baseAt = KitCore.up(center, 0.7);
				Vec3 tip = KitCore.ahead(baseAt, handDir, radius);
				Vec3 edgeA = KitCore.ahead(baseAt, perp, halfWidth);
				Vec3 tipA = KitCore.ahead(tip, perp, halfWidth);
				double[] nPerp = {-perp[0], -perp[1]};
				Vec3 edgeB = KitCore.ahead(baseAt, nPerp, halfWidth);
				Vec3 tipB = KitCore.ahead(tip, nPerp, halfWidth);
				KitCore.Look blade = KitCore.Look.dust(LOCKED, 1.7f);
				KitCore.draw(h, blade, KitCore.line(baseAt, tip, 12), true);
				KitCore.draw(h, blade, KitCore.line(edgeA, tipA, 12), true);
				KitCore.draw(h, blade, KitCore.line(edgeB, tipB, 12), true);
				KitCore.stage(h, new KitCore.Slash(KitCore.up(center, 0.8), radius,
					new double[] {Math.cos(prev), Math.sin(prev)}, next - prev + 0.04, 2,
					KitCore.Look.dust(LOCKED, 1.5f).count(2), 3));
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(1.1, 0.4);
				for (LivingEntity e : near(h, center, radius)) {
					if (struck.contains(e.getId())) continue;
					Vec3 at = e.position();
					double dx = at.x - center.x, dz = at.z - center.z;
					double d = Math.sqrt(dx * dx + dz * dz);
					if (d > radius || at.y < center.y - 1.0 || at.y > center.y + 3.0) continue;
					double along = dx * handDir[0] + dz * handDir[1];
					double across = Math.abs(dx * perp[0] + dz * perp[1]);
					boolean inCorridor = along >= 0.0 && along <= radius && across <= halfWidth;
					double a = Math.atan2(dz, dx);
					while (a < -Math.PI) a += KitCore.TAU;
					double lo = prev, hi = next;
					while (lo < -Math.PI) {
						lo += KitCore.TAU;
						hi += KitCore.TAU;
					}
					boolean inSlice = false;
					for (double shift : new double[] {-KitCore.TAU, 0.0, KitCore.TAU}) {
						if (a + shift >= lo && a + shift <= hi + 0.06) inSlice = true;
					}
					if (inCorridor || inSlice) {
						struck.add(e.getId());
						KitCore.land(h, e, center, blow);
					}
				}
				sweepT++;
				if (sweepT >= sweepTotal) {
					phase = 2;
					tail = 6;
				}
			} else {
				tail--;
				if (tail <= 0) {
					voices.tick(h.level());
					return true;
				}
			}
			voices.tick(h.level());
			return false;
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.copperGolemPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.copperGolemRite();
	}
}
