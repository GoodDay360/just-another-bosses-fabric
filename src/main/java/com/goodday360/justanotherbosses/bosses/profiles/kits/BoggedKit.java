package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

/** Bogged Archer (rust/src/bosses/bogged): Shroud presence, four fen moves, prelude and rite. */
public final class BoggedKit implements Kit {
	static final int MOSS = 0x7FA33A;
	static final int BILE = 0xE8F06A;
	static final int LOCK = 8;
	static final KitCore.Palette PALETTE = new KitCore.Palette(KitCore.Look.dust(MOSS, 1.5f),
		KitCore.Look.dust(BILE, 1.8f), LOCK);
	static final KitCore.Blast FEN_BLAST = new KitCore.Blast(3.0f, "minecraft:explosion", "minecraft:block.mud.break",
		new Object[] {"minecraft:splash", 3}, new Object[] {"minecraft:spore_blossom_air", 2},
		new Object[] {"minecraft:large_smoke", 1});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.bogged.ambient", 0.5f, 4.0f),
		KitCore.hit(0, "block.mud.break", 0.5f, 3.0f),
		KitCore.roll(2, "entity.generic.splash", 0.6f, 2.5f, 3, 5, -0.05f),
		KitCore.hit(8, "item.goat_horn.sound.4", 0.5f, 3.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.bogged.hurt", 0.5f, 4.0f),
		KitCore.roll(0, "block.bubble_column.whirlpool_inside", 0.5f, 3.0f, 6, 8, 0.05f),
		KitCore.roll(10, "block.roots.break", 0.5f, 3.0f, 3, 10, 0.1f),
		KitCore.hit(44, "item.goat_horn.sound.4", 0.6f, 4.0f),
		KitCore.hit(45, "block.mud.break", 0.5f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.bogged.death", 0.5f, 4.0f),
		KitCore.roll(0, "block.mud.step", 0.5f, 3.0f, 8, 4, -0.02f),
		KitCore.roll(6, "block.bubble_column.upwards_inside", 0.5f, 3.0f, 4, 8, -0.05f),
		KitCore.hit(30, "ambient.underwater.exit", 0.5f, 3.0f));

	static final KitCore.Note[] LOOSE = KitCore.score(
		KitCore.hit(0, "item.crossbow.loading_end", 0.5f, 3.0f),
		KitCore.hit(6, "entity.skeleton.shoot", 0.5f, 4.0f),
		KitCore.hit(6, "item.crossbow.shoot", 0.6f, 3.0f),
		KitCore.roll(10, "entity.bogged.ambient", 0.6f, 2.0f, 2, 14, -0.05f));
	static final KitCore.Note[] FALL = KitCore.score(
		KitCore.hit(0, "entity.arrow.hit", 0.5f, 3.0f),
		KitCore.hit(0, "block.mud.place", 0.6f, 2.5f),
		KitCore.hit(1, "entity.generic.splash", 0.8f, 1.5f));

	static final KitCore.Note[] SNARE_CALL = KitCore.score(
		KitCore.hit(0, "entity.bogged.ambient", 0.5f, 3.5f),
		KitCore.roll(0, "block.roots.place", 0.5f, 3.0f, 5, 4, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.0", 0.6f, 2.5f));
	static final KitCore.Note[] SNARE_TEAR = KitCore.score(
		KitCore.hit(0, "block.roots.break", 0.5f, 4.0f),
		KitCore.roll(0, "block.mangrove_roots.break", 0.5f, 3.0f, 6, 2, 0.05f),
		KitCore.hit(0, "block.mud.break", 0.5f, 3.0f));

	static final KitCore.Note[] BLOOM_CALL = KitCore.score(
		KitCore.hit(0, "block.fungus.place", 0.5f, 3.0f),
		KitCore.roll(0, "block.shroomlight.place", 0.5f, 2.5f, 6, 5, 0.06f),
		KitCore.roll(16, "block.bubble_column.bubble_pop", 0.5f, 3.0f, 6, 3, 0.1f));
	static final KitCore.Note[] BLOOM_BURST = KitCore.score(
		KitCore.hit(0, "block.honey_block.break", 0.5f, 4.0f),
		KitCore.hit(0, "entity.generic.explode", 0.7f, 3.0f),
		KitCore.hit(1, "block.mud.break", 0.5f, 3.0f),
		KitCore.roll(3, "entity.bogged.ambient", 0.7f, 2.0f, 2, 6, 0.1f));

	static final KitCore.Note[] DRAW = KitCore.score(
		KitCore.hit(0, "item.crossbow.loading_start", 0.5f, 4.0f),
		KitCore.roll(0, "block.bubble_column.whirlpool_inside", 0.5f, 3.0f, 8, 4, 0.06f),
		KitCore.roll(8, "item.crossbow.loading_middle", 0.5f, 3.0f, 3, 8, 0.1f),
		KitCore.hit(14, "item.goat_horn.sound.6", 0.5f, 4.0f));
	static final KitCore.Note[] LOOSED = KitCore.score(
		KitCore.hit(0, "item.crossbow.shoot", 0.5f, 5.0f),
		KitCore.hit(0, "item.trident.riptide_3", 0.5f, 4.0f),
		KitCore.hit(1, "entity.generic.splash", 0.5f, 4.0f),
		KitCore.hit(4, "entity.player.splash.high_speed", 0.5f, 4.0f),
		KitCore.hit(6, "block.mud.break", 0.5f, 3.0f));

	private static final String[] MUSHROOMS = {"minecraft:red_mushroom", "minecraft:brown_mushroom",
		"minecraft:red_mushroom", "minecraft:brown_mushroom"};

	private final List<KitCore.Prop> props = new ArrayList<>();
	private boolean started;
	private int tick;
	private boolean big;
	private KitCore.Playing sound;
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
	public void dress(KitHost h) {
		LivingEntity e = h.entity();
		equip(e, EquipmentSlot.HEAD, Items.CHAINMAIL_HELMET, "Waterlogged Coif");
		equip(e, EquipmentSlot.CHEST, Items.CHAINMAIL_CHESTPLATE, "Moss-Covered Byrnie");
		equip(e, EquipmentSlot.LEGS, Items.CHAINMAIL_LEGGINGS, "Silt-Caked Greaves");
		equip(e, EquipmentSlot.FEET, Items.CHAINMAIL_BOOTS, "Drowned March");
		equip(e, EquipmentSlot.MAINHAND, Items.BOW, "The Fen's Answer");
	}

	private static void equip(LivingEntity e, EquipmentSlot slot, Item item, String name) {
		ItemStack stack = new ItemStack(item);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		e.setItemSlot(slot, stack);
	}

	private void ensure(KitHost h) {
		started = true;
		if (!props.isEmpty() || tick % 20 != 0) return;
		Vec3 at = h.entity().position();
		for (String item : MUSHROOMS) {
			KitCore.Prop p = KitCore.spawnItem(h, item, KitCore.up(at, 0.8), 0f, 0f,
				KitCore.Pose.sized(0.9f), KitCore.Style.lit().glide(3));
			if (p != null) props.add(p);
		}
	}

	private void circle(KitHost h, double radius, double height) {
		Vec3 at = h.entity().position();
		int n = Math.max(1, props.size());
		for (int i = 0; i < props.size(); i++) {
			double a = tick * 0.06 + i / (double) n * KitCore.TAU;
			double bob = Math.sin(tick * 0.1 + i * 1.7) * 0.15;
			props.get(i).glide(h, new Vec3(at.x + radius * Math.cos(a), at.y + height + bob,
				at.z + radius * Math.sin(a)), (float) Math.toDegrees(a) * 2.0f, 0.0f, true);
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		ensure(h);
		Vec3 at = h.entity().position();
		KitCore.stage(h, KitCore.scoreEffect(at, ARRIVE));
		KitCore.stage(h, new KitCore.Column(at, 6.0, 0.7, 6, 8,
			KitCore.Look.block("minecraft:mud").spread(0.2, 0.3, 0.2).count(3)));
		KitCore.stage(h, new KitCore.Shockwave(at, 7.0, 14, KitCore.Look.of("minecraft:splash").count(3))
			.trail(KitCore.Look.of("minecraft:spore_blossom_air")));
		List<Vec3> ring = KitCore.ring(at, 3.0, 8, h.rng().unit());
		KitCore.Spikes.erupt(h, "minecraft:mangrove_roots", ring, 2.6f, 0.5f, 6, 30, 14, h.rng());
		KitCore.blast(h, KitCore.up(at, 0.5), FEN_BLAST);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		ensure(h);
		tick++;
		if (tick % 2 == 0 && sound == null) {
			double size = KitCore.scaleFor(h, "bogged", "phase_" + (phase + 1), 1.81);
			circle(h, 1.3 * size, 0.5 * size);
		}
		if (enraged && !big) {
			big = true;
			for (KitCore.Prop p : props) p.pose(h, KitCore.Pose.sized(1.5f), 12);
		}
		Vec3 at = h.entity().position();
		double size = KitCore.scaleFor(h, "bogged", "phase_" + (phase + 1), 1.81);
		if (tick % 3 == 0) {
			KitCore.puff(h, KitCore.Look.of("minecraft:spore_blossom_air").spread(1.6, 1.2, 1.6).count(5),
				KitCore.up(at, 1.4), false);
			KitCore.puff(h, KitCore.Look.of("minecraft:cloud").spread(1.4, 0.05, 1.4).count(2),
				KitCore.up(at, 0.1), false);
			KitCore.puff(h, KitCore.Look.of("minecraft:falling_water").spread(0.4, 0.3, 0.4).count(2),
				KitCore.up(at, 2.6 * size), false);
		}
		if (enraged && tick % 5 == 0) {
			KitCore.puff(h, KitCore.Look.of("minecraft:spore").spread(3.0, 0.5, 3.0).count(6),
				KitCore.up(at, 3.0), false);
		}
	}

	@Override
	public void enrageTick(KitHost h, int t, int total) {
		Vec3 at = h.entity().position();
		if (t == 0) {
			sound = new KitCore.Playing(TURN);
			KitCore.stage(h, new KitCore.Vortex(at, 2.0, 4.0, 44, 6, false,
				KitCore.Look.of("minecraft:spore_blossom_air").count(2)));
		}
		if (sound != null && !sound.tick(h.level(), at)) sound = null;
		tick++;
		if (t % 2 == 0) {
			double grow = t > 44 ? 0.0 : 1.0;
			circle(h, 1.3 + 2.5 * KitCore.ease(Math.min(1.0, t / 40.0)) * grow, 0.5 + t * 0.03);
		}
		if (t == 10 || t == 20 || t == 30) {
			double k = t / 10.0;
			List<Vec3> ring = KitCore.ring(at, 2.5 * k, 6 + (int) (4 * k), h.rng().unit());
			KitCore.Spikes.erupt(h, "minecraft:mangrove_roots", ring, 2.0f + (float) k * 0.8f, 0.5f,
				5, 40 - t, 12, h.rng());
			KitCore.puff(h, KitCore.Look.block("minecraft:mud").spread(2.5 * k, 0.2, 2.5 * k).speed(0.2).count(30),
				at, true);
		}
		if (t == 45) {
			KitCore.blast(h, KitCore.up(at, 1.0), new KitCore.Blast(6.0f, "minecraft:explosion_emitter",
				"minecraft:block.mud.break", new Object[] {"minecraft:splash", 3},
				new Object[] {"minecraft:spore_blossom_air", 2}, new Object[] {"minecraft:large_smoke", 1}));
			KitCore.stage(h, new KitCore.Shockwave(at, 13.0, 18,
				KitCore.Look.of("minecraft:spore_blossom_air").count(3))
				.trail(KitCore.Look.of("minecraft:splash").count(2)));
			KitCore.stage(h, new KitCore.Shockwave(at, 9.0, 12, PALETTE.locked));
			KitCore.Debris.burst(h, "minecraft:mud", at, 8, 0.6, 0.45f, h.rng());
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 at = h.entity().position();
		for (KitCore.Prop p : new ArrayList<>(props)) {
			KitCore.stage(h, new KitCore.Keyframed(p, List.of(new int[] {16}),
				List.of(KitCore.Pose.sized(0.01f)), 0));
		}
		props.clear();
		KitCore.stage(h, KitCore.scoreEffect(at, DEATH));
		KitCore.stage(h, new KitCore.Rain(at, 5.0, 6.0, 8, 100, KitCore.Look.of("minecraft:spore").count(2)));
		KitCore.stage(h, new KitCore.Column(at, 3.0, 1.2, 20, 60,
			KitCore.Look.of("minecraft:bubble").spread(0.4, 0.2, 0.4).count(2)));
		List<Vec3> ring = KitCore.ring(at, 1.8, 7, h.rng().unit());
		KitCore.Spikes.erupt(h, "minecraft:mangrove_roots", ring, 3.2f, 0.45f, 14, 40, 20, h.rng());
		KitCore.puff(h, KitCore.Look.block("minecraft:mud").spread(1.5, 0.5, 1.5).speed(0.15).count(60),
			KitCore.up(at, 0.5), true);
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, props);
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
		boolean mini = h.profile().phases.size() > 1;
		if (mini && phase == 0 && h.profile().phase1Pool.length > 0) {
			for (int i : h.profile().phase1Pool) pool.add(i);
		} else if (phase == 0 && frac > 0.5f && h.profile().halfPool.length > 0) {
			for (int i : h.profile().halfPool) pool.add(i);
		} else {
			for (int i = 0; i < 4; i++) pool.add(i);
		}
		if (pool.isEmpty()) return null;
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
			case 0 -> FenRain.start(h, h.rng(), focus, enraged);
			case 1 -> Rootsnare.start(h, h.rng(), focus, enraged);
			case 2 -> SporeBloom.start(h, h.rng(), focus, enraged);
			case 3 -> DrowningShot.start(h, h.rng(), focus);
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastAbility = index;
		return attack;
	}

	static Vec3 ground(KitHost h, Vec3 at) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(at, 1.0), 3.0, 8.0);
		return g != null ? g : at;
	}

	static KitCore.Pose arrowPose(float scale) {
		return KitCore.Pose.sized(scale).turned(KitCore.quat(0f, 0f, 1f, (float) (-Math.PI / 4.0)));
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

	// ---- Fen Rain ----
	static final class FenRain implements KitAttack {
		static final int DROP = 4;
		static final class Falling {
			KitCore.Prop prop;
			Vec3 at;
			int t;
		}
		final List<KitCore.Mark> marks = new ArrayList<>();
		final List<Vec3> toPlace = new ArrayList<>();
		int placeIn = 8;
		final List<Falling> falling = new ArrayList<>();
		float damage;
		final KitCore.Voices voices = new KitCore.Voices();
		int t;

		static FenRain start(KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			Vec3 target = KitCore.aimAt(h, focus, v.ranged("fen_rain.range", 30.0, 4.0, 64.0));
			if (target == null) return null;
			int n = (int) Math.round(enraged
				? v.ranged("fen_rain.arrows_enraged", 7.0, 1.0, 16.0)
				: v.ranged("fen_rain.arrows", 5.0, 1.0, 16.0));
			Vec3 centre = ground(h, target);
			List<Vec3> spots = new ArrayList<>();
			spots.add(centre);
			for (int i = 1; i < n; i++) {
				double a = i * 2.4 + rng.unit() * 0.5;
				double r = 2.2 + i * 0.5;
				spots.add(ground(h, new Vec3(centre.x + r * Math.cos(a), centre.y, centre.z + r * Math.sin(a))));
			}
			java.util.Collections.reverse(spots);
			FenRain a = new FenRain();
			a.toPlace.addAll(spots);
			a.damage = (float) v.ranged("fen_rain.damage", 11.0, 0.0, 1000.0);
			a.voices.play(h.entity().getEyePosition(), LOOSE);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			t++;
			Vec3 eyes = h.entity().getEyePosition();
			if (t == 7) {
				KitCore.stage(h, new KitCore.Beam(eyes, KitCore.up(eyes, 18.0), 5,
					KitCore.Look.dust(MOSS, 1.2f), 2.0));
				KitCore.puff(h, KitCore.Look.of("minecraft:splash").spread(0.3, 0.3, 0.3).count(12), eyes, true);
			}
			placeIn--;
			if (placeIn <= 0 && !toPlace.isEmpty()) {
				Vec3 at = toPlace.remove(toPlace.size() - 1);
				int wind = KitCore.windup(h.rng(), 18, 5, 0.0) + LOCK;
				marks.add(new KitCore.Mark(at, 2.25, wind, 0));
				KitCore.sound(h.level(), "minecraft:block.moss.place", at, 2.0f, 0.5f);
				placeIn = 4;
			}
			for (KitCore.Mark mark : marks) {
				if (mark.left == DROP + 1) {
					Vec3 high = KitCore.up(mark.at, 14.0);
					KitCore.Prop prop = KitCore.spawnItem(h, "minecraft:arrow", high, 0f, 90f,
						arrowPose(2.2f), KitCore.Style.glowing(BILE).glide(DROP));
					Falling f = new Falling();
					f.prop = prop;
					f.at = mark.at;
					falling.add(f);
				}
			}
			for (Falling f : falling) {
				f.t++;
				if (f.t == 1 && f.prop != null) f.prop.glide(h, KitCore.up(f.at, 0.9), 0f, 90f, true);
				KitCore.puff(h, KitCore.Look.dust(MOSS, 1.0f).spread(0.05, 0.6, 0.05).count(3),
					KitCore.up(f.at, 14.0 - 3.0 * f.t), false);
			}
			List<KitCore.Mark> landed = KitCore.tickMarks(h, PALETTE, marks);
			for (KitCore.Mark mark : landed) {
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.5, 0.2);
				Vec3 from = KitCore.up(mark.at, 10.0);
				for (LivingEntity e : near(h, mark.at, mark.radius)) KitCore.land(h, e, from, blow);
				KitCore.puff(h, KitCore.Look.block("minecraft:mud").spread(0.6, 0.1, 0.6).speed(0.2).count(14),
					mark.at, true);
				KitCore.puff(h, KitCore.Look.of("minecraft:splash").spread(0.6, 0.2, 0.6).count(16),
					KitCore.up(mark.at, 0.2), true);
				KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.3, 0.3, 0.3).speed(0.4).count(10),
					KitCore.up(mark.at, 0.5), true);
				KitCore.stage(h, new KitCore.Shockwave(mark.at, 3.0, 5, KitCore.Look.of("minecraft:spore_blossom_air")));
				voices.play(mark.at, FALL);
				for (int i = 0; i < falling.size(); i++) {
					Falling f = falling.get(i);
					if (KitCore.flatDist(f.at, mark.at) < 0.01) {
						falling.remove(i);
						if (f.prop != null) {
							KitCore.stageLater(h, 0, new KitCore.Keyframed(f.prop,
								List.of(new int[] {14, 8}),
								List.of(arrowPose(2.2f), arrowPose(0.01f)), 0));
						}
						break;
					}
				}
			}
			voices.tick(h.level());
			return toPlace.isEmpty() && marks.isEmpty();
		}

		@Override
		public void cleanUp(KitHost h) {
			for (Falling f : falling) if (f.prop != null) f.prop.remove(h);
			falling.clear();
		}
	}

