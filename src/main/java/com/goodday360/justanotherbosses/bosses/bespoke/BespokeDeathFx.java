package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Fx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Ports of the two death bursts: {@code common/passive/effects.rs} {@code DeathLook} (used by
 * the Wither's final end) and {@code common/variant.rs} {@code death_burst} (used by the
 * Pillager, Ravager and Greedy Villager).
 */
final class BespokeDeathFx {
	private static final int DEATH_IMPLODE = 15;
	private static final int DEATH_SCATTER = 35;
	private static final int MAX_BURSTS = 2;
	private static final int PIECES_PER_TICK = 4;
	private static final int VARIANT_IMPLODE = 14;
	private static final int VARIANT_SCATTER = 26;

	private BespokeDeathFx() {
	}

	private static final class LookBurst {
		final String dimension;
		final Vec3 center;
		int tick;
		final String display;
		final int glow;
		final String particle;
		final String burst;
		final String sound;
		final int want;
		final List<Integer> pieces = new ArrayList<>();

		LookBurst(String dimension, Vec3 center, String display, int glow, String particle, String burst,
				String sound, int want) {
			this.dimension = dimension;
			this.center = center;
			this.display = display;
			this.glow = glow;
			this.particle = particle;
			this.burst = burst;
			this.sound = sound;
			this.want = Math.max(1, want);
		}
	}

	private static final class VariantBurst {
		final String dimension;
		final Vec3 center;
		final String icon;
		final int glow;
		final String sound;
		int tick;
		final List<Integer> pieces = new ArrayList<>();

		VariantBurst(String dimension, Vec3 center, String icon, int glow, String sound) {
			this.dimension = dimension;
			this.center = center;
			this.icon = icon;
			this.glow = glow;
			this.sound = sound;
		}
	}

	private static final List<LookBurst> LOOK = new ArrayList<>();
	private static final List<VariantBurst> VARIANT = new ArrayList<>();

	static void startDeathLook(ServerLevel level, Vec3 at, String display, int glow, String particle,
			String burst, String sound, int pieces) {
		if (level == null || at == null) return;
		if (LOOK.size() >= MAX_BURSTS) return;
		LOOK.add(new LookBurst(BossUtil.dimensionId(level), new Vec3(at.x, at.y + 1.4, at.z),
			display, glow, particle, burst, sound, pieces));
	}

	static void startVariantDeath(ServerLevel level, Vec3 at, String icon, int glow, String sound) {
		if (level == null || at == null) return;
		Vec3 center = new Vec3(at.x, at.y + 1.5, at.z);
		VariantBurst burst = new VariantBurst(BossUtil.dimensionId(level), center, icon, glow, sound);
		for (int index = 0; index < 14; index++) {
			double angle = index / 14.0 * Math.PI * 2.0;
			Vec3 spot = new Vec3(center.x + Math.cos(angle) * 3.0, center.y + (index % 4) * 0.7,
				center.z + Math.sin(angle) * 3.0);
			var nbt = exactItemDisplay(icon, 0.9f, glow, 0);
			Entity e = Fx.summonHelper(level, "minecraft:item_display", spot, nbt);
			if (e != null) burst.pieces.add(e.getId());
		}
		level.sendParticles(ParticleTypes.SOUL, center.x, center.y, center.z, 40, 1.6, 1.6, 1.6, 0.1);
		KitCoreBridge.sound(level, sound, center, 4.0f, 0.6f);
		VARIANT.add(burst);
	}

	/** Minimal sound wrapper to avoid pulling KitCore's host into the death path. */
	private static final class KitCoreBridge {
		static void sound(ServerLevel level, String id, Vec3 at, float volume, float pitch) {
			BossUtil.sound(level, id, at, net.minecraft.sounds.SoundSource.HOSTILE, volume,
				Math.max(0.5f, Math.min(2.0f, pitch)));
		}
	}

	private static CompoundTag exactItemDisplay(String item, float scale, int glow, int teleportTicks) {
		CompoundTag nbt = Fx.itemDisplay(item, scale, glow, teleportTicks);
		augmentDisplay(nbt);
		return nbt;
	}

