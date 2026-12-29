package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Dune Husk (rust/src/bosses/husk): Drought moisture meter, four moves, prelude and rite. */
public final class HuskKit implements Kit {
	static final double REACH = 40.0;
	static final int AIM_RGB = 0xC98A2B;
	static final int LOCKED_RGB = 0xFFF3C4;
	static final int GLOW = 0xD9A441;
	static final int LOCK = 8;
	static final KitCore.Look AIM = KitCore.Look.dust(AIM_RGB, 1.3f);
	static final KitCore.Look LOCKED = KitCore.Look.dust(LOCKED_RGB, 1.6f);
	static final KitCore.Look SAND = KitCore.Look.block("minecraft:sand").spread(0.35, 0.25, 0.35).speed(0.06).count(5);
	static final KitCore.Look SLASH_LOOK = KitCore.Look.block("minecraft:sand").spread(0.2, 0.2, 0.2).count(1);
	static final KitCore.Blast SAND_BLAST = new KitCore.Blast(3.0f, "minecraft:explosion", "minecraft:block.sand.break",
		new Object[] {"minecraft:poof", 3}, new Object[] {"minecraft:large_smoke", 1});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.husk.ambient", 0.5f, 4.0f),
		KitCore.hit(0, "block.sand.break", 0.5f, 3.0f),
		KitCore.roll(3, "entity.husk.step", 0.55f, 2.5f, 3, 5, 0.05f),
		KitCore.hit(12, "item.goat_horn.sound.3", 0.55f, 3.5f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.husk.hurt", 0.5f, 4.0f),
		KitCore.roll(0, "entity.breeze.charge", 0.5f, 3.0f, 3, 6, 0.1f),
		KitCore.roll(4, "block.sand.break", 0.5f, 3.0f, 8, 4, 0.05f),
		KitCore.hit(44, "item.goat_horn.sound.5", 0.5f, 4.0f),
		KitCore.hit(46, "entity.husk.attack", 0.5f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.husk.death", 0.5f, 4.0f),
		KitCore.hit(0, "block.sand.break", 0.5f, 3.5f),
		KitCore.roll(4, "block.sand.break", 0.55f, 2.5f, 5, 5, -0.03f),
		KitCore.hit(16, "entity.breeze.wind_burst", 0.5f, 3.0f));

	static final KitCore.Note[] CLEAVE_CUE = KitCore.score(
		KitCore.hit(0, "entity.husk.ambient", 0.5f, 3.5f),
		KitCore.hit(0, "block.sand.break", 0.6f, 2.5f),
		KitCore.roll(4, "entity.husk.step", 0.6f, 2.0f, 2, 5, 0.05f));
	static final KitCore.Note[] CLEAVE_CUT = KitCore.score(
		KitCore.hit(0, "entity.husk.attack", 0.55f, 2.5f),
		KitCore.hit(0, "entity.player.attack.sweep", 0.65f, 2.5f));
	static final KitCore.Note[] CLEAVE_OVERHEAD = KitCore.score(
		KitCore.hit(0, "entity.husk.attack", 0.5f, 3.0f),
		KitCore.hit(1, "block.sand.break", 0.6f, 2.0f),
		KitCore.hit(2, "item.trident.hit_ground", 0.55f, 2.0f));
	static final KitCore.Note[] GRIP_CUE = KitCore.score(
		KitCore.hit(0, "entity.husk.ambient", 0.5f, 3.5f),
		KitCore.hit(0, "entity.breeze.inhale", 0.55f, 3.0f),
		KitCore.roll(4, "block.sand.break", 0.6f, 2.0f, 3, 5, 0.08f));
	static final KitCore.Note[] GRIP_GRAB = KitCore.score(
		KitCore.hit(0, "block.sand.break", 0.5f, 3.0f),
		KitCore.hit(0, "entity.breeze.shoot", 0.6f, 2.5f),
		KitCore.hit(2, "entity.husk.attack", 0.6f, 2.5f));
	static final KitCore.Note[] GRIP_FOLLOW = KitCore.score(
		KitCore.hit(0, "entity.husk.attack", 0.55f, 3.0f),
		KitCore.hit(0, "entity.player.attack.sweep", 0.6f, 2.5f));
	static final KitCore.Note[] SHROUD_CALL = KitCore.score(
		KitCore.hit(0, "entity.husk.ambient", 0.5f, 3.0f),
		KitCore.roll(0, "entity.breeze.charge", 0.55f, 2.8f, 5, 4, 0.08f),
		KitCore.hit(10, "item.goat_horn.sound.2", 0.6f, 3.0f));
	static final KitCore.Note[] SHROUD_RUN = KitCore.score(
		KitCore.hit(0, "entity.breeze.wind_burst", 0.6f, 2.0f),
		KitCore.roll(0, "entity.husk.step", 0.55f, 2.2f, 5, 3, 0.06f),
		KitCore.hit(1, "block.sand.break", 0.5f, 2.0f));
	static final KitCore.Note[] SHROUD_CATCH = KitCore.score(
		KitCore.hit(0, "block.sand.break", 0.55f, 3.0f),
		KitCore.hit(0, "entity.husk.attack", 0.55f, 3.2f),
		KitCore.hit(1, "entity.breeze.wind_burst", 0.6f, 2.6f));
	static final KitCore.Note[] TOMB_CUE = KitCore.score(
		KitCore.hit(0, "entity.husk.ambient", 0.45f, 4.0f),
		KitCore.hit(0, "block.sand.break", 0.5f, 3.0f),
		KitCore.roll(4, "block.soul_sand.break", 0.5f, 2.0f, 3, 6, 0.06f),
		KitCore.hit(12, "item.goat_horn.sound.6", 0.55f, 3.5f));
	static final KitCore.Note[] TOMB_ERUPT = KitCore.score(
		KitCore.hit(0, "block.sand.break", 0.45f, 3.5f),
		KitCore.hit(0, "item.mace.smash_ground", 0.6f, 3.0f),
		KitCore.hit(1, "block.suspicious_sand.break", 0.5f, 2.0f));
	static final KitCore.Note[] TOMB_ONE = KitCore.score(
		KitCore.hit(0, "block.sand.break", 0.5f, 3.0f),
		KitCore.hit(0, "entity.husk.step", 0.5f, 2.5f));

	private final List<KitCore.Prop> pieces = new ArrayList<>();
	private double spin, spread = 1.0;
	private boolean hot, started;
	private int tick;
	private KitCore.Playing turnSound;
	private LivingEntity lastTarget;
	private int lastAbility = -1;
	private final Map<Integer, Moisture> players = new HashMap<>();
	private int droughtTick;

	static final class Moisture {
		float moisture;
		int barIn, slowIn;
	}

	@Override
	public boolean handlesEnrage() {
		return true;
	}

	@Override
	public int enrageTicks(KitHost h) {
		return 60;
	}

	@Override
	public void dress(KitHost h) {
		LivingEntity e = h.entity();
		equip(e, EquipmentSlot.HEAD, Items.LEATHER_HELMET, "Sun-Bleached Helm");
		equip(e, EquipmentSlot.CHEST, Items.LEATHER_CHESTPLATE, "Sand-Worn Coat");
		equip(e, EquipmentSlot.LEGS, Items.LEATHER_LEGGINGS, "Dune-Treader's Legs");
		equip(e, EquipmentSlot.FEET, Items.LEATHER_BOOTS, "Thirsting Stride");
		equip(e, EquipmentSlot.MAINHAND, Items.IRON_SWORD, "The Last Drought");
	}

	private static void equip(LivingEntity e, EquipmentSlot slot, Item item, String name) {
		ItemStack stack = new ItemStack(item);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		e.setItemSlot(slot, stack);
	}

	static double bulk(KitHost h) {
		return Math.max(0.6, Math.min(4.0, h.entity().getBbHeight() / 1.95));
	}

	static List<Vec3> arcPoints(Vec3 center, double[] dir, double radius, double halfAngle) {
		Vec3 ground = KitCore.up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(KitCore.wedge(ground, dir, radius, halfAngle * 2.0, 30));
		pts.addAll(KitCore.arc(ground, radius * 0.58, dir, halfAngle * 2.0, 12));
		return pts;
	}

	static List<Vec3> lanePoints(Vec3 center, double[] dir, double length, double half) {
		Vec3 from = KitCore.up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(KitCore.strip(from, dir, length, half, 10, 3));
		Vec3 mid = KitCore.ahead(from, dir, length * 0.5);
		Vec3 side = new Vec3(-dir[1] * half, 0.0, dir[0] * half);
		pts.addAll(KitCore.line(mid.add(side), mid.subtract(side), 5));
		return pts;
	}

	static void drawDanger(KitHost h, List<Vec3> points, boolean locked) {
		KitCore.draw(h, locked ? LOCKED : AIM, points, true);
	}

	static void hitSparks(KitHost h, Vec3 at) {
		Vec3 mid = KitCore.up(at, 1.0);
		KitCore.puff(h, SAND, mid, true);
		KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.3, 0.3, 0.3).speed(0.05).count(4), mid, true);
	}

	static List<LivingEntity> hitArc(KitHost h, Vec3 center, double[] dir, double radius, double halfAngle,
			double height, KitCore.Blow blow) {
		double cos = Math.cos(halfAngle);
		List<LivingEntity> struck = new ArrayList<>();
		for (LivingEntity e : KitCore.within(h, center, radius, height)) {
			double[] to = KitCore.flatDir(center, e.position());
			if (to[0] * dir[0] + to[1] * dir[1] < cos) continue;
			if (KitCore.land(h, e, center, blow)) {
				struck.add(e);
				hitSparks(h, e.position());
			}
		}
		return struck;
	}

	static List<LivingEntity> hitDisc(KitHost h, Vec3 center, double radius, double height, KitCore.Blow blow) {
		List<LivingEntity> struck = new ArrayList<>();
		for (LivingEntity e : KitCore.within(h, center, radius, height)) {
			if (KitCore.land(h, e, center, blow)) {
				struck.add(e);
				hitSparks(h, e.position());
			}
		}
		return struck;
	}

	static List<LivingEntity> hitLane(KitHost h, Vec3 from, double[] dir, double length, double half,
			double height, KitCore.Blow blow) {
		Vec3 mid = KitCore.ahead(from, dir, length / 2.0);
		List<LivingEntity> struck = new ArrayList<>();
		for (LivingEntity e : KitCore.within(h, mid, length / 2.0 + half, height)) {
			Vec3 at = e.position();
			if (!KitCore.onLane(from, dir, length, half, at)) continue;
			if (at.y < from.y - 1.0 || at.y > from.y + height) continue;
			if (KitCore.land(h, e, from, blow)) {
				struck.add(e);
				hitSparks(h, at);
			}
		}
		return struck;
	}

	// ---- Drought ----
	private float droughtMax(KitHost h) {
		return (float) h.values().ranged("drought.max", 100.0, 10.0, 1000.0);
	}

	private void thirstBegin(KitHost h) {
		players.clear();
		droughtTick = 0;
	}

	private void thirstTick(KitHost h) {
		Values v = h.values();
		float max = (float) v.ranged("drought.max", 100.0, 10.0, 1000.0);
		float evap = (float) v.ranged("drought.evaporate_per_second", 2.2, 0.0, 50.0);
		float recover = (float) v.ranged("drought.recover_per_second", 12.0, 0.0, 200.0);
		int slowAmp = (int) v.ranged("drought.zero_slowness_amplifier", 1.0, 0.0, 4.0);
		double reach = v.ranged("drought.reach", 30.0, 4.0, 64.0);
		List<ServerPlayer> fighters = h.cx().fighters(reach);
		droughtTick++;
		Set<Integer> present = new HashSet<>();
		for (ServerPlayer p : fighters) {
			int id = p.getId();
			present.add(id);
			Moisture m = players.get(id);
			if (m == null) {
				m = new Moisture();
				m.moisture = max;
				players.put(id, m);
			}
			boolean wet = p.isInWater();
			BlockPos head = new BlockPos((int) Math.floor(p.getX()), (int) Math.floor(p.getY() + 1.0),
				(int) Math.floor(p.getZ()));
			boolean shade = !h.level().canSeeSky(head);
			m.moisture = Math.min(max, m.moisture);
			float dt = 1.0f / 20.0f;
			if (wet || shade) m.moisture = Math.min(max, m.moisture + recover * dt);
			else m.moisture = Math.max(0.0f, m.moisture - evap * dt);
			m.barIn--;
			if (m.barIn <= 0) {
				m.barIn = 10;
				BossUtil.actionBar(p, barText(m.moisture, max), barColor(m.moisture, max));
			}
			if (m.moisture <= 0.0f) {
				m.slowIn--;
				if (m.slowIn <= 0) {
					m.slowIn = 10;
					KitCore.applyEffect(p, "minecraft:slowness", 30, slowAmp);
				}
			} else {
				m.slowIn = 0;
			}
		}
		players.keySet().removeIf(id -> !present.contains(id));
		for (ServerPlayer p : fighters) {
			Moisture m = players.get(p.getId());
			if (m == null) continue;
			float frac = m.moisture / Math.max(1.0f, max);
			if (frac >= 0.35f) continue;
			Vec3 chest = KitCore.up(p.position(), 1.0);
			if (frac <= 0.0f) {
				if (droughtTick % 4 == 0) KitCore.puff(h, SAND, chest, false);
			} else if (droughtTick % 6 == 0) {
				KitCore.puff(h, KitCore.Look.dust(0xD9A441, 0.7f).spread(0.3, 0.5, 0.3).count(1), chest, false);
			}
		}
	}

	private static String barText(float moisture, float max) {
		float frac = Math.max(0.0f, Math.min(1.0f, moisture / Math.max(1.0f, max)));
		int filled = Math.min(10, (int) Math.ceil(frac * 10.0));
		String word = moisture <= 0.0f ? "Parched" : frac < 0.3f ? "Dry" : "Moisture";
		return word + " [" + "#".repeat(filled) + "-".repeat(10 - filled) + "]";
	}

	private static String barColor(float moisture, float max) {
		float frac = Math.max(0.0f, Math.min(1.0f, moisture / Math.max(1.0f, max)));
		if (moisture <= 0.0f) return "dark_red";
		if (frac < 0.3f) return "red";
		if (frac < 0.6f) return "yellow";
		return "gold";
	}

	private void thirstDrain(KitHost h, LivingEntity victim, float amount) {
		if (victim == null) return;
		Vec3 pos = victim.position();
		Moisture m = players.get(victim.getId());
		boolean emptied = false;
		if (m != null) {
			float before = m.moisture;
			m.moisture = Math.max(0.0f, m.moisture - Math.max(0.0f, amount));
			m.barIn = 0;
			emptied = before > 0.0f && m.moisture <= 0.0f;
		}
		Vec3 chest = KitCore.up(pos, 1.0);
		KitCore.puff(h, SAND, chest, true);
		if (emptied) {
			KitCore.puff(h, KitCore.Look.dust(0xFFF3C4, 1.6f).spread(0.4, 0.6, 0.4).count(8), chest, true);
		}
	}

	private void thirstClear(KitHost h) {
		int amp = (int) h.values().ranged("drought.zero_slowness_amplifier", 1.0, 0.0, 4.0);
		for (Integer id : players.keySet()) {
			Entity e = h.level().getEntity(id);
			if (e instanceof LivingEntity le && KitCore.hasEffect(le, "minecraft:slowness")
				&& KitCore.effectAmp(le, "minecraft:slowness") == amp) {
				KitCore.removeEffect(le, "minecraft:slowness");
			}
		}
		players.clear();
	}

	// ---- Presence ----
	private void ensure(KitHost h) {
		if (!started) {
			started = true;
			thirstBegin(h);
		}
		if (!pieces.isEmpty() || tick % 20 != 0) return;
		Vec3 feet = h.entity().position();
		double k = bulk(h);
		for (int i = 0; i < 4; i++) {
			String block = hot ? "minecraft:red_sandstone"
				: i % 2 == 0 ? "minecraft:chiseled_sandstone" : "minecraft:cut_sandstone";
			KitCore.Pose pose = KitCore.Pose.blockCentred(0.28f, 0.28f, 0.28f)
				.turned(KitCore.quat(0f, 1f, 0f, i * (float) (Math.PI / 2.0)));
			KitCore.Prop p = KitCore.spawnBlock(h, block, KitCore.up(feet, 1.1 * k), 0f, 0f, pose,
				KitCore.Style.glowing(hot ? 0xFF7A1A : GLOW).glide(2));
			if (p != null) pieces.add(p);
		}
		spread = 1.0;
	}

	private void place(KitHost h, double radius, double lift) {
		Vec3 feet = h.entity().position();
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(tick * 0.14 + i * 1.4) * 0.07;
			pieces.get(i).glide(h, new Vec3(feet.x + radius * Math.cos(a), feet.y + lift + bob,
				feet.z + radius * Math.sin(a)));
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		ensure(h);
		Vec3 feet = h.entity().position();
		double k = bulk(h);
		Vec3 chest = KitCore.up(feet, 1.2 * k);
		KitCore.stage(h, KitCore.scoreEffect(chest, ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(feet, 7.0, 14, SAND));
		KitCore.stage(h, new KitCore.Column(feet, 6.0, 0.7 * k, 8, 10,
			KitCore.Look.of("minecraft:poof").spread(0.2, 0.3, 0.2)));
		KitCore.blast(h, chest, SAND_BLAST);
		KitCore.Debris.burst(h, "minecraft:sand", feet, 6, 0.5, 0.4f, h.rng());
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		ensure(h);
		tick++;
		thirstTick(h);
		double size = Math.max(0.5, KitCore.scaleFor(h, "husk", "phase_" + (phase + 1), 1.59));
		spin += enraged ? 0.2 : 0.1;
		if (tick % 2 == 0) place(h, (enraged ? 1.35 : 1.1) * size, 1.15 * size);
		if (tick % 4 == 0) {
			Vec3 feet = h.entity().position();
			Vec3 body = KitCore.up(feet, 1.0 * size);
			KitCore.puff(h, KitCore.Look.block("minecraft:sand").spread(0.5, 0.6, 0.5).speed(0.03).count(2), body, false);
			KitCore.puff(h, KitCore.Look.dust(GLOW, 1.0f).spread(1.0, 0.8, 1.0).count(2), body, false);
			if (enraged) {
				KitCore.puff(h, KitCore.Look.dust(0xFF7A1A, 1.2f).spread(0.4, 0.8, 0.4).speed(0.02).count(2), body, false);
			}
		}
	}

	@Override
	public void enrageTick(KitHost h, int t, int total) {
		ensure(h);
		Vec3 feet = h.entity().position();
		double k = bulk(h);
		Vec3 chest = KitCore.up(feet, 1.2 * k);
		if (t == 0) {
			turnSound = new KitCore.Playing(TURN);
			KitCore.stage(h, new KitCore.Vortex(chest, 7.0, 4.0, 40, 6, true, SAND));
		}
		if (turnSound != null && !turnSound.tick(h.level(), chest)) turnSound = null;
		spin += 0.3;
		tick++;
		if (t < 44) spread = 1.0 + 3.0 * KitCore.easeOut(t / 30.0);
		else spread = 1.0 + 3.0 * (1.0 - KitCore.easeIn((t - 44) / 8.0));
		if (t % 2 == 0) place(h, 0.9 * spread * k, 1.1 + 0.35 * (spread - 1.0));
		if (t % 3 == 0) {
			KitCore.puff(h, KitCore.Look.block("minecraft:sand").spread(0.8 * spread, 0.8, 0.8 * spread)
				.speed(0.04).count(10), KitCore.up(feet, 1.4), true);
		}
		if (t == 44 && !hot) {
			hot = true;
			for (KitCore.Prop p : pieces) p.setBlock(h, "minecraft:red_sandstone");
		}
		if (t == 46) {
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xFFE9B0), KitCore.up(feet, 1.5), true);
			KitCore.blast(h, KitCore.up(feet, 1.0), new KitCore.Blast(5.0f, "minecraft:explosion_emitter",
				"minecraft:block.sand.break", new Object[] {"minecraft:poof", 3},
				new Object[] {"minecraft:large_smoke", 1}));
			KitCore.stage(h, new KitCore.Shockwave(feet, 11.0, 16, SAND));
			KitCore.stage(h, new KitCore.Column(feet, 11.0, 0.9, 6, 14,
				KitCore.Look.of("minecraft:poof").spread(0.2, 0.4, 0.2)));
			KitCore.Debris.burst(h, "minecraft:sand", feet, 8, 0.65, 0.45f, h.rng());
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 feet = h.entity().position();
		if (feet == null) {
			KitCore.Prop.removeAll(h, pieces);
			return;
		}
		Vec3 chest = KitCore.up(feet, 1.2);
		for (KitCore.Prop p : new ArrayList<>(pieces)) {
			Vec3 at = p.position(h);
			if (at != null) {
				Vec3 v = new Vec3(h.rng().range(-0.15, 0.15), 0.2, h.rng().range(-0.15, 0.15));
				KitCore.Debris.fling(h, "minecraft:sand", at, v, feet.y, 0.3f, h.rng());
			}
			p.remove(h);
		}
		pieces.clear();
		KitCore.stage(h, KitCore.scoreEffect(chest, DEATH));
		KitCore.stage(h, new KitCore.Column(feet, 14.0, 0.6, 26, 36,
			KitCore.Look.of("minecraft:campfire_signal_smoke").spread(0.2, 0.4, 0.2).speed(0.02)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(feet, 1.0), 5.0, 6.0, 6, 80,
			KitCore.Look.block("minecraft:sand").spread(0.2, 0.2, 0.2).count(1)));
		KitCore.blast(h, chest, SAND_BLAST);
		KitCore.Debris.burst(h, "minecraft:sand", feet, 10, 0.7, 0.45f, h.rng());
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, pieces);
		thirstClear(h);
		turnSound = null;
		started = false;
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
			case 0 -> DryCleave.start(this, h, h.rng(), focus, enraged);
			case 1 -> WitheringGrip.start(this, h, h.rng(), focus);
			case 2 -> SandShroud.start(this, h, h.rng(), focus, enraged);
			case 3 -> SandTomb.start(this, h, h.rng(), focus);
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastAbility = index;
		return attack;
	}

	static final class DryCleave implements KitAttack {
		final HuskKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double k;
		float damage, overhead, drain, overheadDrain;
		int beat, sweepSign, mode; // 0 wind,1 leave,2 done
		int left, subLeft;
		boolean enraged;
		int kind; // 0 arc,1 overhead
		double[] dir;

		private DryCleave(HuskKit kit) {
			this.kit = kit;
		}

		static DryCleave start(HuskKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			DryCleave a = new DryCleave(kit);
			a.damage = (float) v.ranged("dry_cleave.damage", 13.0, 0.0, 1000.0);
			a.overhead = (float) v.ranged("dry_cleave.overhead_damage", 16.0, 0.0, 1000.0);
			a.drain = (float) v.ranged("dry_cleave.drain", 26.0, 0.0, 200.0);
			a.overheadDrain = (float) v.ranged("dry_cleave.overhead_drain", 20.0, 0.0, 200.0);
			a.k = bulk(h);
			a.focus = focus;
			a.enraged = enraged;
			a.dir = KitCore.flatDir(me, aim);
			a.sweepSign = rng.unit() < 0.5 ? 1 : -1;
			a.left = Math.max(2, KitCore.windup(rng, 10, 5, 0.25));
			a.kind = 0;
			a.voices.play(KitCore.up(me, 1.4 * a.k), CLEAVE_CUE);
			return a;
		}

		void wind(KitHost h, int wind, int kind) {
			left = Math.max(2, wind);
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
			dir = aim != null ? KitCore.flatDir(me, aim) : new double[] {0.0, 1.0};
			this.kind = kind;
			mode = 0;
		}

		void afterArc(KitHost h, Rng rng) {
			beat++;
			sweepSign = -sweepSign;
			if (beat == 1) {
				int wind = rng.unit() < 0.3 ? KitCore.windup(rng, 14, 5, 0.0) : KitCore.windup(rng, 8, 4, 0.0);
				wind(h, wind, 0);
			} else if (beat == 2) {
				double extra = enraged ? 0.4 : 0.28;
				if (rng.unit() < extra) wind(h, KitCore.windup(rng, 12, 5, 0.3), 1);
				else {
					mode = 1;
					subLeft = 4;
				}
			} else {
				mode = 1;
				subLeft = 4;
			}
		}

		void cut(KitHost h, Vec3 me, int kind, double[] dir) {
			KitCore.Look slash = KitCore.Look.block("minecraft:sand").spread(0.2, 0.2, 0.2).count(1);
			if (kind == 0) {
				double radius = 2.8 * k;
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.5, 0.2);
				List<LivingEntity> struck = hitArc(h, me, dir, radius, 1.4, 3.2 * k, blow);
				for (LivingEntity v : struck) kit.thirstDrain(h, v, drain);
				KitCore.stage(h, new KitCore.Slash(KitCore.up(me, 0.9 * k), radius * 0.92, dir,
					sweepSign * 2.3, 6, slash, 2));
				KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(radius * 0.5, 0.2, radius * 0.5)
					.speed(0.04).count(6), KitCore.up(me, 0.4), true);
				voices.play(KitCore.up(me, 1.3 * k), CLEAVE_CUT);
			} else {
				double len = 3.5 * k, half = 0.75 * k;
				KitCore.Blow blow = new KitCore.Blow(overhead, false).push(0.7, 0.3);
				List<LivingEntity> struck = hitLane(h, me, dir, len, half, 3.2 * k, blow);
				for (LivingEntity v : struck) kit.thirstDrain(h, v, overheadDrain);
				Vec3 start = KitCore.ahead(me, dir, 0.5 * k);
				Vec3 end = KitCore.ahead(me, dir, len);
				KitCore.draw(h, SAND, KitCore.line(KitCore.up(start, 0.15), KitCore.up(end, 0.15), 12), true);
				KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(half, 0.15, half).speed(0.05).count(6),
					KitCore.up(end, 0.3), true);
				voices.play(KitCore.up(me, 1.3 * k), CLEAVE_OVERHEAD);
			}
		}

		@Override
		public boolean tick(KitHost h) {
			Vec3 me = h.entity().position();
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) dir = KitCore.flatDir(me, aim);
				}
				List<Vec3> pts = kind == 0 ? arcPoints(me, dir, 2.8 * k, 1.4)
					: lanePoints(me, dir, 3.5 * k, 0.75 * k);
				drawDanger(h, pts, locked);
				if (left == LOCK) {
					KitCore.sound(h.level(), "minecraft:block.sand.break", KitCore.up(me, 1.0 * k), 1.5f, 0.7f);
				}
				if (left <= 1) {
					cut(h, me, kind, dir);
					if (kind == 0) afterArc(h, h.rng());
					else {
						beat++;
						mode = 1;
						subLeft = 4;
					}
				} else left--;
			} else if (mode == 1) {
				if (subLeft <= 1) mode = 2;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 2;
		}
	}

	static final class WitheringGrip implements KitAttack {
		final HuskKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		final List<KitCore.Prop> props = new ArrayList<>();
		LivingEntity focus;
		double k, drag;
		float damage, drain, follow, followDrain;
		int mode; // 0 wind,1 follow,2 leave,3 done
		int left, subLeft, tick;
		double[] dir;

		private WitheringGrip(HuskKit kit) {
			this.kit = kit;
		}

		static WitheringGrip start(HuskKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			WitheringGrip a = new WitheringGrip(kit);
			a.damage = (float) v.ranged("withering_grip.damage", 12.0, 0.0, 1000.0);
			a.drain = (float) v.ranged("withering_grip.drain", 34.0, 0.0, 200.0);
			a.follow = (float) v.ranged("withering_grip.follow_damage", 14.0, 0.0, 1000.0);
			a.followDrain = (float) v.ranged("withering_grip.follow_drain", 26.0, 0.0, 200.0);
			a.drag = v.ranged("withering_grip.drag", 1.2, 0.0, 5.0);
			a.k = bulk(h);
			a.focus = focus;
			a.dir = KitCore.flatDir(me, aim);
			a.left = Math.max(2, KitCore.windup(rng, 11, 5, 0.2));
			a.voices.play(KitCore.up(me, 1.3 * a.k), GRIP_CUE);
			for (int i = 0; i < 3; i++) {
				KitCore.Pose pose = KitCore.Pose.blockCentred((float) (0.32 * a.k), (float) (0.32 * a.k),
					(float) (0.32 * a.k)).turned(KitCore.quat(0.3f, 1.0f, 0.2f, i * 0.9f));
				KitCore.Prop p = KitCore.spawnBlock(h, "minecraft:sand", KitCore.up(me, 1.0 * a.k), 0f, 0f,
					pose, KitCore.Style.glowing(GLOW).glide(2));
				if (p != null) a.props.add(p);
			}
			return a;
		}

		void removeProps(KitHost h) {
			for (KitCore.Prop p : props) p.remove(h);
			props.clear();
		}

		void placeHand(KitHost h, Vec3 me, double[] dir, double reach) {
			int n = Math.max(1, props.size());
			for (int i = 0; i < props.size(); i++) {
				double along = Math.min(1.0, reach * (0.35 + 0.3 * i / (double) n * 1.15));
				double wiggle = Math.sin(tick * 0.35 + i * 1.7) * 0.12 * k;
				double[] side = {-dir[1], dir[0]};
				Vec3 at = new Vec3(me.x + dir[0] * along + side[0] * wiggle,
					me.y + (0.9 + 0.12 * i) * k, me.z + dir[1] * along + side[1] * wiggle);
				props.get(i).glide(h, at);
			}
		}

		void grab(KitHost h, Rng rng, Vec3 me, double[] dir) {
			double len = 4.8 * k, half = 0.7 * k;
			KitCore.Blow blow = new KitCore.Blow(damage, false);
			List<LivingEntity> struck = hitLane(h, me, dir, len, half, 3.0 * k, blow);
			LivingEntity caught = null;
			for (LivingEntity v : struck) {
				kit.thirstDrain(h, v, drain);
				Vec3 at = v.position();
				double[] pull = KitCore.flatDir(at, me);
				v.push(pull[0] * drag, 0.22, pull[1] * drag);
				KitCore.puff(h, SAND, KitCore.up(at, 1.0), true);
				if (caught == null) caught = v;
			}
			Vec3 end = KitCore.ahead(me, dir, len);
			KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(half, 0.3 * k, half).speed(0.08).count(12),
				KitCore.up(end, 0.9 * k), true);
			KitCore.puff(h, SAND, KitCore.up(end, 0.8 * k), true);
			voices.play(end, GRIP_GRAB);
			removeProps(h);
			if (caught != null) {
				Vec3 tp = caught.position();
				focus = caught;
				dir = tp != null ? KitCore.flatDir(me, tp) : dir;
				this.dir = dir;
				left = Math.max(2, KitCore.windup(rng, 9, 4, 0.2));
				mode = 1;
				voices.play(KitCore.up(me, 1.2 * k), GRIP_FOLLOW);
			} else {
				mode = 2;
				subLeft = 6;
			}
		}

		void followCut(KitHost h, Vec3 me, double[] dir) {
			double radius = 2.8 * k;
			KitCore.Blow blow = new KitCore.Blow(follow, false).push(0.6, 0.25);
			List<LivingEntity> struck = hitArc(h, me, dir, radius, 1.4, 3.2 * k, blow);
			for (LivingEntity v : struck) kit.thirstDrain(h, v, followDrain);
			KitCore.stage(h, new KitCore.Slash(KitCore.up(me, 0.9 * k), radius * 0.92, dir, 2.2, 6,
				KitCore.Look.block("minecraft:sand").spread(0.2, 0.2, 0.2).count(1), 2));
			voices.play(KitCore.up(me, 1.3 * k), GRIP_FOLLOW);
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
				double len = 4.8 * k, half = 0.7 * k;
				drawDanger(h, lanePoints(me, dir, len, half), locked);
				placeHand(h, me, dir, len * 0.86);
				if (left == LOCK) {
					KitCore.sound(h.level(), "minecraft:entity.breeze.charge", KitCore.up(me, 1.2 * k), 1.6f, 0.7f);
				}
				if (left <= 1) grab(h, h.rng(), me, dir);
				else left--;
			} else if (mode == 1) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) dir = KitCore.flatDir(me, aim);
				}
				drawDanger(h, arcPoints(me, dir, 2.8 * k, 1.4), locked);
				if (left <= 1) {
					followCut(h, me, dir);
					mode = 2;
					subLeft = 6;
				} else left--;
			} else if (mode == 2) {
				if (subLeft <= 1) {
					removeProps(h);
					mode = 3;
				} else subLeft--;
			}
			voices.tick(h.level());
			return mode == 3;
		}

		@Override
		public void cleanUp(KitHost h) {
			removeProps(h);
		}
	}

	static final class SandShroud implements KitAttack {
		final HuskKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double k, range, radius, speed;
		float damage, drain;
		int windup, ticks, mode; // 0 wind,1 hunt,2 settle,3 done
		int left, total, subLeft, tick;
		double[] dir;
		final List<Integer> hit = new ArrayList<>();
		boolean warned;

		private SandShroud(HuskKit kit) {
			this.kit = kit;
		}

		static SandShroud start(HuskKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			SandShroud a = new SandShroud(kit);
			a.range = v.ranged("sand_shroud.range", 40.0, 8.0, 64.0);
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, a.range);
			if (aim == null) return null;
			a.radius = v.ranged("sand_shroud.radius", 1.7, 0.6, 4.0);
			a.speed = v.ranged("sand_shroud.speed", 0.125, 0.03, 0.5);
			double secs = v.ranged("sand_shroud.seconds", 3.2, 1.0, 8.0);
			a.ticks = (int) Math.round((secs + (enraged ? 0.8 : 0.0)) * 20.0);
			a.damage = (float) v.ranged("sand_shroud.damage", 13.0, 0.0, 1000.0);
			a.drain = (float) v.ranged("sand_shroud.drain", 20.0, 0.0, 200.0);
			int windup = (int) Math.round(v.ranged("sand_shroud.windup_seconds", 0.85, 0.2, 5.0) * 20.0);
			a.windup = enraged ? (int) Math.round(windup * 0.85) : windup;
			a.k = bulk(h);
			a.focus = focus;
			a.dir = KitCore.flatDir(me, aim);
			a.total = Math.max(LOCK + 3, KitCore.windup(rng, Math.max(a.windup - 4, LOCK + 3), 5, 0.25));
			a.left = a.total;
			a.voices.play(KitCore.up(me, 1.2 * a.k), SHROUD_CALL);
			return a;
		}

		static Vec3 ground(KitHost h, Vec3 spot) {
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(spot, 0.5), 2.0, 8.0);
			return g != null ? g : spot;
		}

		static List<Vec3> markPoints(Vec3 at, double radius, int left, int total) {
			Vec3 ground = KitCore.up(at, 0.12);
			int n = Math.max(12, Math.min(56, (int) (radius * 7.0)));
			List<Vec3> pts = new ArrayList<>(KitCore.ring(ground, radius, n, 0.0));
			double grow = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
			double inner = Math.max(0.22, radius * grow);
			pts.addAll(KitCore.ring(ground, inner, (int) (n * grow) + 4, left * 0.15));
			return pts;
		}

		void drawVortex(KitHost h, Vec3 at, double radius) {
			Vec3 ground = KitCore.up(at, 0.12);
			List<Vec3> outer = KitCore.ring(ground, radius, 24, tick * 0.12);
			drawDanger(h, outer, true);
			List<Vec3> inner = KitCore.ring(ground, radius * 0.52, 14, -tick * 0.3);
			KitCore.draw(h, KitCore.Look.dust(GLOW, 1.2f), inner, false);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Vec3 me = h.entity().position();
			double rad = radius * k;
			if (mode == 0) {
				if (left > LOCK) {
					Vec3 aim = KitCore.aimAt(h, focus, range * 1.5);
					if (aim != null) {
						dir = KitCore.flatDir(me, aim);
						float yaw = KitCore.yawOf(dir);
						h.entity().setYRot(yaw);
						h.entity().setYHeadRot(yaw);
						h.entity().setYBodyRot(yaw);
					}
				}
				Vec3 at = ground(h, me);
				List<Vec3> points = markPoints(at, rad, left, total);
				drawDanger(h, points, left <= LOCK);
				if (tick % 2 == 0) {
					List<Vec3> ring = KitCore.ring(KitCore.up(at, 0.25), rad * 0.86, 16, tick * 0.3);
					KitCore.draw(h, KitCore.Look.of("minecraft:poof").spread(0.1, 0.1, 0.1).count(1), ring, false);
				}
				if (!warned && left <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "minecraft:entity.breeze.charge", KitCore.up(at, 1.2), 1.8f, 1.1f);
				}
				if (left <= 1) {
					voices.play(KitCore.up(at, 1.0), SHROUD_RUN);
					mode = 1;
					this.left = ticks;
					hit.clear();
				} else left--;
			} else if (mode == 1) {
				Vec3 target = KitCore.aimAt(h, focus, range * 1.5);
				if (target != null) dir = KitCore.flatDir(me, target);
				double pace = speed * k;
				double stepLen = target != null ? Math.min(KitCore.flatDist(me, target), pace) : pace;
				Vec3 moved = KitCore.ahead(me, dir, stepLen);
				Vec3 at = ground(h, moved);
				h.entity().teleportTo(at.x, at.y, at.z);
				float yaw = KitCore.yawOf(dir);
				h.entity().setYRot(yaw);
				h.entity().setYHeadRot(yaw);
				h.entity().setYBodyRot(yaw);
				drawVortex(h, at, rad);
				KitCore.puff(h, SAND, KitCore.up(at, 0.5), false);
				if (tick % 2 == 0) {
					List<Vec3> swirl = KitCore.ring(KitCore.up(at, 0.35), rad * 0.8, 14, tick * 0.36);
					KitCore.draw(h, KitCore.Look.of("minecraft:poof").spread(0.12, 0.1, 0.12).count(1), swirl, false);
				}
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.6, 0.45);
				for (LivingEntity e : KitCore.within(h, at, rad, 2.8 * k)) {
					int id = e.getId();
					if (hit.contains(id)) continue;
					boolean took = KitCore.land(h, e, at, blow);
					hit.add(id);
					if (took) {
						kit.thirstDrain(h, e, drain);
						hitSparks(h, at);
						voices.play(KitCore.up(at, 0.8), SHROUD_CATCH);
					}
				}
				if (left <= 1) {
					mode = 2;
					subLeft = 12;
				} else left--;
			} else if (mode == 2) {
				if (subLeft % 4 == 0) KitCore.puff(h, SAND, KitCore.up(me, 0.2), false);
				if (subLeft <= 1) mode = 3;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 3;
		}
	}

	static final class SandTomb implements KitAttack {
		static final int STAGGER = 3;
		final HuskKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		final List<Vec3> pits = new ArrayList<>();
		LivingEntity focus;
		double k, radius;
		float damage, eruptDrain, drainPerSecond;
		int pitsCount, quicksand, mode; // 0 wind,1 erupt,2 well,3 done
		int left, subLeft, tick;
		Vec3 aim;
		double[] dir;
		boolean locked;

		private SandTomb(HuskKit kit) {
			this.kit = kit;
		}

		static SandTomb start(HuskKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			SandTomb a = new SandTomb(kit);
			a.damage = (float) v.ranged("sand_tomb.damage", 12.0, 0.0, 1000.0);
			a.eruptDrain = (float) v.ranged("sand_tomb.erupt_drain", 18.0, 0.0, 200.0);
			a.drainPerSecond = (float) v.ranged("sand_tomb.drain_per_second", 12.0, 0.0, 200.0);
			a.pitsCount = (int) v.ranged("sand_tomb.pits", 3.0, 1.0, 5.0);
			a.radius = v.ranged("sand_tomb.radius", 1.75, 0.5, 5.0);
			a.quicksand = (int) v.ranged("sand_tomb.quicksand_ticks", 44.0, 10.0, 200.0);
			a.k = bulk(h);
			a.focus = focus;
			a.dir = KitCore.flatDir(me, aim);
			a.aim = aim;
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, 17, 5, 0.25));
			a.voices.play(KitCore.up(me, 1.3 * a.k), TOMB_CUE);
			a.layout(h, aim, a.dir);
			return a;
		}

		void layout(KitHost h, Vec3 aim, double[] dir) {
			int n = Math.max(1, pitsCount);
			double[] side = {-dir[1], dir[0]};
			double offset = 2.4 * k;
			pits.clear();
			Vec3 center = groundAt(h, aim.x, aim.z, aim.y);
			if (n == 1) pits.add(center);
			else {
				for (int i = 0; i < n; i++) {
					double step = Math.round(i - (n - 1) / 2.0);
					step = Math.max(-2.0, Math.min(2.0, step));
					double x = center.x + side[0] * offset * step;
					double z = center.z + side[1] * offset * step;
					pits.add(groundAt(h, x, z, center.y));
				}
			}
		}

		Vec3 groundAt(KitHost h, double x, double z, double y) {
			Vec3 g = BossUtil.groundBelow(h.level(), new Vec3(x, y + 1.5, z), 3.0, 6.0);
			return g != null ? g : new Vec3(x, y, z);
		}

		void drawPit(KitHost h, int i, int left, int total) {
			double rad = radius * k;
			Vec3 ground = KitCore.up(pits.get(i), 0.12);
			double frac = 1.0 - left / (double) Math.max(1, total);
			List<Vec3> pts = new ArrayList<>(KitCore.ring(ground, rad, 22, 0.0));
			pts.addAll(KitCore.ring(ground, Math.max(rad * Math.max(0.0, frac), 0.25),
				Math.min(18, (int) (18.0 * frac) + 4), tick * 0.12 + i));
			drawDanger(h, pts, left <= LOCK);
		}

		void erupt(KitHost h, Rng rng, int i) {
			Vec3 at = pits.get(i);
			double rad = radius * k;
			KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.55, 0.35);
			List<LivingEntity> struck = hitDisc(h, at, rad, 2.6 * k, blow);
			for (LivingEntity v : struck) kit.thirstDrain(h, v, eruptDrain);
			KitCore.Spikes.erupt(h, "minecraft:sand", List.of(KitCore.up(at, 0.05)),
				(float) (1.1 * k), (float) (0.8 * k), 5, 8, 7, rng);
			KitCore.stage(h, new KitCore.Column(at, 3.6 * k, 0.55 * k, 4, 6, SAND));
			KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(rad * 0.6, 0.3, rad * 0.6)
				.speed(0.08).count(10), KitCore.up(at, 0.4), true);
		}

		void quicksand(KitHost h) {
			double rad = radius * k;
			for (int i = 0; i < pits.size(); i++) {
				Vec3 pit = pits.get(i);
				Vec3 ground = KitCore.up(pit, 0.1);
				KitCore.draw(h, SAND, KitCore.ring(ground, rad * 0.75, 14, tick * 0.18 + i), true);
				List<LivingEntity> victims = KitCore.within(h, pit, rad, 2.6 * k);
				for (LivingEntity v : victims) {
					kit.thirstDrain(h, v, drainPerSecond * 0.5f);
					KitCore.applyEffect(v, "minecraft:slowness", 25, 1);
				}
			}
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Vec3 me = h.entity().position();
			if (mode == 0) {
				if (!locked) {
					if (left > LOCK) {
						Vec3 target = KitCore.aimAt(h, focus, REACH * 1.5);
						if (target != null) {
							dir = KitCore.flatDir(me, target);
							aim = target;
							layout(h, aim, dir);
						}
					} else locked = true;
				}
				int total = STAGGER * Math.max(0, pitsCount - 1) + LOCK + 2;
				int n = pits.size();
				for (int i = 0; i < n; i++) {
					int ownLeft = left + i * STAGGER;
					drawPit(h, i, Math.max(1, ownLeft), Math.max(1, Math.max(ownLeft, total)));
				}
				if (left == LOCK) {
					KitCore.sound(h.level(), "minecraft:block.sand.break", KitCore.up(aim, 0.5), 2.0f, 0.5f);
				}
				if (left <= 1) {
					voices.play(KitCore.up(aim, 0.5), TOMB_ERUPT);
					mode = 1;
					subLeft = 0;
				} else left--;
			} else if (mode == 1) {
				int n = pits.size();
				int spread = STAGGER;
				int t = subLeft;
				for (int i = 0; i < n; i++) {
					int when = i * spread;
					if (t == when) {
						erupt(h, h.rng(), i);
						voices.play(KitCore.up(pits.get(i), 0.3), TOMB_ONE);
					} else if (when > t) {
						drawPit(h, i, when - t, spread * n);
					}
				}
				int last = Math.max(0, n - 1) * spread;
				if (t >= last) {
					mode = 2;
					this.left = quicksand;
				} else subLeft = t + 1;
			} else if (mode == 2) {
				if (left <= 1) {
					voices.tick(h.level());
					return true;
				}
				if (left % 10 == 0) quicksand(h);
				left--;
			}
			voices.tick(h.level());
			return mode == 3;
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.huskPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.huskRite();
	}
}
