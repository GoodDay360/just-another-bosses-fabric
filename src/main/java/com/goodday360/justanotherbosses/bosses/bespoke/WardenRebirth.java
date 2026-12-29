package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Phases;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * The Warden's rebirth prelude, ported 1:1 from {@code rust/src/bosses/warden/rebirth.rs}:
 * a ring of sculk shriekers tears out, an oversized sculk catalyst swells at its heart, and
 * three echo shards circle it, then dive in.
 */
final class WardenRebirth implements Phases.Prelude {
	private static final int TICKS = 100;
	private static final int RING = 8;
	private static final double RING_RADIUS = 3.0;
	private static final int GLIDE = 4;
	private static final int CORE_AT = 6;
	private static final int CORE_DEPTH = 3;
	private static final float CORE_SCALE = 2.2f;
	private static final int SHARDS_AT = 55;
	private static final double SHARD_RADIUS = 2.0;
	private static final double SHARD_HEIGHT = 1.8;
	private static final float SHARD_SCALE = 0.8f;
	private static final int SHARD_GLIDE = 2;
	private static final int GLOW = 0x0a5a5a;
	private static final int BEAT_SLOW = 14;
	private static final int BEAT_FAST = 5;

	private final List<Entity> spawned = new ArrayList<>();
	private final Entity[] ring = new Entity[RING];
	private Entity core;
	private final Entity[] shards = new Entity[3];
	private int nextBeat;

	@Override
	public int ticks() {
		return TICKS;
	}

