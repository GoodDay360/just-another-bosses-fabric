package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Molten Cube (rust/src/bosses/magma_cube): Crust & Core, five moves, prelude and rite. */
public final class MagmaKit implements Kit {
	static final int AIM = 0xFFB347;
	static final int LOCKED = 0xFF4A1E;
	static final int LOCK = 8;
	static final KitCore.Palette PALETTE = new KitCore.Palette(KitCore.Look.dust(AIM, 1.5f),
		KitCore.Look.dust(LOCKED, 1.9f), LOCK);
	static final KitCore.Blast HEAT_BLAST = new KitCore.Blast(3.2f, "minecraft:explosion", "minecraft:block.lava.pop",
		new Object[] {"minecraft:flame", 4}, new Object[] {"minecraft:lava", 2},
		new Object[] {"minecraft:large_smoke", 1});
	static final KitCore.Blast TURN_BLAST = new KitCore.Blast(4.5f, "minecraft:explosion_emitter",
		"minecraft:entity.generic.explode", new Object[] {"minecraft:flame", 5},
		new Object[] {"minecraft:lava", 2});
	static final KitCore.Blast DEATH_BLAST = new KitCore.Blast(3.5f, "minecraft:explosion",
		"minecraft:entity.magma_cube.death", new Object[] {"minecraft:flame", 4},
		new Object[] {"minecraft:large_smoke", 2});
	static final KitCore.Blast SLAM_BLAST = new KitCore.Blast(5.0f, "minecraft:explosion",
		"minecraft:item.mace.smash_ground", new Object[] {"minecraft:flame", 4},
		new Object[] {"minecraft:lava", 2}, new Object[] {"minecraft:large_smoke", 2});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.magma_cube.squish", 0.5f, 4.5f),
		KitCore.hit(0, "block.lava.pop", 0.5f, 3.5f),
		KitCore.roll(4, "block.fire.ambient", 0.55f, 3.0f, 5, 3, 0.06f),
		KitCore.hit(14, "item.goat_horn.sound.2", 0.55f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.magma_cube.hurt", 0.5f, 5.0f),
		KitCore.hit(0, "block.lava.pop", 0.5f, 4.0f),
		KitCore.roll(0, "block.fire.ambient", 0.5f, 3.5f, 6, 4, 0.06f),
		KitCore.hit(22, "item.goat_horn.sound.7", 0.5f, 5.0f),
		KitCore.hit(26, "entity.generic.explode", 0.6f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.magma_cube.death", 0.5f, 5.0f),
		KitCore.hit(0, "block.lava.extinguish", 0.55f, 4.5f),
		KitCore.roll(2, "block.fire.extinguish", 0.6f, 3.5f, 5, 3, -0.03f),
		KitCore.hit(18, "item.goat_horn.sound.3", 0.6f, 4.0f));

	static final KitCore.Note[] BOUNCE_CALL = KitCore.score(
		KitCore.hit(0, "entity.magma_cube.squish", 0.55f, 4.0f),
		KitCore.hit(0, "entity.magma_cube.jump", 0.55f, 3.5f),
		KitCore.roll(3, "block.lava.pop", 0.65f, 3.0f, 4, 3, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.2", 0.55f, 3.5f));
	static final KitCore.Note[] BOUNCE_SPRING = KitCore.score(
		KitCore.hit(0, "entity.magma_cube.jump", 0.45f, 5.0f),
		KitCore.hit(1, "entity.magma_cube.squish", 0.5f, 4.5f));
	static final KitCore.Note[] BOUNCE_LAND = KitCore.score(
		KitCore.hit(0, "item.mace.smash_ground", 0.55f, 5.0f),
		KitCore.hit(0, "entity.magma_cube.squish", 0.55f, 4.5f),
		KitCore.hit(1, "block.magma_block.break", 0.6f, 4.0f),
		KitCore.roll(2, "block.lava.pop", 0.65f, 4.0f, 3, 2, 0.06f));
	static final KitCore.Note[] CORE_CALL = KitCore.score(
		KitCore.hit(0, "entity.magma_cube.hurt", 0.5f, 4.5f),
		KitCore.hit(0, "block.lava.pop", 0.5f, 4.0f),
		KitCore.roll(3, "block.fire.ambient", 0.5f, 3.0f, 5, 3, 0.08f),
		KitCore.hit(14, "item.goat_horn.sound.4", 0.55f, 3.5f));
	static final KitCore.Note[] CORE_BURST = KitCore.score(
		KitCore.hit(0, "entity.generic.explode", 0.6f, 5.0f),
		KitCore.hit(0, "block.lava.pop", 0.5f, 4.5f),
		KitCore.roll(2, "block.fire.ambient", 0.5f, 4.0f, 4, 2, 0.06f));
	static final KitCore.Note[] ERUPT_CALL = KitCore.score(
		KitCore.hit(0, "entity.magma_cube.squish", 0.55f, 4.0f),
		KitCore.roll(0, "block.stone.step", 0.6f, 3.0f, 5, 3, 0.08f),
		KitCore.hit(10, "block.lava.pop", 0.55f, 3.5f),
		KitCore.hit(14, "item.goat_horn.sound.5", 0.55f, 3.5f));
	static final KitCore.Note[] ERUPT_BURST = KitCore.score(
		KitCore.hit(0, "block.lava.pop", 0.5f, 5.0f),
		KitCore.hit(0, "entity.blaze.shoot", 0.6f, 4.0f),
		KitCore.roll(1, "block.fire.ambient", 0.6f, 4.0f, 4, 2, 0.06f));
	static final KitCore.Note[] POOL_CALL = KitCore.score(
		KitCore.hit(0, "block.lava.pop", 0.55f, 4.0f),
		KitCore.hit(0, "entity.magma_cube.squish", 0.6f, 3.5f),
		KitCore.roll(3, "block.fire.ambient", 0.65f, 3.0f, 4, 3, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.3", 0.55f, 3.5f));
	static final KitCore.Note[] POOL_BURST = KitCore.score(
		KitCore.hit(0, "entity.generic.splash", 0.6f, 4.5f),
		KitCore.hit(0, "block.lava.pop", 0.6f, 4.0f),
		KitCore.roll(2, "block.fire.ambient", 0.6f, 3.5f, 3, 3, 0.06f));
	static final KitCore.Note[] SPLIT_CALL = KitCore.score(
		KitCore.hit(0, "entity.magma_cube.squish", 0.55f, 4.0f),
		KitCore.roll(0, "block.magma_block.break", 0.6f, 3.0f, 4, 3, 0.08f),
		KitCore.hit(10, "item.goat_horn.sound.6", 0.55f, 3.5f));
	static final KitCore.Note[] SPLIT_BURST = KitCore.score(
		KitCore.hit(0, "block.magma_block.break", 0.55f, 4.5f),
		KitCore.hit(0, "entity.magma_cube.squish", 0.6f, 4.0f),
		KitCore.roll(2, "block.lava.pop", 0.7f, 3.5f, 3, 2, 0.08f));

	private boolean stateInit;
	private boolean hot = true;
	private int crustLeft, splitIn, healIn = 20, tick;
	private boolean wasHot = true;
	private final List<int[]> adds = new ArrayList<>();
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

	private void ensureState() {
		if (!stateInit) {
			stateInit = true;
			hot = true;
			crustLeft = 0;
			splitIn = 0;
			healIn = 20;
		}
	}

	private int crustTicks(KitHost h) {
		return (int) Math.round(h.values().ranged("crust.crust_seconds", 2.4, 0.5, 8.0) * 20.0);
	}

	private void cool(KitHost h, int ticks) {
		ensureState();
		hot = false;
		crustLeft = Math.max(Math.max(crustLeft, ticks), 1);
		healIn = 20;
		KitCore.removeEffect(h.entity(), "minecraft:resistance");
	}

	private void keepHot(KitHost h) {
		if (!hot) return;
		var holder = BuiltInRegistries.MOB_EFFECT.get(BossUtil.id("minecraft:resistance")).orElse(null);
		if (holder != null) h.entity().addEffect(new MobEffectInstance(holder, 40, 4, true, false, false));
		healIn--;
		if (healIn <= 0) {
			healIn = 20;
			BossUtil.heal(h.entity(), h.entity().getMaxHealth() * 0.02f);
		}
	}

	private boolean splitReady() {
		ensureState();
		return splitIn <= 0;
	}

	private void splitCooldown(KitHost h) {
		ensureState();
		splitIn = (int) Math.round(h.values().ranged("cinder_buds.cooldown_seconds", 12.0, 3.0, 120.0) * 20.0);
	}

	private void pushAdd(int id, int ticks) {
		ensureState();
		adds.add(new int[] {id, ticks});
	}

	private boolean age(KitHost h) {
		ensureState();
		if (splitIn > 0) splitIn--;
		boolean reheated = false;
		if (!hot) {
			crustLeft--;
			if (crustLeft <= 0) {
				hot = true;
				crustLeft = 0;
				reheated = true;
			}
		}
		List<int[]> keep = new ArrayList<>();
		List<Vec3> bursts = new ArrayList<>();
		for (int[] a : adds) {
			Entity e = h.level().getEntity(a[0]);
			boolean alive = e instanceof LivingEntity le && le.isAlive();
			if (alive && a[1] > 1) keep.add(new int[] {a[0], a[1] - 1});
			else {
				if (e != null) bursts.add(e.position());
				h.forgetAdd(a[0]);
			}
		}
		adds.clear();
		adds.addAll(keep);
		if (!bursts.isEmpty()) {
			double radius = h.values().ranged("cinder_buds.burst_radius", 3.2, 1.0, 8.0);
			float damage = (float) h.values().ranged("cinder_buds.burst_damage", 9.0, 0.0, 1000.0);
			for (Vec3 at : bursts) {
				KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.6, 0.3);
				KitCore.disc(h, at, radius, 3.0, blow, 0.5f);
				KitCore.puff(h, KitCore.Look.of("minecraft:flame").spread(radius * 0.45, 0.4, radius * 0.45)
					.speed(0.06).count(18), KitCore.up(at, 0.5), true);
				KitCore.puff(h, KitCore.Look.of("minecraft:lava").spread(radius * 0.35, 0.3, radius * 0.35).count(10),
					KitCore.up(at, 0.4), true);
				KitCore.sound(h.level(), "minecraft:block.lava.pop", KitCore.up(at, 0.5), 3.0f, 0.7f);
				KitCore.sound(h.level(), "minecraft:entity.magma_cube.squish", KitCore.up(at, 0.5), 2.8f, 0.8f);
				KitCore.stage(h, new KitCore.Shockwave(KitCore.up(at, 0.1), radius + 1.2, 8,
					KitCore.Look.of("minecraft:flame").count(2)).trail(KitCore.Look.of("minecraft:lava")));
			}
		}
		if (reheated) {
			keepHot(h);
			Vec3 body = body(h);
			KitCore.puff(h, KitCore.Look.of("minecraft:flame").spread(0.8, 0.8, 0.8).speed(0.05).count(26), body, true);
			KitCore.puff(h, KitCore.Look.of("minecraft:lava").spread(0.5, 0.5, 0.5).count(12), body, true);
			Vec3 at = h.entity().position();
			KitCore.stage(h, new KitCore.Shockwave(ground(h, at), 4.5, 8,
				KitCore.Look.of("minecraft:flame").count(2)));
			KitCore.blast(h, body, HEAT_BLAST);
			KitCore.sound(h.level(), "minecraft:block.lava.pop", body, 3.2f, 0.55f);
			KitCore.sound(h.level(), "minecraft:entity.blaze.burn", body, 3.0f, 0.6f);
		}
		return reheated;
	}

	private static boolean inWater(KitHost h, Vec3 at) {
		int x = (int) Math.floor(at.x), y = (int) Math.floor(at.y), z = (int) Math.floor(at.z);
		for (int dy = 0; dy <= 1; dy++) {
			BlockPos pos = new BlockPos(x, y + dy, z);
			if (!BossUtil.isLoaded(h.level(), pos)) continue;
			var id = BuiltInRegistries.BLOCK.getKey(h.level().getBlockState(pos).getBlock());
			if (id == null) continue;
			String s = id.toString();
			if (s.equals("minecraft:water") || s.equals("minecraft:flowing_water")
				|| s.equals("minecraft:bubble_column")) return true;
		}
		return false;
	}

	private static Vec3 body(KitHost h) {
		return KitCore.up(h.entity().position(), h.entity().getBbHeight() * 0.5);
	}

	@Override
	public void enter(KitHost h, int phase) {
		ensureState();
		hot = true;
		keepHot(h);
		wasHot = true;
		introSound = new KitCore.Playing(ARRIVE);
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		KitCore.stage(h, new KitCore.Shockwave(g, 6.5, 12, KitCore.Look.of("minecraft:flame").count(2))
			.trail(KitCore.Look.of("minecraft:lava")));
		KitCore.stage(h, new KitCore.Column(g, 7.0, 0.8, 8, 10,
			KitCore.Look.of("minecraft:flame").spread(0.25, 0.4, 0.25).count(3)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(g, 0.0), 5.0, 5.0, 4, 40,
			KitCore.Look.of("minecraft:lava").count(2)));
		KitCore.blast(h, KitCore.up(g, 0.5), DEATH_BLAST);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		tick++;
		ensureState();
		Vec3 at = h.entity().position();
		if (hot && inWater(h, at)) {
			cool(h, crustTicks(h));
			Vec3 steam = KitCore.up(at, 0.8);
			KitCore.puff(h, KitCore.Look.of("minecraft:cloud").spread(0.6, 0.6, 0.6).speed(0.12).count(16), steam, true);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.5, 0.5, 0.5).count(10), steam, true);
			KitCore.sound(h.level(), "minecraft:block.fire.extinguish", steam, 3.4f, 0.6f);
			KitCore.sound(h.level(), "minecraft:block.lava.extinguish", steam, 3.0f, 0.7f);
		}
		age(h);
		Vec3 body = body(h);
		if (hot != wasHot) {
			wasHot = hot;
			if (!hot) {
				KitCore.sound(h.level(), "minecraft:block.fire.extinguish", body, 3.0f, 0.65f);
				KitCore.sound(h.level(), "minecraft:block.lava.extinguish", body, 2.8f, 0.7f);
			}
		}
		if (hot) {
			keepHot(h);
			if (tick % 3 == 0) {
				KitCore.puff(h, KitCore.Look.of("minecraft:flame").spread(0.5, 0.6, 0.5).speed(0.02).count(3), body, false);
				KitCore.puff(h, KitCore.Look.of("minecraft:lava").spread(0.4, 0.2, 0.4).count(1),
					KitCore.up(at, 0.2), false);
			}
			if (tick % 12 == 0) {
				KitCore.puff(h, KitCore.Look.dust(LOCKED, 1.4f).spread(0.6, 0.4, 0.6).count(4), body, false);
			}
		} else {
			int left = crustLeft;
			int total = Math.max(1, crustTicks(h));
			if (tick % 3 == 0) {
				KitCore.puff(h, KitCore.Look.block("minecraft:basalt").spread(0.5, 0.6, 0.5).count(3), body, false);
				KitCore.puff(h, KitCore.Look.of("minecraft:white_ash").spread(0.5, 0.6, 0.5).count(3), body, false);
			}
			if (tick % 12 == 0) KitCore.sound(h.level(), "minecraft:block.stone.hit", body, 1.6f, 0.65f);
			List<Vec3> pts = circlePoints(ground(h, at), 3.2 * Math.max(0.15, left / (double) total),
				Math.max(1, left), total);
			KitCore.draw(h, KitCore.Look.dust(0x9AA3AD, 1.3f), pts, true);
		}
		Vec3 eyes = h.entity().getEyePosition();
		if (introSound != null && !introSound.tick(h.level(), eyes)) introSound = null;
		if (turnSound != null && !turnSound.tick(h.level(), eyes)) turnSound = null;
	}

	@Override
	public void enrageTick(KitHost h, int t, int total) {
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		if (t == 0) {
			turnSound = new KitCore.Playing(TURN);
			KitCore.stage(h, new KitCore.Vortex(KitCore.up(g, 0.2), 7.0, 4.0, 32, 6, true,
				KitCore.Look.of("minecraft:flame").count(2)));
		}
		if (t < 30 && t % 3 == 0) {
			double k = t / 30.0;
			List<Vec3> pts = KitCore.ring(KitCore.up(g, 0.15), 6.5 * (1.0 - k) + 0.6, 22, t * 0.2);
			KitCore.draw(h, KitCore.Look.dust(LOCKED, 1.5f), pts, true);
		}
		if (t == 30) {
			List<Vec3> ring = KitCore.ring(KitCore.up(g, 0.0), 2.6, 8, 0.0);
			KitCore.Spikes.erupt(h, "minecraft:magma_block", ring, 1.8f, 0.6f, 2, 18, 8, h.rng());
			KitCore.Debris.burst(h, "minecraft:magma_block", KitCore.up(g, 0.5), 8, 0.6, 0.3f, h.rng());
			KitCore.stage(h, new KitCore.Shockwave(g, 7.5, 10, KitCore.Look.of("minecraft:flame").count(2))
				.trail(KitCore.Look.of("minecraft:lava")));
			KitCore.blast(h, KitCore.up(g, 0.5), TURN_BLAST);
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		KitCore.Debris.burst(h, "minecraft:magma_block", KitCore.up(g, 0.5), 9, 0.65, 0.3f, h.rng());
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(g, 0.6), DEATH));
		KitCore.stage(h, new KitCore.Shockwave(g, 7.0, 12, KitCore.Look.of("minecraft:flame").count(2))
			.trail(KitCore.Look.of("minecraft:lava")));
		KitCore.stage(h, new KitCore.Column(g, 10.0, 0.7, 10, 12,
			KitCore.Look.of("minecraft:flame").spread(0.25, 0.4, 0.25).count(3)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(g, 0.0), 6.5, 7.0, 5, 60,
			KitCore.Look.of("minecraft:ash").count(2)));
		KitCore.blast(h, KitCore.up(g, 0.5), DEATH_BLAST);
	}

	@Override
	public void clean(KitHost h) {
		ensureState();
		for (int[] a : adds) h.forgetAdd(a[0]);
		adds.clear();
		KitCore.removeEffect(h.entity(), "minecraft:resistance");
		stateInit = false;
		hot = true;
		wasHot = true;
		crustLeft = 0;
		splitIn = 0;
		turnSound = null;
		introSound = null;
	}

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
			case 0 -> Bounce.start(this, h, h.rng(), focus, enraged);
			case 1 -> MoltenCore.start(this, h, h.rng(), enraged);
			case 2 -> Eruption.start(this, h, h.rng(), focus, enraged);
			case 3 -> LavaPool.start(this, h, h.rng(), focus, enraged);
			case 4 -> SplitAttack.start(this, h, h.rng(), enraged);
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastAbility = index;
		return attack;
	}

