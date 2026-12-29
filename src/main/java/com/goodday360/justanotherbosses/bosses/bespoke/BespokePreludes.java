package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Look;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Note;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Playing;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Pose;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Prop;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Style;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Cine;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Phases;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Exact ports of every bespoke boss's phase-rise prelude from {@code rust/src/bosses/<boss>/}. */
final class BespokePreludes {
	private static final double TAU = Math.PI * 2.0;

	private BespokePreludes() {
	}

	private static KitCore.Prop block(ServerLevel level, String id, Vec3 at, float yaw, float pitch, Pose pose, Style style) {
		return KitCore.Prop.block(new BespokeHost(level), id, at, yaw, pitch, pose, style);
	}

	private static KitCore.Prop item(ServerLevel level, String id, Vec3 at, float yaw, float pitch, Pose pose, Style style) {
		return KitCore.Prop.item(new BespokeHost(level), id, at, yaw, pitch, pose, style);
	}

	private static void glide(ServerLevel level, KitCore.Prop prop, Vec3 at, float yaw, float pitch, boolean turn) {
		if (prop != null && level != null) prop.glide(new BespokeHost(level), at, yaw, pitch, turn);
	}

	private static boolean pose(ServerLevel level, KitCore.Prop prop, Pose pose, int ticks) {
		return prop != null && level != null && prop.pose(new BespokeHost(level), pose, ticks);
	}

	private static void remove(ServerLevel level, KitCore.Prop prop) {
		if (prop == null) return;
		if (level != null) prop.remove(new BespokeHost(level));
	}

	private static void sound(ServerLevel level, String id, Vec3 at, float volume, float pitch) {
		KitCore.sound(level, id, at, volume, pitch);
	}

	private static void draw(ServerLevel level, Look look, List<Vec3> points) {
		KitCore.drawAt(level, look, points);
	}

	private static void puff(ServerLevel level, Look look, Vec3 at) {
		KitCore.puffAt(level, look, at);
	}

	private static void burst(ServerLevel level, String particle, Vec3 at, double sx, double sy, double sz, double speed, int count) {
		ParticleOptions opts = particleOptions(particle);
		level.sendParticles(opts, at.x, at.y, at.z, count, sx, sy, sz, speed);
	}

	private static ParticleOptions particleOptions(String id) {
		Look l = Look.of(id);
		return KitCore.particleOptions(l);
	}

	private static float quatYaw(float[] q) {
		return 0f;
	}

	// ================= Wither's own rebirth =================
	static final class WitherRebirth implements Phases.Prelude {
		private static final int TICKS = 290;
		private static final double[][] BLOCKS = {{0, 0, 0}, {0, 1, 0}, {-1, 1, 0}, {1, 1, 0}};
		private static final int[] BLOCK_AT = {30, 62, 90, 118};
		private static final double BLOCK_DEPTH = 3.0;
		private static final int BLOCK_GLIDE = 26;
		private static final int SKULLS_AT = 150;
		private static final int[] SLAM_AT = {200, 228, 256};
		private static final int HOVER = 22;
		private static final int GATHER = 10;
		private static final double HOVER_HEIGHT = 2.5;
		private static final double ORBIT_RADIUS = 4.0;
		private static final double ORBIT_HEIGHT = 3.5;
		private static final double ORBIT_SPEED = 0.12;
		private static final float SKULL_SCALE = 2.0f;
		private static final int SKULL_GLIDE = 2;
		private static final int GLOW = 0x3FE0FF;
		private static final int AURA_GRACE = 20;
		private static final int AURA_EVERY = 20;
		private static final double AURA_HEIGHT = 4.0;
		private final double auraRadius;
		private final float auraDamage;
		private final Prop[] blocks = new Prop[4];
		private final Prop[] skulls = new Prop[3];
		private int nextBeat;
		private ServerLevel lastLevel;

		WitherRebirth() {
			BespokeConfig cfg = new BespokeConfig("wither");
			this.auraRadius = Math.max(0.0, Math.min(64.0, cfg.d("rebirth", "aura_radius", 6.0)));
			this.auraDamage = (float) Math.max(0.0, Math.min(1000.0, cfg.d("rebirth", "aura_damage", 4.0)));
		}

		@Override
		public int ticks() {
			return TICKS;
		}

		private static Vec3 add(Vec3 a, double dx, double dy, double dz) {
			return new Vec3(a.x + dx, a.y + dy, a.z + dz);
		}

		private static Vec3 orbit(Vec3 at, int t, int i) {
			double angle = t * ORBIT_SPEED + i * TAU / 3.0;
			double bob = Math.sin(t * 0.3 + i) * 0.3;
			return new Vec3(at.x + ORBIT_RADIUS * Math.cos(angle), at.y + ORBIT_HEIGHT + bob,
				at.z + ORBIT_RADIUS * Math.sin(angle));
		}

		private static Vec3 lerp(Vec3 a, Vec3 b, double p) {
			return new Vec3(a.x + (b.x - a.x) * p, a.y + (b.y - a.y) * p, a.z + (b.z - a.z) * p);
		}

		private static double smooth(double p) {
			p = Math.max(0.0, Math.min(1.0, p));
			return p * p * (3.0 - 2.0 * p);
		}