	// ---- Rootsnare ----
	static final class Rootsnare implements KitAttack {
		static final double SNARE_LENGTH = 18.0;
		static final double SNARE_HALF = 1.3;
		static final double SNARE_SPEED = 1.9;
		static final class Lane {
			Vec3 from;
			double[] dir;
			double head;
		}
		static final class Coil {
			Vec3 last;
			int still;
		}
		final List<Lane> lanes = new ArrayList<>();
		int left;
		float damage, snareDamage;
		int snareTicks, coilTicks;
		final Map<Integer, Coil> coils = new HashMap<>();
		final Map<Integer, LivingEntity> coilEntities = new HashMap<>();
		final List<Integer> struck = new ArrayList<>();
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		boolean enraged;
		int tick;

		static Rootsnare start(KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			if (KitCore.aimAt(h, focus, v.ranged("rootsnare.range", 24.0, 4.0, 64.0)) == null) return null;
			Rootsnare a = new Rootsnare();
			a.voices.play(h.entity().position(), SNARE_CALL);
			a.left = KitCore.windup(rng, 18, 7, 0.25) + LOCK;
			a.damage = (float) v.ranged("rootsnare.damage", 12.0, 0.0, 1000.0);
			a.snareDamage = (float) v.ranged("rootsnare.snare_damage", 9.0, 0.0, 1000.0);
			a.snareTicks = (int) Math.round(v.ranged("rootsnare.snare_seconds", 2.0, 0.0, 20.0) * 20.0);
			a.coilTicks = (int) v.ranged("rootsnare.coil_ticks", 16.0, 6.0, 80.0);
			a.focus = focus;
			a.enraged = enraged;
			a.aim(h);
			return a;
		}