	static final class Bounce implements KitAttack {
		final MagmaKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 center, leapFrom;
		double radius, range;
		float damage;
		LivingEntity focus;
		int left, total, leapLeft, tail = 4, tick, phase;
		boolean locked;

		private Bounce(MagmaKit kit) {
			this.kit = kit;
		}

		static Bounce start(MagmaKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			double range = v.ranged("bounce.range", 30.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, range);
			if (target == null) return null;
			Bounce a = new Bounce(kit);
			a.range = range;
			a.focus = focus;
			a.center = ground(h, target);
			a.left = KitCore.windup(rng, 17, 6, 0.25) + LOCK;
			a.total = a.left;
			a.voices.play(h.entity().getEyePosition(), BOUNCE_CALL);
			a.radius = v.ranged("bounce.radius", 5.8, 2.0, 9.0) + (enraged ? 0.4 : 0.0);
			a.damage = (float) v.ranged("bounce.damage", 15.0, 0.0, 1000.0);
			a.leapFrom = h.entity().position();
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (phase == 0) {
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range);
					if (target != null) center = ground(h, target);
				}
				PALETTE.draw(h, circlePoints(center, radius, left, total), left);
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "minecraft:entity.magma_cube.squish", KitCore.up(center, 0.5), 2.8f, 1.05f);
				}
				left--;
				if (left == 0) {
					leapFrom = h.entity().position();
					leapLeft = 10;
					phase = 1;
					voices.play(KitCore.up(center, 0.5), BOUNCE_SPRING);
				}
			} else if (phase == 1) {
				PALETTE.draw(h, circlePoints(center, radius, 1, Math.max(1, total)), 1);
				leapLeft--;
				double p = 1.0 - Math.max(0, leapLeft) / 10.0;
				Vec3 at = leapFrom.add(center.subtract(leapFrom).scale(p));
				at = new Vec3(at.x, at.y + Math.sin(p * Math.PI) * 4.5, at.z);
				h.entity().teleportTo(at.x, at.y, at.z);
				if (tick % 2 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:flame").spread(0.3, 0.2, 0.3).count(4), at, true);
				}
				if (leapLeft <= 0) {
					h.entity().teleportTo(center.x, center.y, center.z);
					KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.9, 0.4);
					KitCore.disc(h, center, radius, 3.2, blow, 0.55f);
					KitCore.blast(h, KitCore.up(center, 0.8), SLAM_BLAST);
					KitCore.stage(h, new KitCore.Shockwave(center, radius + 2.0, 10,
						KitCore.Look.of("minecraft:flame").count(2)).trail(KitCore.Look.of("minecraft:lava")));
					List<Vec3> ring = KitCore.ring(KitCore.up(center, 0.0), radius * 0.6, 8, 0.0);
					KitCore.Spikes.erupt(h, "minecraft:magma_block", ring, 1.5f, 0.7f, 2, 14, 8, h.rng());
					KitCore.Debris.burst(h, "minecraft:magma_block", KitCore.up(center, 0.4), 6, 0.55, 0.28f, h.rng());
					KitCore.sound(h.level(), "minecraft:item.mace.smash_ground", KitCore.up(center, 0.4), 3.4f, 0.6f);
					KitCore.sound(h.level(), "minecraft:entity.magma_cube.squish", KitCore.up(center, 0.4), 3.0f, 0.6f);
					voices.play(KitCore.up(center, 0.4), BOUNCE_LAND);
					kit.cool(h, kit.crustTicks(h));
					phase = 2;
					tail = 4;
				}
			} else {
				tail--;
				if (tail <= 0) return true;
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class MoltenCore implements KitAttack {
		final MagmaKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 center;
		double inner, outer;
		float damage;
		int left, tail = 4, tick;
		boolean locked, done;

		private MoltenCore(MagmaKit kit) {
			this.kit = kit;
		}

		static MoltenCore start(MagmaKit kit, KitHost h, Rng rng, boolean enraged) {
			Values v = h.values();
			MoltenCore a = new MoltenCore(kit);
			a.center = ground(h, h.entity().position());
			a.left = KitCore.windup(rng, 22, 6, 0.15) + LOCK;
			a.voices.play(KitCore.up(a.center, 0.5), CORE_CALL);
			a.inner = v.ranged("molten_core.inner", 2.7, 1.0, 5.0);
			a.outer = v.ranged("molten_core.outer", 8.2, 3.0, 10.0) + (enraged ? 0.6 : 0.0);
			a.damage = (float) v.ranged("molten_core.damage", 12.0, 0.0, 1000.0);
			return a;
		}

		List<Vec3> rings(int left) {
			Vec3 c = KitCore.up(center, 0.12);
			List<Vec3> pts = new ArrayList<>(KitCore.ring(c, outer, 40, left * 0.05));
			pts.addAll(KitCore.ring(c, inner, 24, -left * 0.08));
			pts.addAll(KitCore.ring(c, 0.7 + 0.3 * Math.sin(tick * 0.3), 10, 0.0));
			return pts;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (done) {
				tail--;
				voices.tick(h.level());
				return tail <= 0;
			}
			center = ground(h, h.entity().position());
			PALETTE.draw(h, rings(Math.max(1, left)), left);
			if (tick % 3 == 0) {
				double mid = (inner + outer) * 0.5;
				List<Vec3> ring = KitCore.ring(KitCore.up(center, 0.15), mid, 24, tick * 0.15);
				KitCore.draw(h, KitCore.Look.dust(LOCKED, 1.2f), ring, false);
			}
			if (left == LOCK && !locked) {
				locked = true;
				KitCore.sound(h.level(), "minecraft:block.lava.pop", KitCore.up(center, 0.6), 3.0f, 0.7f);
			}
			left--;
			if (left <= 0) {
				done = true;
				tail = 4;
				KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.8, 0.3);
				for (LivingEntity e : near(h, center, outer)) {
					double d = KitCore.flatDist(e.position(), center);
					if (d >= inner && d <= outer) KitCore.land(h, e, center, blow);
				}
				Vec3 c = KitCore.up(center, 0.2);
				for (int k = 0; k < 4; k++) {
					double r = inner + (outer - inner) * k / 3.0;
					KitCore.draw(h, KitCore.Look.of("minecraft:flame"), KitCore.ring(c, r, 30, k * 0.3), true);
				}
				KitCore.draw(h, KitCore.Look.dust(LOCKED, 2.0f),
					KitCore.ring(KitCore.up(center, 0.1), (inner + outer) * 0.5, 30, 0.0), true);
				List<Vec3> edge = KitCore.ring(KitCore.up(center, 0.0), outer * 0.92, 9, 0.0);
				KitCore.Spikes.erupt(h, "minecraft:magma_block", edge, 2.0f, 0.7f, 2, 16, 9, h.rng());
				KitCore.stage(h, new KitCore.Shockwave(center, outer + 1.5, 11,
					KitCore.Look.of("minecraft:flame").count(2)).trail(KitCore.Look.of("minecraft:lava")));
				KitCore.blast(h, KitCore.up(center, 0.7), new KitCore.Blast(5.0f, "minecraft:explosion_emitter",
					"minecraft:entity.generic.explode", new Object[] {"minecraft:flame", 5},
					new Object[] {"minecraft:lava", 2}));
				KitCore.sound(h.level(), "minecraft:entity.generic.explode", KitCore.up(center, 0.5), 3.4f, 0.6f);
				KitCore.sound(h.level(), "minecraft:block.lava.pop", KitCore.up(center, 0.5), 3.0f, 0.55f);
				voices.play(KitCore.up(center, 0.5), CORE_BURST);
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class Eruption implements KitAttack {
		final MagmaKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		final List<KitCore.Mark> marks = new ArrayList<>();
		double radius;
		float damage;
		int tick, tail = 3;

		private Eruption(MagmaKit kit) {
			this.kit = kit;
		}

		static Eruption start(MagmaKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			double range = v.ranged("eruption.range", 30.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, range);
			if (target == null) return null;
			Vec3 from = ground(h, h.entity().position());
			double[] dir = KitCore.flatDir(from, target);
			int count = (int) v.ranged("eruption.count", 4.0, 1.0, 8.0);
			if (enraged) count += (int) v.ranged("eruption.count_low", 5.0, 1.0, 8.0) - 4;
			double spacing = v.ranged("eruption.spacing", 3.0, 1.5, 5.0);
			Eruption a = new Eruption(kit);
			a.radius = v.ranged("eruption.radius", 3.0, 1.0, 6.0);
			a.damage = (float) v.ranged("eruption.damage", 11.0, 0.0, 1000.0);
			int base = KitCore.windup(rng, 15, 5, 0.2) + LOCK;
			a.voices.play(KitCore.up(from, 0.5), ERUPT_CALL);
			for (int i = 0; i < Math.max(1, count); i++) {
				Vec3 flat = KitCore.ahead(from, dir, 2.0 + i * spacing);
				Vec3 g = BossUtil.groundBelow(h.level(), new Vec3(flat.x, flat.y + 2.0, flat.z), 3.0, 6.0);
				a.marks.add(new KitCore.Mark(g != null ? g : flat, a.radius, base + i * 6, 0));
			}
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			for (KitCore.Mark mark : KitCore.tickMarks(h, PALETTE, marks)) {
				Vec3 at = mark.at;
				double r = radius;
				KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.6, 0.4);
				for (LivingEntity e : near(h, at, r)) KitCore.land(h, e, at, blow);
				List<Vec3> ring = KitCore.ring(KitCore.up(at, 0.0), r * 0.55, 6, 0.0);
				KitCore.Spikes.erupt(h, "minecraft:magma_block", ring, 1.8f, 0.6f, 2, 12, 8, h.rng());
				KitCore.stage(h, new KitCore.Column(at, 6.0, r * 0.45, 4, 8,
					KitCore.Look.of("minecraft:flame").spread(0.4, 0.4, 0.4).count(2)));
				KitCore.stage(h, new KitCore.Shockwave(at, r + 1.2, 7, KitCore.Look.of("minecraft:flame").count(2))
					.trail(KitCore.Look.of("minecraft:lava")));
				KitCore.blast(h, KitCore.up(at, 0.5), new KitCore.Blast(3.2f, "minecraft:explosion",
					"minecraft:block.lava.pop", new Object[] {"minecraft:flame", 4},
					new Object[] {"minecraft:lava", 1}, new Object[] {"minecraft:large_smoke", 1}));
				KitCore.sound(h.level(), "minecraft:block.lava.pop", KitCore.up(at, 0.4), 3.0f, 0.7f);
				KitCore.sound(h.level(), "minecraft:entity.blaze.shoot", KitCore.up(at, 0.4), 2.8f, 0.75f);
				voices.play(KitCore.up(at, 0.4), ERUPT_BURST);
			}
			voices.tick(h.level());
			if (marks.isEmpty()) {
				tail--;
				if (tail <= 0) return true;
			}
			return false;
		}
	}

	static final class LavaPool implements KitAttack {
		final MagmaKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 at;
		double radius;
		KitCore.Mark mark;
		float damage, pulseDamage;
		int linger, pulseIn, pulseEvery, tick, tail = 3;
		boolean burst;

		private LavaPool(MagmaKit kit) {
			this.kit = kit;
		}

		static LavaPool start(MagmaKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			double range = v.ranged("lava_pool.range", 28.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, range);
			if (target == null) return null;
			LavaPool a = new LavaPool(kit);
			a.at = ground(h, target);
			a.radius = v.ranged("lava_pool.radius", 5.7, 1.5, 10.0) + (enraged ? 0.5 : 0.0);
			int wind = KitCore.windup(rng, 20, 6, 0.15) + LOCK;
			a.voices.play(a.at, POOL_CALL);
			a.mark = new KitCore.Mark(a.at, a.radius, wind, 0);
			a.damage = (float) v.ranged("lava_pool.damage", 7.5, 0.0, 1000.0);
			a.pulseDamage = (float) v.ranged("lava_pool.pulse_damage", 4.2, 0.0, 1000.0);
			a.linger = (int) Math.round(v.ranged("lava_pool.seconds", 4.2, 0.5, 15.0) * 20.0);
			a.pulseEvery = Math.max(4, (int) Math.round(v.ranged("lava_pool.pulse_seconds", 0.7, 0.2, 5.0) * 20.0));
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (!burst) {
				if (mark != null) {
					PALETTE.draw(h, mark.points(), mark.left);
					mark.left--;
					if (mark.left <= 0) {
						mark = null;
						burst = true;
						pulseIn = 10;
						KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.3, 0.2);
						KitCore.disc(h, at, radius, 3.0, blow, 0.5f);
						KitCore.blast(h, KitCore.up(at, 0.6), new KitCore.Blast(4.4f, "minecraft:explosion",
							"minecraft:block.lava.pop", new Object[] {"minecraft:lava", 4},
							new Object[] {"minecraft:flame", 3}, new Object[] {"minecraft:large_smoke", 1}));
						KitCore.stage(h, new KitCore.Shockwave(at, radius + 1.5, 9,
							KitCore.Look.of("minecraft:lava").count(2)).trail(KitCore.Look.of("minecraft:flame")));
						KitCore.puff(h, KitCore.Look.of("minecraft:lava").spread(radius * 0.45, 0.15, radius * 0.45)
							.count(14), KitCore.up(at, 0.4), true);
						KitCore.puff(h, KitCore.Look.dust(LOCKED, 1.6f).spread(radius * 0.45, 0.2, radius * 0.45)
							.count(12), KitCore.up(at, 0.5), true);
						KitCore.sound(h.level(), "minecraft:entity.generic.splash", KitCore.up(at, 0.4), 3.0f, 0.6f);
						KitCore.sound(h.level(), "minecraft:block.lava.pop", KitCore.up(at, 0.4), 3.0f, 0.65f);
						voices.play(KitCore.up(at, 0.4), POOL_BURST);
					}
				}
			} else if (linger > 0) {
				if (tick % 2 == 0) {
					PALETTE.draw(h, KitCore.ring(KitCore.up(at, 0.12), radius, 28, tick * 0.06), 1);
					KitCore.draw(h, KitCore.Look.of("minecraft:lava"),
						KitCore.ring(KitCore.up(at, 0.2), radius * 0.55, 14, -tick * 0.12), false);
				}
				if (tick % 5 == 0) {
					double a = Math.sin(tick * 1.3) * radius * 0.6;
					double b = Math.cos(tick * 2.1) * radius * 0.6;
					KitCore.puff(h, KitCore.Look.of("minecraft:flame").spread(0.25, 0.2, 0.25).count(3),
						KitCore.up(new Vec3(at.x + a, at.y, at.z + b), 0.4), false);
				}
				pulseIn--;
				if (pulseIn <= 0) {
					pulseIn = pulseEvery;
					KitCore.Blow blow = new KitCore.Blow(pulseDamage, true).push(0.0, 0.1);
					for (LivingEntity e : near(h, at, radius)) KitCore.land(h, e, at, blow);
					KitCore.puff(h, KitCore.Look.of("minecraft:lava").spread(radius * 0.55, 0.1, radius * 0.55)
						.count(10), KitCore.up(at, 0.3), true);
					KitCore.sound(h.level(), "minecraft:block.lava.pop", KitCore.up(at, 0.3), 2.2f, 0.8f);
				}
				linger--;
			}
			voices.tick(h.level());
			if (burst && linger <= 0) {
				tail--;
				if (tail <= 0) return true;
			}
			return false;
		}
	}

	static final class SplitAttack implements KitAttack {
		final MagmaKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		int left, total, count, after, tick;
		Vec3 center;
		boolean done, locked;

		private SplitAttack(MagmaKit kit) {
			this.kit = kit;
		}

		static SplitAttack start(MagmaKit kit, KitHost h, Rng rng, boolean enraged) {
			if (!enraged) return null;
			if (!kit.splitReady()) return null;
			SplitAttack a = new SplitAttack(kit);
			a.count = (int) h.values().ranged("cinder_buds.count", 2.0, 1.0, 5.0);
			a.center = ground(h, h.entity().position());
			a.left = KitCore.windup(rng, 12, 4, 0.0) + LOCK;
			a.total = a.left;
			a.voices.play(KitCore.up(a.center, 0.5), SPLIT_CALL);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (!done) {
				center = ground(h, h.entity().position());
				if (left > 0) {
					PALETTE.draw(h, circlePoints(center, 2.8, left, total), left);
					if (left == LOCK && !locked) {
						locked = true;
						KitCore.sound(h.level(), "minecraft:entity.magma_cube.squish", KitCore.up(center, 0.5), 2.8f, 0.8f);
					}
					left--;
					if (left == 0) {
						done = true;
						after = 6;
						kit.splitCooldown(h);
						int life = (int) Math.round(h.values().ranged("cinder_buds.fuse_seconds", 3.0, 1.0, 10.0) * 20.0);
						List<Integer> ids = KitCore.summonAdds(h, "minecraft:magma_cube", count, 2.8);
						for (int id : ids) {
							Entity e = h.level().getEntity(id);
							if (e != null) {
								CompoundTag patch = new CompoundTag();
								patch.putInt("Size", 1);
								Fx.mergeEntityNbt(h.level().getServer(), e, patch);
								Vec3 at = e.position();
								KitCore.puff(h, KitCore.Look.of("minecraft:flame").spread(0.4, 0.4, 0.4).count(8),
									KitCore.up(at, 0.4), true);
								KitCore.puff(h, KitCore.Look.of("minecraft:lava").spread(0.3, 0.3, 0.3).count(4),
									KitCore.up(at, 0.4), true);
							}
							kit.pushAdd(id, life);
						}
						KitCore.stage(h, new KitCore.Shockwave(center, 4.5, 8, KitCore.Look.of("minecraft:flame").count(2))
							.trail(KitCore.Look.of("minecraft:lava")));
						KitCore.sound(h.level(), "minecraft:block.magma_block.break", KitCore.up(center, 0.4), 3.0f, 0.7f);
						voices.play(KitCore.up(center, 0.4), SPLIT_BURST);
					}
				}
			} else if (after > 0) after--;
			voices.tick(h.level());
			return done && after <= 0;
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.magmaCubePrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.magmaCubeRite();
	}
}