		private void aura(ServerLevel level, Vec3 at, int t) {
			if (auraRadius <= 0.0 || auraDamage <= 0.0) return;
			if (t % 3 == 0) {
				int n = (int) (auraRadius * 6.0);
				List<Vec3> ring = KitCore.ring(new Vec3(at.x, at.y + 0.1, at.z), auraRadius, n, t * 0.05);
				draw(level, Look.of("minecraft:soul_fire_flame"), ring);
			}
			if (t < AURA_GRACE || (t - AURA_GRACE) % AURA_EVERY != 0) return;
			for (ServerPlayer player : level.players()) {
				boolean playing = !player.isCreative() && !player.isSpectator();
				Vec3 pos = player.position();
				double flat = Math.sqrt(Math.pow(pos.x - at.x, 2.0) + Math.pow(pos.z - at.z, 2.0));
				if (playing && flat <= auraRadius && Math.abs(pos.y - at.y) <= AURA_HEIGHT) {
					BossUtil.hurtByType(level, player, auraDamage, "minecraft:magic", null, null);
					sound(level, "minecraft:block.soul_sand.break", pos, 1.0f, 0.5f);
				}
			}
		}

		@Override
		public void tick(ServerLevel level, Vec3 at, int t) {
			lastLevel = level;
			Vec3 center = new Vec3(at.x, at.y + 1.5, at.z);
			aura(level, at, t);
			int seep = 1 + t / 20;
			level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, seep, 1.2, 0.2, 1.2, 0.02);
			if (t % 3 == 0) level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, seep, 1.5, 0.1, 1.5, 0.03);
			if (t == 0) sound(level, "minecraft:particle.soul_escape", at, 3.0f, 0.5f);
			if (t >= nextBeat) {
				float p = t / (float) TICKS;
				sound(level, "minecraft:entity.warden.heartbeat", at, 3.0f, 0.5f + 0.3f * p);
				int gap = 32 - (32 - 10) * t / TICKS;
				nextBeat = t + gap;
			}
			for (int i = 0; i < 4; i++) {
				int start = BLOCK_AT[i];
				Vec3 place = add(at, BLOCKS[i][0], BLOCKS[i][1], BLOCKS[i][2]);
				if (t == start) {
					sound(level, "minecraft:block.soul_sand.break", place, 2.5f, 0.5f);
					Style style = Style.glowing(GLOW).glide(BLOCK_GLIDE);
					Vec3 below = new Vec3(place.x, place.y - BLOCK_DEPTH, place.z);
					blocks[i] = block(level, "minecraft:soul_sand", below, 0f, 0f,
						Pose.block(1f, 1f, 1f), style);
				} else if (t == start + 1) {
					glide(level, blocks[i], place, 0f, 0f, false);
				} else if (t > start && t < start + BLOCK_GLIDE) {
					double p = (t - start) / (double) BLOCK_GLIDE;
					Vec3 rising = new Vec3(place.x, place.y - BLOCK_DEPTH * (1.0 - p) + 0.5, place.z);
					burst(level, "minecraft:soul_fire_flame", rising, 0.4, 0.2, 0.4, 0.01, 3);
				} else if (t == start + BLOCK_GLIDE) {
					Vec3 middle = new Vec3(place.x, place.y + 0.5, place.z);
					sound(level, "minecraft:block.soul_sand.place", middle, 3.0f, 0.6f);
					sound(level, "minecraft:block.respawn_anchor.charge", middle, 1.5f, 0.6f + i * 0.15f);
					burst(level, "minecraft:soul", middle, 0.5, 0.5, 0.5, 0.05, 12);
					burst(level, "minecraft:large_smoke", middle, 0.4, 0.4, 0.4, 0.02, 4);
				}
			}
			if (t == SKULLS_AT) {
				sound(level, "minecraft:entity.wither.ambient", center, 3.0f, 0.5f);
				for (int i = 0; i < 3; i++) {
					Vec3 from = orbit(at, t, i);
					burst(level, "minecraft:soul_fire_flame", from, 0.3, 0.3, 0.3, 0.05, 10);
					skulls[i] = item(level, "minecraft:wither_skeleton_skull", from, 0f, 0f,
						Pose.sized(SKULL_SCALE), Style.glowing(GLOW).glide(SKULL_GLIDE));
				}
			}
			if (t > SKULLS_AT) {
				for (int i = 0; i < 3; i++) {
					Prop skull = skulls[i];
					if (skull == null) continue;
					Vec3 seat = add(add(at, BLOCKS[i + 1][0], BLOCKS[i + 1][1], BLOCKS[i + 1][2]), 0, 1.5, 0);
					int hoverFrom = SLAM_AT[i] - HOVER;
					Vec3 above = new Vec3(seat.x, seat.y + HOVER_HEIGHT, seat.z);
					if (t < hoverFrom) {
						Vec3 from = orbit(at, t, i);
						float yaw = (float) ((Math.toDegrees(t * ORBIT_SPEED)) % 360.0);
						glide(level, skull, from, yaw, 0f, true);
						burst(level, "minecraft:soul_fire_flame", from, 0.15, 0.15, 0.15, 0.0, 1);
					} else if (t < SLAM_AT[i]) {
						int k = t - hoverFrom;
						Vec3 to;
						if (k < GATHER) {
							double p = smooth((k + 1) / (double) GATHER);
							to = lerp(orbit(at, hoverFrom, i), above, p);
						} else {
							double shake = 0.04 + 0.01 * (k - GATHER);
							double side = k % 2 == 0 ? shake : -shake;
							to = new Vec3(above.x + side, above.y, above.z - side);
						}
						glide(level, skull, to, 0f, 0f, true);
						if (k == GATHER) sound(level, "minecraft:entity.wither_skeleton.ambient", to, 2.5f, 0.5f);
						if (k >= GATHER) {
							burst(level, "minecraft:soul", to, 0.3, 0.3, 0.3, 0.02, 2);
							burst(level, "minecraft:soul_fire_flame", to, 0.2, 0.2, 0.2, 0.01, 1);
						}
					} else if (t == SLAM_AT[i]) {
						glide(level, skull, seat, 0f, 0f, true);
						draw(level, Look.of("minecraft:soul"), KitCore.line(above, seat, 10));
					} else if (t == SLAM_AT[i] + SKULL_GLIDE) {
						sound(level, "minecraft:entity.wither.break_block", seat, 2.0f, 0.6f);
						sound(level, "minecraft:entity.wither.shoot", seat, 2.5f, 0.5f);
						burst(level, "minecraft:soul_fire_flame", seat, 0.4, 0.4, 0.4, 0.08, 20);
						burst(level, "minecraft:sculk_soul", seat, 0.3, 0.3, 0.3, 0.05, 10);
						draw(level, Look.of("minecraft:soul"), KitCore.ring(new Vec3(seat.x, seat.y - 0.4, seat.z), 1.2, 16, 0.0));
					}
				}
			}
			int last = SLAM_AT[2] + SKULL_GLIDE;
			if (t == last) sound(level, "minecraft:block.respawn_anchor.set_spawn", center, 3.0f, 0.5f);
			if (t > last) {
				double p = (t - last) / (double) (TICKS - last);
				List<Vec3> ring = KitCore.ring(center, 3.5 * (1.0 - p) + 0.3, 20, t * 0.4);
				draw(level, Look.of("minecraft:soul_fire_flame"), ring);
				burst(level, "minecraft:sculk_soul", center, 0.6, 0.6, 0.6, 0.02, 4);
			}
		}

		@Override
		public void cleanUp() {
			ServerLevel level = lastLevel;
			for (int i = 0; i < 4; i++) {
				Prop p = blocks[i];
				blocks[i] = null;
				if (p != null && level != null) {
					net.minecraft.world.entity.Entity e = level.getEntity(p.id);
					if (e != null) Fx.discardHelper(level, e);
				}
			}
			for (int i = 0; i < 3; i++) {
				Prop p = skulls[i];
				skulls[i] = null;
				if (p != null && level != null) {
					net.minecraft.world.entity.Entity e = level.getEntity(p.id);
					if (e != null) Fx.discardHelper(level, e);
				}
			}
		}
	}

	// ================= The Hollow Lord: Lord of Echoes =================
	static final class LordOfEchoes implements Phases.Prelude {
		private static final int GRAVE = 0x9A6BFF;
		private static final int SOUL = 0xBFE8FF;
		private static final int DARK = 0x2A2040;
		private static final int TICKS = 70;
		private static final Note[] OPEN = KitCore.score(
			KitCore.hit(0, "entity.zombie.ambient", 0.5f, 4.5f),
			KitCore.roll(2, "block.crying_obsidian.place", 0.55f, 3.5f, 4, 8, 0.05f),
			KitCore.hit(30, "entity.wither.spawn", 0.5f, 3.5f));
		private static final Note[] BURST = KitCore.score(
			KitCore.hit(0, "entity.zombie_villager.death", 0.55f, 5.0f),
			KitCore.hit(0, "entity.wither.break_block", 0.5f, 5.0f),
			KitCore.roll(2, "entity.wither.spawn", 0.5f, 4.0f, 4, 2, 0.07f));
		private Vec3 at = Vec3.ZERO;
		private Prop sun;
		private final List<Prop> shards = new ArrayList<>();
		private Playing sound;
		private ServerLevel lastLevel;

		private Vec3 shardAt(int i, int t) {
			double a = i / 3.0 * TAU + t * 0.1;
			double k = Math.max(0.0, Math.min(1.0, t / (double) TICKS));
			double r = 4.2 - k * 2.8;
			return new Vec3(at.x + Math.cos(a) * r, at.y + 2.2 + k * 1.0, at.z + Math.sin(a) * r);
		}

		@Override
		public int ticks() {
			return TICKS;
		}

		@Override
		public void tick(ServerLevel level, Vec3 pos, int t) {
			lastLevel = level;
			if (t == 0) {
				at = new Vec3(pos.x, pos.y - 0.2, pos.z);
				sound = new Playing(OPEN);
				sun = block(level, "minecraft:crying_obsidian", new Vec3(pos.x, pos.y + 7.0, pos.z), 0f, 0f,
					Pose.blockCentred(0.95f, 0.95f, 0.95f), Style.glowing(GRAVE).glide(16));
				glide(level, sun, new Vec3(pos.x, pos.y + 2.2, pos.z), 0f, 0f, false);
				for (int i = 0; i < 3; i++) {
					double a = i / 3.0 * TAU;
					Vec3 spot = new Vec3(pos.x + Math.cos(a) * 4.2, pos.y + 2.2, pos.z + Math.sin(a) * 4.2);
					Prop shard = block(level, "minecraft:crying_obsidian", spot, 0f, 0f,
						Pose.blockCentred(0.3f, 0.3f, 0.3f), Style.glowing(SOUL).glide(5));
					if (shard != null) shards.add(shard);
				}
				Cine.play(BossUtil.dimensionId(level), new KitCore.Vortex(
					new Vec3(pos.x, pos.y + 2.2, pos.z), 5.0, 4.5, 62, 6, true,
					Look.tinted("minecraft:soul", SOUL)));
			}
			if (t >= 2 && t % 2 == 0 && t < 62) {
				double k = Math.max(0.0, Math.min(1.0, t / (double) TICKS));
				for (int i = 0; i < shards.size(); i++) {
					glide(level, shards.get(i), shardAt(i, t), t * 24.0f + i * 60.0f, 0f, true);
				}
				if (t % 10 == 0) {
					for (double r : new double[] {1.6, 2.8}) {
						List<Vec3> ring = KitCore.ring(new Vec3(at.x, at.y + 0.15, at.z), r + k * 0.8, 22, t * 0.2);
						draw(level, Look.dust(SOUL, 1.2f), ring);
					}
					puff(level, Look.dust(GRAVE, 1.4f).spread(0.6, 0.5, 0.6).speed(0.05).count(5),
						new Vec3(at.x, at.y + 2.2, at.z));
				}
				if (t % 12 == 0 && sun != null) {
					float grow = (float) (0.95 + k * 0.3);
					pose(level, sun, Pose.blockCentred(grow, grow, grow).turned(
						KitCore.quat(0f, 1f, 0f, t * 0.08f)), 6);
				}
			}
			if (t == 62) {
				sound = new Playing(BURST);
				Vec3 core = new Vec3(at.x, at.y + 2.2, at.z);
				puff(level, Look.tinted("minecraft:soul", SOUL).spread(1.5, 1.4, 1.5).speed(0.15).count(36), core);
				puff(level, Look.dust(GRAVE, 1.7f).spread(1.4, 1.3, 1.4).count(32), core);
				puff(level, Look.dust(DARK, 1.5f).spread(1.4, 1.3, 1.4).count(26), core);
				Cine.play(BossUtil.dimensionId(level), new KitCore.Shockwave(
					new Vec3(at.x, at.y + 0.1, at.z), 7.5, 22, Look.tinted("minecraft:soul", SOUL)));
				sound(level, "entity.zombie.ambient", core, 5.0f, 0.5f);
			}
			if (sound != null && !sound.tick(level, new Vec3(at.x, at.y + 2.0, at.z))) sound = null;
		}

		@Override
		public void cleanUp() {
			if (sun != null) {
				remove(lastLevel, sun);
				sun = null;
			}
			for (Prop p : shards) remove(lastLevel, p);
			shards.clear();
		}
	}

	// ================= The Bonewright Ascendant =================
	static final class BonewrightAscendant implements Phases.Prelude {
		private static final int BONE = 0xE8E4D8;
		private static final int STEEL = 0xC8D4E0;
		private static final int WHITE = 0xFFFFFF;
		private static final int RISE_TICKS = 70;
		private static final Note[] RISE_OPEN = KitCore.score(
			KitCore.hit(0, "entity.skeleton.ambient", 0.6f, 4.5f),
			KitCore.roll(2, "entity.skeleton.step", 0.65f, 3.5f, 6, 5, 0.05f),
			KitCore.hit(30, "item.crossbow.loading_middle", 0.6f, 4.5f));
		private static final Note[] RISE_BURST = KitCore.score(
			KitCore.hit(0, "item.crossbow.shoot", 0.6f, 5.0f),
			KitCore.hit(0, "entity.skeleton.hurt", 0.6f, 5.0f),
			KitCore.roll(2, "entity.arrow.shoot", 0.65f, 4.5f, 4, 2, 0.08f));
		private Vec3 at = Vec3.ZERO;
		private Prop bow;
		private final List<Prop> spokes = new ArrayList<>();
		private Playing sound;
		private ServerLevel lastLevel;

		private Vec3 spokeAt(int i, int t) {
			double a = i / 8.0 * TAU + t * 0.09;
			double k = Math.max(0.0, Math.min(1.0, t / (double) RISE_TICKS));
			double r = 4.4 - k * 2.4;
			return new Vec3(at.x + Math.cos(a) * r, at.y + 2.2, at.z + Math.sin(a) * r);
		}

		@Override
		public int ticks() {
			return RISE_TICKS;
		}

		@Override
		public void tick(ServerLevel level, Vec3 pos, int t) {
			lastLevel = level;
			if (t == 0) {
				at = new Vec3(pos.x, pos.y - 0.2, pos.z);
				sound = new Playing(RISE_OPEN);
				bow = item(level, "minecraft:bow", new Vec3(pos.x, pos.y - 1.6, pos.z), 0f, 0f,
					Pose.sized(2.1f).turned(KitCore.quat(0f, 0f, 1f, 0.4f)),
					Style.glowing(STEEL).glide(12));
				glide(level, bow, new Vec3(pos.x, pos.y + 2.2, pos.z), 0f, 0f, false);
				for (int i = 0; i < 8; i++) {
					double a = i / 8.0 * TAU;
					Vec3 spot = new Vec3(pos.x + Math.cos(a) * 4.4, pos.y + 2.2, pos.z + Math.sin(a) * 4.4);
					Prop s = item(level, "minecraft:spectral_arrow", spot, 0f, 0f,
						Pose.sized(0.85f).turned(KitCore.quat(1f, 0f, 0f, 0.5f)),
						Style.glowing(BONE).glide(5));
					if (s != null) spokes.add(s);
				}
				Cine.play(BossUtil.dimensionId(level), new KitCore.Vortex(
					new Vec3(pos.x, pos.y + 2.0, pos.z), 5.0, 4.0, 62, 8, true,
					Look.block("minecraft:bone_block")));
			}
			if (t >= 2 && t % 2 == 0 && t < 62) {
				double k = Math.max(0.0, Math.min(1.0, t / (double) RISE_TICKS));
				for (int i = 0; i < spokes.size(); i++) {
					glide(level, spokes.get(i), spokeAt(i, t), t * 32.0f + i * 45.0f, 0f, true);
				}
				if (t % 8 == 0) {
					puff(level, Look.dust(BONE, 1.4f).spread(0.7, 0.5, 0.7).speed(0.05).count(5),
						new Vec3(pos.x, pos.y + 2.2, pos.z));
				}
				if (t % 10 == 0 && bow != null) {
					pose(level, bow, Pose.sized(2.1f + (float) k * 0.4f).turned(
						KitCore.quat(0f, 0f, 1f, 0.4f + t * 0.03f)), 6);
				}
			}
			if (t == 62) {
				sound = new Playing(RISE_BURST);
				Vec3 core = new Vec3(pos.x, pos.y + 2.2, pos.z);
				puff(level, Look.block("minecraft:bone_block").spread(1.4, 1.3, 1.4).speed(0.15).count(34), core);
				puff(level, Look.dust(STEEL, 1.7f).spread(1.4, 1.3, 1.4).count(32), core);
				Cine.play(BossUtil.dimensionId(level), new KitCore.Shockwave(
					new Vec3(pos.x, pos.y + 0.1, pos.z), 6.5, 22, Look.dust(WHITE, 1.3f)));
				sound(level, "entity.skeleton.ambient", core, 5.0f, 0.6f);
			}
			if (sound != null && !sound.tick(level, new Vec3(at.x, at.y + 1.6, at.z))) sound = null;
		}

		@Override
		public void cleanUp() {
			if (bow != null) {
				remove(lastLevel, bow);
				bow = null;
			}
			for (Prop p : spokes) remove(lastLevel, p);
			spokes.clear();
		}
	}

	// ================= Rift Evoker: the word gathers again =================
	static final class SecondWord implements Phases.Prelude {
		private static final int JADE = 0x2FD3A0;
		private static final int BONE = 0xFFF2C2;
		private static final int PRELUDE_TICKS = 80;
		private static final Note[] SECOND = KitCore.score(
			KitCore.roll(0, "entity.evoker.prepare_wololo", 0.5f, 4.0f, 2, 26, 0.08f),
			KitCore.hit(46, "item.totem.use", 0.55f, 4.0f),
			KitCore.hit(52, "block.beacon.activate", 0.5f, 4.0f));
		private Prop totem;
		private Playing playing;
		private boolean done;
		private ServerLevel lastLevel;

		@Override
		public int ticks() {
			return PRELUDE_TICKS;
		}

		@Override
		public void tick(ServerLevel level, Vec3 at, int t) {
			lastLevel = level;
			if (t == 0) {
				Vec3 top = new Vec3(at.x, at.y + 9.0, at.z);
				totem = item(level, "minecraft:totem_of_undying", top, 0f, 0f, Pose.sized(0.4f),
					Style.glowing(0x55FF88).glide(4));
				playing = new Playing(SECOND);
			}
			if (playing != null && !playing.tick(level, new Vec3(at.x, at.y + 1.5, at.z))) playing = null;
			double p = Math.min(1.0, t / (double) (PRELUDE_TICKS - 14));
			double eased = KitCore.ease(p);
			Vec3 center = new Vec3(at.x, at.y + 2.4, at.z);
			if (totem != null) {
				glide(level, totem, new Vec3(center.x, center.y + 6.6 * (1.0 - eased), center.z), 0f, 0f, false);
				if (t == 2) {
					pose(level, totem, Pose.sized(1.2f).turned(KitCore.quat(0f, 1f, 0f, 0.6f)), 20);
				}
			}
			if (t % 3 == 0 && t < PRELUDE_TICKS - 10) {
				double radius = 4.5 * (1.0 - eased) + 0.7;
				List<Vec3> ring = KitCore.ring(new Vec3(at.x, at.y + 0.12, at.z), radius, 14, t * 0.2);
				draw(level, Look.dust(JADE, 1.5f), ring);
				List<Vec3> inner = KitCore.ring(new Vec3(at.x, at.y + 0.12, at.z), radius * 0.55, 9, -t * 0.25);
				draw(level, Look.dust(BONE, 1.4f), inner);
				if (t % 6 == 0) {
					puff(level, Look.of("minecraft:enchant").spread(0.5, 0.4, 0.5).count(3),
						new Vec3(at.x, at.y + 2.4, at.z));
				}
			}
			if (t == PRELUDE_TICKS - 12 && !done) {
				done = true;
				puff(level, Look.tinted("minecraft:flash", BONE), center);
				Cine.play(BossUtil.dimensionId(level), new KitCore.Shockwave(
					new Vec3(at.x, at.y + 0.1, at.z), 6.0, 12, Look.dust(JADE, 1.8f)));
			}
		}

		@Override
		public void cleanUp() {
			if (totem != null) {
				remove(lastLevel, totem);
				totem = null;
			}
		}
	}

	// ================= Ancient Guardian: Rising Tide =================
	static final class RisingTide implements Phases.Prelude {
		private static final int ABYSS = 0x2E9BFF;
		private static final int CURSE = 0xC36BFF;
		private static final int GLINT = 0x9FE8FF;
		private static final int PRELUDE_TICKS = 80;
		private static final Note[] RISE = KitCore.score(
			KitCore.roll(0, "block.bubble_column.whirlpool_inside", 0.55f, 4.0f, 4, 10, 0.05f),
			KitCore.roll(4, "block.conduit.activate", 0.55f, 3.5f, 3, 12, 0.08f),
			KitCore.hit(46, "entity.elder_guardian.ambient_land", 0.5f, 4.5f),
			KitCore.hit(50, "entity.elder_guardian.curse", 0.5f, 4.0f));
		private Prop core;
		private final List<Prop> shards = new ArrayList<>();
		private Playing sound;
		private boolean done;
		private ServerLevel lastLevel;

		@Override
		public int ticks() {
			return PRELUDE_TICKS;
		}

		@Override
		public void tick(ServerLevel level, Vec3 at, int t) {
			lastLevel = level;
			if (t == 0) {
				sound = new Playing(RISE);
				core = item(level, "minecraft:heart_of_the_sea", new Vec3(at.x, at.y + 0.4, at.z), 0f, 0f,
					Pose.sized(0.3f), Style.glowing(0x33FFFF).glide(4));
				for (int i = 0; i < 5; i++) {
					double a = i / 5.0 * TAU;
					Vec3 spot = new Vec3(at.x + Math.cos(a) * 3.2, at.y + 0.2, at.z + Math.sin(a) * 3.2);
					Prop shard = item(level, "minecraft:prismarine_crystals", spot, 0f, 0f,
						Pose.sized(0.45f), Style.glowing(CURSE).glide(2));
					if (shard != null) shards.add(shard);
				}
				Cine.play(BossUtil.dimensionId(level), new KitCore.Vortex(
					new Vec3(at.x, at.y, at.z), 6.0, 4.5, 68, 6, true, Look.dust(ABYSS, 1.4f)));
			}
			if (sound != null && !sound.tick(level, new Vec3(at.x, at.y + 1.8, at.z))) sound = null;
			double p = Math.min(1.0, t / (double) (PRELUDE_TICKS - 14));
			double eased = KitCore.ease(p);
			if (core != null) {
				glide(level, core, new Vec3(at.x, at.y + 0.4 + 2.6 * eased, at.z), 0f, 0f, false);
				if (t == 2) {
					pose(level, core, Pose.sized(1.5f).turned(KitCore.quat(0f, 1f, 0f, 0.8f)), 24);
				}
			}
			int n = Math.max(1, shards.size());
			for (int i = 0; i < shards.size(); i++) {
				double a = i / (double) n * TAU + t * 0.08;
				double r = 3.2 - 2.0 * eased;
				glide(level, shards.get(i), new Vec3(at.x + r * Math.cos(a), at.y + 0.2 + 2.0 * eased,
					at.z + r * Math.sin(a)), t * 30.0f + i * 72.0f, 0f, true);
			}
			if (t % 3 == 0 && t < PRELUDE_TICKS - 8) {
				List<Vec3> ring = KitCore.ring(new Vec3(at.x, at.y + 0.12, at.z),
					4.4 * (1.0 - 0.72 * eased) + 0.5, 18, t * 0.15);
				draw(level, Look.dust(ABYSS, 1.5f), ring);
				List<Vec3> inner = KitCore.ring(new Vec3(at.x, at.y + 0.12, at.z),
					2.0 * (1.0 - 0.5 * eased), 12, -t * 0.2);
				draw(level, Look.dust(CURSE, 1.3f), inner);
			}
			if (t > PRELUDE_TICKS - 22 && t % 4 == 0) {
				puff(level, Look.dust(GLINT, 2.0f).spread(0.6, 0.6, 0.6).count(5),
					new Vec3(at.x, at.y + 2.4, at.z));
			}
			if (t == PRELUDE_TICKS - 10 && !done) {
				done = true;
				puff(level, Look.tinted("minecraft:flash", GLINT), new Vec3(at.x, at.y + 2.0, at.z));
				Cine.play(BossUtil.dimensionId(level), new KitCore.Shockwave(
					new Vec3(at.x, at.y + 0.1, at.z), 8.0, 14, Look.dust(ABYSS, 1.8f))
					.trail(Look.of("minecraft:bubble")));
			}
		}

		@Override
		public void cleanUp() {
			if (core != null) {
				remove(lastLevel, core);
				core = null;
			}
			for (Prop p : shards) remove(lastLevel, p);
			shards.clear();
		}
	}

	// ================= The Raid Unending =================
	static final class RaidUnending implements Phases.Prelude {
		private static final int RAID = 0xB03028;
		private static final int GOLD = 0xF2C14E;
		private static final int SMOKE = 0x5A5450;
		private static final int RISE_TICKS = 70;
		private static final Note[] RISE_OPEN = KitCore.score(
			KitCore.hit(0, "event.raid.horn", 0.7f, 4.0f),
			KitCore.roll(4, "item.crossbow.loading_middle", 0.6f, 3.5f, 3, 8, 0.05f),
			KitCore.hit(26, "entity.pillager.celebrate", 0.55f, 4.5f));
		private static final Note[] RISE_BURST = KitCore.score(
			KitCore.hit(0, "entity.firework_rocket.large_blast", 0.5f, 5.0f),
			KitCore.hit(0, "item.goat_horn.sound.0", 0.5f, 5.0f),
			KitCore.hit(3, "entity.pillager.ambient", 0.5f, 5.0f));
		private Vec3 at = Vec3.ZERO;
		private Prop horn;
		private final List<Prop> bolts = new ArrayList<>();
		private Playing sound;
		private ServerLevel lastLevel;

		private Vec3 boltAt(int i, int t) {
			double a = i / 6.0 * TAU + t * 0.07;
			double r = 5.0 - Math.max(0.0, Math.min(1.0, t / (double) RISE_TICKS)) * 4.2;
			return new Vec3(at.x + Math.cos(a) * r, at.y + 2.4 + (i % 2) * 0.8, at.z + Math.sin(a) * r);
		}

		@Override
		public int ticks() {
			return RISE_TICKS;
		}

		@Override
		public void tick(ServerLevel level, Vec3 pos, int t) {
			lastLevel = level;
			if (t == 0) {
				at = new Vec3(pos.x, pos.y - 0.2, pos.z);
				sound = new Playing(RISE_OPEN);
				horn = item(level, "minecraft:goat_horn", new Vec3(pos.x, pos.y + 5.5, pos.z), 0f, 0f,
					Pose.sized(1.6f).turned(KitCore.quat(0f, 0f, 1f, 0.7f)),
					Style.glowing(GOLD).glide(12));
				glide(level, horn, new Vec3(pos.x, pos.y + 2.0, pos.z), 0f, 0f, false);
				for (int i = 0; i < 6; i++) {
					double a = i / 6.0 * TAU;
					Vec3 spot = new Vec3(pos.x + Math.cos(a) * 5.0, pos.y + 2.4, pos.z + Math.sin(a) * 5.0);
					Prop bolt = item(level, "minecraft:arrow", spot, 0f, 0f,
						Pose.sized(0.85f).turned(KitCore.quat(1f, 0f, 0f, 0.5f)),
						Style.glowing(RAID).glide(5));
					if (bolt != null) bolts.add(bolt);
				}
			}
			if (t >= 2 && t % 2 == 0) {
				for (int i = 0; i < bolts.size(); i++) {
					glide(level, bolts.get(i), boltAt(i, t), t * 25.0f + i * 40.0f, 0f, true);
				}
				if (t % 8 == 0) {
					if (horn != null) {
						pose(level, horn, Pose.sized(1.6f + (t / (float) RISE_TICKS) * 0.4f).turned(
							KitCore.quat(0f, 0f, 1f, 0.7f + t * 0.02f)), 8);
					}
					puff(level, Look.dust(RAID, 1.2f).spread(0.4, 0.3, 0.4).speed(0.05).count(4),
						new Vec3(pos.x, pos.y + 2.0, pos.z));
				}
			}
			if (t == 62) {
				sound = new Playing(RISE_BURST);
				Vec3 burstAt = new Vec3(pos.x, pos.y + 2.0, pos.z);
				puff(level, Look.tinted("minecraft:firework", RAID).spread(1.2, 1.2, 1.2).speed(0.14).count(30), burstAt);
				puff(level, Look.dust(GOLD, 1.6f).spread(1.2, 1.2, 1.2).count(24), burstAt);
				Cine.play(BossUtil.dimensionId(level), new KitCore.Shockwave(
					new Vec3(pos.x, pos.y + 0.1, pos.z), 6.5, 22, Look.dust(SMOKE, 1.2f)));
			}
			if (sound != null && !sound.tick(level, new Vec3(at.x, at.y + 1.2, at.z))) sound = null;
		}

		@Override
		public void cleanUp() {
			if (horn != null) {
				remove(lastLevel, horn);
				horn = null;
			}
			for (Prop p : bolts) remove(lastLevel, p);
			bolts.clear();
		}
	}

	// ================= The Hooves Return =================
	static final class HoovesReturn implements Phases.Prelude {
		private static final int HAY = 0xE0C25A;
		private static final int DUST = 0x9C7B4A;
		private static final int ROAD = 0x4A3B2E;
		private static final int RISE_TICKS = 70;
		private static final Note[] RISE_OPEN = KitCore.score(
			KitCore.hit(0, "entity.ravager.ambient", 0.45f, 4.5f),
			KitCore.roll(4, "entity.ravager.step", 0.5f, 4.5f, 6, 5, 0.05f),
			KitCore.hit(34, "entity.ravager.roar", 0.4f, 5.0f));
		private Vec3 at = Vec3.ZERO;
		private final List<Prop> tusks = new ArrayList<>();
		private Playing sound;
		private ServerLevel lastLevel;

		@Override
		public int ticks() {
			return RISE_TICKS;
		}

		@Override
		public void tick(ServerLevel level, Vec3 pos, int t) {
			lastLevel = level;
			if (t == 0) {
				at = new Vec3(pos.x, pos.y - 0.2, pos.z);
				sound = new Playing(RISE_OPEN);
				double[] dirs = {-1.0, 1.0};
				for (int i = 0; i < 2; i++) {
					double dir = dirs[i];
					double x = pos.x + dir * 1.9;
					Pose p = Pose.block(0.55f, 3.2f, 0.55f).turned(
						KitCore.quat(0f, 0f, 1f, (float) (0.22 * dir)));
					Prop tusk = block(level, "minecraft:dark_oak_log", new Vec3(x, pos.y - 2.6, pos.z),
						0f, 0f, p, Style.glowing(ROAD).glide(6));
					if (tusk != null) {
						glide(level, tusk, new Vec3(x, pos.y + (1.6 - i * 0.3), pos.z), 0f, 0f, false);
						tusks.add(tusk);
					}
				}
				Cine.play(BossUtil.dimensionId(level), new KitCore.Vortex(
					new Vec3(pos.x, pos.y + 1.2, pos.z), 5.0, 4.5, 62, 5, true, Look.dust(DUST, 1.4f)));
			}
			if (t >= 2 && t % 4 == 0 && t < 62) {
				double a = t * 0.2;
				puff(level, Look.block("minecraft:hay_block").spread(0.6, 0.2, 0.6).speed(0.1).count(4),
					new Vec3(pos.x + Math.cos(a) * 3.0, pos.y + 0.5, pos.z + Math.sin(a) * 3.0));
			}
			if (t == 62) {
				puff(level, Look.of("minecraft:explosion").spread(1.0, 0.8, 1.0).count(3),
					new Vec3(pos.x, pos.y + 1.0, pos.z));
				puff(level, Look.dust(HAY, 2.0f).spread(1.8, 0.8, 1.8).count(38),
					new Vec3(pos.x, pos.y + 0.8, pos.z));
				Cine.play(BossUtil.dimensionId(level), new KitCore.Shockwave(
					new Vec3(pos.x, pos.y + 0.1, pos.z), 6.5, 22, Look.block("minecraft:dark_oak_log")));
				sound(level, "entity.ravager.roar", new Vec3(pos.x, pos.y + 1.2, pos.z), 5.0f, 0.55f);
			}
			if (sound != null && !sound.tick(level, new Vec3(at.x, at.y + 1.2, at.z))) sound = null;
		}

		@Override
		public void cleanUp() {
			for (Prop p : tusks) remove(lastLevel, p);
			tusks.clear();
		}
	}

	// ================= The Stall Reopens =================
	static final class StallReopens implements Phases.Prelude {
		private static final int GOOD = 0x7CE86A;
		private static final int PALE = 0xA8FFB0;
		private static final int ROT = 0x4C7A3C;
		private static final int RISE_TICKS = 70;
		private static final Note[] RISE_OPEN = KitCore.score(
			KitCore.hit(0, "entity.villager.trade", 0.55f, 4.5f),
			KitCore.roll(2, "block.brewing_stand.brew", 0.5f, 3.5f, 3, 7, 0.06f),
			KitCore.hit(26, "entity.villager.celebrate", 0.55f, 4.0f));
		private static final Note[] RISE_BURST = KitCore.score(
			KitCore.hit(0, "block.amethyst_block.resonate", 0.5f, 5.0f),
			KitCore.hit(0, "item.goat_horn.sound.7", 0.5f, 5.0f),
			KitCore.hit(3, "entity.villager.ambient", 0.5f, 5.0f));
		private Vec3 at = Vec3.ZERO;
		private Prop core;
		private final List<Prop> coins = new ArrayList<>();
		private Playing sound;
		private ServerLevel lastLevel;

		private Vec3 coinAt(int i, int t) {
			double a = i / 3.0 * TAU + t * 0.09;
			double r = 3.6 - (t / (double) RISE_TICKS) * 2.6;
			return new Vec3(at.x + Math.cos(a) * r, at.y + 1.4 + i * 0.4, at.z + Math.sin(a) * r);
		}

		@Override
		public int ticks() {
			return RISE_TICKS;
		}

		@Override
		public void tick(ServerLevel level, Vec3 pos, int t) {
			lastLevel = level;
			if (t == 0) {
				at = new Vec3(pos.x, pos.y - 0.6, pos.z);
				sound = new Playing(RISE_OPEN);
				Prop coreProp = block(level, "minecraft:emerald_block", new Vec3(pos.x, pos.y - 1.6, pos.z),
					0f, 0f, Pose.blockCentred(0.9f, 0.9f, 0.9f), Style.glowing(GOOD).glide(16));
				core = coreProp;
				for (int i = 0; i < 3; i++) {
					double a = i / 3.0 * TAU;
					Vec3 spot = new Vec3(pos.x + Math.cos(a) * 4.0, pos.y + 2.4, pos.z + Math.sin(a) * 4.0);
					Prop coin = item(level, "minecraft:emerald", spot, 0f, 0f, Pose.sized(0.75f),
						Style.glowing(PALE).glide(5));
					if (coin != null) coins.add(coin);
				}
				puff(level, Look.of("minecraft:witch").spread(1.2, 0.3, 1.2).speed(0.08).count(18),
					new Vec3(pos.x, pos.y + 0.2, pos.z));
			}
			if (t == 12) {
				if (core != null) {
					glide(level, core, new Vec3(pos.x, pos.y + 1.6, pos.z), 0f, 0f, false);
				}
				Cine.play(BossUtil.dimensionId(level), new KitCore.Vortex(
					new Vec3(pos.x, pos.y + 1.6, pos.z), 4.5, 4.0, 52, 4, false, Look.dust(ROT, 1.3f)));
				Cine.play(BossUtil.dimensionId(level), new KitCore.Column(
					new Vec3(pos.x, pos.y + 0.1, pos.z), 3.2, 0.55, 56, 16, Look.dust(GOOD, 1.2f)));
			}
			if (t >= 12 && t % 2 == 0) {
				for (int i = 0; i < coins.size(); i++) {
					glide(level, coins.get(i), coinAt(i, t), t * 16.0f, 0f, true);
				}
				if (t % 6 == 0 && core != null) {
					float grow = 0.9f + (t % 12) * 0.03f;
					pose(level, core, Pose.blockCentred(grow, grow, grow).turned(
						KitCore.quat(0f, 1f, 0f, t * 0.1f)), 6);
					Vec3 coreAt = new Vec3(pos.x, pos.y + 1.6, pos.z);
					puff(level, Look.of("minecraft:witch").spread(0.4, 0.4, 0.4).speed(0.04).count(3), coreAt);
					puff(level, Look.dust(GOOD, 1.2f).spread(0.4, 0.4, 0.4).count(3), coreAt);
				}
			}
			if (t == 64) {
				sound = new Playing(RISE_BURST);
				Vec3 coreAt = new Vec3(pos.x, pos.y + 1.6, pos.z);
				puff(level, Look.of("minecraft:totem_of_undying").spread(1.0, 1.0, 1.0).speed(0.12).count(30), coreAt);
				puff(level, Look.dust(PALE, 1.6f).spread(1.0, 1.0, 1.0).count(26), coreAt);
				Cine.play(BossUtil.dimensionId(level), new KitCore.Shockwave(
					new Vec3(pos.x, pos.y + 0.1, pos.z), 6.0, 22, Look.dust(GOOD, 1.2f)));
			}
			if (sound != null && !sound.tick(level, new Vec3(at.x, at.y + 1.4, at.z))) sound = null;
		}

		@Override
		public void cleanUp() {
			if (core != null) {
				remove(lastLevel, core);
				core = null;
			}
			for (Prop p : coins) remove(lastLevel, p);
			coins.clear();
		}
	}
}