		void aim(KitHost h) {
			Vec3 me = h.entity().position();
			Vec3 target = KitCore.aimAt(h, focus, 40.0);
			if (target == null) return;
			double[] dir = KitCore.flatDir(me, target);
			Vec3 from = KitCore.up(ground(h, me), 0.0);
			double[] angles = enraged ? new double[] {-0.55, 0.0, 0.55} : new double[] {0.0};
			lanes.clear();
			for (double a : angles) {
				Lane l = new Lane();
				l.from = from;
				l.dir = KitCore.turn(dir, a);
				l.head = 0.0;
				lanes.add(l);
			}
		}

		void coil(KitHost h, Rng rng) {
			List<ServerPlayer> fighters = h.cx().fighters(40.0);
			List<Integer> present = new ArrayList<>();
			for (ServerPlayer p : fighters) {
				int id = p.getId();
				Vec3 at = p.position();
				present.add(id);
				int ct = Math.max(1, coilTicks);
				Coil entry = coils.get(id);
				if (entry == null) {
					entry = new Coil();
					entry.last = at;
					entry.still = 0;
					coils.put(id, entry);
				}
				coilEntities.put(id, p);
				double moved = KitCore.flatDist(entry.last, at);
				entry.last = at;
				if (moved > 0.035) {
					if (entry.still > 0 && tick % 2 == 0) {
						KitCore.puff(h, KitCore.Look.block("minecraft:mangrove_roots").spread(0.4, 0.2, 0.4)
							.speed(0.1).count(5), KitCore.up(at, 0.3), true);
					}
					entry.still = 0;
				} else {
					entry.still++;
				}
				if (entry.still > 0) {
					double frac = Math.max(0.0, Math.min(1.0, entry.still / (double) ct));
					List<Vec3> ring = KitCore.ring(KitCore.up(at, 0.12), 0.5 + 1.0 * frac, 14, tick * 0.15);
					KitCore.draw(h, KitCore.Look.of("minecraft:spore_blossom_air"), ring, true);
					if (tick % 3 == 0) {
						KitCore.puff(h, KitCore.Look.block("minecraft:mangrove_roots").spread(0.35, 0.15, 0.35)
							.count(2), KitCore.up(at, 0.25), false);
					}
				}
				if (entry.still >= ct) {
					entry.still = 0;
					KitCore.Blow blow = new KitCore.Blow(snareDamage, false).push(0.0, 0.15);
					KitCore.land(h, p, at, blow);
					if (snareTicks > 0) KitCore.applyEffect(p, "minecraft:slowness", snareTicks, 3);
					List<Vec3> ring = KitCore.ring(at, 0.8, 4, rng.unit());
					KitCore.Spikes.erupt(h, "minecraft:mangrove_roots", ring, 1.8f, 0.4f, 2, 12, 8, rng);
					KitCore.puff(h, KitCore.Look.block("minecraft:mud").spread(0.5, 0.2, 0.5).speed(0.2).count(10),
						KitCore.up(at, 0.3), true);
					KitCore.sound(h.level(), "minecraft:block.roots.break", at, 2.0f, 0.8f);
				}
			}
			coils.keySet().removeIf(id -> !present.contains(id));
			coilEntities.keySet().removeIf(id -> !present.contains(id));
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			coil(h, h.rng());
			if (left > 0) {
				if (left > LOCK) aim(h);
				for (Lane lane : lanes) {
					List<Vec3> pts = new ArrayList<>(KitCore.strip(KitCore.up(lane.from, 0.1), lane.dir,
						SNARE_LENGTH, SNARE_HALF, 16, 3));
					pts.addAll(KitCore.line(KitCore.up(lane.from, 0.1),
						KitCore.up(KitCore.ahead(lane.from, lane.dir, SNARE_LENGTH), 0.1), 10));
					PALETTE.draw(h, pts, left);
				}
				if (left == LOCK && !lanes.isEmpty()) {
					KitCore.sound(h.level(), "minecraft:block.roots.break", lanes.get(0).from, 2.5f, 0.6f);
				}
				left--;
				if (left == 0 && !lanes.isEmpty()) voices.play(lanes.get(0).from, SNARE_TEAR);
			} else {
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.3, 0.95);
				boolean done = true;
				for (Lane lane : lanes) {
					if (lane.head >= SNARE_LENGTH) continue;
					done = false;
					double next = Math.min(lane.head + SNARE_SPEED, SNARE_LENGTH);
					Vec3 segFrom = KitCore.ahead(lane.from, lane.dir, lane.head);
					Vec3 mid = KitCore.ahead(lane.from, lane.dir, (lane.head + next) / 2.0);
					for (LivingEntity e : near(h, mid, SNARE_LENGTH)) {
						if (KitCore.onLane(segFrom, lane.dir, next - lane.head, SNARE_HALF, e.position())
							&& !struck.contains(e.getId())) {
							struck.add(e.getId());
							KitCore.land(h, e, segFrom, blow);
						}
					}
					Vec3 spot = KitCore.ahead(lane.from, lane.dir, next);
					double[] side = KitCore.turn(lane.dir, Math.PI / 2.0);
					List<Vec3> pts = List.of(
						KitCore.ahead(spot, side, h.rng().range(-0.5, 0.5)),
						KitCore.ahead(KitCore.ahead(spot, lane.dir, -0.8), side, h.rng().range(-0.6, 0.6)));
					KitCore.Spikes.erupt(h, "minecraft:mangrove_roots", pts, 2.4f, 0.55f, 2, 18, 10, h.rng());
					KitCore.puff(h, KitCore.Look.block("minecraft:mud").spread(0.6, 0.2, 0.6).speed(0.25).count(10),
						spot, true);
					KitCore.puff(h, KitCore.Look.of("minecraft:spore_blossom_air").spread(0.5, 0.8, 0.5).count(4),
						KitCore.up(spot, 1.0), false);
					lane.head = next;
				}
				if (done) {
					voices.tick(h.level());
					return true;
				}
			}
			voices.tick(h.level());
			return false;
		}
	}

	// ---- Spore Bloom ----
	static final class SporeBloom implements KitAttack {
		static final class Bloom {
			KitCore.Mark mark;
			KitCore.Prop cap, stem;
			boolean grown;
		}
		final List<Bloom> blooms = new ArrayList<>();
		float damage;
		final KitCore.Voices voices = new KitCore.Voices();
		int after = 7;

		static SporeBloom start(KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			double range = v.ranged("spore_bloom.range", 28.0, 4.0, 64.0);
			double radius = v.ranged("spore_bloom.radius", 5.0, 1.5, 10.0);
			Vec3 first = KitCore.aimAt(h, focus, range);
			if (first == null) return null;
			List<Vec3> spots = new ArrayList<>();
			spots.add(ground(h, first));
			if (enraged) {
				Vec3 other = null;
				for (ServerPlayer p : h.cx().fighters(range)) {
					if (KitCore.flatDist(p.position(), first) > radius * 2.0) {
						other = p.position();
						break;
					}
				}
				if (other == null) {
					double a = rng.unit() * KitCore.TAU;
					double r = radius * 1.8;
					other = new Vec3(first.x + r * Math.cos(a), first.y, first.z + r * Math.sin(a));
				}
				spots.add(ground(h, other));
			}
			SporeBloom a = new SporeBloom();
			int i = 0;
			for (Vec3 at : spots) {
				int wind = KitCore.windup(rng, 25, 7, 0.0) + LOCK + i * 10;
				a.voices.play(at, BLOOM_CALL);
				Bloom b = new Bloom();
				b.stem = KitCore.spawnBlock(h, "minecraft:mushroom_stem", at, (float) rng.range(0.0, 90.0), 0f,
					KitCore.Pose.block(0.6f, 0.01f, 0.6f), KitCore.Style.plain());
				b.cap = KitCore.spawnBlock(h, "minecraft:red_mushroom_block", KitCore.up(at, 0.2),
					(float) rng.range(0.0, 90.0), 0f, KitCore.Pose.block(0.2f, 0.1f, 0.2f),
					KitCore.Style.glowing(BILE));
				b.mark = new KitCore.Mark(at, radius, wind, 0);
				a.blooms.add(b);
				i++;
			}
			a.damage = (float) v.ranged("spore_bloom.damage", 10.5, 0.0, 1000.0);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			List<Vec3> burst = new ArrayList<>();
			for (Bloom b : blooms) {
				if (!b.grown) {
					b.grown = true;
					int total = Math.min(b.mark.total, 59);
					if (b.stem != null) b.stem.pose(h, KitCore.Pose.block(0.9f, 2.6f, 0.9f), total);
					if (b.cap != null) b.cap.pose(h, KitCore.Pose.block(4.2f, 1.2f, 4.2f).moved(-2.1f, 2.4f, -2.1f), total);
				}
				PALETTE.draw(h, b.mark.points(), b.mark.left);
				b.mark.left--;
				boolean landed = b.mark.left <= 0;
				if (!landed) {
					if (b.mark.left % 4 == 0) {
						KitCore.puff(h, KitCore.Look.of("minecraft:spore_blossom_air").spread(1.8, 0.4, 1.8).count(6),
							KitCore.up(b.mark.at, 3.4), false);
					}
				} else {
					b.mark.left = -1;
					burst.add(b.mark.at);
				}
			}
			for (Vec3 at : burst) {
				int i = 0;
				for (int j = 0; j < blooms.size(); j++) {
					Bloom b = blooms.get(j);
					if (b.mark.left < 0 && b.mark.at.equals(at)) {
						i = j;
						break;
					}
				}
				Bloom b = blooms.remove(i);
				KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.9, 0.5);
				KitCore.disc(h, at, b.mark.radius, 4.0, blow, 0.55f);
				if (b.cap != null) b.cap.remove(h);
				if (b.stem != null) b.stem.remove(h);
				KitCore.blast(h, KitCore.up(at, 2.5), new KitCore.Blast(5.5f, "minecraft:explosion",
					"minecraft:block.mud.break", new Object[] {"minecraft:splash", 3},
					new Object[] {"minecraft:spore_blossom_air", 2}, new Object[] {"minecraft:large_smoke", 1}));
				KitCore.stage(h, new KitCore.Shockwave(at, b.mark.radius + 2.0, 9,
					KitCore.Look.of("minecraft:spore_blossom_air").count(3))
					.trail(KitCore.Look.of("minecraft:composter")));
				KitCore.stage(h, new KitCore.Column(at, 7.0, 1.6, 6, 14,
					KitCore.Look.of("minecraft:spore").spread(0.6, 0.4, 0.6).count(2)));
				KitCore.puff(h, KitCore.Look.dust(BILE, 3.0f).spread(2.0, 1.5, 2.0).count(40),
					KitCore.up(at, 2.0), true);
				KitCore.Debris.burst(h, "minecraft:red_mushroom_block", KitCore.up(at, 2.0), 6, 0.55, 0.5f, h.rng());
				voices.play(at, BLOOM_BURST);
			}
			voices.tick(h.level());
			if (blooms.isEmpty()) {
				after--;
				if (after <= 0) return true;
			}
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			for (Bloom b : blooms) {
				if (b.cap != null) b.cap.remove(h);
				if (b.stem != null) b.stem.remove(h);
			}
			blooms.clear();
		}
	}

	// ---- Drowning Shot ----
	static final class DrowningShot implements KitAttack {
		static final double SHOT_LENGTH = 28.0;
		static final double SHOT_HALF = 1.65;
		LivingEntity focus;
		KitCore.Prop arrow;
		Vec3 from;
		double[] dir;
		int left;
		int flight = -1;
		float damage;
		final KitCore.Voices voices = new KitCore.Voices();

		static DrowningShot start(KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			Vec3 target = KitCore.aimAt(h, focus, v.ranged("drowning_shot.range", 30.0, 4.0, 64.0));
			if (target == null) return null;
			Vec3 me = h.entity().position();
			Vec3 eyes = h.entity().getEyePosition();
			DrowningShot a = new DrowningShot();
			a.focus = focus;
			a.dir = KitCore.flatDir(me, target);
			a.arrow = KitCore.spawnItem(h, "minecraft:arrow", KitCore.ahead(eyes, a.dir, 1.5),
				KitCore.yawOf(a.dir), 90f, arrowPose(0.2f), KitCore.Style.glowing(MOSS).glide(2));
			a.voices.play(eyes, DRAW);
			KitCore.stage(h, new KitCore.Vortex(KitCore.up(me, 0.5), 4.0, 2.0, 30, 5, true,
				KitCore.Look.of("minecraft:splash").count(3)));
			a.from = ground(h, me);
			a.left = KitCore.windup(rng, 25, 8, 0.2) + LOCK;
			a.damage = (float) v.ranged("drowning_shot.damage", 16.0, 0.0, 1000.0);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			Vec3 eyes = h.entity().getEyePosition();
			if (left > 0) {
				if (left > LOCK) {
					Vec3 me = h.entity().position();
					Vec3 target = KitCore.aimAt(h, focus, 48.0);
					if (target != null) {
						dir = KitCore.flatDir(me, target);
						from = ground(h, me);
					}
				}
				List<Vec3> pts = KitCore.strip(KitCore.up(from, 0.1), dir, SHOT_LENGTH, SHOT_HALF, 22, 4);
				PALETTE.draw(h, pts, left);
				if (arrow != null) {
					if (left % 6 == 0 || left == LOCK) arrow.pose(h, arrowPose(5.0f), 20);
					arrow.glide(h, KitCore.ahead(eyes, dir, 1.6), KitCore.yawOf(dir), 90f, true);
				}
				if (left % 2 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:bubble").spread(0.6, 0.6, 0.6).count(6),
						KitCore.ahead(eyes, dir, 1.6), true);
				}
				if (left == LOCK) KitCore.sound(h.level(), "minecraft:block.conduit.activate", from, 3.0f, 0.6f);
				left--;
				if (left == 0) {
					KitCore.Blow blow = new KitCore.Blow(damage, false).push(1.6, 0.6);
					KitCore.lane(h, from, dir, SHOT_LENGTH, SHOT_HALF, 3.0, blow);
					Vec3 end = KitCore.ahead(from, dir, SHOT_LENGTH);
					KitCore.stage(h, new KitCore.Beam(KitCore.up(from, 1.2), KitCore.up(end, 1.2), 8,
						KitCore.Look.of("minecraft:splash").spread(0.4, 0.4, 0.4).count(3), 3.0));
					KitCore.stage(h, new KitCore.Beam(KitCore.up(from, 1.0), KitCore.up(end, 1.0), 5,
						KitCore.Look.dust(BILE, 2.0f), 2.0));
					for (int k = 0; k < 6; k++) {
						Vec3 at = KitCore.ahead(from, dir, SHOT_LENGTH * (k + 0.5) / 6.0);
						KitCore.stageLater(h, k, new KitCore.Column(at, 4.0, 0.6, 3, 4,
							KitCore.Look.of("minecraft:splash").spread(0.2, 0.4, 0.2).count(4)));
					}
					KitCore.blast(h, KitCore.up(end, 0.5), new KitCore.Blast(5.0f, "minecraft:explosion_emitter",
						"minecraft:block.mud.break", new Object[] {"minecraft:splash", 3},
						new Object[] {"minecraft:spore_blossom_air", 2}, new Object[] {"minecraft:large_smoke", 1}));
					KitCore.Debris.burst(h, "minecraft:mud", end, 6, 0.55, 0.4f, h.rng());
					voices.play(from, LOOSED);
					flight = 0;
				}
			} else if (flight >= 0) {
				flight++;
				double k = Math.min(1.0, flight / 4.0);
				if (arrow != null) {
					arrow.glide(h, KitCore.up(KitCore.ahead(from, dir, SHOT_LENGTH * k), 1.2),
						KitCore.yawOf(dir), 90f, true);
				}
				if (flight == 16) {
					if (arrow != null) {
						KitCore.stage(h, new KitCore.Keyframed(arrow, List.of(new int[] {10}),
							List.of(arrowPose(0.01f)), 0));
						arrow = null;
					}
					return true;
				}
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			if (arrow != null) {
				arrow.remove(h);
				arrow = null;
			}
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.boggedPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.boggedRite();
	}
}