	@Override
	public void tick(ServerLevel level, Vec3 at, int t) {
		Vec3 center = at.add(0, 1.5, 0);
		int seep = 1 + t / 20;
		level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, seep, 1.4, 0.2, 1.4, 0.02);
		if (t % 3 == 0) {
			level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, seep, 1.6, 0.1, 1.6, 0.03);
		}
		if (t >= nextBeat) {
			float p = t / (float) TICKS;
			BossUtil.sound(level, "minecraft:entity.warden.heartbeat", at, 3.0f, 0.5f + 0.3f * p);
			int gap = BEAT_SLOW - (BEAT_SLOW - BEAT_FAST) * t / TICKS;
			nextBeat = t + gap;
		}
		for (int i = 0; i < RING; i++) {
			int start = i * 4;
			double angle = i / (double) RING * Math.PI * 2.0;
			Vec3 place = new Vec3(at.x + RING_RADIUS * Math.cos(angle), at.y,
				at.z + RING_RADIUS * Math.sin(angle));
			if (t == start) {
				BossUtil.sound(level, "minecraft:block.sculk_shrieker.shriek", place, 2.5f, 0.7f + i * 0.05f);
				level.sendParticles(ParticleTypes.SCULK_SOUL, place.x, place.y, place.z, 8, 0.3, 0.3, 0.3, 0.05);
				CompoundTag nbt = Fx.blockDisplay("minecraft:sculk_shrieker", GLOW, GLIDE);
				Entity e = Fx.summonHelper(level, "minecraft:block_display", lift(place, -2.0), nbt);
				ring[i] = e;
				if (e != null) spawned.add(e);
			} else if (t == start + 1) {
				if (ring[i] != null && !ring[i].isRemoved()) ring[i].teleportTo(place.x, place.y, place.z);
			} else if (t == start + GLIDE) {
				BossUtil.sound(level, "minecraft:block.sculk.place", lift(place, 0.5), 2.0f, 0.6f);
			}
		}
		if (t == CORE_AT) {
			BossUtil.sound(level, "minecraft:block.sculk_catalyst.bloom", at, 3.0f, 0.6f);
			CompoundTag nbt = Fx.blockDisplay("minecraft:sculk_catalyst", GLOW, GLIDE + CORE_DEPTH);
			setTransformation(nbt, CORE_SCALE, -CORE_SCALE * 0.5f, -CORE_SCALE * 0.5f);
			Entity e = Fx.summonHelper(level, "minecraft:block_display", lift(at, -CORE_DEPTH), nbt);
			core = e;
			if (e != null) spawned.add(e);
		} else if (t == CORE_AT + 1) {
			if (core != null && !core.isRemoved()) core.teleportTo(at.x, at.y, at.z);
		} else if (t == CORE_AT + GLIDE + CORE_DEPTH) {
			BossUtil.sound(level, "minecraft:block.sculk.place", at, 3.0f, 0.5f);
			level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 20, 0.8, 0.8, 0.8, 0.05);
		}
		if (t == SHARDS_AT) {
			for (int i = 0; i < 3; i++) {
				CompoundTag nbt = Fx.itemDisplay("minecraft:echo_shard", SHARD_SCALE, GLOW, SHARD_GLIDE);
				Entity e = Fx.summonHelper(level, "minecraft:item_display", orbit(at, t, i), nbt);
				shards[i] = e;
				if (e != null) spawned.add(e);
			}
			BossUtil.sound(level, "minecraft:block.sculk_shrieker.shriek", center, 3.0f, 1.2f);
		}
		if (t > SHARDS_AT) {
			for (int i = 0; i < 3; i++) {
				Entity shard = shards[i];
				if (shard == null || shard.isRemoved()) continue;
				Vec3 to;
				if (t >= TICKS - 8) {
					double p = smooth((t - (TICKS - 8)) / 7.0);
					to = lerp(orbit(at, t, i), center, p);
				} else {
					to = orbit(at, t, i);
				}
				shard.setYRot(t * 28.0f);
				shard.setXRot(0.0f);
				shard.teleportTo(to.x, to.y, to.z);
				if (t % 2 == 0) {
					level.sendParticles(ParticleTypes.SCULK_SOUL, to.x, to.y, to.z, 1, 0.15, 0.15, 0.15, 0.0);
				}
			}
		}
		if (t == TICKS - 1) {
			BossUtil.sound(level, "minecraft:entity.warden.sonic_charge", center, 3.0f, 0.6f);
			BossUtil.sound(level, "minecraft:entity.warden.roar", at, 5.0f, 0.7f);
			level.sendParticles(ParticleTypes.SCULK_SOUL, center.x, center.y, center.z, 40, 1.2, 1.2, 1.2, 0.1);
			int n = 24;
			for (int i = 0; i < n; i++) {
				double a = i * Math.PI * 2.0 / n;
				level.sendParticles(ParticleTypes.SOUL, center.x + Math.cos(a) * 3.5, center.y,
					center.z + Math.sin(a) * 3.5, 1, 0, 0, 0, 0);
			}
		}
	}

	@Override
	public void cleanUp() {
		for (Entity e : spawned) {
			if (e != null && !e.isRemoved()) {
				try {
					e.discard();
				} catch (Throwable ignored) {
				}
			}
		}
		spawned.clear();
	}

	private static Vec3 lift(Vec3 at, double dy) {
		return new Vec3(at.x, at.y + dy, at.z);
	}

	private static Vec3 orbit(Vec3 at, int t, int i) {
		double angle = t * 0.12 + i * Math.PI * 2.0 / 3.0;
		double bob = Math.sin(t * 0.2 + i) * 0.2;
		return new Vec3(at.x + SHARD_RADIUS * Math.cos(angle), at.y + SHARD_HEIGHT + bob,
			at.z + SHARD_RADIUS * Math.sin(angle));
	}

	private static Vec3 lerp(Vec3 a, Vec3 b, double p) {
		return new Vec3(a.x + (b.x - a.x) * p, a.y + (b.y - a.y) * p, a.z + (b.z - a.z) * p);
	}

	private static double smooth(double p) {
		p = Math.max(0.0, Math.min(1.0, p));
		return p * p * (3.0 - 2.0 * p);
	}

	private static void setTransformation(CompoundTag nbt, float scale, float tx, float tz) {
		CompoundTag tr = new CompoundTag();
		tr.put("scale", floats(scale, scale, scale));
		tr.put("translation", floats(tx, 0.0f, tz));
		tr.put("left_rotation", floats(0.0f, 0.0f, 0.0f, 1.0f));
		tr.put("right_rotation", floats(0.0f, 0.0f, 0.0f, 1.0f));
		nbt.put("transformation", tr);
	}

	private static ListTag floats(float... values) {
		ListTag list = new ListTag();
		for (float v : values) list.add(FloatTag.valueOf(v));
		return list;
	}
}