	private static CompoundTag exactBlockDisplay(String block, int glow, int teleportTicks) {
		CompoundTag nbt = new CompoundTag();
		CompoundTag state = new CompoundTag();
		state.putString("Name", block);
		nbt.put("block_state", state);
		CompoundTag tr = new CompoundTag();
		tr.put("left_rotation", floatList(0f, 0f, 0f, 1f));
		tr.put("right_rotation", floatList(0f, 0f, 0f, 1f));
		tr.put("translation", floatList(-0.5f, 0f, -0.5f));
		tr.put("scale", floatList(1f, 1f, 1f));
		nbt.put("transformation", tr);
		nbt.putInt("teleport_duration", teleportTicks);
		CompoundTag brightness = new CompoundTag();
		brightness.putInt("sky", 15);
		brightness.putInt("block", 15);
		nbt.put("brightness", brightness);
		nbt.putBoolean("Glowing", true);
		nbt.putInt("glow_color_override", glow);
		ListTag tags = new ListTag();
		tags.add(StringTag.valueOf(Fx.FX_TAG));
		nbt.put("Tags", tags);
		return nbt;
	}

	private static CompoundTag augmentDisplay(CompoundTag nbt) {
		CompoundTag brightness = new CompoundTag();
		brightness.putInt("sky", 15);
		brightness.putInt("block", 15);
		nbt.put("brightness", brightness);
		nbt.putFloat("view_range", 2.0f);
		return nbt;
	}

	private static ListTag floatList(float... values) {
		ListTag list = new ListTag();
		for (float v : values) list.add(FloatTag.valueOf(v));
		return list;
	}

	private static net.minecraft.core.particles.ParticleOptions particle(String id) {
		return switch (id == null ? "" : id) {
			case "minecraft:soul" -> ParticleTypes.SOUL;
			case "minecraft:explosion" -> ParticleTypes.EXPLOSION;
			case "minecraft:large_smoke" -> ParticleTypes.LARGE_SMOKE;
			case "minecraft:sculk_soul" -> ParticleTypes.SCULK_SOUL;
			default -> ParticleTypes.SOUL;
		};
	}

	private static void tickLook(ServerLevel level, LookBurst burst) {
		burst.tick++;
		int t = burst.tick;
		int total = DEATH_IMPLODE + DEATH_SCATTER;
		if (t > total) {
			for (int id : burst.pieces) {
				Entity e = level.getEntity(id);
				if (e != null) Fx.discardHelper(level, e);
			}
			burst.pieces.clear();
			return;
		}
		if (t == 1) {
			level.sendParticles(particle(burst.particle), burst.center.x, burst.center.y, burst.center.z,
				60, 2.0, 2.0, 2.0, 0.1);
			KitCoreBridge.sound(level, burst.sound, burst.center, 4.0f, 0.6f);
		}
		int spawnTo = Math.min(burst.pieces.size() + PIECES_PER_TICK, burst.want);
		while (burst.pieces.size() < spawnTo) {
			int index = burst.pieces.size();
			double angle = index / (double) burst.want * Math.PI * 2.0;
			Vec3 here = new Vec3(burst.center.x + Math.cos(angle) * 2.8,
				burst.center.y + (index % 5) * 0.8, burst.center.z + Math.sin(angle) * 2.8);
			boolean block = burst.display.startsWith("block:");
			String id = block ? burst.display.substring(6) : burst.display;
			var nbt = block ? exactBlockDisplay(id, burst.glow, 2) : exactItemDisplay(id, 0.8f, burst.glow, 2);
			nbt.putBoolean("Glowing", true);
			Entity e = Fx.summonHelper(level, block ? "minecraft:block_display" : "minecraft:item_display",
				here, nbt);
			if (e == null) break;
			burst.pieces.add(e.getId());
		}
		for (int index = 0; index < burst.pieces.size(); index++) {
			Entity e = level.getEntity(burst.pieces.get(index));
			if (e == null) continue;
			double angle = index / (double) burst.want * Math.PI * 2.0;
			Vec3 at;
			if (t <= DEATH_IMPLODE) {
				double p = t / (double) DEATH_IMPLODE;
				at = new Vec3(burst.center.x + Math.cos(angle) * 2.8 * (1.0 - p),
					burst.center.y + (index % 5) * 0.8 * (1.0 - p),
					burst.center.z + Math.sin(angle) * 2.8 * (1.0 - p));
			} else {
				double e2 = t - DEATH_IMPLODE;
				double speed = 0.25 + (index % 4) * 0.12;
				double up = 0.15 + (index % 3) * 0.1;
				at = new Vec3(burst.center.x + Math.cos(angle) * speed * e2,
					burst.center.y + up * e2 - 0.015 * e2 * e2,
					burst.center.z + Math.sin(angle) * speed * e2);
			}
			e.teleportTo(at.x, at.y, at.z);
			e.setYRot(t * 30.0f + index * 17.0f);
			e.setXRot(0f);
		}
		if (t == DEATH_IMPLODE) {
			level.sendParticles(particle(burst.burst), burst.center.x, burst.center.y, burst.center.z,
				70, 2.4, 2.4, 2.4, 0.1);
			level.sendParticles(particle(burst.particle), burst.center.x, burst.center.y, burst.center.z,
				50, 1.8, 1.8, 1.8, 0.1);
			KitCoreBridge.sound(level, burst.sound, burst.center, 4.0f, 0.5f);
		} else if (t % 5 == 0) {
			level.sendParticles(particle(burst.particle), burst.center.x, burst.center.y, burst.center.z,
				12, 1.2, 1.2, 1.2, 0.04);
		}
		if (t == total) {
			for (int id : burst.pieces) {
				Entity e = level.getEntity(id);
				if (e != null) Fx.discardHelper(level, e);
			}
			burst.pieces.clear();
		}
	}

