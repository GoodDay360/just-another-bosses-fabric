package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.api.BossContext;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Look;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Cine;
import com.goodday360.justanotherbosses.core.Phases;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ExplosionDamageCalculator;

import net.minecraft.world.phys.Vec3;

/**
 * Pure-Java port of {@code rust/src/common/rise.rs}: the rising phase's arrival (roar, name,
 * refill from empty, closing soul ring, shockwave push, rolling flame) and the shared rift
 * prelude {@link RiftRise}.
 */
final class BespokeRise {
	static final int RISE_TICKS = 60;
	static final int REFILL = 40;
	static final int SHOCKWAVE_AT = 44;
	static final float SHOCKWAVE_RADIUS = 7.0f;
	static final float SHOCKWAVE_KNOCKBACK = 1.6f;

	private BespokeRise() {
	}

	/** One tick of the arrival into the current phase, exactly as Rust's {@code play_rise}. */
	static void playRise(BossContext cx, int tick, String sound, String key, Phases.Phase phase) {
		Entity entity = cx.entity();
		ServerLevel level = cx.level();
		Vec3 at = entity.getEyePosition();
		if (tick == 0) {
			Vec3 ground = new Vec3(cx.position().x, cx.position().y + 0.06, cx.position().z);
			double radius = com.goodday360.justanotherbosses.core.Magic.radius(key);
			Cine.play(BossUtil.dimensionId(level), new BespokeMagic.MagicCircle(ground, key, RISE_TICKS)
				.withSound().sized(radius));
			Cine.play(BossUtil.dimensionId(level), new BespokeMagic.Sigil(ground, key, RISE_TICKS, radius));
			Phases.applyName(entity, phase);
			if (entity instanceof net.minecraft.world.entity.LivingEntity living) {
				Phases.applySize(living, phase);
				living.setHealth(1.0f);
			}
			KitCore.sound(level, sound, at, 5.0f, 0.8f);
			level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 60, 1.5, 1.5, 1.5, 0.1);
			level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 30, 1.0, 1.0, 1.0, 0.05);
		}
		if (entity instanceof net.minecraft.world.entity.LivingEntity living) {
			float max = Math.max(1.0f, living.getMaxHealth());
			if (tick <= REFILL) {
				float health = max * Math.max(1.0f / max, tick / (float) REFILL);
				living.setHealth(health);
			}
		}
		if (tick < SHOCKWAVE_AT) {
			double r = 6.0 * (1.0 - tick / (double) SHOCKWAVE_AT) + 0.5;
			List<Vec3> ring = KitCore.ring(at, r, 14, tick * 0.3);
			KitCore.drawAt(level, Look.of("minecraft:soul"), ring);
			level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 2, 0.5, 0.5, 0.5, 0.01);
		} else if (tick == SHOCKWAVE_AT) {
			pushExplosion(level, entity, at);
			KitCore.sound(level, "entity.warden.sonic_boom", at, 4.0f, 0.7f);
		} else {
			double r = 1.5 + (tick - SHOCKWAVE_AT) * 1.2;
			List<Vec3> ring = KitCore.ring(new Vec3(at.x, at.y - 1.0, at.z), r, 32, 0.0);
			KitCore.drawAt(level, Look.of("minecraft:soul_fire_flame"), ring);
		}
	}

	static void pushExplosion(ServerLevel level, Entity source, Vec3 at) {
		pushExplosion(level, source, at, SHOCKWAVE_RADIUS, SHOCKWAVE_KNOCKBACK);
	}

	static void pushExplosion(ServerLevel level, Entity source, Vec3 at, float radius, float knockback) {
		ExplosionDamageCalculator calc = new ExplosionDamageCalculator() {
			@Override
			public boolean shouldDamageEntity(net.minecraft.world.level.Explosion explosion, Entity entity) {
				return false;
			}

			@Override
			public float getKnockbackMultiplier(Entity entity) {
				return knockback;
			}

			@Override
			public boolean shouldBlockExplode(net.minecraft.world.level.Explosion explosion,
					net.minecraft.world.level.BlockGetter reader, net.minecraft.core.BlockPos pos,
					net.minecraft.world.level.block.state.BlockState state, float power) {
				return false;
			}
		};
		try {
			level.explode(source, null, calc, at.x, at.y, at.z, radius, false,
				net.minecraft.world.level.Level.ExplosionInteraction.NONE);
		} catch (Throwable ignored) {
		}
	}

	/** Exact port of Rust's shared {@code RiftRise} prelude (70 ticks; used when no boss-specific prelude). */
	static final class RiftRise implements Phases.Prelude {
		private static final int TOTAL = 70;
		private final String icon;
		private final int glow;
		private final String sound;
		private final java.util.List<Entity> pieces = new java.util.ArrayList<>();
		private boolean opened;

		RiftRise(String icon, int glow, String sound) {
			this.icon = icon;
			this.glow = glow;
			this.sound = sound;
		}

		@Override
		public int ticks() {
			return TOTAL;
		}

		@Override
		public void tick(ServerLevel level, Vec3 at, int t) {
			if (t == 0) {
				for (int index = 0; index < 16; index++) {
					double angle = index / 16.0 * Math.PI * 2.0;
					Vec3 spot = new Vec3(at.x + Math.cos(angle) * 4.5,
						at.y + 0.6 + (index % 4) * 0.8, at.z + Math.sin(angle) * 4.5);
					var nbt = com.goodday360.justanotherbosses.core.Fx.itemDisplay(icon, 1.0f, glow, 2);
					Entity e = com.goodday360.justanotherbosses.core.Fx.summonHelper(level,
						"minecraft:item_display", spot, nbt);
					if (e != null) pieces.add(e);
				}
				KitCore.sound(level, sound, at, 5.0f, 0.6f);
				KitCore.sound(level, "block.end_portal.spawn", at, 2.5f, 0.6f);
				level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y, at.z, 50, 1.5, 1.5, 1.5, 0.1);
				level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 30, 1.5, 1.5, 1.5, 0.05);
			}
			double p = Math.max(0.0, Math.min(1.0, t / (double) TOTAL));
			double radius = 4.5 * (1.0 - p) + 0.35;
			for (int index = 0; index < pieces.size(); index++) {
				Entity entity = pieces.get(index);
				if (entity == null || entity.isRemoved()) continue;
				double angle = index / 16.0 * Math.PI * 2.0 + t * 0.16;
				Vec3 spot = new Vec3(at.x + Math.cos(angle) * radius,
					at.y + 0.6 + (index % 4) * 0.8 * (1.0 - p) + p * 2.2,
					at.z + Math.sin(angle) * radius);
				entity.setYRot(t * 20.0f + index * 30.0f);
				entity.setXRot(0f);
				entity.teleportTo(spot.x, spot.y, spot.z);
			}
			if (t % 3 == 0) {
				List<Vec3> ring = KitCore.ring(new Vec3(at.x, at.y + 0.12, at.z), radius, 16, -t * 0.2);
				KitCore.drawAt(level, Look.of("minecraft:reverse_portal"), ring);
			}
			if (t == TOTAL * 2 / 3 && !opened) {
				opened = true;
				java.util.List<Vec3> seam = new java.util.ArrayList<>();
				for (int i = 0; i < 10; i++) seam.add(new Vec3(at.x, at.y + 0.4 + i * 0.45, at.z));
				KitCore.drawAt(level, Look.of("minecraft:reverse_portal"), seam);
				KitCore.drawAt(level, Look.of("minecraft:soul"), seam);
				KitCore.sound(level, "block.end_portal.spawn", at, 3.0f, 0.8f);
			}
			if (t + 1 >= TOTAL) {
				level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 3, 1.0, 1.0, 1.0, 0.0);
				level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 60, 1.8, 1.8, 1.8, 0.1);
				level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y, at.z, 40, 1.4, 1.4, 1.4, 0.12);
				KitCore.sound(level, sound, at, 4.0f, 0.5f);
			}
		}

		@Override
		public void cleanUp() {
			for (Entity e : pieces) {
				if (e != null && !e.isRemoved()) e.discard();
			}
			pieces.clear();
		}
	}
}