	private static void tickVariant(ServerLevel level, VariantBurst death) {
		death.tick++;
		int t = death.tick;
		for (int index = 0; index < death.pieces.size(); index++) {
			Entity e = level.getEntity(death.pieces.get(index));
			if (e == null) continue;
			double angle = index / 14.0 * Math.PI * 2.0;
			Vec3 at;
			if (t <= VARIANT_IMPLODE) {
				double p = t / (double) VARIANT_IMPLODE;
				at = new Vec3(death.center.x + Math.cos(angle) * 3.0 * (1.0 - p),
					death.center.y + (index % 4) * 0.7 * (1.0 - p),
					death.center.z + Math.sin(angle) * 3.0 * (1.0 - p));
			} else {
				double e2 = t - VARIANT_IMPLODE;
				double speed = 0.22 + (index % 4) * 0.1;
				at = new Vec3(death.center.x + Math.cos(angle) * speed * e2,
					death.center.y + 0.14 * e2 - 0.012 * e2 * e2,
					death.center.z + Math.sin(angle) * speed * e2);
			}
			e.teleportTo(at.x, at.y, at.z);
			e.setYRot(t * 25.0f + index * 17.0f);
			e.setXRot(0f);
		}
		if (t == VARIANT_IMPLODE) {
			level.sendParticles(ParticleTypes.EXPLOSION, death.center.x, death.center.y, death.center.z,
				3, 1.0, 1.0, 1.0, 0.0);
			level.sendParticles(ParticleTypes.LARGE_SMOKE, death.center.x, death.center.y, death.center.z,
				60, 2.0, 2.0, 2.0, 0.1);
			KitCoreBridge.sound(level, death.sound, death.center, 4.0f, 0.5f);
		}
		if (t >= VARIANT_IMPLODE + VARIANT_SCATTER) {
			for (int id : death.pieces) {
				Entity e = level.getEntity(id);
				if (e != null) Fx.discardHelper(level, e);
			}
			death.pieces.clear();
		}
	}

	static void tick(ServerLevel level) {
		if (level == null) return;
		String dim = BossUtil.dimensionId(level);
		if (!LOOK.isEmpty()) {
			List<LookBurst> keep = new ArrayList<>();
			List<LookBurst> all = new ArrayList<>(LOOK);
			LOOK.clear();
			for (LookBurst b : all) {
				if (!b.dimension.equals(dim)) {
					keep.add(b);
					continue;
				}
				tickLook(level, b);
				if (!b.pieces.isEmpty() || b.tick < DEATH_IMPLODE + DEATH_SCATTER) keep.add(b);
			}
			LOOK.addAll(keep);
		}
		if (!VARIANT.isEmpty()) {
			List<VariantBurst> keep = new ArrayList<>();
			List<VariantBurst> all = new ArrayList<>(VARIANT);
			VARIANT.clear();
			for (VariantBurst b : all) {
				if (!b.dimension.equals(dim)) {
					keep.add(b);
					continue;
				}
				tickVariant(level, b);
				if (b.tick < VARIANT_IMPLODE + VARIANT_SCATTER) keep.add(b);
			}
			VARIANT.addAll(keep);
		}
	}

	static void cleanAll() {
		LOOK.clear();
		VARIANT.clear();
	}
}
