package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Exact prelude (phase rise) and rite (altar) display shows for the ported profile kits. */
final class KitRites {
	private KitRites() {
	}

	static class Show implements KitRite {
		final int length;
		Vec3 base;
		final List<KitCore.Prop> props = new ArrayList<>();
		KitCore.Playing sound;
		final double[] state = new double[4];
		int tick;

		Show(int length, Vec3 atCenter) {
			this.length = length;
			this.base = atCenter == null || atCenter.lengthSqr() < 1e-9 ? null : atCenter.add(0, -0.6, 0);
		}

		@Override
		public int length() {
			return length;
		}

		@Override
		public void tick(ServerLevel level, String dim, Vec3 at, int t) {
			String id = id();
			if (base == null && at != null) base = at.add(0, -0.6, 0);
			Vec3 a = base == null ? Vec3.ZERO : base;
			if (t == 0) {
				sound = new KitCore.Playing(openScore());
			}
			step(level, dim, a, t);
			if (sound != null && !sound.tick(level, soundAt(a))) sound = null;
		}

		String id() {
			return "";
		}

		KitCore.Note[] openScore() {
			return new KitCore.Note[0];
		}

		Vec3 soundAt(Vec3 a) {
			return a;
		}

		void step(ServerLevel level, String dim, Vec3 a, int t) {
		}

		@Override
		public void finale(ServerLevel level, String dim, Vec3 at) {
			if (base == null && at != null) base = at.add(0, -0.6, 0);
			finalStep(level, dim, base == null ? Vec3.ZERO : base);
		}

		void finalStep(ServerLevel level, String dim, Vec3 a) {
		}

		@Override
		public void cleanUp(ServerLevel level) {
			for (KitCore.Prop p : props) p.removeAt(level);
			props.clear();
		}

		void playSound(ServerLevel level, String name, Vec3 at, float vol, float pitch) {
			KitCore.sound(level, name, at, vol, pitch);
		}
	}

	// ---- STRAY ----
	static final KitRite strayRite() {
		return new Show(100, Vec3.ZERO) {
			@Override
			String id() {
				return "stray_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(KitCore.hit(0, "block.glass.place", 0.6f, 3.5f),
					KitCore.roll(4, "block.ice.place", 0.6f, 3.5f, 4, 8, 0.05f),
					KitCore.hit(18, "item.goat_horn.sound.4", 0.65f, 3.5f));
			}

			Vec3[] hearts = new Vec3[1];

			@Override
			void step(ServerLevel level, String dim, Vec3 a, int t) {
				if (t == 0) {
					for (int i = 0; i < 4; i++) {
						double ang = i / 4.0 * KitCore.TAU + 0.4;
						Vec3 foot = new Vec3(a.x + Math.cos(ang) * 3.0, a.y - 1.2, a.z + Math.sin(ang) * 3.0);
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:blue_ice", foot, 0f, 0f,
							KitCore.Pose.block(0.7f, 2.4f, 0.7f), KitCore.Style.glowing(0x7FB8FF).glide(8));
						if (p != null) {
							p.glideAt(level, new Vec3(foot.x, a.y + 1.2, foot.z));
							props.add(p);
						}
					}
					KitCore.stageAt(level, new KitCore.Rain(a, 5.0, 7.0, 5, 84,
						KitCore.Look.of("minecraft:snowflake").count(2)));
				}
				if (t == 18) {
					for (int i = 0; i < 6; i++) {
						double ang = i / 6.0 * KitCore.TAU;
						Vec3 spot = new Vec3(a.x + Math.cos(ang) * 3.6, a.y + 3.0, a.z + Math.sin(ang) * 3.6);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:spectral_arrow", spot, 0f, 0f,
							KitCore.Pose.sized(0.85f).turned(KitCore.quat(1f, 0f, 0f, 0.6f)),
							KitCore.Style.glowing(0xE8F6FF).glide(5));
						if (p != null) props.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(a.x, a.y + 1.8, a.z), 4.6, 4.0, 56, 5, true,
						KitCore.Look.dust(0x7FB8FF, 1.3f)));
				}
				if (t >= 18 && t <= 78 && t % 2 == 0) {
					int ai = 0;
					for (KitCore.Prop p : props) {
						if (isArrow(p)) {
							double kk = Math.max(0.0, Math.min(1.0, (t - 18) / 52.0));
							double ang = ai / 6.0 * KitCore.TAU + t * 0.08;
							double r = 3.6 - kk * 3.0;
							Vec3 pos = new Vec3(a.x + Math.cos(ang) * r, a.y + 3.0 - kk * 1.2, a.z + Math.sin(ang) * r);
							p.glideAt(level, pos, t * 26.0f + ai * 60.0f, 0f, true);
							ai++;
						}
					}
					if (t % 10 == 0) KitCore.puffAt(level, KitCore.Look.of("minecraft:snowflake").spread(0.9, 0.5, 0.9)
						.speed(0.05).count(8), new Vec3(a.x, a.y + 2.4, a.z));
				}
				if (t == 38) {
					Vec3 high = new Vec3(a.x, a.y + 6.0, a.z);
					KitCore.Prop bow = KitCore.spawnItemAt(level, "minecraft:bow", high, 0f, 0f,
						KitCore.Pose.sized(1.9f).turned(KitCore.quat(0f, 0f, 1f, 0.5f)),
						KitCore.Style.glowing(0x7FB8FF).glide(10));
					if (bow != null) {
						bow.glideAt(level, new Vec3(a.x, a.y + 2.2, a.z));
						props.add(bow);
					}
				}
				if (t == 78) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "item.crossbow.loading_middle", 0.6f, 4.0f),
						KitCore.roll(2, "block.glass.break", 0.6f, 3.0f, 4, 6, 0.06f),
						KitCore.hit(28, "entity.stray.ambient", 0.7f, 4.5f)));
					Vec3 core = new Vec3(a.x, a.y + 2.2, a.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:snowflake").spread(1.2, 1.0, 1.2).speed(0.1).count(30), core);
					KitCore.puffAt(level, KitCore.Look.dust(0xE8F6FF, 1.5f).spread(1.0, 1.0, 1.0).count(24), core);
				}
				if (t == 90) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.glass.break", 0.6f, 5.0f),
						KitCore.hit(0, "block.powder_snow.fall", 0.5f, 4.5f),
						KitCore.roll(2, "entity.stray.ambient", 0.7f, 4.0f, 3, 3, 0.07f)));
					KitCore.puffAt(level, KitCore.Look.of("minecraft:snowflake").spread(1.4, 1.2, 1.4).speed(0.16).count(34),
						new Vec3(a.x, a.y + 2.0, a.z));
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(a.x, a.y + 0.1, a.z), 7.0, 22,
						KitCore.Look.dust(0x7FB8FF, 1.3f)));
					removeArrows(level);
				}
			}

			boolean isArrow(KitCore.Prop p) {
				// arrows are the six spawned at t=18 (before the bow at t=38)
				return props.indexOf(p) >= 4 && props.indexOf(p) < 10;
			}

			void removeArrows(ServerLevel level) {
				List<KitCore.Prop> keep = new ArrayList<>();
				for (int i = 0; i < props.size(); i++) {
					if (i >= 4 && i < 10) props.get(i).removeAt(level);
					else keep.add(props.get(i));
				}
				props.clear();
				props.addAll(keep);
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 a) {
				KitCore.puffAt(level, KitCore.Look.of("minecraft:snowflake").spread(1.1, 1.2, 1.1).speed(0.1).count(26),
					new Vec3(a.x, a.y + 2.0, a.z));
				KitCore.sound(level, "entity.stray.ambient", new Vec3(a.x, a.y + 2.0, a.z), 5.0f, 0.6f);
			}
		};
	}

	static Phases.Prelude strayPrelude() {
		return new PreludeBase(70) {
			final List<KitCore.Prop> body = new ArrayList<>();
			KitCore.Playing sound;
			Vec3 base;
			Vec3[] parts = new Vec3[0];
			int[] partIndex = new int[0];

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					base = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.ice.place", 0.6f, 4.0f),
						KitCore.roll(2, "block.glass.place", 0.6f, 3.5f, 4, 7, 0.05f),
						KitCore.hit(28, "item.goat_horn.sound.4", 0.65f, 4.0f)));
					String[] blocks = {"minecraft:packed_ice", "minecraft:snow_block", "minecraft:blue_ice",
						"minecraft:packed_ice"};
					double[][] offs = {{0, 0.3, 0}, {0, 1.0, 0}, {0, 1.75, 0}, {0, 2.35, 0}};
					float[][] sizes = {{0.45f, 1.4f, 0.45f}, {0.5f, 0.7f, 0.5f}, {0.38f, 0.45f, 0.38f}, {0.55f, 0.55f, 0.55f}};
					for (int i = 0; i < 4; i++) {
						Vec3 from = new Vec3(at.x + (i - 1.5) * 1.6, at.y - 1.2, at.z + (i % 2.0 - 0.5) * 2.4);
						KitCore.Prop p = KitCore.spawnBlockAt(level, blocks[i], from, 0f, 0f,
							KitCore.Pose.blockCentred(sizes[i][0], sizes[i][1], sizes[i][2]),
							KitCore.Style.glowing(0x7FB8FF).glide(8));
						if (p != null) {
							p.glideAt(level, new Vec3(at.x + offs[i][0], at.y + offs[i][1], at.z + offs[i][2]));
							body.add(p);
						}
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.4, at.z), 4.8, 4.5, 62, 5, true,
						KitCore.Look.of("minecraft:snowflake")));
				}
				if (t >= 2 && t % 4 == 0 && t < 62) {
					double k = Math.max(0.0, Math.min(1.0, t / 70.0));
					for (int i = 0; i < body.size(); i++) {
						float shake = (float) ((i % 2 == 0 ? 0.05 : -0.05) * (((t / 4) % 2) == 0 ? 1 : 0));
						body.get(i).poseAt(level, KitCore.Pose.blockCentred(0.5f, 0.7f, 0.5f)
							.turned(KitCore.quat(0f, 0f, 1f, shake)), 4);
					}
					KitCore.puffAt(level, KitCore.Look.of("minecraft:snowflake").spread(0.7, 0.9, 0.7).speed(0.06).count(4),
						new Vec3(at.x, at.y + 1.4 + k * 0.6, at.z));
					if (t % 8 == 0) {
						KitCore.drawAt(level, KitCore.Look.dust(0xE8F6FF, 1.3f),
							KitCore.ring(new Vec3(at.x, at.y + 0.3, at.z), 3.0 - k * 1.5, 20, t * 0.2));
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.glass.break", 0.6f, 5.0f),
						KitCore.hit(0, "entity.stray.ambient", 0.7f, 5.0f),
						KitCore.roll(2, "block.powder_snow.break", 0.5f, 4.0f, 4, 2, 0.07f)));
					Vec3 core = new Vec3(at.x, at.y + 1.6, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:snowflake").spread(1.4, 1.4, 1.4).speed(0.16).count(34), core);
					KitCore.puffAt(level, KitCore.Look.dust(0xE8F6FF, 1.6f).spread(1.2, 1.2, 1.2).count(24), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.dust(0x3A6EB0, 1.3f)));
				}
				if (sound != null && !sound.tick(level, new Vec3(base.x, base.y + 1.2, base.z))) sound = null;
			}

			@Override
			void clean(ServerLevel level) {
				for (KitCore.Prop p : body) p.removeAt(level);
				body.clear();
			}
		};
	}

	// ---- PARCHED ----
	static final KitRite parchedRite() {
		return new Show(110, Vec3.ZERO) {
			KitCore.Prop core;
			int[] dummy = new int[1];
			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(KitCore.hit(0, "entity.parched.ambient", 0.55f, 4.0f),
					KitCore.hit(0, "block.sand.break", 0.55f, 3.5f),
					KitCore.roll(4, "block.respawn_anchor.charge", 0.55f, 3.0f, 4, 6, 0.05f),
					KitCore.hit(10, "item.goat_horn.sound.5", 0.6f, 3.5f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				Vec3 center = new Vec3(at.x, at.y + 1.8, at.z);
				if (t == 0) {
					core = KitCore.spawnItemAt(level, "minecraft:bone", new Vec3(at.x, at.y + 0.4, at.z), 0f, 0f,
						KitCore.Pose.sized(0.3f), KitCore.Style.glowing(0xFFDD88).glide(3));
					for (int i = 0; i < 4; i++) {
						double ang = i / 4.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + 3.0 * Math.cos(ang), at.y + 0.3, at.z + 3.0 * Math.sin(ang));
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:gold_nugget", spot, 0f, 0f,
							KitCore.Pose.sized(0.6f), KitCore.Style.glowing(0xE0452B).glide(2));
						if (p != null) props.add(p);
					}
					KitCore.stageAt(level, new KitCore.Column(at, 4.2, 0.5, 20, 34,
						KitCore.Look.block("minecraft:sand").spread(0.2, 0.35, 0.2)));
				}
				if (t == 2 && core != null) {
					core.poseAt(level, KitCore.Pose.sized(1.7f).turned(KitCore.quat(0f, 1f, 0f, 0.8f)), 40);
				}
				if (t == 46) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "entity.skeleton.shoot", 0.6f, 3.0f, 4, 8, 0.05f),
						KitCore.roll(10, "block.fire.ambient", 0.6f, 3.0f, 4, 8, 0.06f)));
					KitCore.stageAt(level, new KitCore.Vortex(at, 6.2, 4.2, 54, 6, true,
						KitCore.Look.dust(0xFFCC33, 1.4f)));
				}
				double p = Math.min(1.0, t / 92.0);
				double eased = KitCore.ease(p);
				if (core != null) core.glideAt(level, new Vec3(at.x, at.y + 0.4 + 2.4 * eased, at.z));
				int n = Math.max(1, props.size());
				for (int i = 0; i < props.size(); i++) {
					double ang = i / (double) n * KitCore.TAU + t * 0.06;
					double r = 3.0 - 1.5 * eased;
					props.get(i).glideAt(level, new Vec3(at.x + r * Math.cos(ang), at.y + 0.3 + 1.8 * eased,
						at.z + r * Math.sin(ang)), t * 30.0f + i * 90.0f, 0f, true);
				}
				if (t % 3 == 0 && t < 100) {
					KitCore.drawAt(level, KitCore.Look.dust(0xFFCC33, 1.5f),
						KitCore.ring(new Vec3(at.x, at.y + 0.12, at.z), 4.2 * (1.0 - 0.72 * eased) + 0.5, 18, t * 0.15));
					KitCore.drawAt(level, KitCore.Look.dust(0xFFE27A, 1.3f),
						KitCore.ring(center, 1.9 * (1.0 - 0.5 * eased), 12, -t * 0.2));
				}
				if (t > 86 && t % 4 == 0) {
					KitCore.puffAt(level, KitCore.Look.dust(0xFFE27A, 2.0f).spread(0.6, 0.6, 0.6).count(5), center);
					if (rngUnit(level, t) < 0.5) KitCore.sound(level, "block.sand.break", center, 2.0f, 0.8f);
				}
			}

			@Override
			Vec3 soundAt(Vec3 a) {
				return new Vec3(a.x, a.y + 1.8, a.z);
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				if (core != null) {
					core.removeAt(level);
					core = null;
				}
				Vec3 center = new Vec3(at.x, at.y + 1.8, at.z);
				for (KitCore.Prop p : new ArrayList<>(props)) {
					KitCore.stageAt(level, new KitCore.Keyframed(p, List.of(new int[] {9}),
						List.of(KitCore.Pose.sized(0.01f)), 0));
				}
				props.clear();
				KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", 0xFFE27A), center);
				KitCore.blastAt(level, null, new Vec3(at.x, at.y + 0.6, at.z), new KitCore.Blast(5.5f,
					"minecraft:explosion_emitter", "minecraft:entity.blaze.shoot", new Object[] {"minecraft:flame", 3},
					new Object[] {"minecraft:smoke", 2}, new Object[] {"minecraft:white_ash", 2}));
				KitCore.stageAt(level, KitCore.scoreEffect(center, KitCore.score(
					KitCore.hit(0, "entity.blaze.shoot", 0.5f, 5.0f),
					KitCore.hit(0, "item.goat_horn.sound.7", 0.5f, 4.5f),
					KitCore.hit(0, "entity.generic.explode", 0.55f, 4.0f),
					KitCore.roll(4, "entity.parched.ambient", 0.6f, 3.0f, 3, 6, -0.05f))));
				KitCore.stageAt(level, new KitCore.Column(at, 11.0, 0.7, 6, 16,
					KitCore.Look.of("minecraft:white_ash").spread(0.3, 0.45, 0.3)));
				KitCore.stageAt(level, new KitCore.Shockwave(at, 9.0, 16, KitCore.Look.dust(0xFFCC33, 1.8f))
					.trail(KitCore.Look.of("minecraft:smoke")));
			}
		};
	}

	static Phases.Prelude parchedPrelude() {
		return new PreludeBase(70) {
			final List<KitCore.Prop> arrows = new ArrayList<>();
			KitCore.Prop sun;
			KitCore.Playing sound;
			Vec3 base;

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					base = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.parched.ambient", 0.6f, 4.5f),
						KitCore.roll(2, "block.sand.place", 0.6f, 3.5f, 4, 7, 0.05f),
						KitCore.hit(30, "entity.parched.hurt", 0.6f, 4.0f)));
					sun = KitCore.spawnBlockAt(level, "minecraft:gold_block", new Vec3(at.x, at.y + 7.0, at.z), 0f, 0f,
						KitCore.Pose.blockCentred(0.9f, 0.9f, 0.9f), KitCore.Style.glowing(0xF2C14E).glide(14));
					if (sun != null) sun.glideAt(level, new Vec3(at.x, at.y + 2.6, at.z));
					for (int i = 0; i < 5; i++) {
						double ang = i / 5.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(ang) * 4.4, at.y + 2.0, at.z + Math.sin(ang) * 4.4);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:spectral_arrow", spot, 0f, 0f,
							KitCore.Pose.sized(0.9f).turned(KitCore.quat(1f, 0f, 0f, 0.5f)),
							KitCore.Style.glowing(0xF2C14E).glide(5));
						if (p != null) arrows.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.4, at.z), 5.0, 4.5, 62, 6, true,
						KitCore.Look.dust(0xF2C14E, 1.4f)));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.min(1.0, t / 70.0);
					for (int i = 0; i < arrows.size(); i++) {
						double ang = i / 5.0 * KitCore.TAU + t * 0.12;
						double r = 4.4 - k * 3.2;
						arrows.get(i).glideAt(level, new Vec3(at.x + Math.cos(ang) * r, at.y + 2.0 + k * 1.6,
							at.z + Math.sin(ang) * r), t * 30.0f + i * 60.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.drawAt(level, KitCore.Look.dust(0xC03A2A, 1.3f),
							KitCore.ring(new Vec3(at.x, at.y + 0.15, at.z), 3.8 - k * 1.4, 22, t * 0.2));
						KitCore.puffAt(level, KitCore.Look.block("minecraft:sand").spread(0.8, 0.3, 0.8).speed(0.06).count(5),
							new Vec3(at.x, at.y + 0.3, at.z));
					}
					if (t % 10 == 0 && sun != null) {
						float grow = (float) (0.9 + k * 0.35 + ((t / 10) % 2) * 0.08);
						sun.poseAt(level, KitCore.Pose.blockCentred(grow, grow, grow)
							.turned(KitCore.quat(0f, 1f, 0f, t * 0.12f)), 6);
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.parched.death", 0.55f, 5.0f),
						KitCore.hit(0, "item.goat_horn.sound.3", 0.5f, 5.0f),
						KitCore.roll(2, "entity.arrow.shoot", 0.6f, 4.0f, 4, 2, 0.08f)));
					Vec3 core = new Vec3(at.x, at.y + 2.4, at.z);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", 0xF2C14E).spread(0.4, 0.4, 0.4).count(3), core);
					KitCore.puffAt(level, KitCore.Look.dust(0xC03A2A, 1.6f).spread(1.4, 1.2, 1.4).count(32), core);
					KitCore.puffAt(level, KitCore.Look.dust(0xF2C14E, 1.5f).spread(1.3, 1.2, 1.3).count(26), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.dust(0xC03A2A, 1.4f)));
					KitCore.sound(level, "entity.parched.ambient", core, 5.0f, 0.6f);
				}
				if (sound != null && !sound.tick(level, new Vec3(base.x, base.y + 2.2, base.z))) sound = null;
			}

			@Override
			void clean(ServerLevel level) {
				if (sun != null) sun.removeAt(level);
				for (KitCore.Prop p : arrows) p.removeAt(level);
				arrows.clear();
			}
		};
	}

	// ---- VEX ----
	static final KitRite vexRite() {
		return new Show(100, Vec3.ZERO) {
			KitCore.Prop sword;
			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(KitCore.hit(0, "block.lantern.place", 0.7f, 3.5f),
					KitCore.roll(4, "block.soul_sand.break", 0.5f, 2.5f, 4, 8, 0.05f),
					KitCore.hit(18, "item.goat_horn.sound.1", 0.5f, 4.0f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 3; i++) {
						double ang = i / 3.0 * KitCore.TAU;
						Vec3 foot = new Vec3(at.x + Math.cos(ang) * 2.8, at.y - 1.0, at.z + Math.sin(ang) * 2.8);
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:soul_lantern", foot, 0f, 0f,
							KitCore.Pose.blockCentred(0.55f, 0.65f, 0.55f), KitCore.Style.glowing(0x4EA8FF).glide(6));
						if (p != null) {
							p.glideAt(level, new Vec3(foot.x, at.y + 2.2, foot.z));
							props.add(p);
						}
					}
				}
				if (t == 16) {
					Vec3 high = new Vec3(at.x, at.y + 5.0, at.z);
					sword = KitCore.spawnItemAt(level, "minecraft:iron_sword", high, 0f, 0f,
						KitCore.Pose.sized(1.9f).turned(KitCore.quat(0f, 0f, 1f, (float) Math.PI)),
						KitCore.Style.glowing(0x4EA8FF).glide(10));
					if (sword != null) sword.glideAt(level, new Vec3(at.x, at.y + 2.0, at.z));
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.0, at.z), 4.8, 4.0, 64, 5, true,
						KitCore.Look.of("minecraft:soul")));
				}
				if (t >= 18 && t % 5 == 0) {
					double ang = t * 0.16;
					for (int i = 0; i < props.size(); i++) {
						double aa = i / 3.0 * KitCore.TAU;
						Vec3 start = new Vec3(at.x + Math.cos(aa) * 2.8, at.y + 2.2, at.z + Math.sin(aa) * 2.8);
						props.get(i).glideAt(level, new Vec3(start.x, start.y + Math.sin(ang + i) * 0.25, start.z));
					}
					if (sword != null) {
						float k = (float) (((t - 16) * 0.09 + ang * 0.3) % (Math.PI * 2.0));
						sword.poseAt(level, KitCore.Pose.sized(1.9f + (t / 100.0f) * 0.5f)
							.turned(KitCore.quat(0f, 0f, 1f, (float) Math.PI))
							.spun(KitCore.quat(0f, 1f, 0f, k)), 6);
					}
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:soul", 0x4EA8FF).spread(0.4, 0.4, 0.4).speed(0.05).count(2),
						new Vec3(at.x, at.y + 2.0, at.z));
				}
				if (t == 74) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "item.armor.equip_iron", 0.6f, 3.0f, 3, 10, 0.06f),
						KitCore.hit(14, "block.amethyst_block.resonate", 0.55f, 4.5f)));
					Vec3 core = new Vec3(at.x, at.y + 2.0, at.z);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", 0xFFB020).spread(0.2, 0.2, 0.2).count(2), core);
					KitCore.drawAt(level, KitCore.Look.dust(0xFFB020, 1.4f), KitCore.ring(core, 1.7, 20, 0.0));
				}
				if (t == 86) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.vex.charge", 0.5f, 5.0f),
						KitCore.hit(0, "entity.vex.ambient", 0.6f, 4.5f),
						KitCore.roll(2, "block.amethyst_block.chime", 0.6f, 4.0f, 4, 3, 0.08f)));
					Vec3 core = new Vec3(at.x, at.y + 2.0, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:soul").spread(1.0, 1.0, 1.0).speed(0.14).count(30), core);
					KitCore.puffAt(level, KitCore.Look.dust(0xCFE8FF, 1.5f).spread(1.0, 1.0, 1.0).count(22), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 20,
						KitCore.Look.dust(0x4EA8FF, 1.3f)));
					if (sword != null) {
						sword.removeAt(level);
						sword = null;
					}
					for (KitCore.Prop p : props) p.removeAt(level);
					props.clear();
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 core = new Vec3(at.x, at.y + 2.0, at.z);
				KitCore.puffAt(level, KitCore.Look.tinted("minecraft:soul", 0x4EA8FF).spread(1.0, 1.2, 1.0).speed(0.1).count(24), core);
				KitCore.sound(level, "entity.vex.ambient", core, 5.0f, 0.6f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				super.cleanUp(level);
				if (sword != null) {
					sword.removeAt(level);
					sword = null;
				}
			}
		};
	}

	static Phases.Prelude vexPrelude() {
		return new PreludeBase(70) {
			KitCore.Prop sword;
			KitCore.Playing sound;
			Vec3 base;
			final List<KitCore.Prop> glints = new ArrayList<>();

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					base = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.vex.charge", 0.5f, 4.5f),
						KitCore.roll(2, "block.amethyst_block.chime", 0.6f, 3.5f, 3, 10, 0.06f),
						KitCore.hit(30, "item.goat_horn.sound.1", 0.5f, 4.5f)));
					for (int i = 0; i < 8; i++) {
						double ang = i / 8.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(ang) * 4.6, at.y + 1.6, at.z + Math.sin(ang) * 4.6);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:gold_nugget", spot, 0f, 0f,
							KitCore.Pose.sized(0.9f), KitCore.Style.glowing(0xFFB020).glide(6));
						if (p != null) glints.add(p);
					}
					sword = KitCore.spawnItemAt(level, "minecraft:iron_sword", new Vec3(at.x, at.y + 6.5, at.z), 0f, 0f,
						KitCore.Pose.sized(1.8f).turned(KitCore.quat(0f, 0f, 1f, (float) Math.PI)),
						KitCore.Style.glowing(0x4EA8FF).glide(14));
					if (sword != null) sword.glideAt(level, new Vec3(at.x, at.y + 1.9, at.z));
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.8, at.z), 5.0, 4.5, 62, 6, true,
						KitCore.Look.tinted("minecraft:soul", 0x4EA8FF)));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.min(1.0, t / 70.0);
					for (int i = 0; i < glints.size(); i++) {
						double ang = i / 8.0 * KitCore.TAU + k * 1.8;
						double r = 4.6 * (1.0 - k * 0.72);
						glints.get(i).glideAt(level, new Vec3(at.x + Math.cos(ang) * r, at.y + 1.6 + k * 0.5,
							at.z + Math.sin(ang) * r), t * 25.0f + i * 45.0f, 0f, true);
					}
					if (t % 6 == 0 && sword != null) {
						sword.poseAt(level, KitCore.Pose.sized(1.8f + (float) k * 0.5f)
							.turned(KitCore.quat(0f, 0f, 1f, (float) Math.PI))
							.spun(KitCore.quat(0f, 1f, 0f, t * 0.09f)), 6);
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.amethyst_block.resonate", 0.55f, 5.0f),
						KitCore.hit(0, "entity.vex.ambient", 0.6f, 5.0f),
						KitCore.roll(3, "entity.vex.charge", 0.5f, 4.5f, 3, 3, 0.08f)));
					Vec3 core = new Vec3(at.x, at.y + 1.9, at.z);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:soul", 0x4EA8FF).spread(1.1, 1.1, 1.1).speed(0.14).count(30), core);
					KitCore.puffAt(level, KitCore.Look.dust(0xFFB020, 1.6f).spread(1.1, 1.1, 1.1).count(24), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.dust(0xCFE8FF, 1.2f)));
					for (KitCore.Prop p : glints) p.removeAt(level);
					glints.clear();
				}
				if (sound != null && !sound.tick(level, new Vec3(base.x, base.y + 1.8, base.z))) sound = null;
			}

			@Override
			void clean(ServerLevel level) {
				if (sword != null) sword.removeAt(level);
				for (KitCore.Prop p : glints) p.removeAt(level);
				glints.clear();
			}
		};
	}

	// ---- GUARDIAN ----
	static final KitRite guardianRite() {
		return new Show(110, Vec3.ZERO) {
			KitCore.Prop core;
			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(KitCore.hit(0, "block.conduit.activate", 0.5f, 4.0f),
					KitCore.hit(0, "entity.guardian.ambient", 0.6f, 4.0f),
					KitCore.roll(4, "block.bubble_column.upwards_inside", 0.6f, 3.0f, 4, 6, 0.05f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				Vec3 center = new Vec3(at.x, at.y + 1.6, at.z);
				if (t == 0) {
					core = KitCore.spawnItemAt(level, "minecraft:heart_of_the_sea", new Vec3(at.x, at.y + 0.4, at.z), 0f, 0f,
						KitCore.Pose.sized(0.3f), KitCore.Style.glowing(0x18C8E8).glide(3));
					for (int i = 0; i < 4; i++) {
						double ang = i / 4.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + 3.0 * Math.cos(ang), at.y + 0.3, at.z + 3.0 * Math.sin(ang));
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:prismarine_crystals", spot, 0f, 0f,
							KitCore.Pose.sized(0.5f), KitCore.Style.glowing(0x8FFFF0).glide(2));
						if (p != null) props.add(p);
					}
					KitCore.stageAt(level, new KitCore.Column(at, 4.4, 0.6, 20, 36,
						KitCore.Look.of("minecraft:bubble").spread(0.2, 0.35, 0.2)));
				}
				if (t == 2 && core != null) core.poseAt(level, KitCore.Pose.sized(1.4f).turned(KitCore.quat(0f, 1f, 0f, 0.8f)), 40);
				if (t == 46) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "block.bubble_column.whirlpool_inside", 0.55f, 3.5f, 5, 8, 0.05f),
						KitCore.roll(10, "block.conduit.ambient", 0.6f, 3.0f, 4, 9, 0.06f)));
					KitCore.stageAt(level, new KitCore.Vortex(at, 6.4, 4.5, 54, 6, true, KitCore.Look.of("minecraft:bubble")));
				}
				double eased = KitCore.ease(Math.min(1.0, t / 92.0));
				if (core != null) core.glideAt(level, new Vec3(at.x, at.y + 0.4 + 2.2 * eased, at.z));
				int n = Math.max(1, props.size());
				for (int i = 0; i < props.size(); i++) {
					double ang = i / (double) n * KitCore.TAU + t * 0.06;
					double r = 3.0 - 1.4 * eased;
					props.get(i).glideAt(level, new Vec3(at.x + r * Math.cos(ang), at.y + 0.3 + 1.6 * eased,
						at.z + r * Math.sin(ang)), t * 30.0f + i * 90.0f, 0f, true);
				}
				if (t % 3 == 0 && t < 100) {
					KitCore.drawAt(level, KitCore.Look.dust(0x18C8E8, 1.5f),
						KitCore.ring(new Vec3(at.x, at.y + 0.12, at.z), 4.0 * (1.0 - 0.72 * eased) + 0.5, 18, t * 0.15));
					KitCore.drawAt(level, KitCore.Look.dust(0x8FFFF0, 1.3f),
						KitCore.ring(center, 1.9 * (1.0 - 0.5 * eased), 12, -t * 0.2));
				}
				if (t > 86 && t % 4 == 0) {
					KitCore.puffAt(level, KitCore.Look.dust(0x8FFFF0, 1.9f).spread(0.6, 0.6, 0.6).count(5), center);
					if (rngUnit(level, t) < 0.5) KitCore.sound(level, "entity.guardian.ambient", center, 2.0f, 0.8f);
				}
			}

			@Override
			Vec3 soundAt(Vec3 a) {
				return new Vec3(a.x, a.y + 1.6, a.z);
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				if (core != null) {
					core.removeAt(level);
					core = null;
				}
				Vec3 center = new Vec3(at.x, at.y + 1.6, at.z);
				for (KitCore.Prop p : new ArrayList<>(props)) {
					KitCore.stageAt(level, new KitCore.Keyframed(p, List.of(new int[] {9}),
						List.of(KitCore.Pose.sized(0.01f)), 0));
				}
				props.clear();
				KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", 0x8FFFF0), center);
				KitCore.blastAt(level, null, new Vec3(at.x, at.y + 0.6, at.z), new KitCore.Blast(5.5f,
					"minecraft:explosion_emitter", "minecraft:entity.guardian.attack", new Object[] {"minecraft:splash", 3},
					new Object[] {"minecraft:bubble", 2}, new Object[] {"minecraft:large_smoke", 1}));
				KitCore.stageAt(level, KitCore.scoreEffect(center, KitCore.score(
					KitCore.hit(0, "entity.guardian.attack", 0.5f, 5.0f),
					KitCore.hit(0, "item.goat_horn.sound.5", 0.55f, 4.0f),
					KitCore.hit(0, "entity.generic.explode", 0.55f, 4.0f),
					KitCore.roll(4, "block.conduit.activate", 0.6f, 3.0f, 3, 6, -0.05f))));
				KitCore.stageAt(level, new KitCore.Column(at, 11.0, 0.8, 6, 16,
					KitCore.Look.of("minecraft:bubble").spread(0.3, 0.45, 0.3)));
				KitCore.stageAt(level, new KitCore.Shockwave(at, 9.0, 16, KitCore.Look.dust(0x18C8E8, 1.8f))
					.trail(KitCore.Look.of("minecraft:splash")));
			}
		};
	}

	static Phases.Prelude guardianPrelude() {
		return new PreludeBase(70) {
			KitCore.Prop eye;
			KitCore.Playing sound;
			Vec3 base;
			final List<KitCore.Prop> lanterns = new ArrayList<>();

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					base = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.guardian.ambient_land", 0.6f, 4.5f),
						KitCore.roll(2, "block.conduit.ambient", 0.6f, 3.5f, 4, 7, 0.05f),
						KitCore.hit(30, "entity.guardian.attack", 0.5f, 4.5f)));
					eye = KitCore.spawnItemAt(level, "minecraft:ender_eye", new Vec3(at.x, at.y + 6.0, at.z), 0f, 0f,
						KitCore.Pose.sized(1.7f), KitCore.Style.glowing(0x3FD0D0).glide(14));
					if (eye != null) eye.glideAt(level, new Vec3(at.x, at.y + 3.0, at.z));
					for (int i = 0; i < 4; i++) {
						double ang = i / 4.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(ang) * 3.6, at.y + 1.2, at.z + Math.sin(ang) * 3.6);
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:sea_lantern", spot, 0f, 0f,
							KitCore.Pose.blockCentred(0.45f, 0.45f, 0.45f), KitCore.Style.glowing(0xFF7A6A).glide(6));
						if (p != null) lanterns.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.4, at.z), 5.0, 4.5, 62, 6, true,
						KitCore.Look.tinted("minecraft:bubble", 0x3FD0D0)));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.min(1.0, t / 70.0);
					for (int i = 0; i < lanterns.size(); i++) {
						double ang = i / 4.0 * KitCore.TAU + t * 0.05;
						double r = 3.6 - k * 1.4;
						lanterns.get(i).glideAt(level, new Vec3(at.x + Math.cos(ang) * r, at.y + 1.2 + k * 1.2,
							at.z + Math.sin(ang) * r), t * 24.0f + i * 45.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.drawAt(level, KitCore.Look.dust(0x3FD0D0, 1.3f),
							KitCore.ring(new Vec3(at.x, at.y + 0.15, at.z), 3.8 - k * 1.6, 24, t * 0.2));
						KitCore.puffAt(level, KitCore.Look.tinted("minecraft:splash", 0x3FD0D0).spread(0.6, 0.4, 0.6)
							.speed(0.04).count(4), new Vec3(at.x, at.y + 3.0, at.z));
					}
					if (t % 10 == 0 && eye != null) eye.poseAt(level, KitCore.Pose.sized(1.7f + (float) k * 0.4f), 6);
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.guardian.attack", 0.5f, 5.0f),
						KitCore.hit(0, "block.beacon.activate", 0.6f, 5.0f),
						KitCore.roll(2, "block.conduit.activate", 0.6f, 4.0f, 3, 3, 0.08f)));
					Vec3 ea = new Vec3(at.x, at.y + 3.0, at.z);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", 0x3FD0D0).spread(0.4, 0.4, 0.4).count(3), ea);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:sonic_boom").spread(0.4, 0.4, 0.4).count(3), ea);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:splash", 0x3FD0D0).spread(1.5, 1.3, 1.5)
						.speed(0.14).count(34), ea);
					KitCore.puffAt(level, KitCore.Look.dust(0xFF7A6A, 1.6f).spread(1.2, 1.2, 1.2).count(24), ea);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.dust(0x3FD0D0, 1.4f)));
					KitCore.sound(level, "entity.guardian.attack", ea, 5.0f, 0.6f);
				}
				if (sound != null && !sound.tick(level, new Vec3(base.x, base.y + 2.4, base.z))) sound = null;
			}

			@Override
			void clean(ServerLevel level) {
				if (eye != null) eye.removeAt(level);
				for (KitCore.Prop p : lanterns) p.removeAt(level);
				lanterns.clear();
			}
		};
	}

	// ---- CREAKING ----
	static final KitRite creakingRite() {
		return new Show(130, Vec3.ZERO) {
			KitCore.Prop heart;
			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(KitCore.hit(0, "entity.creaking.ambient", 0.5f, 3.0f),
					KitCore.roll(10, "entity.creaking.twitch", 0.5f, 2.5f, 10, 8, 0.02f),
					KitCore.hit(40, "item.goat_horn.sound.5", 0.6f, 3.0f),
					KitCore.roll(70, "block.creaking_heart.idle", 0.5f, 3.5f, 4, 15, 0.08f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					KitCore.stageAt(level, new KitCore.Rain(at, 8.0, 7.0, 6, 130,
						KitCore.Look.of("minecraft:pale_oak_leaves").count(2)));
				}
				if (t < 90 && t % 8 == 0) {
					double ang = rngUnit(level, t) * KitCore.TAU;
					double r = 6.5 + rngUnit(level, t + 1) * 2.5;
					Vec3 spot = new Vec3(at.x + r * Math.cos(ang), at.y + 2.2 + rngUnit(level, t + 2) * 0.6,
						at.z + r * Math.sin(ang));
					KitCore.stageAt(level, new CreakingKit.Eyes(spot, KitCore.flatDir(spot, at), 130 - t));
				}
				if (t == 20) {
					KitCore.stageAt(level, new KitCore.Vortex(at, 7.0, 3.0, 100, 6, true,
						KitCore.Look.of("minecraft:pale_oak_leaves")));
				}
				if (t == 50) {
					KitCore.Spikes.eruptAt(level, "minecraft:pale_oak_log", KitCore.ring(at, 3.0, 6, 0.4),
						3.4f, 0.7f, 40, 40, 6, new Rng(t + 1));
				}
				if (t == 70) {
					heart = KitCore.spawnBlockAt(level, "minecraft:creaking_heart", new Vec3(at.x, at.y + 0.3, at.z), 0f, 0f,
						KitCore.Pose.blockCentred(0.1f, 0.1f, 0.1f), KitCore.Style.glowing(0xFF8A2A).glide(4));
				}
				if (t == 72 && heart != null) heart.poseAt(level, KitCore.Pose.blockCentred(0.9f, 0.9f, 0.9f), 40);
				if (t > 72 && t % 3 == 0 && heart != null) {
					double k = KitCore.ease(Math.min(1.0, (t - 72) / 50.0));
					heart.glideAt(level, new Vec3(at.x, at.y + 0.3 + 2.2 * k, at.z), t * 4.0f, 0f, true);
				}
				if (t > 72 && t % 15 == 0) {
					Vec3 p = new Vec3(at.x, at.y + 2.0, at.z);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", 0xFF8A2A), p);
					KitCore.puffAt(level, KitCore.Look.dust(0xFF8A2A, 2.0f).spread(0.6, 0.6, 0.6).count(14), p);
				}
			}

			@Override
			Vec3 soundAt(Vec3 a) {
				return a;
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				if (heart != null) {
					heart.removeAt(level);
					heart = null;
				}
				Vec3 p = new Vec3(at.x, at.y + 2.0, at.z);
				KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", 0xFF8A2A), p);
				KitCore.blastAt(level, null, new Vec3(at.x, at.y + 1.0, at.z), CreakingKit.SPLINTER);
				KitCore.stageAt(level, KitCore.scoreEffect(at, KitCore.score(
					KitCore.hit(0, "block.creaking_heart.break", 0.5f, 5.0f),
					KitCore.hit(0, "entity.creaking.activate", 0.5f, 5.0f),
					KitCore.hit(2, "item.goat_horn.sound.5", 0.5f, 5.0f),
					KitCore.roll(4, "block.wood.break", 0.5f, 3.0f, 5, 3, 0.05f))));
				KitCore.stageAt(level, new KitCore.Shockwave(at, 11.0, 16,
					KitCore.Look.of("minecraft:pale_oak_leaves").count(3)).trail(KitCore.Look.dust(0xFF8A2A, 1.8f)));
				KitCore.Debris.burstAt(level, "minecraft:pale_oak_log", at, 8, 0.6, 0.5f, new Rng(7));
				KitCore.Debris.burstAt(level, "minecraft:creaking_heart", p, 3, 0.4, 0.3f, new Rng(9));
			}
		};
	}

	static Phases.Prelude creakingPrelude() {
		return new PreludeBase(80) {
			KitCore.Playing sound;
			Rng rng;
			Vec3 base;
			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (rng == null) rng = new Rng((Double.doubleToLongBits(at.x) ^ Double.doubleToLongBits(at.z)));
				if (t == 0) {
					base = at;
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "entity.creaking.twitch", 0.5f, 3.0f, 12, 6, 0.03f),
						KitCore.roll(10, "block.roots.break", 0.5f, 3.0f, 4, 16, 0.05f),
						KitCore.hit(60, "item.goat_horn.sound.5", 0.5f, 5.0f),
						KitCore.hit(64, "entity.creaking.activate", 0.5f, 5.0f)));
					KitCore.stageAt(level, new KitCore.Rain(at, 6.0, 6.0, 6, 80,
						KitCore.Look.of("minecraft:pale_oak_leaves").count(2)));
				}
				double[][] rings = {{5.0, 0}, {3.5, 18}, {2.0, 36}};
				for (double[] rg : rings) {
					if (t == (int) rg[1]) {
						List<Vec3> ring = KitCore.ring(at, rg[0], (int) (rg[0] * 2.4), rng.unit());
						KitCore.Spikes.eruptAt(level, "minecraft:pale_oak_log", ring,
							1.5f + (float) ((5.0 - rg[0]) * 0.6), 0.5f, 8, 72 - (int) rg[1], 6, rng);
					}
				}
				if (t == 50) {
					KitCore.Spikes.eruptAt(level, "minecraft:pale_oak_log", List.of(at), 4.2f, 1.1f, 14, 16, 4, rng);
				}
				if (t % 5 == 0) {
					KitCore.puffAt(level, KitCore.Look.block("minecraft:pale_oak_log").spread(1.5, 0.2, 1.5)
						.speed(0.15).count(6), at);
				}
				if (t == 66) {
					KitCore.stageAt(level, new CreakingKit.Eyes(new Vec3(at.x, at.y + 3.2, at.z), new double[] {0.0, 1.0}, 14));
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", 0xFF8A2A),
						new Vec3(at.x, at.y + 3.0, at.z));
				}
				if (sound != null && !sound.tick(level, base)) sound = null;
			}
		};
	}

	// ---- DROWNED ----
	static final KitRite drownedRite() {
		return new Show(100, Vec3.ZERO) {
			KitCore.Prop trident, heart;
			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(KitCore.hit(0, "entity.drowned.ambient", 0.55f, 4.5f),
					KitCore.roll(2, "block.wood.place", 0.6f, 3.5f, 4, 7, 0.05f),
					KitCore.hit(20, "block.conduit.ambient", 0.6f, 4.0f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 5; i++) {
						double ang = i / 5.0 * KitCore.TAU + 0.3;
						Vec3 foot = new Vec3(at.x + Math.cos(ang) * 3.2, at.y - 1.4, at.z + Math.sin(ang) * 3.2);
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:spruce_planks", foot, 0f, 0f,
							KitCore.Pose.block(0.35f, 2.4f, 0.9f).turned(KitCore.quat(0f, 1f, 0f, (float) ang)),
							KitCore.Style.glowing(0x3FA890).glide(8));
						if (p != null) {
							p.glideAt(level, new Vec3(foot.x, at.y + 1.2, foot.z));
							props.add(p);
						}
					}
				}
				if (t == 16) {
					heart = KitCore.spawnItemAt(level, "minecraft:heart_of_the_sea", new Vec3(at.x, at.y + 5.5, at.z), 0f, 0f,
						KitCore.Pose.sized(1.0f), KitCore.Style.glowing(0x3FA890).glide(10));
					if (heart != null) heart.glideAt(level, new Vec3(at.x, at.y + 2.2, at.z));
					trident = KitCore.spawnItemAt(level, "minecraft:trident", new Vec3(at.x + 2.2, at.y + 3.4, at.z), 0f, 0f,
						KitCore.Pose.sized(1.8f).turned(KitCore.quat(0f, 0f, 1f, (float) Math.PI)),
						KitCore.Style.glowing(0xE0B040).glide(5));
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.0, at.z), 5.2, 4.5, 64, 5, true,
						KitCore.Look.tinted("minecraft:bubble", 0x3FA890)));
				}
				if (t >= 18 && t % 2 == 0 && t < 84) {
					double k = Math.max(0.0, Math.min(1.0, (t - 18) / 66.0));
					if (trident != null) {
						double ang = t * 0.13;
						double r = 2.4 - k * 0.8;
						trident.glideAt(level, new Vec3(at.x + Math.cos(ang) * r, at.y + 2.0 + Math.sin(ang * 0.7) * 0.4,
							at.z + Math.sin(ang) * r), t * 24.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.tinted("minecraft:splash", 0x3FA890).spread(0.7, 0.5, 0.7)
							.speed(0.05).count(5), new Vec3(at.x, at.y + 2.0, at.z));
					}
					if (t % 12 == 0 && heart != null) heart.poseAt(level, KitCore.Pose.sized(1.0f + (float) k * 0.4f), 6);
				}
				if (t == 84) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "entity.drowned.ambient_water", 0.55f, 4.0f, 3, 8, 0.05f),
						KitCore.hit(16, "item.trident.thunder", 0.5f, 4.5f),
						KitCore.hit(30, "entity.drowned.ambient", 0.5f, 5.0f)));
					Vec3 core = new Vec3(at.x, at.y + 2.2, at.z);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:splash", 0x3FA890).spread(1.5, 1.4, 1.5)
						.speed(0.14).count(36), core);
					KitCore.puffAt(level, KitCore.Look.dust(0xE0B040, 1.6f).spread(1.3, 1.3, 1.3).count(26), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.tinted("minecraft:splash", 0x3FA890)));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 p = new Vec3(at.x, at.y + 1.8, at.z);
				KitCore.puffAt(level, KitCore.Look.tinted("minecraft:splash", 0x3FA890).spread(1.2, 1.2, 1.2)
					.speed(0.1).count(26), p);
				KitCore.sound(level, "entity.drowned.ambient", p, 5.0f, 0.6f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				super.cleanUp(level);
				if (trident != null) {
					trident.removeAt(level);
					trident = null;
				}
				if (heart != null) {
					heart.removeAt(level);
					heart = null;
				}
			}
		};
	}

	static Phases.Prelude drownedPrelude() {
		return new PreludeBase(70) {
			KitCore.Prop trident, heart;
			KitCore.Playing sound;
			Vec3 base;
			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					base = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.drowned.ambient_water", 0.55f, 4.5f),
						KitCore.roll(2, "block.water.ambient", 0.5f, 3.5f, 4, 8, 0.05f),
						KitCore.hit(30, "item.trident.thunder", 0.5f, 4.5f)));
					trident = KitCore.spawnItemAt(level, "minecraft:trident", new Vec3(at.x, at.y - 1.6, at.z), 0f, 0f,
						KitCore.Pose.sized(2.0f).turned(KitCore.quat(0f, 0f, 1f, (float) Math.PI)),
						KitCore.Style.glowing(0xE0B040).glide(12));
					if (trident != null) trident.glideAt(level, new Vec3(at.x, at.y + 2.0, at.z));
					heart = KitCore.spawnItemAt(level, "minecraft:heart_of_the_sea", new Vec3(at.x + 1.6, at.y + 1.0, at.z), 0f, 0f,
						KitCore.Pose.sized(0.9f), KitCore.Style.glowing(0x3FA890).glide(6));
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.2, at.z), 5.4, 4.2, 62, 6, true,
						KitCore.Look.tinted("minecraft:bubble", 0x3FA890)));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.min(1.0, t / 70.0);
					if (heart != null) {
						double ang = t * 0.15;
						heart.glideAt(level, new Vec3(at.x + Math.cos(ang) * (1.6 - k * 0.6), at.y + 1.0 + k * 1.0,
							at.z + Math.sin(ang) * (1.6 - k * 0.6)));
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.tinted("minecraft:splash", 0x3FA890).spread(0.8, 0.6, 0.8)
							.speed(0.06).count(5), new Vec3(at.x, at.y + 1.4, at.z));
					}
					if (t % 10 == 0 && trident != null) {
						trident.poseAt(level, KitCore.Pose.sized(2.0f + (float) k * 0.4f)
							.turned(KitCore.quat(0f, 0f, 1f, (float) Math.PI)), 6);
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "item.trident.thunder", 0.5f, 5.0f),
						KitCore.hit(0, "entity.drowned.ambient", 0.5f, 5.0f),
						KitCore.roll(2, "entity.drowned.hurt_water", 0.55f, 4.5f, 4, 2, 0.07f)));
					Vec3 core = new Vec3(at.x, at.y + 2.0, at.z);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:splash", 0x3FA890).spread(1.5, 1.4, 1.5)
						.speed(0.15).count(36), core);
					KitCore.puffAt(level, KitCore.Look.dust(0xE0B040, 1.6f).spread(1.3, 1.3, 1.3).count(28), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.tinted("minecraft:splash", 0x3FA890)));
					KitCore.sound(level, "entity.drowned.ambient", core, 5.0f, 0.6f);
				}
				if (sound != null && !sound.tick(level, new Vec3(base.x, base.y + 1.4, base.z))) sound = null;
			}

			@Override
			void clean(ServerLevel level) {
				if (trident != null) trident.removeAt(level);
				if (heart != null) heart.removeAt(level);
			}
		};
	}

	// ---- BREEZE ----
	static Vec3 gyrePoint(Vec3 centre, int ring, int i, double spin, double radius) {
		double ang = spin * (ring == 0 ? 1.0 : -1.3) + i / 3.0 * KitCore.TAU;
		double x = radius * Math.cos(ang), z = radius * Math.sin(ang);
		double tilt = ring == 0 ? 0.6 : -0.6;
		double s = Math.sin(tilt), c = Math.cos(tilt);
		if (ring == 0) return new Vec3(centre.x + x, centre.y + z * s, centre.z + z * c);
		return new Vec3(centre.x + x * c, centre.y + x * s, centre.z + z);
	}

	static final KitRite breezeRite() {
		return new Show(120, Vec3.ZERO) {
			double spin;
			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(KitCore.hit(0, "entity.breeze.inhale", 0.5f, 3.0f),
					KitCore.roll(0, "entity.breeze.idle_air", 0.5f, 3.0f, 8, 10, 0.06f),
					KitCore.roll(20, "entity.breeze.whirl", 0.5f, 3.0f, 20, 4, 0.04f),
					KitCore.hit(50, "item.goat_horn.sound.2", 0.6f, 3.5f),
					KitCore.roll(80, "item.elytra.flying", 0.5f, 2.5f, 2, 20, 0.3f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					KitCore.stageAt(level, new KitCore.Vortex(at, 8.0, 1.0, 110, 6, true,
						KitCore.Look.of("minecraft:gust")));
				}
				if (t == 30) {
					for (int i = 0; i < 6; i++) {
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:breeze_rod",
							new Vec3(at.x, at.y + 1.5, at.z), 0f, 0f, KitCore.Pose.sized(1.6f),
							KitCore.Style.glowing(0xA8E6FF).glide(2));
						if (p != null) props.add(p);
					}
				}
				double k = KitCore.ease(Math.max(0.0, Math.min(1.0, (t - 30) / 80.0)));
				spin += 0.08 + 0.35 * k;
				if (t > 30 && t % 2 == 0) {
					Vec3 centre = new Vec3(at.x, at.y + 1.5 + k, at.z);
					for (int i = 0; i < props.size(); i++) {
						props.get(i).glideAt(level, gyrePoint(centre, i / 3, i % 3, spin, 4.0 - 2.6 * k),
							(float) (spin * 150.0), (float) (spin * 90.0), true);
					}
				}
				if (t > 10 && t % 2 == 0) {
					double height = 9.0 * KitCore.ease(Math.min(1.0, (t - 10) / 90.0));
					KitCore.drawAt(level, KitCore.Look.of("minecraft:cloud").count(1),
						KitCore.helix(at, 0.6 + height * 0.15, height, 3.0, spin, 28));
					KitCore.drawAt(level, KitCore.Look.dust(0xA8E6FF, 1.4f),
						KitCore.helix(at, 0.4 + height * 0.1, height, 3.0, spin + 3.14, 16));
				}
				if (t > 90 && t % 5 == 0) {
					KitCore.puffAt(level, KitCore.Look.dust(0xB77BFF, 2.0f).spread(1.2, 2.0, 1.2).count(12),
						new Vec3(at.x, at.y + 3.0, at.z));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				for (KitCore.Prop p : new ArrayList<>(props)) {
					KitCore.stageAt(level, new KitCore.Keyframed(p, List.of(new int[] {6}),
						List.of(KitCore.Pose.sized(0.01f)), 0));
				}
				props.clear();
				KitCore.blastAt(level, null, new Vec3(at.x, at.y + 1.0, at.z), new KitCore.Blast(6.0f,
					"minecraft:gust_emitter_large", "minecraft:entity.wind_charge.wind_burst",
					new Object[] {"minecraft:gust", 2}, new Object[] {"minecraft:cloud", 3},
					new Object[] {"minecraft:white_ash", 2}));
				KitCore.stageAt(level, KitCore.scoreEffect(at, KitCore.score(
					KitCore.hit(0, "entity.breeze.wind_burst", 0.5f, 5.0f),
					KitCore.hit(0, "entity.wind_charge.wind_burst", 0.5f, 5.0f),
					KitCore.hit(2, "item.goat_horn.sound.2", 0.5f, 5.0f),
					KitCore.roll(4, "entity.breeze.shoot", 0.6f, 3.0f, 3, 4, 0.1f))));
				KitCore.stageAt(level, new KitCore.Shockwave(at, 12.0, 14, KitCore.Look.of("minecraft:cloud").count(2))
					.trail(KitCore.Look.of("minecraft:gust")));
				KitCore.stageAt(level, new KitCore.Column(at, 16.0, 0.8, 4, 10,
					KitCore.Look.of("minecraft:cloud").spread(0.3, 0.8, 0.3)));
				KitCore.Debris.burstAt(level, "minecraft:tuff_bricks", at, 8, 0.75, 0.45f, new Rng(11));
			}
		};
	}

	static Phases.Prelude breezePrelude() {
		return new PreludeBase(70) {
			KitCore.Playing sound;
			Vec3 base;
			final List<KitCore.Prop> rods = new ArrayList<>();
			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					base = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.breeze.whirl", 0.6f, 4.5f),
						KitCore.roll(2, "entity.breeze.idle_air", 0.6f, 3.5f, 4, 8, 0.05f),
						KitCore.hit(30, "entity.breeze.charge", 0.5f, 4.5f)));
					for (int i = 0; i < 3; i++) {
						double ang = i / 3.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(ang) * 3.8, at.y + 1.0, at.z + Math.sin(ang) * 3.8);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:breeze_rod", spot, 0f, 0f,
							KitCore.Pose.sized(0.9f), KitCore.Style.glowing(0x6FB8FF).glide(5));
						if (p != null) rods.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.0, at.z), 5.0, 5.0, 62, 6, true,
						KitCore.Look.of("minecraft:gust")));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.min(1.0, t / 70.0);
					for (int i = 0; i < rods.size(); i++) {
						double ang = i / 3.0 * KitCore.TAU + t * 0.16;
						double r = 3.8 - k * 3.0;
						rods.get(i).glideAt(level, new Vec3(at.x + Math.cos(ang) * r, at.y + 1.0 + k * 2.4,
							at.z + Math.sin(ang) * r), t * 40.0f + i * 70.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.dust(0x6FB8FF, 1.3f).spread(0.8, 0.5, 0.8).speed(0.04).count(6),
							new Vec3(at.x, at.y + 2.0 + k * 0.8, at.z));
						KitCore.puffAt(level, KitCore.Look.tinted("minecraft:cloud", 0x9A6BFF).spread(0.8, 0.4, 0.8)
							.speed(0.03).count(3), new Vec3(at.x, at.y + 1.6, at.z));
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.breeze.wind_burst", 0.5f, 5.0f),
						KitCore.hit(0, "entity.breeze.whirl", 0.5f, 5.0f),
						KitCore.roll(2, "entity.breeze.idle_air", 0.6f, 4.5f, 4, 2, 0.08f)));
					Vec3 core = new Vec3(at.x, at.y + 2.4, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:gust_emitter_large").spread(1.0, 1.0, 1.0).count(6), core);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:cloud", 0x9A6BFF).spread(1.4, 1.2, 1.4)
						.speed(0.12).count(26), core);
					KitCore.puffAt(level, KitCore.Look.dust(0x6FB8FF, 1.5f).spread(1.2, 1.2, 1.2).count(24), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.dust(0x9A6BFF, 1.4f)));
					KitCore.sound(level, "entity.breeze.wind_burst", core, 5.0f, 0.6f);
				}
				if (sound != null && !sound.tick(level, new Vec3(base.x, base.y + 1.8, base.z))) sound = null;
			}

			@Override
			void clean(ServerLevel level) {
				for (KitCore.Prop p : rods) p.removeAt(level);
				rods.clear();
			}
		};
	}

	static double rngUnit(ServerLevel level, int t) {
		long x = level == null ? 0 : level.getGameTime();
		Rng r = new Rng(x * 31 + t * 131);
		return r.unit();
	}


	// ---- BLAZE ----
	static KitRite blazeRite() {
		return new Show(130, Vec3.ZERO) {
			KitCore.Prop core;
			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(KitCore.hit(0, "block.respawn_anchor.charge", 0.5f, 3.0f),
					KitCore.roll(0, "block.lava.pop", 0.5f, 2.0f, 12, 5, 0.04f),
					KitCore.hit(8, "item.goat_horn.sound.5", 0.5f, 3.0f));
			}

			Vec3 coreAt(Vec3 at, int t) {
				double k = KitCore.ease(Math.min(1.0, t / 70.0));
				return new Vec3(at.x, at.y + 0.2 + 2.6 * k, at.z);
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					int[][] cells = {{-1, -1}, {0, -1}, {1, -1}, {-1, 0}, {1, 0}, {-1, 1}, {0, 1}, {1, 1}};
					for (int[] c : cells) {
						Vec3 cell = new Vec3(at.x + c[0], at.y + 0.1, at.z + c[1]);
						KitCore.stageAt(level, new KitCore.Column(cell, 2.5, 0.2, 20, 90,
							KitCore.Look.of("minecraft:flame").spread(0.1, 0.2, 0.1)));
					}
					core = KitCore.spawnBlockAt(level, "minecraft:magma_block", coreAt(at, 0), 0f, 0f,
						KitCore.Pose.blockCentred(0.2f, 0.2f, 0.2f), KitCore.Style.glowing(0xFF6A1A).glide(3));
				}
				double[] axis = {0.3, 1.0, 0.2};
				if (t == 3 && core != null) core.poseAt(level, KitCore.Pose.blockCentred(0.9f, 0.9f, 0.9f)
					.turned(KitCore.quat(0.3f, 1f, 0.2f, 1.6f)), 40);
				if (t == 43 && core != null) core.poseAt(level, KitCore.Pose.blockCentred(1.4f, 1.4f, 1.4f)
					.turned(KitCore.quat(0.3f, 1f, 0.2f, 3.4f)), 40);
				if (t == 83 && core != null) core.poseAt(level, KitCore.Pose.blockCentred(1.8f, 1.8f, 1.8f)
					.turned(KitCore.quat(0.3f, 1f, 0.2f, 5.6f)), 40);
				if (t % 3 == 0 && core != null) core.glideAt(level, coreAt(at, t));
				if (t == 20) {
					KitCore.stageAt(level, new KitCore.Vortex(at, 6.0, 5.0, 90, 5, true,
						KitCore.Look.of("minecraft:flame")));
					KitCore.stageAt(level, new KitCore.Rain(at, 7.0, 7.0, 5, 100,
						KitCore.Look.of("minecraft:ash").count(2)));
				}
				if (t == 60) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "item.mace.smash_ground", 0.5f, 2.5f, 6, 8, 0.02f),
						KitCore.roll(16, "entity.blaze.ambient", 0.5f, 2.0f, 3, 12, 0.1f),
						KitCore.roll(28, "block.fire.ambient", 0.6f, 3.0f, 8, 2, 0.1f)));
					for (int i = 0; i < 3; i++) {
						double ang = i * KitCore.TAU / 3.0;
						Vec3 from = new Vec3(at.x + 4.0 * Math.cos(ang), at.y + 10.0, at.z + 4.0 * Math.sin(ang));
						KitCore.Prop rod = KitCore.spawnItemAt(level, "minecraft:blaze_rod", from, 0f, 0f,
							KitCore.Pose.sized(1.6f).turned(KitCore.quat(0f, 0f, 1f, (float) (-Math.PI / 4))),
							KitCore.Style.glowing(0xFF6A1A).glide(3));
						if (rod != null) props.add(rod);
					}
				}
				if (t > 60 && t % 2 == 0) {
					double k = KitCore.ease(Math.min(1.0, (t - 60) / 60.0));
					Vec3 c = coreAt(at, t);
					int n = Math.max(1, props.size());
					for (int i = 0; i < props.size(); i++) {
						double ang = t * 0.18 + i * KitCore.TAU / n;
						double r = 4.0 - 2.6 * k;
						double y = c.y + 7.0 * (1.0 - k);
						props.get(i).glideAt(level, new Vec3(at.x + r * Math.cos(ang), y, at.z + r * Math.sin(ang)),
							(float) Math.toDegrees(ang) + 90.0f, 0f, true);
					}
				}
				if (t > 100 && t % 4 == 0) {
					Vec3 c = coreAt(at, t);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:lava").spread(0.6, 0.6, 0.6).count(4), c);
					KitCore.puffAt(level, KitCore.Look.dust(0xFFF2B0, 2.0f).spread(0.7, 0.7, 0.7).count(6), c);
					if (rngUnit(level, t) < 0.5) {
						KitCore.sound(level, "block.pointed_dripstone.drip_lava_into_cauldron", c, 2.0f, 0.5f);
					}
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = coreAt(at, 130);
				if (core != null) {
					core.removeAt(level);
					core = null;
				}
				for (KitCore.Prop p : new ArrayList<>(props)) {
					KitCore.stageAt(level, new KitCore.Keyframed(p, List.of(new int[] {10}),
						List.of(KitCore.Pose.sized(0.01f)), 0));
				}
				props.clear();
				KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", 0xFFF2B0), c);
				KitCore.blastAt(level, null, c, new KitCore.Blast(6.0f, "minecraft:explosion_emitter",
					"minecraft:entity.generic.explode", new Object[] {"minecraft:flame", 3},
					new Object[] {"minecraft:lava", 1}, new Object[] {"minecraft:large_smoke", 1}));
				KitCore.stageAt(level, KitCore.scoreEffect(at, KitCore.score(
					KitCore.hit(0, "item.goat_horn.sound.7", 0.5f, 5.0f),
					KitCore.hit(0, "entity.generic.explode", 0.5f, 4.0f),
					KitCore.hit(2, "entity.blaze.shoot", 0.5f, 4.0f),
					KitCore.roll(4, "block.fire.ambient", 0.5f, 3.0f, 6, 4, -0.03f))));
				KitCore.stageAt(level, new KitCore.Column(at, 14.0, 0.9, 6, 16,
					KitCore.Look.of("minecraft:flame").spread(0.3, 0.5, 0.3)));
				KitCore.stageAt(level, new KitCore.Shockwave(at, 10.0, 18, KitCore.Look.of("minecraft:flame"))
					.trail(KitCore.Look.of("minecraft:lava")));
				KitCore.Debris.burstAt(level, "minecraft:magma_block", at, 8, 0.65, 0.5f, new Rng(13));
			}
		};
	}

	static Phases.Prelude blazePrelude() {
		return new PreludeBase(70) {
			KitCore.Prop core;
			KitCore.Playing sound;
			Vec3 base;
			final List<KitCore.Prop> rods = new ArrayList<>();

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					base = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.blaze.ambient", 0.5f, 4.5f),
						KitCore.roll(2, "block.fire.ambient", 0.5f, 3.5f, 4, 8, 0.05f),
						KitCore.hit(30, "item.firecharge.use", 0.5f, 4.0f)));
					core = KitCore.spawnBlockAt(level, "minecraft:magma_block", new Vec3(at.x, at.y + 7.0, at.z), 0f, 0f,
						KitCore.Pose.blockCentred(0.9f, 0.9f, 0.9f), KitCore.Style.glowing(0xFF6A1A).glide(14));
					if (core != null) core.glideAt(level, new Vec3(at.x, at.y + 2.0, at.z));
					for (int i = 0; i < 3; i++) {
						double ang = i / 3.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(ang) * 4.2, at.y + 2.0, at.z + Math.sin(ang) * 4.2);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:blaze_rod", spot, 0f, 0f,
							KitCore.Pose.sized(1.5f).turned(KitCore.quat(0f, 0f, 1f, (float) (-Math.PI / 4))),
							KitCore.Style.glowing(0xFF6A1A).glide(5));
						if (p != null) rods.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.8, at.z), 5.0, 4.5, 62, 5, true,
						KitCore.Look.of("minecraft:flame")));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.min(1.0, t / 70.0);
					int n = Math.max(1, rods.size());
					for (int i = 0; i < rods.size(); i++) {
						double ang = i / (double) n * KitCore.TAU + k * 3.2;
						double r = 4.2 - k * 2.7;
						rods.get(i).glideAt(level, new Vec3(at.x + Math.cos(ang) * r, at.y + 2.0 + Math.sin(k * 0.6),
							at.z + Math.sin(ang) * r), t * 35.0f + i * 60.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.of("minecraft:flame").spread(0.7, 0.5, 0.7).speed(0.06).count(6),
							new Vec3(at.x, at.y + 2.0, at.z));
					}
					if (t % 10 == 0 && core != null) {
						float grow = (float) (0.9 + k * 0.4 + ((t / 10) % 2) * 0.1);
						core.poseAt(level, KitCore.Pose.blockCentred(grow, grow, grow), 6);
						KitCore.puffAt(level, KitCore.Look.dust(0xFFF2B0, 1.4f).spread(0.5, 0.5, 0.5).count(4),
							new Vec3(at.x, at.y + 2.0, at.z));
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.generic.explode", 0.5f, 5.0f),
						KitCore.hit(0, "entity.blaze.shoot", 0.5f, 5.0f),
						KitCore.roll(3, "block.fire.extinguish", 0.5f, 4.0f, 3, 3, 0.08f)));
					Vec3 c = new Vec3(at.x, at.y + 2.0, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:flame").spread(1.4, 1.3, 1.4).speed(0.16).count(36), c);
					KitCore.puffAt(level, KitCore.Look.dust(0xFFF2B0, 1.6f).spread(1.2, 1.2, 1.2).count(26), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.of("minecraft:flame")));
					KitCore.sound(level, "entity.blaze.shoot", c, 5.0f, 0.6f);
				}
				if (sound != null && !sound.tick(level, new Vec3(base.x, base.y + 1.8, base.z))) sound = null;
			}

			@Override
			void clean(ServerLevel level) {
				if (core != null) core.removeAt(level);
				for (KitCore.Prop p : rods) p.removeAt(level);
				rods.clear();
			}
		};
	}

	// ---- BOGGED ----
	static final int BOGGED_MOSS = 0x7FA33A;
	static final int BOGGED_BILE = 0xE8F06A;
	static final int BOGGED_RISE_MOSS = 0x5E8C4A;
	static final int BOGGED_RISE_BILE = 0xD8E04A;

	static KitRite boggedRite() {
		return new Show(130, Vec3.ZERO) {
			final List<KitCore.Prop> caps = new ArrayList<>();
			KitCore.Prop bow;

			@Override
			String id() {
				return "bogged_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "ambient.underwater.loop.additions.rare", 0.5f, 3.0f),
					KitCore.roll(0, "block.bubble_column.whirlpool_inside", 0.5f, 2.5f, 10, 8, 0.03f),
					KitCore.hit(12, "item.goat_horn.sound.4", 0.5f, 3.0f),
					KitCore.roll(40, "block.roots.break", 0.5f, 3.0f, 6, 9, 0.06f),
					KitCore.roll(70, "block.mud.step", 0.5f, 3.0f, 12, 4, 0.02f),
					KitCore.hit(96, "entity.bogged.ambient", 0.5f, 3.5f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					KitCore.stageAt(level, new KitCore.Vortex(at, 7.0, 0.6, 110, 6, true,
						KitCore.Look.of("minecraft:cloud").count(2)));
					KitCore.stageAt(level, new KitCore.Rain(at, 6.0, 6.0, 6, 120,
						KitCore.Look.of("minecraft:spore").count(2)));
				}
				if (t == 30) {
					KitCore.Spikes.eruptAt(level, "minecraft:mangrove_roots",
						KitCore.ring(at, 3.2, 8, 0.2), 2.2f, 0.5f, 10, 96, 10, new Rng(31));
				}
				if (t == 55) {
					KitCore.Spikes.eruptAt(level, "minecraft:mangrove_roots",
						KitCore.ring(at, 5.0, 12, 0.5), 3.0f, 0.55f, 12, 70, 12, new Rng(56));
				}
				if (t == 40) {
					double[][] corners = {{-1.0, -1.0}, {1.0, -1.0}, {-1.0, 1.0}, {1.0, 1.0}};
					for (double[] c : corners) {
						Vec3 corner = new Vec3(at.x + c[0] * 1.6, at.y + 1.0, at.z + c[1] * 1.6);
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:red_mushroom_block", corner, 0f, 0f,
							KitCore.Pose.blockCentred(0.05f, 0.02f, 0.05f), KitCore.Style.plain());
						if (p != null) caps.add(p);
					}
				}
				if (t == 42) {
					for (KitCore.Prop p : caps) p.poseDirect(level, KitCore.Pose.blockCentred(1.4f, 0.6f, 1.4f), 40);
				}
				if (t == 60) {
					bow = KitCore.spawnItemAt(level, "minecraft:bow", KitCore.up(at, 0.3), 0f, 0f,
						KitCore.Pose.sized(0.1f).turned(KitCore.quat(0f, 0f, 1f, (float) (-Math.PI / 4.0))),
						KitCore.Style.glowing(BOGGED_MOSS).glide(4));
				}
				if (t == 62 && bow != null) {
					bow.poseDirect(level, KitCore.Pose.sized(3.0f)
						.turned(KitCore.quat(0f, 0f, 1f, (float) (-Math.PI / 4.0))), 50);
				}
				if (t > 62 && t % 3 == 0 && bow != null) {
					double k = KitCore.ease(Math.min(1.0, (t - 62) / 60.0));
					bow.glideAt(level, KitCore.up(at, 0.3 + 2.4 * k), t * 9.0f, 0f, true);
				}
				if (t % 4 == 0) {
					KitCore.puffAt(level, KitCore.Look.block("minecraft:mud").spread(0.8, 0.1, 0.8).speed(0.15).count(6),
						KitCore.up(at, 0.2));
					KitCore.puffAt(level, KitCore.Look.of("minecraft:bubble").spread(0.6, 0.3, 0.6).count(4),
						KitCore.up(at, 0.5));
				}
				if (t > 90 && t % 6 == 0) {
					KitCore.puffAt(level, KitCore.Look.dust(BOGGED_BILE, 2.0f).spread(1.0, 1.5, 1.0).count(10),
						KitCore.up(at, 2.0));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				for (KitCore.Prop p : new ArrayList<>(caps)) {
					Vec3 from = p.positionAt(level);
					if (from != null) {
						KitCore.Debris.burstAt(level, "minecraft:red_mushroom_block", from, 2, 0.4, 0.4f, new Rng(77));
					}
					p.removeAt(level);
				}
				caps.clear();
				if (bow != null) {
					KitCore.stageAt(level, new KitCore.Keyframed(bow, List.of(new int[] {8}),
						List.of(KitCore.Pose.sized(0.01f)), 0));
					bow = null;
				}
				KitCore.blastAt(level, null, KitCore.up(at, 0.5), new KitCore.Blast(6.0f, "minecraft:explosion_emitter",
					"minecraft:block.mud.break", new Object[] {"minecraft:splash", 3},
					new Object[] {"minecraft:spore_blossom_air", 2}, new Object[] {"minecraft:large_smoke", 1}));
				KitCore.stageAt(level, KitCore.scoreEffect(at, KitCore.score(
					KitCore.hit(0, "block.mud.break", 0.5f, 5.0f),
					KitCore.hit(0, "entity.generic.splash", 0.5f, 4.0f),
					KitCore.hit(1, "item.crossbow.shoot", 0.5f, 4.0f),
					KitCore.hit(2, "item.goat_horn.sound.4", 0.6f, 5.0f),
					KitCore.roll(4, "entity.bogged.ambient", 0.5f, 3.0f, 2, 10, -0.05f))));
				KitCore.stageAt(level, new KitCore.Column(at, 10.0, 0.8, 5, 12,
					KitCore.Look.of("minecraft:splash").spread(0.3, 0.5, 0.3).count(4)));
				KitCore.stageAt(level, new KitCore.Shockwave(at, 10.0, 16,
					KitCore.Look.of("minecraft:spore_blossom_air").count(3))
					.trail(KitCore.Look.block("minecraft:mud").count(2)));
				KitCore.Debris.burstAt(level, "minecraft:mud", at, 9, 0.6, 0.45f, new Rng(78));
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : caps) p.removeAt(level);
				caps.clear();
				if (bow != null) {
					bow.removeAt(level);
					bow = null;
				}
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude boggedPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			KitCore.Prop arrow;
			final List<KitCore.Prop> roots = new ArrayList<>();
			KitCore.Playing sound;

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.bogged.ambient", 0.55f, 4.5f),
						KitCore.roll(2, "block.mud.place", 0.6f, 3.5f, 4, 7, 0.05f),
						KitCore.hit(28, "item.goat_horn.sound.4", 0.6f, 4.0f)));
					arrow = KitCore.spawnItemAt(level, "minecraft:spectral_arrow",
						new Vec3(at.x, at.y + 7.0, at.z), 0f, 0f,
						KitCore.Pose.sized(1.9f).turned(KitCore.quat(0f, 0f, 1f, (float) Math.PI)),
						KitCore.Style.glowing(BOGGED_RISE_BILE).glide(14));
					if (arrow != null) arrow.glideAt(level, new Vec3(at.x, at.y + 1.9, at.z));
					for (int i = 0; i < 8; i++) {
						double a = i / 8.0 * KitCore.TAU;
						Vec3 foot = new Vec3(at.x + Math.cos(a) * 3.4, at.y - 1.6, at.z + Math.sin(a) * 3.4);
						KitCore.Prop rootProp = KitCore.spawnBlockAt(level, "minecraft:mangrove_roots", foot, 0f, 0f,
							KitCore.Pose.block(0.5f, 2.0f, 0.5f)
								.turned(KitCore.quat(0f, 0f, 1f, -0.35f * (i % 2 * 2 - 1))),
							KitCore.Style.glowing(BOGGED_RISE_MOSS).glide(7));
						if (rootProp != null) {
							rootProp.glideAt(level, new Vec3(foot.x, at.y + 0.7, foot.z));
							roots.add(rootProp);
						}
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.8, at.z), 5.0, 4.5, 62, 6, true,
						KitCore.Look.block("minecraft:mud")));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.max(0.0, Math.min(1.0, t / 70.0));
					for (int i = 0; i < roots.size(); i++) {
						double a = i / 8.0 * KitCore.TAU;
						double r = 3.4 - k * 2.3;
						roots.get(i).glideAt(level, new Vec3(at.x + Math.cos(a) * r, at.y + 0.7 + k * 0.6,
							at.z + Math.sin(a) * r));
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.tinted("minecraft:spore", BOGGED_RISE_MOSS)
							.spread(0.8, 0.6, 0.8).speed(0.05).count(6), new Vec3(at.x, at.y + 1.8, at.z));
					}
					if (t % 10 == 0 && arrow != null) {
						arrow.poseDirect(level, KitCore.Pose.sized((float) (1.9 + k * 0.4))
							.turned(KitCore.quat(0f, 0f, 1f, (float) Math.PI)), 6);
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.mud.break", 0.5f, 5.0f),
						KitCore.hit(0, "entity.bogged.ambient", 0.55f, 5.0f),
						KitCore.roll(2, "block.mangrove_roots.break", 0.55f, 4.0f, 4, 2, 0.07f)));
					Vec3 core = new Vec3(at.x, at.y + 1.8, at.z);
					KitCore.puffAt(level, KitCore.Look.block("minecraft:mud").spread(1.4, 1.2, 1.4).speed(0.14).count(32), core);
					KitCore.puffAt(level, KitCore.Look.dust(BOGGED_RISE_BILE, 1.6f).spread(1.2, 1.2, 1.2).count(26), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.dust(BOGGED_RISE_MOSS, 1.4f)));
					KitCore.sound(level, "minecraft:entity.bogged.ambient", core, 5.0f, 0.6f);
				}
				if (sound != null) {
					Vec3 soundAt = new Vec3(root.x, root.y + 1.8, root.z);
					if (!sound.tick(level, soundAt)) sound = null;
				}
			}

			@Override
			void clean(ServerLevel level) {
				if (arrow != null) {
					arrow.removeAt(level);
					arrow = null;
				}
				for (KitCore.Prop p : roots) p.removeAt(level);
				roots.clear();
			}
		};
	}

	// ---- CAVE SPIDER ----
	static final int SPIDER_VENOM = 0x3FA890;
	static final int SPIDER_ACID = 0x8CFF4A;

	static KitRite caveSpiderRite() {
		return new Show(100, Vec3.ZERO) {
			final List<KitCore.Prop> frames = new ArrayList<>();
			final List<KitCore.Prop> eyes = new ArrayList<>();

			@Override
			String id() {
				return "cave_spider_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "entity.spider.ambient", 0.6f, 4.5f),
					KitCore.roll(2, "block.wood.place", 0.6f, 3.5f, 4, 7, 0.05f),
					KitCore.hit(20, "entity.spider.hiss", 0.6f, 4.0f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU + 0.4;
						Vec3 foot = new Vec3(at.x + Math.cos(a) * 3.0, at.y - 1.4, at.z + Math.sin(a) * 3.0);
						String body = i % 2 == 0 ? "minecraft:oak_fence" : "minecraft:oak_planks";
						KitCore.Prop p = KitCore.spawnBlockAt(level, body, foot, 0f, 0f,
							KitCore.Pose.block(0.45f, 2.2f, 0.45f), KitCore.Style.glowing(SPIDER_VENOM).glide(8));
						if (p != null) {
							p.glideAt(level, new Vec3(foot.x, at.y + 1.1, foot.z));
							frames.add(p);
						}
					}
				}
				if (t == 18) {
					for (int i = 0; i < 5; i++) {
						double a = i / 5.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 4.0, at.y + 2.2, at.z + Math.sin(a) * 4.0);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:fermented_spider_eye", spot, 0f, 0f,
							KitCore.Pose.sized(0.85f), KitCore.Style.glowing(SPIDER_ACID).glide(5));
						if (p != null) eyes.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.0, at.z), 4.8, 4.0, 64, 5, true,
						KitCore.Look.tinted("minecraft:spore", SPIDER_VENOM)));
				}
				if (t >= 20 && t % 2 == 0 && t < 84) {
					double k = Math.max(0.0, Math.min(1.0, (t - 20) / 64.0));
					for (int i = 0; i < eyes.size(); i++) {
						double a = i / 5.0 * KitCore.TAU - t * 0.12;
						double r = 4.0 - k * 3.2;
						eyes.get(i).glideAt(level, new Vec3(at.x + Math.cos(a) * r, at.y + 2.0 + k * 0.5,
							at.z + Math.sin(a) * r), t * 28.0f + i * 50.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.tinted("minecraft:spore", SPIDER_VENOM)
							.spread(0.7, 0.5, 0.7).speed(0.05).count(5), new Vec3(at.x, at.y + 2.0, at.z));
					}
				}
				if (t == 84) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "block.nether_wart.break", 0.6f, 3.5f, 4, 6, 0.05f),
						KitCore.hit(16, "entity.spider.hurt", 0.6f, 5.0f),
						KitCore.hit(28, "entity.cave_spider.ambient", 0.65f, 5.0f)));
					Vec3 core = new Vec3(at.x, at.y + 2.0, at.z);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:spore", SPIDER_VENOM)
						.spread(1.4, 1.2, 1.4).speed(0.14).count(34), core);
					KitCore.puffAt(level, KitCore.Look.dust(SPIDER_ACID, 1.5f).spread(1.3, 1.2, 1.3).count(28), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.tinted("minecraft:spore", SPIDER_VENOM)));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 1.4, at.z);
				KitCore.puffAt(level, KitCore.Look.tinted("minecraft:spore", SPIDER_VENOM)
					.spread(1.2, 1.0, 1.2).speed(0.1).count(24), c);
				KitCore.sound(level, "minecraft:entity.spider.ambient", c, 5.0f, 0.7f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : frames) p.removeAt(level);
				frames.clear();
				for (KitCore.Prop p : eyes) p.removeAt(level);
				eyes.clear();
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude caveSpiderPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			final List<KitCore.Prop> eggs = new ArrayList<>();
			KitCore.Playing sound;

			Vec3 eggAt(int i, int t) {
				double a = i / 5.0 * KitCore.TAU + t * 0.06;
				double k = Math.max(0.0, Math.min(1.0, t / 70.0));
				double r = 3.4 - k * 2.2;
				return new Vec3(root.x + Math.cos(a) * r, root.y + 0.5 + k * 0.5, root.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.cave_spider.ambient", 0.65f, 4.5f),
						KitCore.roll(2, "block.nether_wart.place", 0.6f, 3.5f, 4, 7, 0.05f),
						KitCore.hit(30, "entity.spider.ambient", 0.6f, 5.0f)));
					for (int i = 0; i < 5; i++) {
						double a = i / 5.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 3.4, at.y - 1.4, at.z + Math.sin(a) * 3.4);
						KitCore.Prop egg = KitCore.spawnItemAt(level, "minecraft:egg", spot, 0f, 0f,
							KitCore.Pose.sized(0.9f), KitCore.Style.glowing(SPIDER_VENOM).glide(8));
						if (egg != null) {
							egg.glideAt(level, new Vec3(spot.x, at.y + 0.5, spot.z));
							eggs.add(egg);
						}
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.2, at.z), 4.8, 4.0, 62, 6, true,
						KitCore.Look.tinted("minecraft:spore", SPIDER_VENOM)));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.max(0.0, Math.min(1.0, t / 70.0));
					for (int i = 0; i < eggs.size(); i++) {
						eggs.get(i).glideAt(level, eggAt(i, t), t * 26.0f + i * 45.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.tinted("minecraft:spore", SPIDER_VENOM)
							.spread(0.6, 0.5, 0.6).speed(0.05).count(4), new Vec3(at.x, at.y + 1.0, at.z));
						KitCore.puffAt(level, KitCore.Look.dust(SPIDER_ACID, 1.3f).spread(0.5, 0.4, 0.5).speed(0.04).count(4),
							new Vec3(at.x, at.y + 1.0 + k * 0.5, at.z));
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.spider.hurt", 0.6f, 5.0f),
						KitCore.hit(0, "block.nether_wart.break", 0.6f, 5.0f),
						KitCore.roll(2, "entity.cave_spider.ambient", 0.65f, 4.5f, 4, 2, 0.08f)));
					Vec3 core = new Vec3(at.x, at.y + 1.0, at.z);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:spore", SPIDER_VENOM)
						.spread(1.4, 1.2, 1.4).speed(0.14).count(34), core);
					KitCore.puffAt(level, KitCore.Look.dust(SPIDER_ACID, 1.6f).spread(1.3, 1.2, 1.3).count(28), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.tinted("minecraft:spore", SPIDER_VENOM)));
					KitCore.sound(level, "minecraft:entity.cave_spider.ambient", core, 5.0f, 0.65f);
				}
				if (sound != null) {
					if (!sound.tick(level, new Vec3(root.x, root.y + 1.0, root.z))) sound = null;
				}
			}

			@Override
			void clean(ServerLevel level) {
				for (KitCore.Prop p : eggs) p.removeAt(level);
				eggs.clear();
			}
		};
	}

	// ---- COPPER GOLEM ----
	static final int COPPER_GOLEM = 0xD87840;
	static final int COPPER_GOLD = 0xFFD860;
	static final int COPPER_PALE = 0xFFF0C0;

	static KitRite copperGolemRite() {
		return new Show(100, Vec3.ZERO) {
			final List<KitCore.Prop> pillars = new ArrayList<>();
			KitCore.Prop bell;

			@Override
			String id() {
				return "copper_golem_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "block.copper.place", 0.6f, 3.5f),
					KitCore.roll(2, "block.copper_bulb.turn_on", 0.6f, 3.5f, 4, 7, 0.05f),
					KitCore.hit(20, "block.bell.resonate", 0.5f, 4.0f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU + 0.4;
						Vec3 foot = new Vec3(at.x + Math.cos(a) * 3.0, at.y - 1.5, at.z + Math.sin(a) * 3.0);
						String body = i % 2 == 0 ? "minecraft:copper_grate" : "minecraft:cut_copper";
						KitCore.Prop p = KitCore.spawnBlockAt(level, body, foot, 0f, 0f,
							KitCore.Pose.block(0.6f, 2.4f, 0.6f), KitCore.Style.glowing(COPPER_GOLEM).glide(8));
						if (p != null) {
							p.glideAt(level, new Vec3(foot.x, at.y + 1.2, foot.z));
							pillars.add(p);
						}
					}
				}
				if (t == 18) {
					bell = KitCore.spawnItemAt(level, "minecraft:bell", new Vec3(at.x, at.y + 6.0, at.z), 0f, 0f,
						KitCore.Pose.sized(1.7f), KitCore.Style.glowing(COPPER_GOLD).glide(14));
					if (bell != null) bell.glideAt(level, new Vec3(at.x, at.y + 2.6, at.z));
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.0, at.z), 4.8, 4.0, 64, 4, true,
						KitCore.Look.of("minecraft:electric_spark")));
				}
				if (t >= 20 && t < 84 && t % 2 == 0) {
					double k = Math.max(0.0, Math.min(1.0, (t - 20) / 64.0));
					for (int s = 0; s < 12; s++) {
						if ((s / 2) % 4 == (t / 4) % 4) {
							double a = s / 12.0 * KitCore.TAU + t * 0.03;
							double r = 3.4 - k * 1.2;
							Vec3 spot = new Vec3(at.x + Math.cos(a) * r, at.y + 0.3, at.z + Math.sin(a) * r);
							KitCore.puffAt(level, KitCore.Look.of("minecraft:electric_spark")
								.spread(0.05, 0.05, 0.05).count(1), spot);
							KitCore.drawAt(level, KitCore.Look.dust(COPPER_GOLD, 1.2f), List.of(spot));
						}
					}
					if (bell != null) {
						float swing = (float) Math.sin(t * 0.12) * 0.35f;
						bell.poseDirect(level, KitCore.Pose.sized((float) (1.7 + k * 0.3))
							.turned(KitCore.quat(0f, 0f, 1f, swing)), 4);
					}
				}
				if (t == 84) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "block.bell.use", 0.55f, 4.0f, 4, 6, 0.04f),
						KitCore.hit(16, "block.copper_bulb.turn_on", 0.6f, 4.5f),
						KitCore.hit(28, "entity.lightning_bolt.thunder", 0.8f, 3.5f)));
					Vec3 core = new Vec3(at.x, at.y + 2.4, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:electric_spark").spread(1.4, 1.3, 1.4)
						.speed(0.15).count(36), core);
					KitCore.puffAt(level, KitCore.Look.dust(COPPER_GOLD, 1.7f).spread(1.4, 1.3, 1.4).count(32), core);
					KitCore.puffAt(level, KitCore.Look.dust(COPPER_PALE, 1.5f).spread(1.3, 1.3, 1.3).count(26), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.of("minecraft:electric_spark")));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 2.0, at.z);
				KitCore.puffAt(level, KitCore.Look.of("minecraft:electric_spark").spread(1.2, 1.2, 1.2)
					.speed(0.1).count(26), c);
				KitCore.sound(level, "minecraft:block.bell.resonate", c, 5.0f, 0.6f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : pillars) p.removeAt(level);
				pillars.clear();
				if (bell != null) {
					bell.removeAt(level);
					bell = null;
				}
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude copperGolemPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			final List<KitCore.Prop> hands = new ArrayList<>();
			KitCore.Playing sound;

			Vec3 handAt(int i, int t) {
				double speed = i == 0 ? 0.12 : 0.04;
				double len = i == 0 ? 3.2 : 2.2;
				double a = i * 1.2 + t * speed;
				return new Vec3(root.x + Math.cos(a) * len * 0.6, root.y + 1.6,
					root.z + Math.sin(a) * len * 0.6);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.bell.resonate", 0.5f, 4.5f),
						KitCore.roll(2, "block.copper_bulb.turn_on", 0.6f, 3.5f, 4, 7, 0.05f),
						KitCore.hit(30, "block.bell.use", 0.55f, 4.5f)));
					for (int i = 0; i < 2; i++) {
						String body = i == 0 ? "minecraft:cut_copper" : "minecraft:copper_grate";
						KitCore.Prop p = KitCore.spawnBlockAt(level, body, new Vec3(at.x, at.y + 1.6, at.z), 0f, 0f,
							KitCore.Pose.blockCentred(0.25f, 0.12f, 1.6f), KitCore.Style.glowing(COPPER_GOLEM).glide(5));
						if (p != null) hands.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.6, at.z), 4.8, 4.0, 62, 4, true,
						KitCore.Look.of("minecraft:electric_spark")));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					for (int i = 0; i < hands.size(); i++) {
						double speed = i == 0 ? 0.12 : 0.04;
						double a = i * 1.2 + t * speed;
						hands.get(i).glideAt(level, handAt(i, t), (float) Math.toDegrees(a) + 90.0f, 0f, true);
					}
					if (t % 8 == 0) {
						double k = Math.max(0.0, Math.min(1.0, t / 70.0));
						for (int s = 0; s < 12; s++) {
							double a = s / 12.0 * KitCore.TAU;
							double r = 3.0 - k * 0.8;
							KitCore.puffAt(level, KitCore.Look.of("minecraft:electric_spark")
								.spread(0.05, 0.05, 0.05).count(1),
								new Vec3(at.x + Math.cos(a) * r, at.y + 0.4, at.z + Math.sin(a) * r));
						}
						KitCore.puffAt(level, KitCore.Look.dust(COPPER_GOLD, 1.3f).spread(0.6, 0.5, 0.6)
							.speed(0.05).count(5), new Vec3(at.x, at.y + 1.6, at.z));
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.bell.use", 0.5f, 5.0f),
						KitCore.hit(0, "entity.lightning_bolt.thunder", 0.8f, 4.0f),
						KitCore.roll(2, "block.copper_bulb.turn_on", 0.6f, 4.5f, 4, 2, 0.07f)));
					Vec3 core = new Vec3(at.x, at.y + 1.6, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:electric_spark").spread(1.4, 1.3, 1.4)
						.speed(0.15).count(36), core);
					KitCore.puffAt(level, KitCore.Look.dust(COPPER_GOLD, 1.7f).spread(1.4, 1.3, 1.4).count(32), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.of("minecraft:electric_spark")));
					KitCore.sound(level, "minecraft:block.bell.resonate", core, 5.0f, 0.6f);
				}
				if (sound != null) {
					if (!sound.tick(level, new Vec3(root.x, root.y + 1.4, root.z))) sound = null;
				}
			}

			@Override
			void clean(ServerLevel level) {
				for (KitCore.Prop p : hands) p.removeAt(level);
				hands.clear();
			}
		};
	}

	// ---- CREEPER ----
	static final int CREEPER_GREEN = 0x5FCB3A;
	static final int CREEPER_FLASH = 0xFFFFFF;
	static final int CREEPER_RISE_GREEN = 0x5BD85B;

	static KitRite creeperRite() {
		return new Show(120, Vec3.ZERO) {
			final List<KitCore.Prop> tnt = new ArrayList<>();

			@Override
			String id() {
				return "creeper_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "entity.tnt.primed", 0.5f, 3.0f),
					KitCore.roll(0, "block.fire.ambient", 0.6f, 2.5f, 14, 6, 0.05f),
					KitCore.roll(40, "entity.creeper.primed", 0.5f, 3.0f, 4, 16, 0.12f),
					KitCore.hit(60, "item.goat_horn.sound.0", 0.6f, 3.5f),
					KitCore.roll(90, "entity.tnt.primed", 0.8f, 3.0f, 6, 4, 0.1f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				double lap = KitCore.easeIn(Math.min(1.0, t / 120.0)) * 5.0 * KitCore.TAU;
				Vec3 spark = new Vec3(at.x + 2.2 * Math.cos(lap), at.y + 0.15, at.z + 2.2 * Math.sin(lap));
				KitCore.puffAt(level, KitCore.Look.of("minecraft:flame").spread(0.05, 0.05, 0.05).count(3), spark);
				KitCore.puffAt(level, KitCore.Look.of("minecraft:smoke").spread(0.1, 0.1, 0.1).speed(0.02).count(2), spark);
				KitCore.puffAt(level, KitCore.Look.of("minecraft:electric_spark").spread(0.1, 0.1, 0.1).count(1), spark);
				if (t == 30 || t == 60) {
					double r = t == 30 ? 4.0 : 6.0;
					for (Vec3 p : KitCore.ring(at, r, 6, t)) {
						KitCore.Prop prop = KitCore.spawnBlockAt(level, "minecraft:tnt", KitCore.up(p, -0.9), 0f, 0f,
							KitCore.Pose.block(0.9f, 0.9f, 0.9f), KitCore.Style.lit().glide(10));
						if (prop != null) tnt.add(prop);
					}
				}
				if (t == 32 || t == 62) {
					for (KitCore.Prop p : tnt) {
						Vec3 now = p.positionAt(level);
						if (now != null && now.y < at.y - 0.5) p.glideAt(level, KitCore.up(now, 1.0));
					}
				}
				if (t > 80 && t % Math.max(2, 8 - (t - 80) / 8) == 0) {
					for (KitCore.Prop p : tnt) {
						Vec3 now = p.positionAt(level);
						if (now != null) {
							KitCore.puffAt(level, KitCore.Look.dust(CREEPER_FLASH, 2.2f).spread(0.3, 0.3, 0.3).count(4),
								KitCore.up(now, 0.5));
						}
					}
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", CREEPER_FLASH), KitCore.up(at, 1.0));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				for (KitCore.Prop p : new ArrayList<>(tnt)) {
					Vec3 from = p.positionAt(level);
					if (from != null) {
						KitCore.blastAt(level, null, KitCore.up(from, 0.5), new KitCore.Blast(3.0f, "minecraft:explosion",
							"minecraft:entity.generic.explode", new Object[] {"minecraft:large_smoke", 3},
							new Object[] {"minecraft:smoke", 2}, new Object[] {"minecraft:flame", 1}));
					}
					p.removeAt(level);
				}
				tnt.clear();
				KitCore.lightningVisual(level, at);
				KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", CREEPER_FLASH), KitCore.up(at, 1.0));
				KitCore.blastAt(level, null, KitCore.up(at, 1.0), new KitCore.Blast(6.0f, "minecraft:explosion_emitter",
					"minecraft:entity.generic.explode", new Object[] {"minecraft:large_smoke", 3},
					new Object[] {"minecraft:smoke", 2}, new Object[] {"minecraft:flame", 1}));
				KitCore.stageAt(level, KitCore.scoreEffect(at, KitCore.score(
					KitCore.hit(0, "entity.generic.explode", 0.5f, 6.0f),
					KitCore.hit(0, "entity.lightning_bolt.thunder", 0.6f, 5.0f),
					KitCore.hit(2, "item.goat_horn.sound.0", 0.5f, 5.0f),
					KitCore.roll(6, "entity.creeper.hurt", 0.5f, 3.0f, 2, 8, 0.0f))));
				KitCore.stageAt(level, new KitCore.Shockwave(at, 13.0, 16,
					KitCore.Look.of("minecraft:large_smoke").speed(0.03))
					.trail(KitCore.Look.of("minecraft:flame")));
				KitCore.stageAt(level, new KitCore.Column(at, 16.0, 1.4, 8, 30,
					KitCore.Look.of("minecraft:large_smoke").spread(0.4, 0.6, 0.4).speed(0.03)));
				KitCore.Debris.burstAt(level, "minecraft:mossy_cobblestone", at, 10, 0.8, 0.5f, new Rng(117));
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : tnt) p.removeAt(level);
				tnt.clear();
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude creeperPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			final List<KitCore.Prop> tnt = new ArrayList<>();
			KitCore.Prop lighter;
			KitCore.Playing sound;

			Vec3 tntAt(int i, int t) {
				double a = i / 6.0 * KitCore.TAU + t * 0.03;
				double k = Math.max(0.0, Math.min(1.0, t / 70.0));
				double r = 4.4 - k * 3.6;
				return new Vec3(root.x + Math.cos(a) * r, root.y + 0.5, root.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.creeper.primed", 0.7f, 4.5f),
						KitCore.roll(2, "block.tnt.primed", 0.6f, 3.5f, 3, 12, 0.05f),
						KitCore.hit(40, "entity.creeper.primed", 0.5f, 5.0f)));
					lighter = KitCore.spawnItemAt(level, "minecraft:flint_and_steel",
						new Vec3(at.x, at.y + 5.5, at.z), 0f, 0f, KitCore.Pose.sized(1.6f),
						KitCore.Style.glowing(CREEPER_RISE_GREEN).glide(12));
					if (lighter != null) lighter.glideAt(level, new Vec3(at.x, at.y + 2.6, at.z));
					for (int i = 0; i < 6; i++) {
						double a = i / 6.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 4.4, at.y + 0.5, at.z + Math.sin(a) * 4.4);
						KitCore.Prop block = KitCore.spawnBlockAt(level, "minecraft:tnt", spot, 0f, 0f,
							KitCore.Pose.blockCentred(0.45f, 0.45f, 0.45f),
							KitCore.Style.glowing(CREEPER_RISE_GREEN).glide(4));
						if (block != null) tnt.add(block);
					}
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.max(0.0, Math.min(1.0, t / 70.0));
					for (int i = 0; i < tnt.size(); i++) {
						tnt.get(i).glideAt(level, tntAt(i, t), t * 20.0f + i * 30.0f, 0f, true);
					}
					if (t % 4 == 0) {
						List<Vec3> ring = KitCore.ring(new Vec3(at.x, at.y + 0.15, at.z),
							Math.max(0.6, 4.2 * (1.0 - k)), 24, 0.0);
						KitCore.drawAt(level, KitCore.Look.fade(CREEPER_RISE_GREEN, CREEPER_FLASH, 1.3f), ring);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.of("minecraft:smoke").spread(0.4, 0.4, 0.4)
							.speed(0.04).count(3), new Vec3(at.x, at.y + 2.6, at.z));
						KitCore.sound(level, "minecraft:entity.creeper.primed", new Vec3(at.x, at.y + 1.2, at.z),
							3.5f, (float) (0.6 + k * 0.6));
					}
					if (t % 10 == 0 && lighter != null) {
						lighter.poseDirect(level, KitCore.Pose.sized(1.6f + ((t / 10) % 2) * 0.15f), 5);
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.generic.explode", 0.45f, 5.0f),
						KitCore.hit(0, "entity.creeper.primed", 0.6f, 5.0f),
						KitCore.roll(2, "entity.generic.explode", 0.5f, 4.0f, 3, 3, 0.08f)));
					Vec3 core = new Vec3(at.x, at.y + 1.2, at.z);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", CREEPER_FLASH)
						.spread(0.3, 0.3, 0.3).count(3), core);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:explosion_emitter")
						.spread(0.8, 0.6, 0.8).count(3), core);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:large_smoke")
						.spread(1.6, 1.4, 1.6).speed(0.14).count(34), core);
					KitCore.puffAt(level, KitCore.Look.dust(CREEPER_RISE_GREEN, 1.5f)
						.spread(1.4, 1.2, 1.4).count(26), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 20,
						KitCore.Look.of("minecraft:large_smoke")));
				}
				if (sound != null) {
					if (!sound.tick(level, new Vec3(root.x, root.y + 1.2, root.z))) sound = null;
				}
			}

			@Override
			void clean(ServerLevel level) {
				for (KitCore.Prop p : tnt) p.removeAt(level);
				tnt.clear();
				if (lighter != null) {
					lighter.removeAt(level);
					lighter = null;
				}
			}
		};
	}

	// ---- ENDERMAN ----
	static final int SEER_VIOLET = 0x9A5CFF;
	static final int SEER_PINK = 0xFF9CC8;

	static KitRite endermanRite() {
		return new Show(100, Vec3.ZERO) {
			final List<KitCore.Prop> posts = new ArrayList<>();
			final List<KitCore.Prop> eyes = new ArrayList<>();

			@Override
			String id() {
				return "enderman_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "entity.enderman.ambient", 0.55f, 4.5f),
					KitCore.roll(2, "block.obsidian.place", 0.55f, 3.5f, 4, 8, 0.05f),
					KitCore.hit(20, "entity.enderman.stare", 0.5f, 4.0f));
			}

			Vec3 eyeAt(int i, int t) {
				double a = i / 6.0 * KitCore.TAU + t * 0.11;
				double k = Math.max(0.0, Math.min(1.0, (t - 18) / 62.0));
				double r = 4.2 - k * 3.4;
				return new Vec3(base.x + Math.cos(a) * r, base.y + 2.6 - k * 0.4, base.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU + 0.4;
						Vec3 foot = new Vec3(at.x + Math.cos(a) * 3.1, at.y - 1.8, at.z + Math.sin(a) * 3.1);
						KitCore.Prop post = KitCore.spawnBlockAt(level, "minecraft:obsidian", foot, 0f, 0f,
							KitCore.Pose.block(0.6f, 2.8f, 0.6f), KitCore.Style.glowing(SEER_VIOLET).glide(10));
						if (post != null) {
							post.glideAt(level, new Vec3(foot.x, at.y + 1.4, foot.z));
							posts.add(post);
						}
					}
				}
				if (t == 18) {
					for (int i = 0; i < 6; i++) {
						double a = i / 6.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 4.2, at.y + 2.6, at.z + Math.sin(a) * 4.2);
						KitCore.Prop eye = KitCore.spawnItemAt(level, "minecraft:ender_eye", spot, 0f, 0f,
							KitCore.Pose.sized(0.75f), KitCore.Style.glowing(SEER_VIOLET).glide(5));
						if (eye != null) eyes.add(eye);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.4, at.z), 5.0, 4.5, 64, 5, true,
						KitCore.Look.tinted("minecraft:portal", SEER_VIOLET)));
				}
				if (t >= 20 && t % 2 == 0 && t < 82) {
					for (int i = 0; i < eyes.size(); i++) {
						eyes.get(i).glideAt(level, eyeAt(i, t), t * 26.0f + i * 52.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.tinted("minecraft:reverse_portal", SEER_VIOLET)
							.spread(0.6, 0.5, 0.6).speed(0.05).count(5), new Vec3(at.x, at.y + 2.4, at.z));
					}
				}
				if (t == 80) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "entity.enderman.teleport", 0.5f, 4.0f, 3, 10, 0.05f),
						KitCore.hit(14, "entity.enderman.scream", 0.5f, 5.0f)));
					Vec3 core = new Vec3(at.x, at.y + 2.4, at.z);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", SEER_PINK)
						.spread(0.3, 0.3, 0.3).count(3), core);
					KitCore.puffAt(level, KitCore.Look.dust(SEER_PINK, 1.7f).spread(1.3, 1.3, 1.3).count(30), core);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:portal", SEER_VIOLET)
						.spread(1.2, 1.2, 1.2).speed(0.12).count(26), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.dust(SEER_VIOLET, 1.4f)));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 2.2, at.z);
				KitCore.puffAt(level, KitCore.Look.dust(SEER_VIOLET, 1.6f).spread(1.0, 1.2, 1.0).speed(0.1).count(24), c);
				KitCore.sound(level, "minecraft:entity.enderman.ambient", c, 5.0f, 0.85f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : posts) p.removeAt(level);
				posts.clear();
				for (KitCore.Prop p : eyes) p.removeAt(level);
				eyes.clear();
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude endermanPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			KitCore.Prop eye;
			final List<KitCore.Prop> shards = new ArrayList<>();
			KitCore.Playing sound;

			Vec3 shardAt(int i, int t) {
				double a = i / 4.0 * KitCore.TAU - t * 0.12;
				double k = Math.max(0.0, Math.min(1.0, t / 70.0));
				double r = 4.0 - k * 2.8;
				return new Vec3(root.x + Math.cos(a) * r, root.y + 2.6 + (i % 2) * 0.6,
					root.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.enderman.stare", 0.5f, 4.5f),
						KitCore.roll(2, "entity.enderman.teleport", 0.5f, 4.0f, 4, 7, 0.05f),
						KitCore.hit(30, "entity.enderman.scream", 0.5f, 5.0f)));
					eye = KitCore.spawnItemAt(level, "minecraft:ender_eye", new Vec3(at.x, at.y + 6.0, at.z), 0f, 0f,
						KitCore.Pose.sized(2.0f), KitCore.Style.glowing(SEER_VIOLET).glide(14));
					if (eye != null) eye.glideAt(level, new Vec3(at.x, at.y + 2.8, at.z));
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 4.0, at.y + 2.6, at.z + Math.sin(a) * 4.0);
						KitCore.Prop shard = KitCore.spawnBlockAt(level, "minecraft:obsidian", spot, 0f, 0f,
							KitCore.Pose.blockCentred(0.28f, 0.28f, 0.28f),
							KitCore.Style.glowing(SEER_VIOLET).glide(5));
						if (shard != null) shards.add(shard);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.6, at.z), 5.0, 4.5, 62, 5, true,
						KitCore.Look.tinted("minecraft:portal", SEER_VIOLET)));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.max(0.0, Math.min(1.0, t / 70.0));
					for (int i = 0; i < shards.size(); i++) {
						shards.get(i).glideAt(level, shardAt(i, t), t * 30.0f + i * 55.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.tinted("minecraft:reverse_portal", SEER_VIOLET)
							.spread(0.5, 0.5, 0.5).speed(0.04).count(4), new Vec3(at.x, at.y + 2.8, at.z));
					}
					if (t % 10 == 0 && eye != null) {
						eye.poseDirect(level, KitCore.Pose.sized((float) (2.0 + k * 0.5)), 6);
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.enderman.scream", 0.5f, 5.0f),
						KitCore.hit(0, "entity.enderman.teleport", 0.5f, 5.0f),
						KitCore.roll(2, "block.amethyst_block.chime", 0.6f, 4.5f, 4, 2, 0.08f)));
					Vec3 core = new Vec3(at.x, at.y + 2.8, at.z);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", SEER_PINK)
						.spread(0.3, 0.3, 0.3).count(4), core);
					KitCore.puffAt(level, KitCore.Look.dust(SEER_PINK, 1.7f).spread(1.4, 1.5, 1.4).count(34), core);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:portal", SEER_VIOLET)
						.spread(1.2, 1.3, 1.2).speed(0.12).count(26), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.dust(SEER_PINK, 1.4f)));
					KitCore.sound(level, "minecraft:entity.enderman.scream", core, 5.0f, 0.85f);
				}
				if (sound != null) {
					if (!sound.tick(level, new Vec3(root.x, root.y + 2.4, root.z))) sound = null;
				}
			}

			@Override
			void clean(ServerLevel level) {
				if (eye != null) {
					eye.removeAt(level);
					eye = null;
				}
				for (KitCore.Prop p : shards) p.removeAt(level);
				shards.clear();
			}
		};
	}

	// ---- MAGMA CUBE ----
	static final int MAGMA_AMBER = 0xFFA020;
	static final int MAGMA_HOT = 0xFF5A1A;
	static final int MAGMA_PALE = 0xFFE8B0;

	static KitRite magmaCubeRite() {
		return new Show(102, Vec3.ZERO) {
			final List<KitCore.Prop> posts = new ArrayList<>();
			final List<KitCore.Prop> globs = new ArrayList<>();
			KitCore.Prop core;

			@Override
			String id() {
				return "magma_cube_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "entity.magma_cube.squish", 0.5f, 4.5f),
					KitCore.roll(2, "block.basalt.place", 0.6f, 3.5f, 4, 7, 0.05f),
					KitCore.hit(18, "block.lava.pop", 0.6f, 4.0f));
			}

			Vec3 globAt(int i, int t) {
				double a = i / 5.0 * KitCore.TAU + t * 0.14;
				double k = Math.max(0.0, Math.min(1.0, (t - 18) / 60.0));
				double r = 4.4 - k * 3.4;
				return new Vec3(base.x + Math.cos(a) * r, base.y + 3.4 - k * 1.6, base.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU + 0.4;
						Vec3 foot = new Vec3(at.x + Math.cos(a) * 3.0, at.y - 1.4, at.z + Math.sin(a) * 3.0);
						KitCore.Prop post = KitCore.spawnBlockAt(level, "minecraft:basalt", foot, 0f, 0f,
							KitCore.Pose.block(0.5f, 2.2f, 0.5f), KitCore.Style.glowing(MAGMA_AMBER).glide(8));
						if (post != null) {
							post.glideAt(level, new Vec3(foot.x, at.y + 1.1, foot.z));
							posts.add(post);
						}
					}
				}
				if (t == 18) {
					for (int i = 0; i < 5; i++) {
						double a = i / 5.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 4.4, at.y + 3.4, at.z + Math.sin(a) * 4.4);
						KitCore.Prop glob = KitCore.spawnItemAt(level, "minecraft:magma_cream", spot, 0f, 0f,
							KitCore.Pose.sized(0.85f), KitCore.Style.glowing(MAGMA_AMBER).glide(5));
						if (glob != null) globs.add(glob);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.8, at.z), 5.0, 4.0, 64, 5, true,
						KitCore.Look.of("minecraft:lava")));
				}
				if (t == 34) {
					core = KitCore.spawnBlockAt(level, "minecraft:magma_block", new Vec3(at.x, at.y - 1.4, at.z), 0f, 0f,
						KitCore.Pose.blockCentred(0.85f, 0.85f, 0.85f), KitCore.Style.glowing(MAGMA_HOT).glide(14));
					if (core != null) core.glideAt(level, new Vec3(at.x, at.y + 1.8, at.z));
				}
				if (t >= 18 && t % 2 == 0 && t < 84) {
					for (int i = 0; i < globs.size(); i++) {
						globs.get(i).glideAt(level, globAt(i, t), t * 28.0f + i * 52.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.of("minecraft:lava").spread(0.6, 0.4, 0.6).speed(0.05).count(5),
							new Vec3(at.x, at.y + 1.8, at.z));
					}
					if (t % 12 == 0 && core != null) {
						double grow = 0.85 + Math.max(0.0, Math.min(1.0, (t - 34) / 50.0)) * 0.4
							+ ((t / 12) % 2) * 0.08;
						core.poseDirect(level, KitCore.Pose.blockCentred((float) grow, (float) grow, (float) grow), 6);
					}
				}
				if (t == 84) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "block.lava.pop", 0.6f, 4.0f, 5, 5, 0.06f),
						KitCore.hit(14, "entity.magma_cube.jump", 0.5f, 4.5f),
						KitCore.hit(28, "block.lava.extinguish", 0.6f, 4.0f)));
					Vec3 c = new Vec3(at.x, at.y + 1.8, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:lava").spread(1.4, 1.2, 1.4).speed(0.14).count(34), c);
					KitCore.puffAt(level, KitCore.Look.dust(MAGMA_PALE, 1.6f).spread(1.2, 1.2, 1.2).count(26), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.of("minecraft:flame")));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 1.6, at.z);
				KitCore.puffAt(level, KitCore.Look.of("minecraft:flame").spread(1.0, 1.2, 1.0).speed(0.1).count(24), c);
				KitCore.sound(level, "minecraft:entity.magma_cube.squish", c, 5.0f, 0.5f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : posts) p.removeAt(level);
				posts.clear();
				for (KitCore.Prop p : globs) p.removeAt(level);
				globs.clear();
				if (core != null) {
					core.removeAt(level);
					core = null;
				}
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude magmaCubePrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			KitCore.Prop core;
			final List<KitCore.Prop> plates = new ArrayList<>();
			KitCore.Playing sound;

			Vec3 plateAt(int i, int t) {
				double a = i / 3.0 * KitCore.TAU + t * 0.11;
				double k = Math.max(0.0, Math.min(1.0, t / 70.0));
				double r = 3.4 - k * 2.0;
				return new Vec3(root.x + Math.cos(a) * r, root.y + 1.6 + k * 1.0, root.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.magma_cube.squish", 0.5f, 4.5f),
						KitCore.roll(2, "block.lava.pop", 0.6f, 4.0f, 4, 7, 0.05f),
						KitCore.hit(30, "item.goat_horn.sound.2", 0.55f, 4.5f)));
					core = KitCore.spawnBlockAt(level, "minecraft:magma_block", new Vec3(at.x, at.y - 1.8, at.z), 0f, 0f,
						KitCore.Pose.blockCentred(0.9f, 0.9f, 0.9f), KitCore.Style.glowing(MAGMA_HOT).glide(12));
					if (core != null) core.glideAt(level, new Vec3(at.x, at.y + 1.6, at.z));
					for (int i = 0; i < 3; i++) {
						double a = i / 3.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 3.4, at.y + 1.6, at.z + Math.sin(a) * 3.4);
						KitCore.Prop plate = KitCore.spawnBlockAt(level, "minecraft:basalt", spot, 0f, 0f,
							KitCore.Pose.blockCentred(0.35f, 0.7f, 0.35f),
							KitCore.Style.glowing(MAGMA_AMBER).glide(5));
						if (plate != null) plates.add(plate);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.8, at.z), 5.0, 4.0, 62, 5, true,
						KitCore.Look.of("minecraft:lava")));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.max(0.0, Math.min(1.0, t / 70.0));
					for (int i = 0; i < plates.size(); i++) {
						plates.get(i).glideAt(level, plateAt(i, t), t * 28.0f + i * 55.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.of("minecraft:lava").spread(0.6, 0.5, 0.6).speed(0.05).count(5),
							new Vec3(at.x, at.y + 1.6, at.z));
						KitCore.puffAt(level, KitCore.Look.dust(MAGMA_AMBER, 1.3f).spread(0.6, 0.5, 0.6).speed(0.04).count(5),
							new Vec3(at.x, at.y + 1.6, at.z));
					}
					if (t % 10 == 0 && core != null) {
						double grow = 0.9 + k * 0.4 + ((t / 10) % 2) * 0.08;
						core.poseDirect(level, KitCore.Pose.blockCentred((float) grow, (float) grow, (float) grow), 6);
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.lava.extinguish", 0.6f, 5.0f),
						KitCore.hit(0, "entity.magma_cube.squish", 0.5f, 5.0f),
						KitCore.roll(2, "block.lava.pop", 0.6f, 4.5f, 4, 2, 0.08f)));
					Vec3 c = new Vec3(at.x, at.y + 1.8, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:lava").spread(1.4, 1.2, 1.4).speed(0.15).count(34), c);
					KitCore.puffAt(level, KitCore.Look.dust(MAGMA_PALE, 1.6f).spread(1.3, 1.2, 1.3).count(28), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.of("minecraft:flame")));
					KitCore.sound(level, "minecraft:entity.magma_cube.squish", c, 5.0f, 0.5f);
				}
				if (sound != null) {
					if (!sound.tick(level, new Vec3(root.x, root.y + 1.6, root.z))) sound = null;
				}
			}

			@Override
			void clean(ServerLevel level) {
				if (core != null) {
					core.removeAt(level);
					core = null;
				}
				for (KitCore.Prop p : plates) p.removeAt(level);
				plates.clear();
			}
		};
	}

	// ---- ENDERMITE ----
	static final int MITE_TEAL = 0x3FE0C0;
	static final int MITE_MINT = 0xA8FFE0;

	static KitRite endermiteRite() {
		return new Show(100, Vec3.ZERO) {
			KitCore.Prop core;
			final List<KitCore.Prop> pearls = new ArrayList<>();

			@Override
			String id() {
				return "endermite_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "block.glass.break", 0.8f, 3.0f),
					KitCore.hit(0, "entity.enderman.teleport", 0.75f, 3.5f),
					KitCore.roll(4, "block.portal.ambient", 0.6f, 2.8f, 4, 6, 0.06f),
					KitCore.hit(14, "entity.endermite.ambient", 0.55f, 3.5f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				Vec3 center = at.add(0, 1.2, 0);
				if (t == 0) {
					core = KitCore.spawnItemAt(level, "minecraft:ender_pearl", KitCore.up(at, 0.5), 0f, 0f,
						KitCore.Pose.sized(0.3f), KitCore.Style.glowing(0x2FE0B8).glide(3));
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + 2.8 * Math.cos(a), at.y + 0.4, at.z + 2.8 * Math.sin(a));
						KitCore.Prop prop = KitCore.spawnItemAt(level, "minecraft:ender_pearl", spot, 0f, 0f,
							KitCore.Pose.sized(0.5f), KitCore.Style.glowing(0xEAFFF8).glide(2));
						if (prop != null) pearls.add(prop);
					}
					KitCore.stageAt(level, new KitCore.Column(at, 4.0, 0.5, 18, 30,
						KitCore.Look.of("minecraft:reverse_portal").spread(0.15, 0.3, 0.15)));
				}
				if (t == 2 && core != null) {
					core.poseDirect(level, KitCore.Pose.sized(1.3f).turned(KitCore.quat(0f, 1f, 0f, 0.8f)), 36);
				}
				if (t == 40) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "block.respawn_anchor.charge", 0.55f, 3.0f, 5, 7, 0.08f),
						KitCore.roll(10, "entity.enderman.teleport", 0.8f, 2.5f, 3, 10, 0.08f)));
					KitCore.stageAt(level, new KitCore.Vortex(at, 5.5, 3.5, 46, 6, true,
						KitCore.Look.dust(0x2FE0B8, 1.4f)));
					KitCore.stageAt(level, new KitCore.Rain(KitCore.up(at, 0.4), 4.0, 6.0, 3, 70,
						KitCore.Look.of("minecraft:portal").count(1)));
				}
				double p = Math.min(1.0, t / 84.0);
				double eased = KitCore.ease(p);
				if (core != null) core.glideAt(level, KitCore.up(at, 0.5 + 1.6 * eased));
				int n = Math.max(1, pearls.size());
				for (int i = 0; i < pearls.size(); i++) {
					double a = i / (double) n * KitCore.TAU + t * 0.08;
					double r = 2.8 * (1.0 - 0.8 * eased);
					pearls.get(i).glideAt(level, new Vec3(at.x + r * Math.cos(a), at.y + 0.4 + 1.0 * eased,
						at.z + r * Math.sin(a)), t * 30.0f + i * 90.0f, 0f, true);
				}
				if (t % 3 == 0 && t < 90) {
					List<Vec3> ring = KitCore.ring(KitCore.up(at, 0.12), 3.6 * (1.0 - 0.72 * eased) + 0.4, 16, t * 0.18);
					KitCore.drawAt(level, KitCore.Look.dust(0x2FE0B8, 1.4f), ring);
					List<Vec3> inner = KitCore.ring(center, 1.6 * (1.0 - 0.5 * eased), 10, -t * 0.22);
					KitCore.drawAt(level, KitCore.Look.dust(0xEAFFF8, 1.2f), inner);
				}
				if (t > 78 && t % 4 == 0) {
					KitCore.puffAt(level, KitCore.Look.dust(0xEAFFF8, 1.8f).spread(0.5, 0.5, 0.5).count(4), center);
					if (new Rng(level.getGameTime() * 31 + t * 131).unit() < 0.5) {
						KitCore.sound(level, "minecraft:entity.endermite.ambient", center, 2.0f, 0.8f);
					}
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 center = at.add(0, 1.2, 0);
				if (core != null) {
					core.removeAt(level);
					core = null;
				}
				for (KitCore.Prop p : new ArrayList<>(pearls)) {
					KitCore.stageAt(level, new KitCore.Keyframed(p, List.of(new int[] {8}),
						List.of(KitCore.Pose.sized(0.01f)), 0));
				}
				pearls.clear();
				KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", 0xEAFFF8), center);
				KitCore.blastAt(level, null, KitCore.up(at, 0.5), new KitCore.Blast(4.5f, "minecraft:explosion_emitter",
					"minecraft:entity.endermite.hurt", new Object[] {"minecraft:reverse_portal", 3},
					new Object[] {"minecraft:portal", 2}, new Object[] {"minecraft:crit", 1}));
				KitCore.stageAt(level, KitCore.scoreEffect(center, KitCore.score(
					KitCore.hit(0, "entity.enderman.teleport", 0.5f, 5.0f),
					KitCore.hit(0, "item.goat_horn.sound.5", 0.55f, 4.0f),
					KitCore.hit(0, "entity.generic.explode", 0.55f, 4.0f),
					KitCore.roll(4, "entity.endermite.ambient", 0.6f, 3.0f, 3, 5, -0.05f))));
				KitCore.stageAt(level, new KitCore.Column(at, 9.0, 0.6, 6, 14,
					KitCore.Look.of("minecraft:reverse_portal").spread(0.2, 0.4, 0.2)));
				KitCore.stageAt(level, new KitCore.Shockwave(at, 7.5, 16, KitCore.Look.dust(0x2FE0B8, 1.7f))
					.trail(KitCore.Look.of("minecraft:portal")));
			}

			@Override
			public void cleanUp(ServerLevel level) {
				if (core != null) {
					core.removeAt(level);
					core = null;
				}
				for (KitCore.Prop p : pearls) p.removeAt(level);
				pearls.clear();
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude endermitePrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			final List<KitCore.Prop> pearls = new ArrayList<>();
			final List<KitCore.Prop> eyes = new ArrayList<>();
			KitCore.Playing sound;

			Vec3 pearlAt(int i, int t) {
				double a = i / 6.0 * KitCore.TAU - t * 0.12;
				double k = Math.max(0.0, Math.min(1.0, t / 70.0));
				double r = 4.4 - k * 3.6;
				return new Vec3(root.x + Math.cos(a) * r, root.y + 1.4 + k * 1.2, root.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.endermite.ambient", 0.7f, 4.5f),
						KitCore.roll(2, "block.end_portal_frame.fill", 0.5f, 3.5f, 3, 8, 0.05f),
						KitCore.hit(28, "entity.enderman.teleport", 0.5f, 4.5f)));
					for (int i = 0; i < 6; i++) {
						double a = i / 6.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 4.4, at.y + 1.4, at.z + Math.sin(a) * 4.4);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:ender_pearl", spot, 0f, 0f,
							KitCore.Pose.sized(0.8f), KitCore.Style.glowing(MITE_TEAL).glide(5));
						if (p != null) pearls.add(p);
					}
					for (int i = 0; i < 2; i++) {
						double side = i == 0 ? -0.7 : 0.7;
						KitCore.Prop e = KitCore.spawnItemAt(level, "minecraft:ender_eye",
							new Vec3(at.x + side, at.y + 3.0, at.z), 0f, 0f, KitCore.Pose.sized(1.1f),
							KitCore.Style.glowing(MITE_MINT).glide(5));
						if (e != null) eyes.add(e);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.0, at.z), 5.0, 4.5, 62, 4, true,
						KitCore.Look.of("minecraft:portal")));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.max(0.0, Math.min(1.0, t / 70.0));
					for (int i = 0; i < pearls.size(); i++) {
						pearls.get(i).glideAt(level, pearlAt(i, t), t * 30.0f + i * 55.0f, 0f, true);
					}
					double offset = 0.7 + k * 2.4;
					for (int i = 0; i < eyes.size(); i++) {
						double side = i == 0 ? -1.0 : 1.0;
						eyes.get(i).glideAt(level, new Vec3(at.x + side * offset, at.y + 3.0 + k * 0.8, at.z));
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.of("minecraft:reverse_portal")
							.spread(0.6, 0.6, 0.6).speed(0.05).count(6), new Vec3(at.x, at.y + 2.0, at.z));
						KitCore.puffAt(level, KitCore.Look.dust(MITE_TEAL, 1.3f).spread(0.6, 0.4, 0.6).speed(0.04).count(5),
							new Vec3(at.x, at.y + 2.0, at.z));
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.amethyst_block.resonate", 0.55f, 5.0f),
						KitCore.hit(0, "entity.endermite.hurt", 0.7f, 5.0f),
						KitCore.roll(2, "entity.enderman.teleport", 0.5f, 4.5f, 3, 3, 0.08f)));
					Vec3 c = new Vec3(at.x, at.y + 2.0, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:portal").spread(1.2, 1.2, 1.2).speed(0.14).count(30), c);
					KitCore.puffAt(level, KitCore.Look.dust(MITE_MINT, 1.6f).spread(1.2, 1.2, 1.2).count(26), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.dust(MITE_TEAL, 1.4f)));
					KitCore.sound(level, "minecraft:entity.endermite.ambient", c, 5.0f, 0.7f);
				}
				if (sound != null) {
					if (!sound.tick(level, new Vec3(root.x, root.y + 1.8, root.z))) sound = null;
				}
			}

			@Override
			void clean(ServerLevel level) {
				for (KitCore.Prop p : pearls) p.removeAt(level);
				pearls.clear();
				for (KitCore.Prop p : eyes) p.removeAt(level);
				eyes.clear();
			}
		};
	}

	// ---- GHAST ----
	static final int GHAST_TEAR = 0x9AD8FF;
	static final int GHAST_GHOST = 0x5C8FB8;

	static KitRite ghastRite() {
		return new Show(120, Vec3.ZERO) {
			KitCore.Prop tear;
			final List<KitCore.Prop> obelisks = new ArrayList<>();

			@Override
			String id() {
				return "ghast_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "entity.ghast.ambient", 0.5f, 4.0f),
					KitCore.roll(0, "block.respawn_anchor.charge", 0.5f, 2.8f, 6, 7, 0.06f),
					KitCore.hit(10, "item.goat_horn.sound.1", 0.5f, 3.5f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				Vec3 center = at.add(0, 2.6, 0);
				if (t == 0) {
					tear = KitCore.spawnItemAt(level, "minecraft:ghast_tear", KitCore.up(at, 0.3), 0f, 0f,
						KitCore.Pose.sized(0.3f), KitCore.Style.glowing(0xFFFFFF).glide(3));
					for (int i = 0; i < 6; i++) {
						double a = i / 6.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + 3.2 * Math.cos(a), at.y + 0.2, at.z + 3.2 * Math.sin(a));
						KitCore.Prop prop = KitCore.spawnBlockAt(level, "minecraft:crying_obsidian", spot, 0f, 0f,
							KitCore.Pose.block(0.45f, 0.45f, 0.45f), KitCore.Style.glowing(0x9AD8FF).glide(2));
						if (prop != null) obelisks.add(prop);
					}
					KitCore.stageAt(level, new KitCore.Column(at, 5.0, 0.7, 22, 36,
						KitCore.Look.of("minecraft:soul").spread(0.15, 0.3, 0.15)));
				}
				if (t == 2 && tear != null) {
					tear.poseDirect(level, KitCore.Pose.sized(1.7f).turned(KitCore.quat(0f, 1f, 0f, 0.8f)), 44);
				}
				if (t == 48) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "entity.ghast.ambient", 0.5f, 3.0f, 5, 8, 0.07f),
						KitCore.roll(12, "block.soul_sand.break", 0.55f, 2.5f, 5, 7, 0.05f)));
					KitCore.stageAt(level, new KitCore.Vortex(at, 7.0, 5.0, 58, 6, true,
						KitCore.Look.dust(GHAST_TEAR, 1.5f)));
					KitCore.stageAt(level, new KitCore.Rain(KitCore.up(at, 0.5), 6.0, 8.0, 4, 90,
						KitCore.Look.of("minecraft:soul").count(1)));
				}
				double p = Math.min(1.0, t / 100.0);
				double eased = KitCore.ease(p);
				if (tear != null) tear.glideAt(level, KitCore.up(at, 0.3 + 2.8 * eased));
				int n = Math.max(1, obelisks.size());
				for (int i = 0; i < obelisks.size(); i++) {
					double a = i / (double) n * KitCore.TAU + t * 0.05;
					double r = 3.2 - 1.2 * eased;
					obelisks.get(i).glideAt(level, new Vec3(at.x + r * Math.cos(a), at.y + 0.2 + 1.8 * eased,
						at.z + r * Math.sin(a)), t * 30.0f + i * 60.0f, 0f, true);
				}
				if (t % 3 == 0 && t < 110) {
					List<Vec3> ring = KitCore.ring(KitCore.up(at, 0.12), 4.4 * (1.0 - 0.72 * eased) + 0.5, 18, t * 0.15);
					KitCore.drawAt(level, KitCore.Look.dust(GHAST_TEAR, 1.5f), ring);
					List<Vec3> inner = KitCore.ring(center, 2.0 * (1.0 - 0.5 * eased), 12, -t * 0.2);
					KitCore.drawAt(level, KitCore.Look.dust(0xFFFFFF, 1.3f), inner);
				}
				if (t > 94 && t % 4 == 0) {
					KitCore.puffAt(level, KitCore.Look.dust(0xFFFFFF, 2.0f).spread(0.7, 0.7, 0.7).count(5), center);
					if (new Rng(level.getGameTime() * 31 + t * 131).unit() < 0.5) {
						KitCore.sound(level, "minecraft:block.respawn_anchor.charge", center, 2.0f, 0.8f);
					}
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 center = at.add(0, 2.6, 0);
				if (tear != null) {
					tear.removeAt(level);
					tear = null;
				}
				for (KitCore.Prop p : new ArrayList<>(obelisks)) {
					KitCore.stageAt(level, new KitCore.Keyframed(p, List.of(new int[] {10}),
						List.of(KitCore.Pose.block(0.01f, 0.01f, 0.01f)), 0));
				}
				obelisks.clear();
				KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", 0xFFFFFF), center);
				KitCore.blastAt(level, null, KitCore.up(at, 0.8), new KitCore.Blast(6.0f, "minecraft:explosion_emitter",
					"minecraft:entity.ghast.shoot", new Object[] {"minecraft:soul", 3},
					new Object[] {"minecraft:soul_fire_flame", 2}, new Object[] {"minecraft:large_smoke", 1}));
				KitCore.stageAt(level, KitCore.scoreEffect(center, KitCore.score(
					KitCore.hit(0, "entity.ghast.scream", 0.45f, 5.0f),
					KitCore.hit(0, "item.goat_horn.sound.7", 0.5f, 4.5f),
					KitCore.hit(0, "entity.generic.explode", 0.5f, 4.5f),
					KitCore.roll(4, "entity.ghast.ambient", 0.55f, 3.0f, 3, 7, -0.05f))));
				KitCore.stageAt(level, new KitCore.Column(at, 13.0, 0.8, 6, 16,
					KitCore.Look.of("minecraft:soul").spread(0.3, 0.5, 0.3)));
				KitCore.stageAt(level, new KitCore.Shockwave(at, 10.0, 18, KitCore.Look.dust(GHAST_TEAR, 1.8f))
					.trail(KitCore.Look.of("minecraft:soul_fire_flame")));
			}

			@Override
			public void cleanUp(ServerLevel level) {
				if (tear != null) {
					tear.removeAt(level);
					tear = null;
				}
				for (KitCore.Prop p : obelisks) p.removeAt(level);
				obelisks.clear();
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude ghastPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			KitCore.Prop obsidian;
			final List<KitCore.Prop> tears = new ArrayList<>();
			KitCore.Playing sound;

			Vec3 tearAt(int i, int t) {
				double a = i / 6.0 * KitCore.TAU + t * 0.1;
				double k = Math.max(0.0, Math.min(1.0, t / 70.0));
				double r = 4.4 - k * 3.6;
				return new Vec3(root.x + Math.cos(a) * r, root.y + 4.8 - k * 2.4 + (i % 2) * 0.5,
					root.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.ghast.ambient", 0.4f, 4.5f),
						KitCore.roll(2, "entity.ghast.moan", 0.5f, 3.5f, 3, 10, 0.04f),
						KitCore.hit(34, "entity.ghast.warn", 0.5f, 4.5f)));
					obsidian = KitCore.spawnBlockAt(level, "minecraft:crying_obsidian", new Vec3(at.x, at.y - 1.6, at.z), 0f, 0f,
						KitCore.Pose.blockCentred(0.9f, 0.9f, 0.9f), KitCore.Style.glowing(0x6FD0FF).glide(12));
					if (obsidian != null) obsidian.glideAt(level, new Vec3(at.x, at.y + 2.2, at.z));
					for (int i = 0; i < 6; i++) {
						double a = i / 6.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 4.4, at.y + 4.8, at.z + Math.sin(a) * 4.4);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:ghast_tear", spot, 0f, 0f,
							KitCore.Pose.sized(0.8f), KitCore.Style.glowing(0xFFFFFF).glide(5));
						if (p != null) tears.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.2, at.z), 5.0, 4.5, 62, 6, true,
						KitCore.Look.of("minecraft:dragon_breath")));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.max(0.0, Math.min(1.0, t / 70.0));
					for (int i = 0; i < tears.size(); i++) {
						tears.get(i).glideAt(level, tearAt(i, t), t * 26.0f + i * 45.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.tinted("minecraft:portal", 0x6FD0FF)
							.spread(0.5, 0.5, 0.5).speed(0.04).count(4), new Vec3(at.x, at.y + 2.2, at.z));
					}
					if (t % 10 == 0 && obsidian != null) {
						double grow = 0.9 + k * 0.35 + ((t / 10) % 2) * 0.08;
						obsidian.poseDirect(level, KitCore.Pose.blockCentred((float) grow, (float) grow, (float) grow), 6);
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.ghast.scream", 0.5f, 5.0f),
						KitCore.hit(0, "entity.ghast.shoot", 0.5f, 5.0f),
						KitCore.roll(2, "entity.ghast.affectionate_scream", 0.5f, 4.0f, 4, 2, 0.07f)));
					Vec3 core = new Vec3(at.x, at.y + 2.4, at.z);
					KitCore.stageAt(level, new KitCore.Column(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 1.2, 22, 10,
						KitCore.Look.tinted("minecraft:flash", 0xFFFFFF)));
					KitCore.puffAt(level, KitCore.Look.of("minecraft:sonic_boom").spread(0.4, 0.4, 0.4).count(3), core);
					KitCore.puffAt(level, KitCore.Look.dust(0x6FD0FF, 1.6f).spread(1.4, 1.2, 1.4).count(30), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.dust(0xFFFFFF, 1.4f)));
					KitCore.sound(level, "minecraft:entity.ghast.scream", core, 5.0f, 0.6f);
				}
				if (sound != null) {
					if (!sound.tick(level, new Vec3(root.x, root.y + 2.2, root.z))) sound = null;
				}
			}

			@Override
			void clean(ServerLevel level) {
				if (obsidian != null) {
					obsidian.removeAt(level);
					obsidian = null;
				}
				for (KitCore.Prop p : tears) p.removeAt(level);
				tears.clear();
			}
		};
	}

	// ---- HOGLIN ----
	static final int HOG_BLOOD = 0xC04050;
	static final int HOG_PALE = 0xFFD8D0;
	static final int HOG_EMBER = 0xFF7A1A;

	static KitRite hoglinRite() {
		return new Show(100, Vec3.ZERO) {
			final List<KitCore.Prop> posts = new ArrayList<>();
			final List<KitCore.Prop> warts = new ArrayList<>();
			KitCore.Prop core;

			@Override
			String id() {
				return "hoglin_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "entity.hoglin.ambient", 0.5f, 4.5f),
					KitCore.roll(2, "block.nether_wart.place", 0.6f, 3.5f, 4, 7, 0.05f),
					KitCore.hit(20, "entity.hoglin.retreat", 0.5f, 4.0f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU + 0.4;
						Vec3 foot = new Vec3(at.x + Math.cos(a) * 3.0, at.y - 1.4, at.z + Math.sin(a) * 3.0);
						KitCore.Prop post = KitCore.spawnBlockAt(level, "minecraft:crimson_stem", foot, 0f, 0f,
							KitCore.Pose.block(0.5f, 2.6f, 0.5f), KitCore.Style.glowing(HOG_BLOOD).glide(8));
						if (post != null) {
							post.glideAt(level, new Vec3(foot.x, at.y + 1.3, foot.z));
							posts.add(post);
						}
					}
				}
				if (t == 16) {
					core = KitCore.spawnBlockAt(level, "minecraft:shroomlight", new Vec3(at.x, at.y + 7.0, at.z), 0f, 0f,
						KitCore.Pose.blockCentred(0.85f, 0.85f, 0.85f), KitCore.Style.glowing(HOG_EMBER).glide(14));
					if (core != null) core.glideAt(level, new Vec3(at.x, at.y + 2.4, at.z));
					for (int i = 0; i < 5; i++) {
						double a = i / 5.0 * KitCore.TAU;
						Vec3 foot = new Vec3(at.x + Math.cos(a) * 2.2, at.y, at.z + Math.sin(a) * 2.2);
						KitCore.Prop wart = KitCore.spawnBlockAt(level, "minecraft:nether_wart_block", foot, 0f, 0f,
							KitCore.Pose.block(0.7f, 0.7f, 0.7f), KitCore.Style.plain().glide(5));
						if (wart != null) {
							wart.glideAt(level, new Vec3(foot.x, at.y + 0.4, foot.z));
							warts.add(wart);
						}
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.0, at.z), 5.0, 4.0, 66, 5, true,
						KitCore.Look.dust(HOG_BLOOD, 1.4f)));
				}
				if (t >= 20 && t % 4 == 0 && t < 84) {
					double a = t * 0.14;
					KitCore.puffAt(level, KitCore.Look.dust(HOG_BLOOD, 1.5f).spread(0.8, 0.3, 0.8).speed(0.08).count(6),
						new Vec3(at.x + Math.cos(a) * 3.4, at.y + 0.4, at.z + Math.sin(a) * 3.4));
					KitCore.puffAt(level, KitCore.Look.of("minecraft:flame").spread(0.4, 0.3, 0.4).speed(0.04).count(2),
						new Vec3(at.x, at.y + 2.4, at.z));
					if (t % 12 == 0 && core != null) {
						double grow = 0.85 + ((t - 20) / 64.0) * 0.4;
						core.poseDirect(level, KitCore.Pose.blockCentred((float) grow, (float) grow, (float) grow), 6);
					}
				}
				if (t == 84) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "entity.hoglin.step", 0.55f, 4.0f, 6, 4, 0.05f),
						KitCore.hit(18, "entity.hoglin.attack", 0.5f, 5.0f),
						KitCore.hit(30, "item.goat_horn.sound.6", 0.5f, 4.5f)));
					Vec3 c = new Vec3(at.x, at.y + 2.4, at.z);
					KitCore.puffAt(level, KitCore.Look.dust(HOG_BLOOD, 1.7f).spread(1.5, 1.2, 1.5).speed(0.16).count(34), c);
					KitCore.puffAt(level, KitCore.Look.dust(HOG_PALE, 1.5f).spread(1.2, 1.2, 1.2).count(26), c);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:flame").spread(1.0, 1.0, 1.0).speed(0.1).count(18), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.dust(HOG_BLOOD, 1.4f)));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 1.6, at.z);
				KitCore.puffAt(level, KitCore.Look.dust(HOG_BLOOD, 1.6f).spread(1.0, 1.2, 1.0).speed(0.1).count(24), c);
				KitCore.sound(level, "minecraft:entity.hoglin.ambient", c, 5.0f, 0.55f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : posts) p.removeAt(level);
				posts.clear();
				for (KitCore.Prop p : warts) p.removeAt(level);
				warts.clear();
				if (core != null) {
					core.removeAt(level);
					core = null;
				}
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude hoglinPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			KitCore.Prop core;
			final List<KitCore.Prop> posts = new ArrayList<>();
			KitCore.Playing sound;

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.hoglin.ambient", 0.5f, 4.5f),
						KitCore.roll(0, "entity.hoglin.step", 0.55f, 4.0f, 6, 5, 0.05f),
						KitCore.hit(30, "item.goat_horn.sound.6", 0.5f, 4.5f)));
					core = KitCore.spawnBlockAt(level, "minecraft:shroomlight", new Vec3(at.x, at.y + 6.5, at.z), 0f, 0f,
						KitCore.Pose.blockCentred(0.8f, 0.8f, 0.8f), KitCore.Style.glowing(HOG_EMBER).glide(14));
					if (core != null) core.glideAt(level, new Vec3(at.x, at.y + 2.6, at.z));
					for (int i = 0; i < 2; i++) {
						double side = i == 0 ? -1.0 : 1.0;
						double x = at.x + side * 2.1;
						KitCore.Prop post = KitCore.spawnBlockAt(level, "minecraft:crimson_stem",
							new Vec3(x, at.y - 1.4, at.z), 0f, 0f, KitCore.Pose.block(0.5f, 2.8f, 0.5f),
							KitCore.Style.glowing(HOG_EMBER).glide(8));
						if (post != null) {
							post.glideAt(level, new Vec3(x, at.y + (1.4 - i * 0.3), at.z));
							posts.add(post);
						}
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.4, at.z), 5.0, 4.0, 62, 5, true,
						KitCore.Look.dust(HOG_BLOOD, 1.4f)));
				}
				if (t >= 2 && t % 4 == 0 && t < 62) {
					double k = t / 70.0;
					Vec3 spot = KitCore.ahead(new Vec3(at.x, at.y + 0.4, at.z), new double[] {0.0, 1.0}, -6.0 + k * 8.0);
					KitCore.puffAt(level, KitCore.Look.dust(HOG_BLOOD, 1.5f).spread(0.7, 0.3, 0.7).speed(0.08).count(6), spot);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:flame").spread(0.4, 0.3, 0.4).speed(0.04).count(2),
						new Vec3(at.x, at.y + 2.6, at.z));
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.hoglin.attack", 0.5f, 5.0f),
						KitCore.hit(0, "item.goat_horn.sound.6", 0.5f, 5.0f),
						KitCore.roll(2, "entity.hoglin.step", 0.55f, 4.5f, 4, 2, 0.08f)));
					Vec3 c = new Vec3(at.x, at.y + 2.0, at.z);
					KitCore.puffAt(level, KitCore.Look.dust(HOG_BLOOD, 1.7f).spread(1.5, 1.2, 1.5).speed(0.16).count(36), c);
					KitCore.puffAt(level, KitCore.Look.dust(HOG_PALE, 1.5f).spread(1.2, 1.2, 1.2).count(26), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.dust(HOG_BLOOD, 1.4f)));
					KitCore.sound(level, "minecraft:entity.hoglin.ambient", c, 5.0f, 0.55f);
				}
				if (sound != null) {
					if (!sound.tick(level, new Vec3(root.x, root.y + 1.4, root.z))) sound = null;
				}
			}

			@Override
			void clean(ServerLevel level) {
				if (core != null) {
					core.removeAt(level);
					core = null;
				}
				for (KitCore.Prop p : posts) p.removeAt(level);
				posts.clear();
			}
		};
	}

	// ---- HUSK ----
	static final int HUSK_OCHRE = 0xD8A860;
	static final int HUSK_BLEACH = 0xFFF0D0;
	static final int HUSK_SAND = 0xE0C890;

	static KitRite huskRite() {
		return new Show(100, Vec3.ZERO) {
			final List<KitCore.Prop> posts = new ArrayList<>();
			KitCore.Prop tag;

			@Override
			String id() {
				return "husk_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "entity.husk.ambient", 0.55f, 4.5f),
					KitCore.roll(2, "block.sandstone.place", 0.55f, 3.5f, 4, 7, 0.05f),
					KitCore.hit(18, "block.sand.break", 0.5f, 4.0f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU + 0.4;
						Vec3 foot = new Vec3(at.x + Math.cos(a) * 3.0, at.y - 1.4, at.z + Math.sin(a) * 3.0);
						KitCore.Prop post = KitCore.spawnBlockAt(level, "minecraft:chiseled_sandstone", foot, 0f, 0f,
							KitCore.Pose.block(0.6f, 2.4f, 0.6f), KitCore.Style.glowing(HUSK_OCHRE).glide(8));
						if (post != null) {
							post.glideAt(level, new Vec3(foot.x, at.y + 1.2, foot.z));
							posts.add(post);
						}
					}
					KitCore.stageAt(level, new KitCore.Rain(at, 5.0, 7.0, 5, 84,
						KitCore.Look.block("minecraft:sand").count(2)));
				}
				if (t == 18) {
					tag = KitCore.spawnItemAt(level, "minecraft:name_tag", new Vec3(at.x, at.y + 6.0, at.z), 0f, 0f,
						KitCore.Pose.sized(1.2f), KitCore.Style.glowing(HUSK_BLEACH).glide(12));
					if (tag != null) tag.glideAt(level, new Vec3(at.x, at.y + 2.6, at.z));
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.0, at.z), 5.0, 4.5, 64, 5, true,
						KitCore.Look.block("minecraft:sand")));
				}
				if (t >= 20 && t % 6 == 0 && t < 86) {
					double k = (t - 20) / 66.0;
					KitCore.drawAt(level, KitCore.Look.dust(HUSK_OCHRE, 1.3f),
						KitCore.ring(new Vec3(at.x, at.y + 0.15, at.z), 3.8 - k * 1.6, 22, t * 0.2));
					KitCore.puffAt(level, KitCore.Look.block("minecraft:sand").spread(0.9, 0.3, 0.9).speed(0.08).count(5),
						new Vec3(at.x, at.y + 0.3, at.z));
					if (t % 12 == 0 && tag != null) {
						tag.poseDirect(level, KitCore.Pose.sized((float) (1.2 + k * 0.4)), 6);
					}
				}
				if (t == 86) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "item.goat_horn.sound.4", 0.55f, 4.0f, 2, 10, 0.05f),
						KitCore.hit(16, "entity.husk.hurt", 0.55f, 4.5f),
						KitCore.roll(24, "block.sand.break", 0.55f, 4.0f, 3, 6, 0.06f)));
					Vec3 c = new Vec3(at.x, at.y + 2.4, at.z);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", HUSK_BLEACH)
						.spread(0.4, 0.4, 0.4).count(3), c);
					KitCore.puffAt(level, KitCore.Look.dust(HUSK_BLEACH, 1.7f).spread(1.5, 1.3, 1.5).count(34), c);
					KitCore.puffAt(level, KitCore.Look.block("minecraft:sand").spread(1.6, 0.8, 1.6).speed(0.14).count(30),
						new Vec3(at.x, at.y + 0.4, at.z));
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.dust(HUSK_SAND, 1.4f)));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 1.6, at.z);
				KitCore.puffAt(level, KitCore.Look.dust(HUSK_OCHRE, 1.6f).spread(1.0, 1.2, 1.0).speed(0.1).count(24), c);
				KitCore.sound(level, "minecraft:entity.husk.ambient", c, 5.0f, 0.55f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : posts) p.removeAt(level);
				posts.clear();
				if (tag != null) {
					tag.removeAt(level);
					tag = null;
				}
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude huskPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			KitCore.Prop monolith;
			KitCore.Playing sound;

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.husk.ambient", 0.55f, 4.5f),
						KitCore.roll(2, "block.sandstone.place", 0.55f, 3.5f, 4, 7, 0.05f),
						KitCore.hit(30, "item.goat_horn.sound.4", 0.55f, 4.5f)));
					monolith = KitCore.spawnBlockAt(level, "minecraft:chiseled_sandstone",
						new Vec3(at.x, at.y - 2.6, at.z), 0f, 0f, KitCore.Pose.block(1.0f, 2.8f, 1.0f),
						KitCore.Style.glowing(HUSK_OCHRE).glide(10));
					if (monolith != null) monolith.glideAt(level, new Vec3(at.x, at.y + 0.4, at.z));
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.6, at.z), 5.0, 4.0, 62, 5, true,
						KitCore.Look.block("minecraft:sand")));
				}
				if (t >= 2 && t % 4 == 0 && t < 62) {
					double k = t / 70.0;
					KitCore.drawAt(level, KitCore.Look.dust(HUSK_OCHRE, 1.3f),
						KitCore.ring(new Vec3(at.x, at.y + 0.15, at.z), Math.max(0.7, 3.8 * (1.0 - k)), 22, t * 0.2));
					KitCore.puffAt(level, KitCore.Look.block("minecraft:sand").spread(0.8, 0.3, 0.8).speed(0.08).count(4),
						new Vec3(at.x, at.y + 0.3, at.z));
					if (t % 12 == 0 && monolith != null) {
						float grow = (float) (1.0 + k * 0.2);
						monolith.poseDirect(level, KitCore.Pose.block(grow, 2.8f, grow), 6);
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.husk.hurt", 0.55f, 5.0f),
						KitCore.hit(0, "block.sand.break", 0.5f, 5.0f),
						KitCore.roll(2, "block.sandstone.break", 0.55f, 4.0f, 4, 2, 0.07f)));
					Vec3 c = new Vec3(at.x, at.y + 1.6, at.z);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", HUSK_BLEACH)
						.spread(0.4, 0.4, 0.4).count(3), c);
					KitCore.puffAt(level, KitCore.Look.dust(HUSK_BLEACH, 1.6f).spread(1.5, 1.3, 1.5).count(34), c);
					KitCore.puffAt(level, KitCore.Look.block("minecraft:sand").spread(1.5, 1.0, 1.5).speed(0.15).count(32), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.dust(HUSK_SAND, 1.4f)));
					KitCore.sound(level, "minecraft:entity.husk.ambient", c, 5.0f, 0.55f);
				}
				if (sound != null) {
					if (!sound.tick(level, new Vec3(root.x, root.y + 1.4, root.z))) sound = null;
				}
			}

			@Override
			void clean(ServerLevel level) {
				if (monolith != null) {
					monolith.removeAt(level);
					monolith = null;
				}
			}
		};
	}

	// ---- PHANTOM ----
	static final int PH_DUSK = 0x7A5CFF;
	static final int PH_MOON = 0xF0F4FF;

	static KitRite phantomRite() {
		return new Show(110, Vec3.ZERO) {
			KitCore.Prop core;
			final List<KitCore.Prop> shards = new ArrayList<>();

			@Override
			String id() {
				return "phantom_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "entity.phantom.ambient", 0.6f, 4.0f),
					KitCore.roll(0, "entity.phantom.flap", 0.5f, 3.5f, 5, 8, 0.05f),
					KitCore.hit(10, "item.goat_horn.sound.1", 0.55f, 3.5f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				Vec3 center = at.add(0, 2.2, 0);
				if (t == 0) {
					core = KitCore.spawnItemAt(level, "minecraft:phantom_membrane", KitCore.up(at, 0.4), 0f, 0f,
						KitCore.Pose.sized(0.3f), KitCore.Style.glowing(0xEDEFFF).glide(3));
					for (int i = 0; i < 6; i++) {
						double a = i / 6.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + 3.2 * Math.cos(a), at.y + 0.2, at.z + 3.2 * Math.sin(a));
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:black_wool", spot, 0f, 0f,
							KitCore.Pose.block(0.4f, 0.4f, 0.4f), KitCore.Style.glowing(0x6C63FF).glide(2));
						if (p != null) shards.add(p);
					}
					KitCore.stageAt(level, new KitCore.Column(at, 5.0, 0.7, 20, 36,
						KitCore.Look.of("minecraft:ash").spread(0.2, 0.35, 0.2)));
				}
				if (t == 2 && core != null) {
					core.poseDirect(level, KitCore.Pose.sized(1.7f).turned(KitCore.quat(0f, 1f, 0f, 0.8f)), 40);
				}
				if (t == 46) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "entity.phantom.swoop", 0.7f, 3.0f, 4, 8, 0.05f),
						KitCore.roll(12, "entity.phantom.flap", 0.55f, 3.0f, 4, 8, 0.08f)));
					KitCore.stageAt(level, new KitCore.Vortex(at, 6.5, 4.5, 54, 6, true,
						KitCore.Look.dust(0x6C63FF, 1.4f)));
					KitCore.stageAt(level, new KitCore.Rain(KitCore.up(at, 0.5), 5.5, 7.0, 3, 80,
						KitCore.Look.of("minecraft:ash").count(1)));
				}
				double p = Math.min(1.0, t / 92.0);
				double eased = KitCore.ease(p);
				if (core != null) core.glideAt(level, KitCore.up(at, 0.4 + 2.4 * eased));
				int n = Math.max(1, shards.size());
				for (int i = 0; i < shards.size(); i++) {
					double a = i / (double) n * KitCore.TAU + t * 0.05;
					double r = 3.2 - 1.5 * eased;
					shards.get(i).glideAt(level, new Vec3(at.x + r * Math.cos(a), at.y + 0.2 + 1.6 * eased,
						at.z + r * Math.sin(a)), t * 25.0f + i * 60.0f, 0f, true);
				}
				if (t % 3 == 0 && t < 100) {
					KitCore.drawAt(level, KitCore.Look.dust(0x6C63FF, 1.5f),
						KitCore.ring(KitCore.up(at, 0.12), 4.2 * (1.0 - 0.7 * eased) + 0.5, 18, t * 0.15));
					KitCore.drawAt(level, KitCore.Look.dust(0xEDEFFF, 1.3f),
						KitCore.ring(center, 2.0 * (1.0 - 0.5 * eased), 12, -t * 0.2));
				}
				if (t > 86 && t % 4 == 0) {
					KitCore.puffAt(level, KitCore.Look.dust(0xEDEFFF, 2.0f).spread(0.7, 0.7, 0.7).count(5), center);
					if (new Rng(level.getGameTime() * 31 + t * 131).unit() < 0.5) {
						KitCore.sound(level, "minecraft:entity.phantom.ambient", center, 2.0f, 0.7f);
					}
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 center = at.add(0, 2.2, 0);
				if (core != null) {
					core.removeAt(level);
					core = null;
				}
				for (KitCore.Prop p : new ArrayList<>(shards)) {
					KitCore.stageAt(level, new KitCore.Keyframed(p, List.of(new int[] {10}),
						List.of(KitCore.Pose.block(0.01f, 0.01f, 0.01f)), 0));
				}
				shards.clear();
				KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", 0xEDEFFF), center);
				KitCore.blastAt(level, null, KitCore.up(at, 0.8), new KitCore.Blast(5.5f, "minecraft:explosion_emitter",
					"minecraft:entity.phantom.swoop", new Object[] {"minecraft:large_smoke", 3},
					new Object[] {"minecraft:ash", 2}, new Object[] {"minecraft:crit", 1}));
				KitCore.stageAt(level, KitCore.scoreEffect(center, KitCore.score(
					KitCore.hit(0, "entity.phantom.swoop", 0.5f, 5.0f),
					KitCore.hit(0, "item.goat_horn.sound.7", 0.5f, 4.5f),
					KitCore.hit(0, "entity.generic.explode", 0.55f, 4.0f),
					KitCore.roll(4, "entity.phantom.ambient", 0.6f, 3.0f, 3, 6, -0.05f))));
				KitCore.stageAt(level, new KitCore.Column(at, 12.0, 0.8, 6, 16,
					KitCore.Look.of("minecraft:ash").spread(0.3, 0.5, 0.3)));
				KitCore.stageAt(level, new KitCore.Shockwave(at, 9.5, 18, KitCore.Look.dust(0x6C63FF, 1.8f))
					.trail(KitCore.Look.of("minecraft:large_smoke")));
			}

			@Override
			public void cleanUp(ServerLevel level) {
				if (core != null) {
					core.removeAt(level);
					core = null;
				}
				for (KitCore.Prop p : shards) p.removeAt(level);
				shards.clear();
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude phantomPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			final List<KitCore.Prop> wings = new ArrayList<>();
			KitCore.Playing sound;

			Vec3 wingAt(int i, int t) {
				double a = i / 6.0 * KitCore.TAU + t * 0.14;
				double k = Math.max(0.0, Math.min(1.0, t / 70.0));
				double r = 4.4 - k * 3.3;
				return new Vec3(root.x + Math.cos(a) * r, root.y + 3.4 - k * 1.6 + (i % 2) * 0.5,
					root.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.phantom.ambient", 0.55f, 4.5f),
						KitCore.roll(2, "entity.phantom.flap", 0.6f, 3.5f, 4, 7, 0.04f),
						KitCore.hit(30, "entity.phantom.swoop", 0.6f, 4.5f)));
					for (int i = 0; i < 6; i++) {
						double a = i / 6.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 4.4, at.y + 3.4, at.z + Math.sin(a) * 4.4);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:phantom_membrane", spot, 0f, 0f,
							KitCore.Pose.sized(0.85f), KitCore.Style.glowing(PH_DUSK).glide(5));
						if (p != null) wings.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.2, at.z), 5.0, 4.5, 62, 6, true,
						KitCore.Look.tinted("minecraft:portal", PH_DUSK)));
					KitCore.drawAt(level, KitCore.Look.dust(PH_MOON, 1.3f),
						KitCore.ring(new Vec3(at.x, at.y + 0.15, at.z), 3.6, 24, 0.0));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					for (int i = 0; i < wings.size(); i++) {
						wings.get(i).glideAt(level, wingAt(i, t), t * 34.0f + i * 55.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.tinted("minecraft:portal", PH_DUSK)
							.spread(0.7, 0.4, 0.7).speed(0.05).count(5), new Vec3(at.x, at.y + 2.2, at.z));
						KitCore.puffAt(level, KitCore.Look.dust(PH_MOON, 1.2f).spread(0.5, 0.3, 0.5)
							.speed(0.03).count(4), new Vec3(at.x, at.y + 3.0, at.z));
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.phantom.bite", 0.55f, 5.0f),
						KitCore.hit(0, "entity.phantom.swoop", 0.55f, 5.0f),
						KitCore.roll(2, "entity.phantom.flap", 0.6f, 4.5f, 4, 2, 0.08f)));
					Vec3 c = new Vec3(at.x, at.y + 2.2, at.z);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", PH_MOON)
						.spread(0.3, 0.3, 0.3).count(3), c);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:portal", PH_DUSK)
						.spread(1.2, 1.2, 1.2).speed(0.14).count(30), c);
					KitCore.puffAt(level, KitCore.Look.dust(PH_MOON, 1.6f).spread(1.3, 1.2, 1.3).count(28), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.dust(PH_DUSK, 1.4f)));
					KitCore.sound(level, "minecraft:entity.phantom.ambient", c, 5.0f, 0.6f);
				}
				if (sound != null) {
					if (!sound.tick(level, new Vec3(root.x, root.y + 2.0, root.z))) sound = null;
				}
			}

			@Override
			void clean(ServerLevel level) {
				for (KitCore.Prop p : wings) p.removeAt(level);
				wings.clear();
			}
		};
	}

	// ---- PIGLIN ----
	static final int PIG_GOLD = 0xF2C14E;
	static final int PIG_PALE = 0xFFF0C0;
	static final int PIG_DEEP = 0x4A3A1A;

	static KitRite piglinRite() {
		return new Show(100, Vec3.ZERO) {
			final List<KitCore.Prop> posts = new ArrayList<>();
			final List<KitCore.Prop> coins = new ArrayList<>();
			KitCore.Prop core;

			@Override
			String id() {
				return "piglin_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "entity.piglin.ambient", 0.55f, 4.5f),
					KitCore.roll(2, "block.gilded_blackstone.place", 0.6f, 3.5f, 4, 7, 0.05f),
					KitCore.hit(20, "block.gold_block.place", 0.6f, 3.5f));
			}

			Vec3 coinAt(int i, int t) {
				double a = i / 7.0 * KitCore.TAU + t * 0.12;
				double k = Math.max(0.0, Math.min(1.0, (t - 18) / 62.0));
				double r = 4.4 - k * 3.4;
				return new Vec3(base.x + Math.cos(a) * r, base.y + 3.4 - k * 1.2, base.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU + 0.4;
						Vec3 foot = new Vec3(at.x + Math.cos(a) * 3.0, at.y - 1.4, at.z + Math.sin(a) * 3.0);
						String body = i % 2 == 0 ? "minecraft:nether_gold_ore" : "minecraft:polished_blackstone_bricks";
						KitCore.Prop post = KitCore.spawnBlockAt(level, body, foot, 0f, 0f,
							KitCore.Pose.block(0.55f, 2.2f, 0.55f), KitCore.Style.glowing(PIG_GOLD).glide(8));
						if (post != null) {
							post.glideAt(level, new Vec3(foot.x, at.y + 1.1, foot.z));
							posts.add(post);
						}
					}
				}
				if (t == 18) {
					for (int i = 0; i < 7; i++) {
						double a = i / 7.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 4.4, at.y + 3.4, at.z + Math.sin(a) * 4.4);
						KitCore.Prop coin = KitCore.spawnItemAt(level, "minecraft:gold_ingot", spot, 0f, 0f,
							KitCore.Pose.sized(0.8f), KitCore.Style.glowing(PIG_GOLD).glide(5));
						if (coin != null) coins.add(coin);
					}
					core = KitCore.spawnBlockAt(level, "minecraft:gold_block", new Vec3(at.x, at.y + 2.2, at.z), 0f, 0f,
						KitCore.Pose.blockCentred(0.85f, 0.85f, 0.85f), KitCore.Style.glowing(PIG_GOLD).glide(6));
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.0, at.z), 4.8, 4.0, 64, 5, true,
						KitCore.Look.of("minecraft:enchanted_hit")));
				}
				if (t >= 20 && t % 2 == 0 && t < 84) {
					double k = Math.max(0.0, Math.min(1.0, (t - 20) / 64.0));
					for (int i = 0; i < coins.size(); i++) {
						coins.get(i).glideAt(level, coinAt(i, t), t * 30.0f + i * 52.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.dust(PIG_GOLD, 1.3f).spread(0.6, 0.5, 0.6).speed(0.05).count(5),
							new Vec3(at.x, at.y + 2.2, at.z));
					}
					if (t % 12 == 0 && core != null) {
						float grow = (float) (0.85 + k * 0.35);
						core.poseDirect(level, KitCore.Pose.blockCentred(grow, grow, grow)
							.turned(KitCore.quat(0f, 1f, 0f, t * 0.12f)), 6);
					}
				}
				if (t == 84) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "block.amethyst_block.chime", 0.65f, 3.5f, 4, 6, 0.06f),
						KitCore.hit(18, "entity.piglin.celebrate", 0.55f, 4.5f),
						KitCore.hit(30, "item.goat_horn.sound.2", 0.5f, 4.5f)));
					Vec3 c = new Vec3(at.x, at.y + 2.2, at.z);
					KitCore.puffAt(level, KitCore.Look.dust(PIG_GOLD, 1.7f).spread(1.5, 1.3, 1.5).count(36), c);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:enchanted_hit").spread(1.3, 1.2, 1.3)
						.speed(0.14).count(30), c);
					KitCore.puffAt(level, KitCore.Look.dust(PIG_PALE, 1.5f).spread(1.3, 1.3, 1.3).count(26), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.dust(PIG_DEEP, 1.4f)));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 1.8, at.z);
				KitCore.puffAt(level, KitCore.Look.dust(PIG_GOLD, 1.6f).spread(1.2, 1.2, 1.2).speed(0.1).count(26), c);
				KitCore.sound(level, "minecraft:entity.piglin.ambient", c, 5.0f, 0.55f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : posts) p.removeAt(level);
				posts.clear();
				for (KitCore.Prop p : coins) p.removeAt(level);
				coins.clear();
				if (core != null) {
					core.removeAt(level);
					core = null;
				}
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude piglinPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			KitCore.Prop core;
			final List<KitCore.Prop> blocks = new ArrayList<>();
			KitCore.Playing sound;

			Vec3 blockAt(int i, int t) {
				double a = i / 4.0 * KitCore.TAU + t * 0.1;
				double k = Math.max(0.0, Math.min(1.0, t / 70.0));
				double r = 3.8 - k * 2.6;
				return new Vec3(root.x + Math.cos(a) * r, root.y + 0.6 + k * 1.2, root.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.piglin.ambient", 0.55f, 4.5f),
						KitCore.roll(2, "block.gold_block.place", 0.6f, 3.5f, 4, 7, 0.05f),
						KitCore.hit(30, "entity.piglin.celebrate", 0.55f, 4.5f)));
					core = KitCore.spawnBlockAt(level, "minecraft:gold_block", new Vec3(at.x, at.y - 1.8, at.z), 0f, 0f,
						KitCore.Pose.blockCentred(0.9f, 0.9f, 0.9f), KitCore.Style.glowing(PIG_GOLD).glide(12));
					if (core != null) core.glideAt(level, new Vec3(at.x, at.y + 1.4, at.z));
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 3.8, at.y + 0.6, at.z + Math.sin(a) * 3.8);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:gold_ingot", spot, 0f, 0f,
							KitCore.Pose.sized(0.8f), KitCore.Style.glowing(PIG_GOLD).glide(5));
						if (p != null) blocks.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.6, at.z), 4.8, 4.0, 62, 5, true,
						KitCore.Look.of("minecraft:enchanted_hit")));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.max(0.0, Math.min(1.0, t / 70.0));
					for (int i = 0; i < blocks.size(); i++) {
						blocks.get(i).glideAt(level, blockAt(i, t), t * 30.0f + i * 55.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.dust(PIG_GOLD, 1.3f).spread(0.6, 0.5, 0.6).speed(0.05).count(5),
							new Vec3(at.x, at.y + 1.6, at.z));
					}
					if (t % 10 == 0 && core != null) {
						float grow = (float) (0.9 + k * 0.35);
						core.poseDirect(level, KitCore.Pose.blockCentred(grow, grow, grow), 6);
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.piglin.celebrate", 0.55f, 5.0f),
						KitCore.hit(0, "item.goat_horn.sound.2", 0.5f, 5.0f),
						KitCore.roll(2, "block.amethyst_block.chime", 0.65f, 4.5f, 4, 2, 0.08f)));
					Vec3 c = new Vec3(at.x, at.y + 1.6, at.z);
					KitCore.puffAt(level, KitCore.Look.dust(PIG_GOLD, 1.7f).spread(1.5, 1.4, 1.5).count(36), c);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:enchanted_hit").spread(1.3, 1.3, 1.3)
						.speed(0.14).count(30), c);
					KitCore.puffAt(level, KitCore.Look.dust(PIG_PALE, 1.6f).spread(1.3, 1.3, 1.3).count(28), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.dust(PIG_GOLD, 1.4f)));
					KitCore.sound(level, "minecraft:entity.piglin.ambient", c, 5.0f, 0.55f);
				}
				if (sound != null) {
					if (!sound.tick(level, new Vec3(root.x, root.y + 1.4, root.z))) sound = null;
				}
			}

			@Override
			void clean(ServerLevel level) {
				if (core != null) {
					core.removeAt(level);
					core = null;
				}
				for (KitCore.Prop p : blocks) p.removeAt(level);
				blocks.clear();
			}
		};
	}

	// ---- PIGLIN BRUTE ----
	static final int PB_GOLD = 0xD8A040;
	static final int PB_BRONZE = 0x8A6A30;
	static final int PB_PALE = 0xFFF0C0;

	static KitRite piglinBruteRite() {
		return new Show(104, Vec3.ZERO) {
			final List<KitCore.Prop> crown = new ArrayList<>();
			KitCore.Prop axe;

			@Override
			String id() {
				return "piglin_brute_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "block.gilded_blackstone.place", 0.55f, 4.0f),
					KitCore.roll(4, "block.gold_block.place", 0.6f, 3.5f, 5, 6, 0.05f),
					KitCore.hit(20, "block.anvil.land", 0.55f, 3.5f));
			}

			Vec3 crownAt(int i, int t, boolean closed) {
				double a = i / 5.0 * KitCore.TAU + (closed ? 0.0 : t * 0.14);
				double k = Math.max(0.0, Math.min(1.0, t / 60.0));
				double r = closed ? 1.1 : 4.6 - k * 3.1;
				double y = closed ? 3.1 : 5.0 - k * 1.9;
				return new Vec3(base.x + Math.cos(a) * r, base.y + y, base.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 5; i++) {
						double a = i / 5.0 * KitCore.TAU;
						Vec3 from = new Vec3(at.x + Math.cos(a) * 4.6, at.y + 5.0, at.z + Math.sin(a) * 4.6);
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:gold_block", from, 0f, 0f,
							KitCore.Pose.blockCentred(0.45f, 0.45f, 0.45f), KitCore.Style.glowing(PB_GOLD).glide(6));
						if (p != null) crown.add(p);
					}
				}
				if (t >= 4 && t < 64 && t % 2 == 0) {
					for (int i = 0; i < crown.size(); i++) {
						crown.get(i).glideAt(level, crownAt(i, t, false), t * 30.0f + i * 50.0f, 0f, true);
					}
					if (t % 12 == 0) {
						KitCore.puffAt(level, KitCore.Look.dust(PB_GOLD, 1.2f).spread(0.8, 0.5, 0.8).speed(0.04).count(6),
							new Vec3(at.x, at.y + 3.2, at.z));
					}
				}
				if (t == 30) {
					Vec3 high = new Vec3(at.x, at.y + 6.0, at.z);
					KitCore.Prop a = KitCore.spawnItemAt(level, "minecraft:golden_axe", high, 0f, 0f,
						KitCore.Pose.sized(1.8f).turned(KitCore.quat(0f, 0f, 1f, (float) Math.PI)),
						KitCore.Style.glowing(PB_PALE).glide(10));
					if (a != null) {
						a.glideAt(level, new Vec3(at.x, at.y + 1.8, at.z));
						axe = a;
					}
				}
				if (t == 64) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "item.goat_horn.sound.0", 0.5f, 4.5f),
						KitCore.roll(0, "item.armor.equip_gold", 0.65f, 3.5f, 4, 6, 0.06f),
						KitCore.hit(22, "entity.piglin_brute.ambient", 0.5f, 5.0f)));
					for (int i = 0; i < crown.size(); i++) {
						crown.get(i).glideAt(level, crownAt(i, t, true));
						crown.get(i).poseDirect(level, KitCore.Pose.blockCentred(0.5f, 0.5f, 0.5f), 8);
					}
					KitCore.puffAt(level, KitCore.Look.dust(PB_PALE, 1.5f).spread(0.9, 0.4, 0.9).speed(0.06).count(20),
						new Vec3(at.x, at.y + 3.1, at.z));
				}
				if (t == 84) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.anvil.land", 0.5f, 5.0f),
						KitCore.hit(0, "entity.piglin_brute.ambient", 0.5f, 5.0f),
						KitCore.roll(3, "block.gold_block.break", 0.6f, 4.0f, 3, 3, 0.08f)));
					Vec3 core = new Vec3(at.x, at.y + 2.4, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:crit").spread(1.2, 1.2, 1.2).speed(0.14).count(32), core);
					KitCore.puffAt(level, KitCore.Look.dust(PB_PALE, 1.6f).spread(1.2, 1.2, 1.2).count(26), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.dust(PB_GOLD, 1.4f)));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 2.0, at.z);
				KitCore.puffAt(level, KitCore.Look.dust(PB_GOLD, 1.6f).spread(1.1, 1.2, 1.1).speed(0.1).count(26), c);
				KitCore.sound(level, "minecraft:entity.piglin_brute.ambient", c, 5.0f, 0.5f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : crown) p.removeAt(level);
				crown.clear();
				if (axe != null) {
					axe.removeAt(level);
					axe = null;
				}
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude piglinBrutePrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			final List<KitCore.Prop> crown = new ArrayList<>();
			KitCore.Playing sound;

			Vec3 blockAt(int i, int t) {
				double a = i / 5.0 * KitCore.TAU + t * 0.13;
				double k = Math.max(0.0, Math.min(1.0, t / 70.0));
				double r = 4.4 - k * 3.3;
				double y = 1.4 + k * 1.7;
				return new Vec3(root.x + Math.cos(a) * r, root.y + y, root.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "item.armor.equip_gold", 0.65f, 4.0f),
						KitCore.roll(2, "block.gold_block.place", 0.6f, 3.5f, 4, 7, 0.05f),
						KitCore.hit(28, "block.anvil.land", 0.5f, 4.5f)));
					for (int i = 0; i < 5; i++) {
						double a = i / 5.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 4.4, at.y + 1.4, at.z + Math.sin(a) * 4.4);
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:gold_block", spot, 0f, 0f,
							KitCore.Pose.blockCentred(0.42f, 0.42f, 0.42f), KitCore.Style.glowing(PB_GOLD).glide(5));
						if (p != null) crown.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.0, at.z), 4.8, 4.0, 62, 5,
						true, KitCore.Look.of("minecraft:crit")));
				}
				if (t >= 2 && t % 2 == 0) {
					for (int i = 0; i < crown.size(); i++) {
						crown.get(i).glideAt(level, blockAt(i, t), t * 32.0f + i * 52.0f, 0f, true);
					}
					if (t % 10 == 0) {
						KitCore.puffAt(level, KitCore.Look.dust(PB_GOLD, 1.3f).spread(0.6, 0.4, 0.6).speed(0.05).count(5),
							new Vec3(at.x, at.y + 2.2, at.z));
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.anvil.land", 0.5f, 5.0f),
						KitCore.hit(0, "item.goat_horn.sound.0", 0.5f, 5.0f),
						KitCore.hit(3, "entity.piglin_brute.ambient", 0.5f, 5.0f)));
					Vec3 core = new Vec3(at.x, at.y + 2.4, at.z);
					KitCore.puffAt(level, KitCore.Look.dust(PB_PALE, 1.6f).spread(1.2, 1.2, 1.2).speed(0.14).count(32), core);
					KitCore.puffAt(level, KitCore.Look.dust(PB_BRONZE, 1.5f).spread(1.3, 1.0, 1.3).count(24),
						new Vec3(at.x, at.y + 1.0, at.z));
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.dust(PB_GOLD, 1.4f)));
				}
			}

			@Override
			void clean(ServerLevel level) {
				for (KitCore.Prop p : crown) p.removeAt(level);
				crown.clear();
			}
		};
	}

	// ---- POLAR BEAR ----
	static final int POL_FROST = 0xCFE8FF;
	static final int POL_DEEP = 0x4A8AD0;
	static final int POL_GLOW = 0xAADDFF;
	static final int POL_BLUE = 0x4D9BFF;

	static KitRite polarBearRite() {
		return new Show(100, Vec3.ZERO) {
			final List<KitCore.Prop> pillars = new ArrayList<>();

			@Override
			String id() {
				return "polar_bear_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "entity.polar_bear.ambient", 0.5f, 4.5f),
					KitCore.roll(2, "block.ice.place", 0.6f, 3.5f, 4, 8, 0.05f),
					KitCore.hit(20, "block.powder_snow.fall", 0.6f, 4.0f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 5; i++) {
						double a = i / 5.0 * KitCore.TAU + 0.3;
						Vec3 foot = new Vec3(at.x + Math.cos(a) * 3.1, at.y - 1.6, at.z + Math.sin(a) * 3.1);
						String body = i % 2 == 0 ? "minecraft:packed_ice" : "minecraft:snow_block";
						KitCore.Prop p = KitCore.spawnBlockAt(level, body, foot, 0f, 0f,
							KitCore.Pose.block(0.5f, 2.4f, 0.5f), KitCore.Style.glowing(POL_FROST).glide(8));
						if (p != null) {
							p.glideAt(level, new Vec3(foot.x, at.y + 1.2, foot.z));
							pillars.add(p);
						}
					}
					KitCore.stageAt(level, new KitCore.Rain(at, 5.0, 7.0, 5, 84,
						KitCore.Look.of("minecraft:snowflake").count(2)));
				}
				if (t == 18) {
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.0, at.z), 5.0, 4.5, 64, 6,
						true, KitCore.Look.of("minecraft:snowflake")));
				}
				if (t >= 20 && t % 6 == 0 && t < 84) {
					double k = Math.max(0.0, Math.min(1.0, (t - 20) / 64.0));
					List<Vec3> ring = KitCore.ring(new Vec3(at.x, at.y + 0.15, at.z), 3.8 - k * 1.6, 22, t * 0.2);
					KitCore.drawAt(level, KitCore.Look.dust(POL_FROST, 1.3f), ring);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:snowflake").spread(0.8, 0.5, 0.8).speed(0.05).count(5),
						new Vec3(at.x, at.y + 2.0, at.z));
				}
				if (t == 84) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "entity.polar_bear.growl", 0.5f, 4.0f, 3, 10, 0.05f),
						KitCore.hit(16, "block.glass.break", 0.6f, 4.5f),
						KitCore.hit(30, "entity.polar_bear.ambient", 0.45f, 5.0f)));
					Vec3 core = new Vec3(at.x, at.y + 2.0, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:snowflake").spread(1.5, 1.3, 1.5).speed(0.15).count(36), core);
					KitCore.puffAt(level, KitCore.Look.dust(POL_FROST, 1.7f).spread(1.4, 1.3, 1.4).count(32), core);
					KitCore.puffAt(level, KitCore.Look.dust(POL_DEEP, 1.5f).spread(1.3, 1.2, 1.3).count(24), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.dust(POL_FROST, 1.4f)));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 1.4, at.z);
				KitCore.puffAt(level, KitCore.Look.of("minecraft:snowflake").spread(1.2, 1.0, 1.2).speed(0.1).count(26), c);
				KitCore.sound(level, "minecraft:entity.polar_bear.ambient", c, 5.0f, 0.5f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : pillars) p.removeAt(level);
				pillars.clear();
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude polarBearPrelude() {
		return new PreludeBase(80) {
			Vec3 root;
			KitCore.Prop core;
			final List<KitCore.Prop> shards = new ArrayList<>();
			KitCore.Playing sound;
			boolean done;

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at;
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "block.powder_snow.place", 0.55f, 4.0f, 4, 10, 0.05f),
						KitCore.roll(4, "entity.polar_bear.growl", 0.55f, 3.5f, 3, 10, 0.06f),
						KitCore.hit(44, "entity.polar_bear.warning", 0.5f, 4.5f),
						KitCore.hit(50, "entity.warden.roar", 0.55f, 4.0f)));
					core = KitCore.spawnBlockAt(level, "minecraft:packed_ice", KitCore.up(at, 0.2), 0f, 0f,
						KitCore.Pose.block(0.3f, 0.3f, 0.3f), KitCore.Style.glowing(POL_GLOW).glide(4));
					for (int i = 0; i < 5; i++) {
						double a = i / 5.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + 3.2 * Math.cos(a), at.y + 0.3, at.z + 3.2 * Math.sin(a));
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:blue_ice", spot, 0f, 0f,
							KitCore.Pose.sized(0.35f), KitCore.Style.glowing(POL_BLUE).glide(2));
						if (p != null) shards.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(at, 6.2, 4.5, 66, 6, true,
						KitCore.Look.dust(POL_FROST, 1.4f)));
				}
				if (sound != null && !sound.tick(level, KitCore.up(root, 1.6))) sound = null;
				double p = Math.min(1.0, t / 66.0);
				double eased = KitCore.ease(p);
				if (core != null) {
					core.glideAt(level, KitCore.up(root, 0.2 + 2.0 * eased));
					if (t == 2) {
						core.poseDirect(level, KitCore.Pose.block(1.6f, (float) (1.6 + 1.2 * eased), 1.6f), 30);
					}
				}
				int n = Math.max(1, shards.size());
				for (int i = 0; i < shards.size(); i++) {
					double a = i / (double) n * KitCore.TAU + t * 0.08;
					double r = 3.2 - 2.2 * eased;
					shards.get(i).glideAt(level, new Vec3(root.x + r * Math.cos(a), root.y + 0.3 + 2.0 * eased,
						root.z + r * Math.sin(a)), t * 30.0f + i * 72.0f, 0f, true);
				}
				if (t % 3 == 0 && t < 72) {
					List<Vec3> ring = KitCore.ring(KitCore.up(root, 0.12), 4.4 * (1.0 - 0.72 * eased) + 0.5, 18, t * 0.15);
					KitCore.drawAt(level, KitCore.Look.dust(POL_FROST, 1.5f), ring);
					List<Vec3> inner = KitCore.ring(KitCore.up(root, 0.12), 2.0 * (1.0 - 0.5 * eased), 12, -t * 0.2);
					KitCore.drawAt(level, KitCore.Look.dust(POL_DEEP, 1.3f), inner);
				}
				if (t > 58 && t % 4 == 0) {
					KitCore.puffAt(level, KitCore.Look.of("minecraft:snowflake").spread(0.8, 0.8, 0.8).count(4),
						KitCore.up(root, 2.0));
				}
				if (t == 70 && !done) {
					done = true;
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:flash", 0xEAF6FF), KitCore.up(root, 2.0));
					KitCore.stageAt(level, new KitCore.Shockwave(KitCore.up(root, 0.1), 8.0, 14,
						KitCore.Look.dust(POL_FROST, 1.8f)).trail(KitCore.Look.of("minecraft:snowflake")));
				}
			}

			@Override
			void clean(ServerLevel level) {
				if (core != null) {
					core.removeAt(level);
					core = null;
				}
				for (KitCore.Prop p : shards) p.removeAt(level);
				shards.clear();
			}
		};
	}

	// ---- SILVERFISH ----
	static final int SF_ASH = 0x8E8A84;
	static final int SF_RUST = 0xB0562A;
	static final int SF_PALE = 0xD8D2C8;

	static String sfBrick(int i) {
		return i % 3 == 0 ? "minecraft:cracked_stone_bricks" : i % 3 == 1 ? "minecraft:mossy_stone_bricks" : "minecraft:chiseled_stone_bricks";
	}

	static double[] sfSlot(int i) {
		return new double[] {i % 2 == 0 ? -0.5 : 0.5, (i / 2) % 2 == 0 ? -0.5 : 0.5, (i / 4) % 2 == 0 ? -0.5 : 0.5};
	}

	static KitRite silverfishRite() {
		return new Show(100, Vec3.ZERO) {
			final List<KitCore.Prop> bricks = new ArrayList<>();
			KitCore.Prop core;

			@Override
			String id() {
				return "silverfish_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "entity.silverfish.ambient", 0.7f, 4.0f),
					KitCore.roll(4, "block.stone.place", 0.6f, 3.5f, 5, 6, 0.05f),
					KitCore.hit(22, "entity.silverfish.hurt", 0.7f, 3.5f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 8; i++) {
						double a = i / 8.0 * KitCore.TAU;
						Vec3 from = new Vec3(at.x + Math.cos(a) * 4.6, at.y + 2.2 + (i % 2) * 0.8,
							at.z + Math.sin(a) * 4.6);
						double[] slot = sfSlot(i);
						KitCore.Prop p = KitCore.spawnBlockAt(level, sfBrick(i), from, 0f, 0f,
							KitCore.Pose.blockCentred(0.9f, 0.9f, 0.9f), KitCore.Style.glowing(SF_ASH).glide(6));
						if (p != null) {
							p.glideAt(level, new Vec3(at.x + slot[0], at.y + 1.5 + slot[1], at.z + slot[2]));
							bricks.add(p);
						}
					}
				}
				if (t == 22) {
					core = KitCore.spawnBlockAt(level, "minecraft:chiseled_stone_bricks",
						new Vec3(at.x, at.y + 1.5, at.z), 0f, 0f, KitCore.Pose.blockCentred(0.5f, 0.5f, 0.5f),
						KitCore.Style.glowing(SF_RUST));
				}
				if (t >= 24 && t < 84 && t % 4 == 0) {
					double k = ((t / 4) % 2) * 0.07;
					for (int i = 0; i < bricks.size(); i++) {
						double[] slot = sfSlot(i);
						double j = i % 2 == 0 ? k : -k;
						bricks.get(i).glideAt(level, new Vec3(at.x + slot[0] + j, at.y + 1.5 + slot[1], at.z + slot[2] - j));
					}
					KitCore.puffAt(level, KitCore.Look.block("minecraft:cracked_stone_bricks").spread(0.8, 0.8, 0.8).speed(0.06).count(4),
						new Vec3(at.x, at.y + 1.5, at.z));
					if (t % 12 == 0) {
						List<Vec3> ring = KitCore.ring(new Vec3(at.x, at.y + 0.4, at.z), 2.8 - ((t - 24) / 60.0) * 1.6, 20, t * 0.2);
						KitCore.drawAt(level, KitCore.Look.dust(SF_RUST, 1.3f), ring);
						KitCore.sound(level, "entity.silverfish.step", new Vec3(at.x, at.y + 1.5, at.z), 2.0f, 1.3f);
					}
				}
				if (t == 52) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "entity.silverfish.step", 0.8f, 3.0f, 6, 3, 0.05f),
						KitCore.hit(14, "block.stone.break", 0.55f, 4.5f),
						KitCore.hit(28, "entity.silverfish.ambient", 0.65f, 4.5f)));
					Vec3 c = new Vec3(at.x, at.y + 1.5, at.z);
					KitCore.puffAt(level, KitCore.Look.dust(SF_RUST, 1.5f).spread(1.0, 1.0, 1.0).count(20), c);
					KitCore.puffAt(level, KitCore.Look.dust(SF_PALE, 1.2f).spread(0.9, 0.9, 0.9).count(14), c);
				}
				if (t == 86) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.stone.break", 0.5f, 5.0f),
						KitCore.hit(0, "block.deepslate.break", 0.5f, 4.5f),
						KitCore.roll(2, "entity.silverfish.hurt", 0.7f, 4.0f, 4, 2, 0.08f)));
					Vec3 c = new Vec3(at.x, at.y + 1.5, at.z);
					KitCore.puffAt(level, KitCore.Look.block("minecraft:cracked_stone_bricks").spread(1.4, 1.4, 1.4).speed(0.16).count(34), c);
					KitCore.puffAt(level, KitCore.Look.block("minecraft:stone").spread(1.2, 1.2, 1.2).count(28), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.dust(SF_RUST, 1.4f)));
					for (KitCore.Prop p : bricks) p.removeAt(level);
					bricks.clear();
					if (core != null) {
						core.removeAt(level);
						core = null;
					}
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 1.5, at.z);
				KitCore.puffAt(level, KitCore.Look.block("minecraft:cracked_stone_bricks").spread(1.0, 1.0, 1.0).speed(0.1).count(22), c);
				KitCore.sound(level, "minecraft:entity.silverfish.ambient", c, 5.0f, 0.6f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : bricks) p.removeAt(level);
				bricks.clear();
				if (core != null) {
					core.removeAt(level);
					core = null;
				}
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude silverfishPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			KitCore.Prop pillar;
			KitCore.Playing sound;

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.silverfish.ambient", 0.7f, 4.5f),
						KitCore.roll(2, "block.stone.place", 0.6f, 3.5f, 4, 8, 0.05f),
						KitCore.hit(28, "entity.silverfish.hurt", 0.7f, 4.0f)));
					pillar = KitCore.spawnBlockAt(level, "minecraft:chiseled_stone_bricks",
						new Vec3(at.x, at.y - 2.4, at.z), 0f, 0f, KitCore.Pose.block(1.0f, 2.5f, 1.0f),
						KitCore.Style.glowing(SF_ASH).glide(10));
					if (pillar != null) pillar.glideAt(level, new Vec3(at.x, at.y + 0.4, at.z));
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.2, at.z), 4.6, 4.0, 62, 5,
						true, KitCore.Look.dust(SF_RUST, 1.4f)));
				}
				if (t >= 2 && t % 4 == 0) {
					if (pillar != null) {
						float shake = ((t / 4) % 2) * 0.08f - 0.04f;
						pillar.poseDirect(level, KitCore.Pose.block(1.0f, 2.5f, 1.0f)
							.turned(KitCore.quat(0.0f, 0.0f, 1.0f, shake)), 4);
						KitCore.puffAt(level, KitCore.Look.block("minecraft:cracked_stone_bricks").spread(0.6, 0.7, 0.6).speed(0.06).count(4),
							new Vec3(at.x, at.y + 1.6, at.z));
					}
					if (t % 8 == 0) {
						List<Vec3> ring = KitCore.ring(new Vec3(at.x, at.y + 0.3, at.z), 2.8 - (t / 70.0) * 1.6, 18, t * 0.2);
						KitCore.drawAt(level, KitCore.Look.dust(SF_RUST, 1.3f), ring);
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.stone.break", 0.5f, 5.0f),
						KitCore.hit(0, "block.deepslate.break", 0.5f, 5.0f),
						KitCore.roll(2, "entity.silverfish.hurt", 0.7f, 4.0f, 4, 2, 0.08f)));
					Vec3 c = new Vec3(at.x, at.y + 1.5, at.z);
					KitCore.puffAt(level, KitCore.Look.block("minecraft:cracked_stone_bricks").spread(1.4, 1.4, 1.4).speed(0.16).count(34), c);
					KitCore.puffAt(level, KitCore.Look.dust(SF_PALE, 1.5f).spread(1.2, 1.2, 1.2).count(22), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.dust(SF_RUST, 1.4f)));
				}
				if (sound != null && !sound.tick(level, new Vec3(root.x, root.y + 1.2, root.z))) sound = null;
			}

			@Override
			void clean(ServerLevel level) {
				if (pillar != null) {
					pillar.removeAt(level);
					pillar = null;
				}
			}
		};
	}

	// ---- SLIME ----
	static final int SL_MINT = 0xB8F0C0;
	static final int SL_LIME = 0x6EE04A;
	static final int SL_MUD = 0x6B4A2E;

	static KitRite slimeRite() {
		return new Show(100, Vec3.ZERO) {
			final List<KitCore.Prop> blocks = new ArrayList<>();
			final List<KitCore.Prop> morsels = new ArrayList<>();
			final List<KitCore.Prop> bones = new ArrayList<>();
			KitCore.Prop core;

			@Override
			String id() {
				return "slime_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "entity.slime.squish.big", 0.5f, 4.0f),
					KitCore.roll(4, "block.mud.place", 0.6f, 3.5f, 4, 8, 0.04f),
					KitCore.hit(20, "entity.slime.attack", 0.6f, 3.5f));
			}

			Vec3 morselAt(int i, int t, Vec3 at) {
				double a = i / 6.0 * KitCore.TAU + t * 0.09;
				double k = Math.max(0.0, Math.min(1.0, (t - 16) / 66.0));
				double r = 3.6 - k * 3.1;
				return new Vec3(at.x + Math.cos(a) * r, at.y + 2.6 - k * 1.3, at.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 6; i++) {
						double a = i / 6.0 * KitCore.TAU;
						Vec3 from = new Vec3(at.x + Math.cos(a) * 4.2, at.y + 6.0, at.z + Math.sin(a) * 4.2);
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:slime_block", from, 0f, 0f,
							KitCore.Pose.blockCentred(0.8f, 0.8f, 0.8f), KitCore.Style.glowing(SL_LIME).glide(8));
						if (p != null) {
							p.glideAt(level, new Vec3(at.x + Math.cos(a) * 0.7, at.y + 0.9, at.z + Math.sin(a) * 0.7));
							blocks.add(p);
						}
					}
				}
				if (t == 16) {
					core = KitCore.spawnBlockAt(level, "minecraft:slime_block", new Vec3(at.x, at.y + 1.2, at.z), 0f, 0f,
						KitCore.Pose.blockCentred(0.9f, 0.9f, 0.9f), KitCore.Style.glowing(SL_MINT).glide(4));
					for (int i = 0; i < 6; i++) {
						double a = i / 6.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 3.6, at.y + 2.6, at.z + Math.sin(a) * 3.6);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:slime_ball", spot, 0f, 0f,
							KitCore.Pose.sized(0.85f), KitCore.Style.glowing(SL_MINT).glide(5));
						if (p != null) morsels.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.2, at.z), 4.6, 3.6, 60, 5, true,
						KitCore.Look.dust(SL_MUD, 1.4f)));
				}
				if (t == 36) {
					for (int i = 0; i < 3; i++) {
						double a = i / 3.0 * KitCore.TAU + 0.5;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 0.9, at.y + 5.0, at.z + Math.sin(a) * 0.9);
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:bone_block", spot, 0f, 0f,
							KitCore.Pose.blockCentred(0.4f, 0.4f, 0.4f), KitCore.Style.plain().glide(6));
						if (p != null) {
							p.glideAt(level, new Vec3(spot.x, at.y + 1.0, spot.z));
							bones.add(p);
						}
					}
				}
				if (t >= 16 && t < 84 && t % 2 == 0) {
					for (int i = 0; i < morsels.size(); i++) {
						morsels.get(i).glideAt(level, morselAt(i, t, at), t * 22.0f + i * 40.0f, 0f, true);
					}
					if (t % 10 == 0 && core != null) {
						float beat = ((t / 10) % 2) * 0.12f;
						float grow = 0.9f + ((t - 16) / 68.0f) * 0.7f + beat;
						core.poseDirect(level, KitCore.Pose.blockCentred(grow, grow, grow), 5);
						KitCore.puffAt(level, KitCore.Look.of("minecraft:smoke").spread(0.5, 0.3, 0.5).speed(0.04).count(4),
							new Vec3(at.x, at.y + 1.2, at.z));
					}
				}
				if (t == 84) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "entity.slime.jump", 0.7f, 3.0f, 4, 6, 0.06f),
						KitCore.hit(14, "entity.slime.squish", 0.6f, 4.5f),
						KitCore.hit(28, "block.bone_block.break", 0.6f, 4.0f)));
					Vec3 c = new Vec3(at.x, at.y + 1.4, at.z);
					KitCore.puffAt(level, KitCore.Look.block("minecraft:slime_block").spread(1.2, 1.0, 1.2).speed(0.12).count(26), c);
					KitCore.puffAt(level, KitCore.Look.dust(SL_LIME, 1.6f).spread(1.1, 1.1, 1.1).count(24), c);
				}
				if (t == 92) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.slime.death", 0.55f, 5.0f),
						KitCore.hit(0, "entity.slime.squish.big", 0.45f, 5.0f),
						KitCore.roll(3, "entity.slime.attack", 0.6f, 4.0f, 3, 3, 0.08f)));
					Vec3 c = new Vec3(at.x, at.y + 1.4, at.z);
					KitCore.puffAt(level, KitCore.Look.block("minecraft:slime_block").spread(1.6, 1.0, 1.6).speed(0.16).count(34), c);
					KitCore.puffAt(level, KitCore.Look.block("minecraft:mud").spread(1.4, 0.4, 1.4).speed(0.1).count(20),
						new Vec3(at.x, at.y + 0.2, at.z));
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.dust(SL_LIME, 1.4f)));
					for (KitCore.Prop p : blocks) p.removeAt(level);
					blocks.clear();
					for (KitCore.Prop p : morsels) p.removeAt(level);
					morsels.clear();
					for (KitCore.Prop p : bones) p.removeAt(level);
					bones.clear();
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 1.4, at.z);
				KitCore.puffAt(level, KitCore.Look.dust(SL_LIME, 1.6f).spread(1.0, 1.1, 1.0).speed(0.1).count(24), c);
				KitCore.sound(level, "minecraft:entity.slime.squish.big", c, 5.0f, 0.6f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				if (core != null) { core.removeAt(level); core = null; }
				for (KitCore.Prop p : blocks) p.removeAt(level);
				blocks.clear();
				for (KitCore.Prop p : morsels) p.removeAt(level);
				morsels.clear();
				for (KitCore.Prop p : bones) p.removeAt(level);
				bones.clear();
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude slimePrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			KitCore.Prop core;
			final List<KitCore.Prop> morsels = new ArrayList<>();
			KitCore.Playing sound;

			Vec3 morselAt(int i, int t) {
				double a = i / 5.0 * KitCore.TAU + t * 0.1;
				double k = Math.max(0.0, Math.min(1.0, t / 70.0));
				double r = 4.0 - k * 3.5;
				return new Vec3(root.x + Math.cos(a) * r, root.y + 2.4 - k * 1.0, root.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.slime.squish.big", 0.5f, 4.5f),
						KitCore.roll(2, "block.mud.place", 0.6f, 3.5f, 4, 7, 0.05f),
						KitCore.hit(30, "entity.slime.attack", 0.6f, 4.0f)));
					core = KitCore.spawnBlockAt(level, "minecraft:slime_block", new Vec3(at.x, at.y - 1.6, at.z), 0f, 0f,
						KitCore.Pose.blockCentred(0.9f, 0.9f, 0.9f), KitCore.Style.glowing(SL_LIME).glide(10));
					if (core != null) core.glideAt(level, new Vec3(at.x, at.y + 1.0, at.z));
					for (int i = 0; i < 5; i++) {
						double a = i / 5.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 4.0, at.y + 2.4, at.z + Math.sin(a) * 4.0);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:slime_ball", spot, 0f, 0f,
							KitCore.Pose.sized(0.85f), KitCore.Style.glowing(SL_MINT).glide(5));
						if (p != null) morsels.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.2, at.z), 5.0, 4.0, 62, 5, true,
						KitCore.Look.dust(SL_MUD, 1.4f)));
				}
				if (t >= 2 && t % 2 == 0) {
					for (int i = 0; i < morsels.size(); i++) {
						morsels.get(i).glideAt(level, morselAt(i, t), t * 22.0f + i * 42.0f, 0f, true);
					}
					if (t % 10 == 0 && core != null) {
						float beat = ((t / 10) % 2) * 0.12f;
						float grow = 0.9f + (t / 70.0f) * 0.9f + beat;
						core.poseDirect(level, KitCore.Pose.blockCentred(grow, grow, grow), 5);
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.slime.death", 0.55f, 5.0f),
						KitCore.hit(0, "entity.slime.squish.big", 0.45f, 5.0f),
						KitCore.roll(3, "entity.slime.jump", 0.7f, 4.0f, 3, 3, 0.08f)));
					Vec3 c = new Vec3(at.x, at.y + 1.2, at.z);
					KitCore.puffAt(level, KitCore.Look.block("minecraft:slime_block").spread(1.5, 1.0, 1.5).speed(0.15).count(34), c);
					KitCore.puffAt(level, KitCore.Look.block("minecraft:mud").spread(1.3, 0.4, 1.3).speed(0.1).count(18),
						new Vec3(at.x, at.y + 0.2, at.z));
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.dust(SL_LIME, 1.4f)));
				}
				if (sound != null && !sound.tick(level, new Vec3(root.x, root.y + 1.2, root.z))) sound = null;
			}

			@Override
			void clean(ServerLevel level) {
				if (core != null) { core.removeAt(level); core = null; }
				for (KitCore.Prop p : morsels) p.removeAt(level);
				morsels.clear();
			}
		};
	}

	// ---- SNIFFER ----
	static final int SN_EARTH = 0xB08050;
	static final int SN_GREEN = 0x7CC850;
	static final int SN_PALE = 0xD8F0B0;

	static KitRite snifferRite() {
		return new Show(100, Vec3.ZERO) {
			final List<KitCore.Prop> posts = new ArrayList<>();
			final List<KitCore.Prop> roots = new ArrayList<>();
			KitCore.Prop egg;

			@Override
			String id() {
				return "sniffer_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "entity.sniffer.ambient", 0.45f, 4.5f),
					KitCore.roll(2, "block.rooted_dirt.place", 0.6f, 3.5f, 4, 7, 0.05f),
					KitCore.hit(20, "block.moss.place", 0.6f, 3.5f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU + 0.4;
						Vec3 foot = new Vec3(at.x + Math.cos(a) * 3.1, at.y - 1.4, at.z + Math.sin(a) * 3.1);
						String body = i % 2 == 0 ? "minecraft:rooted_dirt" : "minecraft:moss_block";
						KitCore.Prop p = KitCore.spawnBlockAt(level, body, foot, 0f, 0f,
							KitCore.Pose.block(0.55f, 2.2f, 0.55f), KitCore.Style.glowing(SN_EARTH).glide(8));
						if (p != null) {
							p.glideAt(level, new Vec3(foot.x, at.y + 1.1, foot.z));
							posts.add(p);
						}
					}
				}
				if (t == 16) {
					egg = KitCore.spawnItemAt(level, "minecraft:sniffer_egg",
						new Vec3(at.x, at.y + 6.0, at.z), 0f, 0f, KitCore.Pose.sized(1.2f),
						KitCore.Style.glowing(SN_PALE).glide(14));
					if (egg != null) egg.glideAt(level, new Vec3(at.x, at.y + 2.4, at.z));
				}
				if (t == 30) {
					for (int i = 0; i < 5; i++) {
						double a = i / 5.0 * KitCore.TAU;
						Vec3 foot = new Vec3(at.x + Math.cos(a) * 2.2, at.y - 1.2, at.z + Math.sin(a) * 2.2);
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:mangrove_roots", foot, 0f, 0f,
							KitCore.Pose.block(0.4f, 1.8f, 0.4f), KitCore.Style.glowing(SN_GREEN).glide(7));
						if (p != null) {
							p.glideAt(level, new Vec3(foot.x, at.y + 0.9, foot.z));
							roots.add(p);
						}
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.8, at.z), 4.8, 4.0, 54, 5, true,
						KitCore.Look.block("minecraft:moss_block")));
				}
				if (t >= 32 && t % 6 == 0 && t < 84) {
					double k = Math.max(0.0, Math.min(1.0, (t - 32) / 52.0));
					KitCore.puffAt(level, KitCore.Look.block("minecraft:moss_block").spread(0.8, 0.4, 0.8).speed(0.06).count(5),
						new Vec3(at.x, at.y + 0.3, at.z));
					KitCore.puffAt(level, KitCore.Look.dust(SN_GREEN, 1.3f).spread(0.6, 0.5, 0.6).speed(0.05).count(4),
						new Vec3(at.x, at.y + 2.4, at.z));
					if (t % 12 == 0 && egg != null) {
						egg.poseDirect(level, KitCore.Pose.sized((float) (1.2 + k * 0.3)), 6);
					}
				}
				if (t == 84) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "entity.sniffer.step", 0.45f, 4.0f, 4, 7, 0.04f),
						KitCore.hit(16, "entity.sniffer.scenting", 0.55f, 4.5f),
						KitCore.hit(30, "entity.sniffer.searching", 0.55f, 4.5f)));
					Vec3 c = new Vec3(at.x, at.y + 2.4, at.z);
					KitCore.puffAt(level, KitCore.Look.block("minecraft:moss_block").spread(1.4, 1.2, 1.4).speed(0.13).count(34), c);
					KitCore.puffAt(level, KitCore.Look.dust(SN_GREEN, 1.6f).spread(1.4, 1.3, 1.4).count(32), c);
					KitCore.puffAt(level, KitCore.Look.dust(SN_PALE, 1.4f).spread(1.2, 1.2, 1.2).count(24), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.block("minecraft:moss_block")));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 1.6, at.z);
				KitCore.puffAt(level, KitCore.Look.dust(SN_GREEN, 1.6f).spread(1.2, 1.2, 1.2).speed(0.1).count(26), c);
				KitCore.sound(level, "minecraft:entity.sniffer.ambient", c, 5.0f, 0.6f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : posts) p.removeAt(level);
				posts.clear();
				for (KitCore.Prop p : roots) p.removeAt(level);
				roots.clear();
				if (egg != null) { egg.removeAt(level); egg = null; }
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude snifferPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			KitCore.Prop trunk;
			final List<KitCore.Prop> pods = new ArrayList<>();
			KitCore.Playing sound;

			Vec3 podAt(int i, int t) {
				double a = i / 5.0 * KitCore.TAU + t * 0.1;
				double k = Math.max(0.0, Math.min(1.0, t / 70.0));
				double r = 3.8 - k * 2.6;
				return new Vec3(root.x + Math.cos(a) * r, root.y + 2.6 + k * 0.5, root.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.sniffer.ambient", 0.45f, 4.5f),
						KitCore.roll(2, "block.rooted_dirt.place", 0.6f, 3.5f, 4, 7, 0.05f),
						KitCore.hit(30, "entity.sniffer.searching", 0.55f, 4.5f)));
					trunk = KitCore.spawnBlockAt(level, "minecraft:mangrove_roots", new Vec3(at.x, at.y - 2.2, at.z), 0f, 0f,
						KitCore.Pose.block(1.4f, 3.2f, 1.4f), KitCore.Style.glowing(SN_EARTH).glide(12));
					if (trunk != null) trunk.glideAt(level, new Vec3(at.x, at.y + 0.2, at.z));
					for (int i = 0; i < 5; i++) {
						double a = i / 5.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 3.8, at.y + 2.6, at.z + Math.sin(a) * 3.8);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:pitcher_pod", spot, 0f, 0f,
							KitCore.Pose.sized(0.7f), KitCore.Style.glowing(SN_GREEN).glide(5));
						if (p != null) pods.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.8, at.z), 5.0, 4.0, 62, 5, true,
						KitCore.Look.block("minecraft:moss_block")));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.max(0.0, Math.min(1.0, t / 70.0));
					for (int i = 0; i < pods.size(); i++) {
						pods.get(i).glideAt(level, podAt(i, t), t * 28.0f + i * 52.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.block("minecraft:moss_block").spread(0.8, 0.5, 0.8).speed(0.06).count(5),
							new Vec3(at.x, at.y + 0.6, at.z));
					}
					if (t % 12 == 0 && trunk != null) {
						float grow = (float) (1.0 + k * 0.25);
						trunk.poseDirect(level, KitCore.Pose.block(1.4f * grow, 3.2f, 1.4f * grow), 6);
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.rooted_dirt.break", 0.55f, 5.0f),
						KitCore.hit(0, "entity.sniffer.hurt", 0.5f, 5.0f),
						KitCore.roll(2, "block.moss.break", 0.6f, 4.5f, 4, 2, 0.07f)));
					Vec3 core = new Vec3(at.x, at.y + 1.8, at.z);
					KitCore.puffAt(level, KitCore.Look.block("minecraft:moss_block").spread(1.4, 1.3, 1.4).speed(0.14).count(34), core);
					KitCore.puffAt(level, KitCore.Look.dust(SN_GREEN, 1.7f).spread(1.4, 1.3, 1.4).count(32), core);
					KitCore.puffAt(level, KitCore.Look.dust(SN_PALE, 1.4f).spread(1.2, 1.2, 1.2).count(24), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.block("minecraft:moss_block")));
					KitCore.sound(level, "entity.sniffer.ambient", core, 5.0f, 0.6f);
				}
				if (sound != null && !sound.tick(level, new Vec3(root.x, root.y + 1.4, root.z))) sound = null;
			}

			@Override
			void clean(ServerLevel level) {
				if (trunk != null) { trunk.removeAt(level); trunk = null; }
				for (KitCore.Prop p : pods) p.removeAt(level);
				pods.clear();
			}
		};
	}

	// ---- SNOW GOLEM ----
	static final int SG_SNOW = 0xE8F4FF;
	static final int SG_ICE = 0x8FD0FF;
	static final int SG_BLUE = 0x3A7AC8;

	static KitRite snowGolemRite() {
		return new Show(100, Vec3.ZERO) {
			final List<KitCore.Prop> body = new ArrayList<>();
			KitCore.Prop head;

			@Override
			String id() {
				return "snow_golem_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "block.snow.place", 0.65f, 3.5f),
					KitCore.roll(2, "block.powder_snow.fall", 0.55f, 3.5f, 4, 7, 0.05f),
					KitCore.hit(22, "entity.snow_golem.hurt", 0.6f, 4.5f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					float[][] offs = {{0f, 0.5f, 0f}, {0f, 1.3f, 0f}, {0f, 1.95f, 0f}};
					float[][] sizes = {{0.85f, 0.85f, 0.85f}, {0.65f, 0.65f, 0.65f}, {0.5f, 0.5f, 0.5f}};
					for (int i = 0; i < 3; i++) {
						Vec3 from = new Vec3(at.x + (i - 1.0) * 2.4, at.y - 1.2, at.z + (i % 2.0 - 0.5) * 2.2);
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:snow_block", from, 0f, 0f,
							KitCore.Pose.blockCentred(sizes[i][0], sizes[i][1], sizes[i][2]),
							KitCore.Style.glowing(SG_SNOW).glide(8));
						if (p != null) {
							p.glideAt(level, new Vec3(at.x + offs[i][0], at.y + offs[i][1], at.z + offs[i][2]));
							body.add(p);
						}
					}
					KitCore.stageAt(level, new KitCore.Rain(at, 5.0, 7.0, 5, 84,
						KitCore.Look.of("minecraft:snowflake").count(2)));
				}
				if (t == 18) {
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.8, at.z), 5.0, 4.5, 64, 6, true,
						KitCore.Look.of("minecraft:snowflake")));
				}
				if (t == 46) {
					head = KitCore.spawnBlockAt(level, "minecraft:carved_pumpkin", new Vec3(at.x, at.y + 5.5, at.z), 0f, 0f,
						KitCore.Pose.blockCentred(0.55f, 0.55f, 0.55f), KitCore.Style.glowing(SG_ICE).glide(12));
					if (head != null) head.glideAt(level, new Vec3(at.x, at.y + 2.55, at.z));
				}
				if (t >= 20 && t % 6 == 0 && t < 84) {
					double k = Math.max(0.0, Math.min(1.0, (t - 20) / 64.0));
					List<Vec3> ring = KitCore.ring(new Vec3(at.x, at.y + 0.15, at.z), 3.8 - k * 1.6, 22, t * 0.2);
					KitCore.drawAt(level, KitCore.Look.dust(SG_ICE, 1.3f), ring);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:snowflake").spread(0.8, 0.5, 0.8).speed(0.05).count(5),
						new Vec3(at.x, at.y + 2.0, at.z));
				}
				if (t == 84) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "block.glass.place", 0.6f, 3.5f, 4, 6, 0.05f),
						KitCore.hit(16, "item.goat_horn.sound.4", 0.6f, 4.5f),
						KitCore.hit(28, "entity.snow_golem.death", 0.55f, 5.0f)));
					Vec3 c = new Vec3(at.x, at.y + 2.2, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:snowflake").spread(1.5, 1.3, 1.5).speed(0.15).count(36), c);
					KitCore.puffAt(level, KitCore.Look.dust(SG_ICE, 1.7f).spread(1.4, 1.3, 1.4).count(32), c);
					KitCore.puffAt(level, KitCore.Look.dust(SG_BLUE, 1.4f).spread(1.2, 1.2, 1.2).count(24), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.dust(SG_SNOW, 1.4f)));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 2.0, at.z);
				KitCore.puffAt(level, KitCore.Look.of("minecraft:snowflake").spread(1.2, 1.0, 1.2).speed(0.1).count(26), c);
				KitCore.sound(level, "minecraft:entity.snow_golem.ambient", c, 5.0f, 0.6f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : body) p.removeAt(level);
				body.clear();
				if (head != null) { head.removeAt(level); head = null; }
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude snowGolemPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			final List<KitCore.Prop> tower = new ArrayList<>();
			KitCore.Playing sound;

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.powder_snow.fall", 0.55f, 4.5f),
						KitCore.roll(2, "block.snow.place", 0.65f, 3.5f, 4, 7, 0.05f),
						KitCore.hit(30, "item.goat_horn.sound.4", 0.6f, 4.5f)));
					double[] ys = {0.7, 1.6, 2.4};
					for (int i = 0; i < 3; i++) {
						float size = 0.85f - i * 0.17f;
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:snow_block",
							new Vec3(at.x, at.y - 1.4, at.z), 0f, 0f,
							KitCore.Pose.blockCentred(size, size, size), KitCore.Style.glowing(SG_SNOW).glide(8));
						if (p != null) {
							p.glideAt(level, new Vec3(at.x, at.y + ys[i], at.z));
							tower.add(p);
						}
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.8, at.z), 5.0, 4.5, 62, 6, true,
						KitCore.Look.of("minecraft:snowflake")));
				}
				if (t >= 2 && t % 4 == 0 && t < 62) {
					double k = Math.max(0.0, Math.min(1.0, t / 70.0));
					List<Vec3> ring = KitCore.ring(new Vec3(at.x, at.y + 0.15, at.z), 3.8 - k * 1.6, 22, t * 0.2);
					KitCore.drawAt(level, KitCore.Look.dust(SG_ICE, 1.3f), ring);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:snowflake").spread(0.8, 0.6, 0.8).speed(0.06).count(5),
						new Vec3(at.x, at.y + 1.8, at.z));
					if (t % 12 == 0 && !tower.isEmpty()) {
						float s = (float) (0.85 + k * 0.1);
						tower.get(0).poseDirect(level, KitCore.Pose.blockCentred(s, s, s), 6);
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.glass.break", 0.6f, 5.0f),
						KitCore.hit(0, "entity.snow_golem.hurt", 0.6f, 5.0f),
						KitCore.roll(2, "entity.snow_golem.death", 0.6f, 4.5f, 4, 2, 0.07f)));
					Vec3 c = new Vec3(at.x, at.y + 2.2, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:snowflake").spread(1.5, 1.3, 1.5).speed(0.15).count(36), c);
					KitCore.puffAt(level, KitCore.Look.dust(SG_ICE, 1.6f).spread(1.4, 1.3, 1.4).count(32), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.dust(SG_SNOW, 1.4f)));
					KitCore.sound(level, "entity.snow_golem.ambient", c, 5.0f, 0.6f);
				}
				if (sound != null && !sound.tick(level, new Vec3(root.x, root.y + 1.4, root.z))) sound = null;
			}

			@Override
			void clean(ServerLevel level) {
				for (KitCore.Prop p : tower) p.removeAt(level);
				tower.clear();
			}
		};
	}

	// ---- SPIDER ----
	static final int SP_SILK = 0xE8E4D8;
	static final int SP_SOUL = 0x7CE06A;

	static KitRite spiderRite() {
		return new Show(100, Vec3.ZERO) {
			final List<KitCore.Prop> posts = new ArrayList<>();
			final List<KitCore.Prop> strings = new ArrayList<>();
			KitCore.Prop eye;

			@Override
			String id() {
				return "spider_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "entity.spider.ambient", 0.6f, 4.5f),
					KitCore.roll(2, "block.cobweb.place", 0.6f, 3.5f, 4, 7, 0.05f),
					KitCore.hit(20, "entity.spider.step", 0.6f, 4.0f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 3; i++) {
						double a = i / 3.0 * KitCore.TAU + 0.3;
						double px = at.x + Math.cos(a) * 3.2, pz = at.z + Math.sin(a) * 3.2;
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:cobweb",
							new Vec3(px, at.y - 1.6, pz), 0f, 0f, KitCore.Pose.block(0.5f, 2.6f, 0.5f),
							KitCore.Style.glowing(SP_SILK).glide(8));
						if (p != null) {
							p.glideAt(level, new Vec3(px, at.y + 1.3, pz));
							posts.add(p);
						}
					}
				}
				if (t == 18) {
					for (int i = 0; i < 6; i++) {
						double a = i / 6.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 4.0, at.y + 2.4, at.z + Math.sin(a) * 4.0);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:string", spot, 0f, 0f,
							KitCore.Pose.sized(0.8f), KitCore.Style.glowing(SP_SILK).glide(5));
						if (p != null) strings.add(p);
					}
					eye = KitCore.spawnItemAt(level, "minecraft:spider_eye", new Vec3(at.x, at.y + 2.2, at.z), 0f, 0f,
						KitCore.Pose.sized(1.1f), KitCore.Style.glowing(SP_SOUL).glide(6));
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.2, at.z), 4.8, 4.0, 64, 6, true,
						KitCore.Look.of("minecraft:item_slime")));
				}
				if (t >= 20 && t % 2 == 0 && t < 84) {
					double k = Math.max(0.0, Math.min(1.0, (t - 20) / 64.0));
					for (int i = 0; i < strings.size(); i++) {
						double a = i / 6.0 * KitCore.TAU + t * 0.14;
						double r = 4.0 - k * 3.4;
						strings.get(i).glideAt(level, new Vec3(at.x + Math.cos(a) * r, at.y + 2.2 + k * 0.6,
							at.z + Math.sin(a) * r), t * 30.0f + i * 55.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.of("minecraft:item_slime").spread(0.6, 0.5, 0.6).speed(0.05).count(5),
							new Vec3(at.x, at.y + 2.2, at.z));
					}
					if (t % 12 == 0 && eye != null) {
						eye.poseDirect(level, KitCore.Pose.sized((float) (1.1 + k * 0.4)), 6);
					}
				}
				if (t == 84) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "block.cobweb.break", 0.6f, 4.0f, 4, 6, -0.04f),
						KitCore.hit(18, "entity.spider.hurt", 0.6f, 5.0f),
						KitCore.hit(30, "entity.spider.death", 0.6f, 4.5f)));
					Vec3 c = new Vec3(at.x, at.y + 2.4, at.z);
					KitCore.puffAt(level, KitCore.Look.dust(SP_SILK, 1.7f).spread(1.4, 1.2, 1.4).count(34), c);
					KitCore.puffAt(level, KitCore.Look.dust(SP_SOUL, 1.5f).spread(1.2, 1.2, 1.2).count(26), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.of("minecraft:item_slime")));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 1.6, at.z);
				KitCore.puffAt(level, KitCore.Look.of("minecraft:item_slime").spread(1.2, 1.2, 1.2).speed(0.1).count(26), c);
				KitCore.sound(level, "minecraft:entity.spider.ambient", c, 5.0f, 0.55f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : posts) p.removeAt(level);
				posts.clear();
				for (KitCore.Prop p : strings) p.removeAt(level);
				strings.clear();
				if (eye != null) { eye.removeAt(level); eye = null; }
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude spiderPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			final List<KitCore.Prop> silk = new ArrayList<>();
			KitCore.Playing sound;

			Vec3 blockAt(int i, int t) {
				double a = i / 6.0 * KitCore.TAU - t * 0.1;
				double k = Math.max(0.0, Math.min(1.0, t / 70.0));
				double r = 3.8 - k * 2.4;
				return new Vec3(root.x + Math.cos(a) * r, root.y + 0.8 + k * 1.4 + (i % 2) * 0.5,
					root.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.spider.ambient", 0.6f, 4.5f),
						KitCore.roll(2, "block.cobweb.place", 0.6f, 3.5f, 4, 7, 0.05f),
						KitCore.hit(30, "entity.spider.hurt", 0.6f, 5.0f)));
					for (int i = 0; i < 6; i++) {
						double a = i / 6.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 3.8, at.y + 0.8, at.z + Math.sin(a) * 3.8);
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:cobweb", spot, 0f, 0f,
							KitCore.Pose.blockCentred(0.55f, 0.55f, 0.55f), KitCore.Style.glowing(SP_SILK).glide(5));
						if (p != null) silk.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.6, at.z), 4.8, 4.0, 62, 6, true,
						KitCore.Look.of("minecraft:item_slime")));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.max(0.0, Math.min(1.0, t / 70.0));
					for (int i = 0; i < silk.size(); i++) {
						silk.get(i).glideAt(level, blockAt(i, t), t * 30.0f + i * 50.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.of("minecraft:item_slime").spread(0.6, 0.6, 0.6).speed(0.05).count(5),
							new Vec3(at.x, at.y + 1.6, at.z));
						KitCore.puffAt(level, KitCore.Look.dust(SP_SOUL, 1.3f).spread(0.6, 0.5, 0.6).speed(0.04).count(5),
							new Vec3(at.x, at.y + 1.6 + k * 0.5, at.z));
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.cobweb.break", 0.6f, 5.0f),
						KitCore.hit(0, "entity.spider.death", 0.6f, 5.0f),
						KitCore.roll(2, "entity.spider.step", 0.6f, 4.5f, 4, 2, 0.08f)));
					Vec3 c = new Vec3(at.x, at.y + 1.8, at.z);
					KitCore.puffAt(level, KitCore.Look.dust(SP_SILK, 1.6f).spread(1.5, 1.5, 1.5).speed(0.15).count(34), c);
					KitCore.puffAt(level, KitCore.Look.dust(SP_SOUL, 1.6f).spread(1.3, 1.3, 1.3).count(28), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.of("minecraft:item_slime")));
					KitCore.sound(level, "entity.spider.ambient", c, 5.0f, 0.55f);
				}
				if (sound != null && !sound.tick(level, new Vec3(root.x, root.y + 1.4, root.z))) sound = null;
			}

			@Override
			void clean(ServerLevel level) {
				for (KitCore.Prop p : silk) p.removeAt(level);
				silk.clear();
			}
		};
	}

	// ---- VINDICATOR ----
	static final int VN_CRIMSON = 0xA84030;
	static final int VN_PALE = 0xFFE2C8;
	static final int VN_DEEP = 0x6E1E18;

	static KitRite vindicatorRite() {
		return new Show(100, Vec3.ZERO) {
			final List<KitCore.Prop> books = new ArrayList<>();
			final List<KitCore.Prop> pages = new ArrayList<>();
			KitCore.Prop axe;

			@Override
			String id() {
				return "vindicator_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "item.book.page_turn", 0.7f, 4.0f),
					KitCore.roll(2, "block.wood.place", 0.55f, 3.0f, 3, 14, 0.04f),
					KitCore.hit(18, "block.bell.resonate", 0.5f, 4.0f));
			}

			Vec3 pageAt(int i, int t, Vec3 at) {
				double a = i / 8.0 * KitCore.TAU + t * 0.1;
				double r = 3.8 - Math.max(0.0, Math.min(1.0, t / 56.0)) * 2.6;
				return new Vec3(at.x + Math.cos(a) * r, at.y + 2.8 + (i % 3) * 0.45 - (t / 56.0) * 0.9,
					at.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU + 0.4;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 3.4, at.y + 1.2, at.z + Math.sin(a) * 3.4);
						KitCore.Pose pose = KitCore.Pose.sized(0.9f)
							.turned(KitCore.quat(1.0f, 0.0f, 0.0f, -0.5f));
						String body = i % 2 == 0 ? "minecraft:writable_book" : "minecraft:feather";
						KitCore.Prop p = KitCore.spawnItemAt(level, body, spot, 0f, 0f, pose,
							KitCore.Style.glowing(VN_CRIMSON).glide(6));
						if (p != null) books.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.6, at.z), 4.2, 3.5, 56, 4, true,
						KitCore.Look.dust(VN_CRIMSON, 1.2f)));
				}
				if (t >= 4 && t < 58 && t % 2 == 0) {
					double k = (t - 4.0) / 54.0;
					for (int i = 0; i < books.size(); i++) {
						double a = i / 4.0 * KitCore.TAU + 0.4 + k * 2.4;
						double r = 3.4 * (1.0 - k * 0.7);
						books.get(i).glideAt(level, new Vec3(at.x + Math.cos(a) * r, at.y + 1.2 + k * 1.6,
							at.z + Math.sin(a) * r), (float) k * 90.0f + i * 30.0f, 0f, true);
					}
					if (t % 12 == 0) {
						KitCore.puffAt(level, KitCore.Look.dust(VN_CRIMSON, 1.2f).spread(1.4, 0.3, 1.4).count(10),
							new Vec3(at.x, at.y + 0.2, at.z));
					}
				}
				if (t == 18) {
					for (int i = 0; i < 8; i++) {
						double a = i / 8.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 3.8, at.y + 0.8, at.z + Math.sin(a) * 3.8);
						KitCore.Pose pose = KitCore.Pose.sized(0.7f)
							.turned(KitCore.quat(0.0f, 1.0f, 0.0f, i * 0.6f));
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:paper", spot, 0f, 0f, pose,
							KitCore.Style.glowing(VN_PALE).glide(5));
						if (p != null) pages.add(p);
					}
				}
				if (t >= 18 && t <= 76 && t % 2 == 0) {
					for (int i = 0; i < pages.size(); i++) {
						pages.get(i).glideAt(level, pageAt(i, t, at), t * 18.0f + i * 45.0f, 0f, true);
					}
				}
				if (t == 44) {
					KitCore.Pose pose = KitCore.Pose.sized(2.0f)
						.turned(KitCore.quat(0.0f, 0.0f, 1.0f, (float) Math.PI));
					axe = KitCore.spawnItemAt(level, "minecraft:iron_axe", new Vec3(at.x, at.y + 8.5, at.z), 0f, 0f,
						pose, KitCore.Style.glowing(VN_CRIMSON).glide(14));
				}
				if (t == 62 && axe != null) {
					axe.glideAt(level, new Vec3(at.x, at.y + 1.4, at.z));
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "item.goat_horn.sound.0", 0.5f, 4.5f),
						KitCore.roll(2, "item.armor.equip_iron", 0.6f, 3.0f, 3, 12, 0.08f)));
					KitCore.stageAt(level, new KitCore.Column(new Vec3(at.x, at.y + 0.1, at.z), 4.0, 0.5, 30, 20,
						KitCore.Look.dust(VN_CRIMSON, 1.2f)));
				}
				if (t == 76) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.anvil.land", 0.5f, 5.0f),
						KitCore.hit(0, "entity.vindicator.ambient", 0.55f, 5.0f),
						KitCore.roll(4, "block.wood.break", 0.55f, 3.5f, 3, 4, 0.06f)));
					Vec3 c = new Vec3(at.x, at.y + 1.4, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:crit").spread(1.1, 1.1, 1.1).speed(0.14).count(30), c);
					KitCore.puffAt(level, KitCore.Look.dust(VN_PALE, 1.5f).spread(1.0, 1.0, 1.0).count(24), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.5, 22,
						KitCore.Look.dust(VN_CRIMSON, 1.3f)));
					for (KitCore.Prop p : pages) p.removeAt(level);
					pages.clear();
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 1.4, at.z);
				KitCore.puffAt(level, KitCore.Look.of("minecraft:crit").spread(1.0, 1.2, 1.0).speed(0.1).count(24), c);
				KitCore.sound(level, "block.anvil.land", c, 5.0f, 0.5f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : books) p.removeAt(level);
				books.clear();
				for (KitCore.Prop p : pages) p.removeAt(level);
				pages.clear();
				if (axe != null) { axe.removeAt(level); axe = null; }
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude vindicatorPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			KitCore.Prop axe;
			final List<KitCore.Prop> pages = new ArrayList<>();
			KitCore.Playing sound;

			Vec3 pageAt(int i, int t) {
				double a = i / 6.0 * KitCore.TAU - t * 0.12;
				double k = Math.max(0.0, Math.min(1.0, t / 70.0));
				double r = 1.2 + k * 3.6;
				return new Vec3(root.x + Math.cos(a) * r, root.y + 1.0 + (i % 3) * 0.6 + Math.sin(t * 0.02),
					root.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.vindicator.celebrate", 0.55f, 4.5f),
						KitCore.roll(2, "item.book.page_turn", 0.7f, 3.5f, 4, 6, 0.05f),
						KitCore.hit(30, "block.bell.resonate", 0.5f, 4.5f)));
					KitCore.Pose pose = KitCore.Pose.sized(1.7f)
						.turned(KitCore.quat(1.0f, 0.0f, 0.0f, 0.25f));
					axe = KitCore.spawnItemAt(level, "minecraft:iron_axe", new Vec3(at.x, at.y + 6.0, at.z), 0f, 0f,
						pose, KitCore.Style.glowing(VN_CRIMSON).glide(14));
					if (axe != null) axe.glideAt(level, new Vec3(at.x, at.y + 1.1, at.z));
					for (int i = 0; i < 6; i++) {
						double a = i / 6.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 1.2, at.y + 1.0, at.z + Math.sin(a) * 1.2);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:paper", spot, 0f, 0f,
							KitCore.Pose.sized(0.7f), KitCore.Style.glowing(VN_PALE).glide(6));
						if (p != null) pages.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.2, at.z), 5.0, 4.0, 60, 5,
						false, KitCore.Look.dust(VN_DEEP, 1.3f)));
				}
				if (t >= 4 && t % 2 == 0) {
					for (int i = 0; i < pages.size(); i++) {
						pages.get(i).glideAt(level, pageAt(i, t), t * 24.0f + i * 50.0f, 0f, true);
					}
					if (t % 8 == 0 && axe != null) {
						float grow = 1.7f + (t / 70.0f) * 0.5f;
						axe.poseDirect(level, KitCore.Pose.sized(grow)
							.turned(KitCore.quat(1.0f, 0.0f, 0.0f, 0.25f)), 8);
						KitCore.puffAt(level, KitCore.Look.of("minecraft:crit").spread(0.5, 0.2, 0.5).speed(0.05).count(4),
							new Vec3(at.x, at.y + 1.1, at.z));
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.anvil.land", 0.5f, 5.0f),
						KitCore.hit(0, "item.goat_horn.sound.0", 0.5f, 5.0f),
						KitCore.hit(3, "entity.vindicator.ambient", 0.5f, 5.0f)));
					Vec3 c = new Vec3(at.x, at.y + 1.1, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:crit").spread(1.2, 1.2, 1.2).speed(0.12).count(34), c);
					KitCore.puffAt(level, KitCore.Look.dust(VN_CRIMSON, 1.6f).spread(1.2, 1.2, 1.2).count(28), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.dust(VN_PALE, 1.2f)));
				}
				if (sound != null && !sound.tick(level, new Vec3(root.x, root.y + 1.2, root.z))) sound = null;
			}

			@Override
			void clean(ServerLevel level) {
				if (axe != null) { axe.removeAt(level); axe = null; }
				for (KitCore.Prop p : pages) p.removeAt(level);
				pages.clear();
			}
		};
	}

	// ---- WITCH ----
	static final int WT_VIOLET = 0x8A3FD0;
	static final int WT_ACID = 0x7CE04A;
	static final int WT_PALE = 0xD8F0B0;

	static KitRite witchRite() {
		return new Show(104, Vec3.ZERO) {
			KitCore.Prop cauldron;
			final List<KitCore.Prop> flasks = new ArrayList<>();

			@Override
			String id() {
				return "witch_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "block.brewing_stand.brew", 0.5f, 4.0f),
					KitCore.roll(4, "block.cauldron.fill", 0.6f, 3.5f, 3, 8, 0.04f),
					KitCore.hit(20, "entity.witch.celebrate", 0.55f, 4.0f));
			}

			Vec3 flaskAt(int i, int t, Vec3 at) {
				double a = i * 2.4 + t * 0.16;
				double k = Math.max(0.0, Math.min(1.0, (t - 24) / 50.0));
				double r = 3.4 - k * 2.9;
				return new Vec3(at.x + Math.cos(a) * r, at.y + 3.2 - k * 1.3, at.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					cauldron = KitCore.spawnBlockAt(level, "minecraft:cauldron", new Vec3(at.x, at.y + 1.6, at.z), 0f, 0f,
						KitCore.Pose.blockCentred(1.0f, 1.0f, 1.0f), KitCore.Style.glowing(WT_VIOLET).glide(10));
					if (cauldron != null) cauldron.glideAt(level, new Vec3(at.x, at.y + 0.5, at.z));
					KitCore.drawAt(level, KitCore.Look.dust(WT_VIOLET, 1.3f),
						KitCore.ring(new Vec3(at.x, at.y + 0.2, at.z), 2.6, 22, 0.0));
				}
				if (t == 14) {
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:witch", WT_VIOLET).spread(0.5, 0.4, 0.5).speed(0.08).count(18),
						new Vec3(at.x, at.y + 1.4, at.z));
				}
				if (t == 24) {
					for (int i = 0; i < 5; i++) {
						double a = i * 2.4;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 3.4, at.y + 3.2, at.z + Math.sin(a) * 3.4);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:potion", spot, 0f, 0f,
							KitCore.Pose.sized(0.75f), KitCore.Style.glowing(i % 2 == 0 ? WT_VIOLET : WT_ACID).glide(5));
						if (p != null) flasks.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.4, at.z), 4.4, 3.5, 52, 4, true,
						KitCore.Look.tinted("minecraft:entity_effect", WT_VIOLET)));
				}
				if (t >= 24 && t <= 74 && t % 2 == 0) {
					for (int i = 0; i < flasks.size(); i++) {
						flasks.get(i).glideAt(level, flaskAt(i, t, at), t * 30.0f + i * 50.0f, 0f, true);
					}
					if (t % 8 == 0) {
						int col = t < 48 ? WT_VIOLET : WT_ACID;
						KitCore.puffAt(level, KitCore.Look.tinted("minecraft:witch", col).spread(0.7, 0.5, 0.7).speed(0.07).count(8),
							new Vec3(at.x, at.y + 1.6, at.z));
					}
				}
				if (t == 56) {
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:cloud", WT_ACID).spread(0.8, 0.5, 0.8).speed(0.05).count(10),
						new Vec3(at.x, at.y + 1.5, at.z));
				}
				if (t == 80) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "block.brewing_stand.brew", 0.5f, 4.0f, 5, 5, 0.08f),
						KitCore.hit(12, "block.brewing_stand.brew", 0.4f, 5.0f),
						KitCore.hit(24, "entity.witch.ambient", 0.5f, 4.5f)));
					if (cauldron != null) cauldron.poseDirect(level, KitCore.Pose.blockCentred(1.15f, 1.15f, 1.15f), 10);
				}
				if (t == 92) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.cauldron.empty", 0.35f, 5.0f),
						KitCore.hit(0, "entity.lightning_bolt.thunder", 0.8f, 4.0f),
						KitCore.hit(4, "entity.witch.celebrate", 0.5f, 5.0f)));
					Vec3 top = new Vec3(at.x, at.y + 1.8, at.z);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:witch", WT_ACID).spread(1.3, 1.2, 1.3).speed(0.14).count(34), top);
					KitCore.puffAt(level, KitCore.Look.dust(WT_PALE, 1.6f).spread(1.1, 1.1, 1.1).count(26), top);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.tinted("minecraft:witch", WT_VIOLET)));
					for (KitCore.Prop p : flasks) p.removeAt(level);
					flasks.clear();
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 1.8, at.z);
				KitCore.puffAt(level, KitCore.Look.tinted("minecraft:entity_effect", WT_ACID).spread(1.0, 1.2, 1.0).speed(0.1).count(24), c);
				KitCore.sound(level, "entity.witch.celebrate", c, 5.0f, 0.6f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				if (cauldron != null) { cauldron.removeAt(level); cauldron = null; }
				for (KitCore.Prop p : flasks) p.removeAt(level);
				flasks.clear();
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude witchPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			KitCore.Prop cauldron;
			final List<KitCore.Prop> flasks = new ArrayList<>();
			KitCore.Playing sound;

			Vec3 flaskAt(int i, int t) {
				double a = i / 4.0 * KitCore.TAU + t * 0.11;
				double r = 2.6 + (t / 70.0) * 0.6;
				return new Vec3(root.x + Math.cos(a) * r, root.y + 2.0 + (i % 2) * 0.6, root.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.brewing_stand.brew", 0.5f, 4.5f),
						KitCore.roll(2, "block.cauldron.fill", 0.6f, 3.5f, 3, 8, 0.05f),
						KitCore.hit(28, "entity.witch.celebrate", 0.55f, 4.5f)));
					cauldron = KitCore.spawnBlockAt(level, "minecraft:cauldron", new Vec3(at.x, at.y - 1.6, at.z), 0f, 0f,
						KitCore.Pose.blockCentred(1.0f, 1.0f, 1.0f), KitCore.Style.glowing(WT_ACID).glide(10));
					if (cauldron != null) cauldron.glideAt(level, new Vec3(at.x, at.y + 0.8, at.z));
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 2.6, at.y + 2.0, at.z + Math.sin(a) * 2.6);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:potion", spot, 0f, 0f,
							KitCore.Pose.sized(0.75f), KitCore.Style.glowing(i % 2 == 0 ? WT_VIOLET : WT_ACID).glide(5));
						if (p != null) flasks.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.6, at.z), 4.8, 4.0, 62, 5, false,
						KitCore.Look.tinted("minecraft:entity_effect", WT_ACID)));
				}
				if (t >= 2 && t % 2 == 0) {
					for (int i = 0; i < flasks.size(); i++) {
						flasks.get(i).glideAt(level, flaskAt(i, t), t * 30.0f + i * 55.0f, 0f, true);
					}
					if (t % 6 == 0) {
						KitCore.puffAt(level, KitCore.Look.tinted("minecraft:cloud", WT_ACID).spread(0.6, 0.3, 0.6).speed(0.04).count(4),
							new Vec3(at.x, at.y + 1.8, at.z));
					}
					if (t % 12 == 0 && cauldron != null) {
						float grow = 1.0f + (t / 70.0f) * 0.25f;
						cauldron.poseDirect(level, KitCore.Pose.blockCentred(grow, grow, grow), 12);
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.cauldron.empty", 0.35f, 5.0f),
						KitCore.hit(0, "entity.witch.ambient", 0.5f, 5.0f),
						KitCore.hit(3, "entity.lightning_bolt.thunder", 0.8f, 4.5f)));
					Vec3 top = new Vec3(at.x, at.y + 2.0, at.z);
					KitCore.puffAt(level, KitCore.Look.tinted("minecraft:witch", WT_ACID).spread(1.2, 1.2, 1.2).speed(0.14).count(34), top);
					KitCore.puffAt(level, KitCore.Look.dust(WT_PALE, 1.6f).spread(1.2, 1.2, 1.2).count(26), top);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.tinted("minecraft:witch", WT_VIOLET)));
				}
				if (sound != null && !sound.tick(level, new Vec3(root.x, root.y + 1.8, root.z))) sound = null;
			}

			@Override
			void clean(ServerLevel level) {
				if (cauldron != null) { cauldron.removeAt(level); cauldron = null; }
				for (KitCore.Prop p : flasks) p.removeAt(level);
				flasks.clear();
			}
		};
	}

	// ---- WOLF ----
	static final int WL_MOON = 0xCFE0FF;
	static final int WL_EMBER = 0xFF8A3A;
	static final int WL_PALE = 0xFFD8B0;

	static KitRite wolfRite() {
		return new Show(100, Vec3.ZERO) {
			final List<KitCore.Prop> stakes = new ArrayList<>();
			final List<KitCore.Prop> feet = new ArrayList<>();

			@Override
			String id() {
				return "wolf_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "entity.wolf.ambient", 0.6f, 4.5f),
					KitCore.roll(2, "block.bone_block.place", 0.6f, 3.5f, 4, 7, 0.05f),
					KitCore.hit(22, "entity.wolf.growl", 0.55f, 4.0f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 5; i++) {
						double a = i / 5.0 * KitCore.TAU + 0.3;
						Vec3 foot = new Vec3(at.x + Math.cos(a) * 3.2, at.y - 1.4, at.z + Math.sin(a) * 3.2);
						String body = i % 2 == 0 ? "minecraft:bone_block" : "minecraft:snow_block";
						KitCore.Prop p = KitCore.spawnBlockAt(level, body, foot, 0f, 0f,
							KitCore.Pose.block(0.4f, 2.0f, 0.4f), KitCore.Style.glowing(WL_MOON).glide(8));
						if (p != null) {
							p.glideAt(level, new Vec3(foot.x, at.y + 1.0, foot.z));
							stakes.add(p);
						}
					}
				}
				if (t == 18) {
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 4.0, at.y + 2.4, at.z + Math.sin(a) * 4.0);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:rabbit_foot", spot, 0f, 0f,
							KitCore.Pose.sized(0.85f), KitCore.Style.glowing(WL_MOON).glide(5));
						if (p != null) feet.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.0, at.z), 4.8, 4.0, 64, 5, true,
						KitCore.Look.dust(WL_MOON, 1.4f)));
				}
				if (t >= 20 && t % 2 == 0 && t < 84) {
					double k = Math.max(0.0, Math.min(1.0, (t - 20) / 64.0));
					for (int i = 0; i < feet.size(); i++) {
						double a = i / 4.0 * KitCore.TAU + t * 0.12;
						double r = 4.0 - k * 3.2;
						feet.get(i).glideAt(level, new Vec3(at.x + Math.cos(a) * r, at.y + 2.4 - k * 0.6,
							at.z + Math.sin(a) * r), t * 26.0f + i * 50.0f, 0f, true);
					}
					if (t % 10 == 0) {
						KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 2.0 + k * 2.5, 18,
							KitCore.Look.dust(WL_MOON, 1.2f)));
					}
				}
				if (t == 84) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.wolf.howl", 0.55f, 5.0f),
						KitCore.roll(4, "entity.wolf.pant", 0.6f, 3.5f, 3, 8, 0.05f),
						KitCore.hit(28, "entity.wolf.ambient", 0.6f, 5.0f)));
					Vec3 c = new Vec3(at.x, at.y + 2.2, at.z);
					KitCore.puffAt(level, KitCore.Look.dust(WL_MOON, 1.7f).spread(1.5, 1.3, 1.5).count(34), c);
					KitCore.puffAt(level, KitCore.Look.dust(WL_EMBER, 1.6f).spread(1.4, 1.3, 1.4).count(30), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.dust(WL_EMBER, 1.4f)));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 1.6, at.z);
				KitCore.puffAt(level, KitCore.Look.dust(WL_PALE, 1.6f).spread(1.2, 1.2, 1.2).speed(0.1).count(24), c);
				KitCore.sound(level, "entity.wolf.howl", c, 5.0f, 0.6f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : stakes) p.removeAt(level);
				stakes.clear();
				for (KitCore.Prop p : feet) p.removeAt(level);
				feet.clear();
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude wolfPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			final List<KitCore.Prop> shadows = new ArrayList<>();
			KitCore.Playing sound;

			Vec3 shadowAt(int i, int t) {
				double a = i / 3.0 * KitCore.TAU + t * 0.14;
				double k = Math.max(0.0, Math.min(1.0, t / 70.0));
				double r = 4.6 - k * 3.4;
				return new Vec3(root.x + Math.cos(a) * r, root.y + 0.4, root.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.wolf.growl", 0.55f, 4.5f),
						KitCore.roll(2, "entity.wolf.step", 0.6f, 3.5f, 6, 6, 0.05f),
						KitCore.hit(30, "entity.wolf.howl", 0.55f, 5.0f)));
					for (int i = 0; i < 3; i++) {
						double a = i / 3.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 4.6, at.y + 0.4, at.z + Math.sin(a) * 4.6);
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:black_wool", spot, 0f, 0f,
							KitCore.Pose.blockCentred(0.5f, 0.7f, 1.1f), KitCore.Style.glowing(WL_MOON).glide(5));
						if (p != null) shadows.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.0, at.z), 5.0, 3.5, 62, 5, true,
						KitCore.Look.dust(WL_MOON, 1.3f)));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.max(0.0, Math.min(1.0, t / 70.0));
					for (int i = 0; i < shadows.size(); i++) {
						double a = i / 3.0 * KitCore.TAU + t * 0.14;
						shadows.get(i).glideAt(level, shadowAt(i, t),
							(float) Math.toDegrees(a) + 90.0f, 0f, true);
					}
					if (t % 10 == 0) {
						KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 2.0 + k * 2.5, 16,
							KitCore.Look.dust(WL_MOON, 1.2f)));
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.of("minecraft:smoke").spread(0.6, 0.2, 0.6).speed(0.05).count(4),
							new Vec3(at.x, at.y + 0.3, at.z));
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.wolf.ambient", 0.6f, 5.0f),
						KitCore.hit(0, "entity.wolf.hurt", 0.6f, 5.0f),
						KitCore.roll(2, "entity.wolf.ambient", 0.6f, 4.5f, 4, 2, 0.08f)));
					Vec3 c = new Vec3(at.x, at.y + 1.0, at.z);
					KitCore.puffAt(level, KitCore.Look.dust(WL_MOON, 1.6f).spread(1.4, 1.2, 1.4).speed(0.14).count(34), c);
					KitCore.puffAt(level, KitCore.Look.dust(WL_EMBER, 1.6f).spread(1.4, 1.2, 1.4).count(30), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.dust(WL_EMBER, 1.4f)));
					KitCore.sound(level, "entity.wolf.howl", c, 5.0f, 0.6f);
				}
				if (sound != null && !sound.tick(level, new Vec3(root.x, root.y + 1.0, root.z))) sound = null;
			}

			@Override
			void clean(ServerLevel level) {
				for (KitCore.Prop p : shadows) p.removeAt(level);
				shadows.clear();
			}
		};
	}

	// ---- WITHER SKELETON ----
	static final int WS_BLIGHT = 0x7ED957;
	static final int WS_PALE = 0xE8F0D8;

	static KitRite witherSkeletonRite() {
		return new Show(104, Vec3.ZERO) {
			final List<KitCore.Prop> posts = new ArrayList<>();
			final List<KitCore.Prop> skulls = new ArrayList<>();
			KitCore.Prop sword;

			@Override
			String id() {
				return "wither_skeleton_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "entity.wither_skeleton.ambient", 0.55f, 4.5f),
					KitCore.roll(4, "block.blackstone.place", 0.55f, 3.5f, 5, 7, 0.05f),
					KitCore.hit(16, "block.soul_sand.place", 0.5f, 4.0f));
			}

			Vec3 skullAt(int i, int t, Vec3 at) {
				double a = i / 3.0 * KitCore.TAU + t * 0.1;
				double k = Math.max(0.0, Math.min(1.0, (t - 24) / 48.0));
				double r = 3.4 - k * 3.0;
				return new Vec3(at.x + Math.cos(a) * r, at.y + 3.2 - k * 1.0, at.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 6; i++) {
						double a = i / 6.0 * KitCore.TAU + 0.3;
						Vec3 foot = new Vec3(at.x + Math.cos(a) * 3.1, at.y - 1.4, at.z + Math.sin(a) * 3.1);
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:blackstone", foot, 0f, 0f,
							KitCore.Pose.block(0.5f, 2.4f, 0.5f), KitCore.Style.glowing(WS_BLIGHT).glide(8));
						if (p != null) {
							p.glideAt(level, new Vec3(foot.x, at.y + 1.2, foot.z));
							posts.add(p);
						}
					}
				}
				if (t == 16) {
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.4, at.z), 4.8, 4.5, 68, 5, true,
						KitCore.Look.of("minecraft:soul_fire_flame")));
					KitCore.drawAt(level, KitCore.Look.dust(WS_BLIGHT, 1.3f),
						KitCore.ring(new Vec3(at.x, at.y + 0.2, at.z), 2.8, 24, 0.0));
				}
				if (t == 24) {
					for (int i = 0; i < 3; i++) {
						double a = i / 3.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 3.4, at.y + 3.2, at.z + Math.sin(a) * 3.4);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:wither_skeleton_skull", spot, 0f, 0f,
							KitCore.Pose.sized(1.1f), KitCore.Style.glowing(WS_BLIGHT).glide(5));
						if (p != null) skulls.add(p);
					}
				}
				if (t >= 24 && t <= 72 && t % 2 == 0) {
					for (int i = 0; i < skulls.size(); i++) {
						skulls.get(i).glideAt(level, skullAt(i, t, at), t * 24.0f + i * 60.0f, 0f, true);
					}
				}
				if (t == 44) {
					KitCore.Pose pose = KitCore.Pose.sized(1.9f)
						.turned(KitCore.quat(0.0f, 0.0f, 1.0f, (float) Math.PI));
					sword = KitCore.spawnItemAt(level, "minecraft:iron_sword", new Vec3(at.x, at.y + 6.0, at.z), 0f, 0f,
						pose, KitCore.Style.glowing(WS_PALE).glide(10));
					if (sword != null) sword.glideAt(level, new Vec3(at.x, at.y + 1.7, at.z));
				}
				if (t == 72) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "entity.wither.spawn", 0.5f, 3.0f, 3, 10, 0.06f),
						KitCore.hit(16, "item.armor.equip_iron", 0.6f, 3.5f),
						KitCore.hit(30, "item.goat_horn.sound.7", 0.5f, 4.5f)));
					Vec3 core = new Vec3(at.x, at.y + 1.7, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:soul_fire_flame").spread(1.0, 1.0, 1.0).speed(0.1).count(24), core);
					KitCore.puffAt(level, KitCore.Look.dust(WS_BLIGHT, 1.5f).spread(1.0, 1.0, 1.0).count(20), core);
					KitCore.stageAt(level, new KitCore.Column(new Vec3(at.x, at.y + 0.1, at.z), 3.4, 0.6, 22, 12,
						KitCore.Look.of("minecraft:soul_fire_flame")));
				}
				if (t == 90) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.wither_skeleton.hurt", 0.5f, 5.0f),
						KitCore.hit(0, "block.blastfurnace.firecharge", 0.6f, 4.5f),
						KitCore.roll(2, "block.fire.ambient", 0.5f, 4.0f, 4, 3, 0.06f)));
					Vec3 core = new Vec3(at.x, at.y + 1.7, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:soul_fire_flame").spread(1.3, 1.2, 1.3).speed(0.15).count(34), core);
					KitCore.puffAt(level, KitCore.Look.dust(WS_BLIGHT, 1.6f).spread(1.2, 1.2, 1.2).count(26), core);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.of("minecraft:soul_fire_flame")));
					for (KitCore.Prop p : skulls) p.removeAt(level);
					skulls.clear();
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 1.6, at.z);
				KitCore.puffAt(level, KitCore.Look.of("minecraft:soul_fire_flame").spread(1.0, 1.2, 1.0).speed(0.1).count(26), c);
				KitCore.puffAt(level, KitCore.Look.dust(WS_BLIGHT, 1.4f).spread(1.0, 1.2, 1.0).count(20), c);
				KitCore.sound(level, "entity.wither_skeleton.ambient", c, 5.0f, 0.5f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : posts) p.removeAt(level);
				posts.clear();
				for (KitCore.Prop p : skulls) p.removeAt(level);
				skulls.clear();
				if (sword != null) { sword.removeAt(level); sword = null; }
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude witherSkeletonPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			KitCore.Prop sword;
			final List<KitCore.Prop> skulls = new ArrayList<>();
			KitCore.Playing sound;

			Vec3 skullAt(int i, int t) {
				double a = i / 3.0 * KitCore.TAU - t * 0.12;
				double r = 2.0 + (t / 70.0) * 1.6;
				return new Vec3(root.x + Math.cos(a) * r, root.y + 2.2 + (i % 2) * 0.6, root.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.wither_skeleton.ambient", 0.55f, 4.5f),
						KitCore.roll(2, "block.fire.ambient", 0.5f, 3.5f, 4, 8, 0.05f),
						KitCore.hit(30, "item.goat_horn.sound.7", 0.5f, 4.5f)));
					Vec3 from = KitCore.ahead(new Vec3(at.x, at.y + 0.15, at.z), new double[] {0.0, 1.0}, -6.0);
					Vec3 to = KitCore.ahead(new Vec3(at.x, at.y + 0.15, at.z), new double[] {0.0, 1.0}, 6.0);
					KitCore.drawAt(level, KitCore.Look.dust(WS_BLIGHT, 1.4f), KitCore.line(from, to, 22));
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.4, at.z), 5.0, 4.5, 62, 5, true,
						KitCore.Look.of("minecraft:soul_fire_flame")));
					KitCore.Pose pose = KitCore.Pose.sized(1.8f)
						.turned(KitCore.quat(0.0f, 0.0f, 1.0f, (float) Math.PI));
					sword = KitCore.spawnItemAt(level, "minecraft:iron_sword", new Vec3(at.x, at.y - 1.4, at.z), 0f, 0f,
						pose, KitCore.Style.glowing(WS_PALE).glide(12));
					if (sword != null) sword.glideAt(level, new Vec3(at.x, at.y + 1.7, at.z));
					for (int i = 0; i < 3; i++) {
						double a = i / 3.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 2.0, at.y + 2.2, at.z + Math.sin(a) * 2.0);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:wither_skeleton_skull", spot, 0f, 0f,
							KitCore.Pose.sized(1.0f), KitCore.Style.glowing(WS_BLIGHT).glide(5));
						if (p != null) skulls.add(p);
					}
				}
				if (t >= 2 && t % 2 == 0) {
					for (int i = 0; i < skulls.size(); i++) {
						skulls.get(i).glideAt(level, skullAt(i, t), t * 25.0f + i * 55.0f, 0f, true);
					}
					if (t % 8 == 0) {
						Vec3 from = KitCore.ahead(new Vec3(at.x, at.y + 0.15, at.z), new double[] {0.0, 1.0}, -6.0);
						Vec3 to = KitCore.ahead(new Vec3(at.x, at.y + 0.15, at.z), new double[] {0.0, 1.0}, 6.0);
						KitCore.drawAt(level, KitCore.Look.of("minecraft:soul_fire_flame"), KitCore.line(from, to, 22));
						KitCore.puffAt(level, KitCore.Look.dust(WS_BLIGHT, 1.3f).spread(0.5, 0.3, 0.5).speed(0.05).count(4),
							new Vec3(at.x, at.y + 1.7, at.z));
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.wither_skeleton.hurt", 0.5f, 5.0f),
						KitCore.hit(0, "block.blastfurnace.firecharge", 0.6f, 4.5f),
						KitCore.roll(2, "entity.wither.spawn", 0.5f, 4.0f, 3, 3, 0.08f)));
					Vec3 c = new Vec3(at.x, at.y + 1.6, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:soul_fire_flame").spread(1.3, 1.3, 1.3).speed(0.15).count(34), c);
					KitCore.puffAt(level, KitCore.Look.dust(WS_BLIGHT, 1.6f).spread(1.2, 1.2, 1.2).count(26), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.of("minecraft:soul_fire_flame")));
				}
				if (sound != null && !sound.tick(level, new Vec3(root.x, root.y + 1.2, root.z))) sound = null;
			}

			@Override
			void clean(ServerLevel level) {
				if (sword != null) { sword.removeAt(level); sword = null; }
				for (KitCore.Prop p : skulls) p.removeAt(level);
				skulls.clear();
			}
		};
	}

	// ---- ZOGLIN ----
	static final int ZG_EMBER = 0xFF7A1A;
	static final int ZG_PALE = 0xFFE0B0;
	static final int ZG_CRIMSON = 0x8A1F1F;

	static KitRite zoglinRite() {
		return new Show(100, Vec3.ZERO) {
			final List<KitCore.Prop> posts = new ArrayList<>();
			final List<KitCore.Prop> fungus = new ArrayList<>();

			@Override
			String id() {
				return "zoglin_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "entity.zoglin.ambient", 0.5f, 4.5f),
					KitCore.roll(4, "block.crimson_stem.place", 0.55f, 3.5f, 4, 8, 0.04f),
					KitCore.hit(22, "item.goat_horn.sound.5", 0.5f, 4.0f));
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 2; i++) {
						double side = i == 0 ? -1.0 : 1.0;
						Vec3 foot = new Vec3(at.x + side * 1.9, at.y - 1.4, at.z);
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:crimson_stem", foot, 0f, 0f,
							KitCore.Pose.block(0.6f, 2.8f, 0.6f), KitCore.Style.glowing(ZG_EMBER).glide(8));
						if (p != null) {
							p.glideAt(level, new Vec3(foot.x, at.y + 1.4, foot.z));
							posts.add(p);
						}
					}
					KitCore.puffAt(level, KitCore.Look.block("minecraft:crimson_nylium").spread(1.4, 0.2, 1.4).speed(0.08).count(10),
						new Vec3(at.x, at.y + 0.1, at.z));
				}
				if (t == 22) {
					for (int i = 0; i < 6; i++) {
						double a = i / 6.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 3.2, at.y + 1.4, at.z + Math.sin(a) * 3.2);
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:warped_fungus", spot, 0f, 0f,
							KitCore.Pose.sized(0.8f), KitCore.Style.glowing(ZG_EMBER).glide(4));
						if (p != null) {
							p.glideAt(level, new Vec3(at.x + Math.cos(a) * 1.2, at.y + 3.2, at.z + Math.sin(a) * 1.2));
							fungus.add(p);
						}
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.6, at.z), 4.4, 4.0, 50, 5, true,
						KitCore.Look.of("minecraft:flame")));
				}
				if (t >= 22 && t <= 64 && t % 3 == 0) {
					for (KitCore.Prop p : fungus) {
						Vec3 pos = p.positionAt(level);
						if (pos != null) {
							KitCore.puffAt(level, KitCore.Look.of("minecraft:flame").spread(0.2, 0.2, 0.2).speed(0.03).count(2),
								KitCore.up(pos, 0.3));
						}
					}
					if (t == 64) {
						for (KitCore.Prop p : fungus) p.removeAt(level);
						fungus.clear();
					}
				}
				if (t == 74) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "entity.zoglin.step", 0.5f, 4.5f, 6, 3, 0.05f),
						KitCore.hit(18, "block.wood.break", 0.5f, 5.0f),
						KitCore.hit(22, "entity.zoglin.attack", 0.5f, 5.0f)));
					Vec3 from = KitCore.ahead(new Vec3(at.x, at.y + 0.15, at.z), new double[] {0.0, 1.0}, -1.0);
					Vec3 to = KitCore.ahead(new Vec3(at.x, at.y + 0.15, at.z), new double[] {0.0, 1.0}, 6.5);
					KitCore.drawAt(level, KitCore.Look.dust(ZG_EMBER, 1.5f), KitCore.line(from, to, 26));
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.of("minecraft:flame")));
				}
				if (t == 88) {
					Vec3 c = new Vec3(at.x, at.y + 1.4, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:flame").spread(1.3, 1.2, 1.3).speed(0.15).count(34), c);
					KitCore.puffAt(level, KitCore.Look.dust(ZG_PALE, 1.5f).spread(1.2, 1.0, 1.2).count(24), c);
					KitCore.puffAt(level, KitCore.Look.dust(ZG_CRIMSON, 1.4f).spread(1.4, 0.6, 1.4).count(24),
						new Vec3(at.x, at.y + 0.4, at.z));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 1.5, at.z);
				KitCore.puffAt(level, KitCore.Look.of("minecraft:flame").spread(1.0, 1.2, 1.0).speed(0.1).count(24), c);
				KitCore.sound(level, "entity.zoglin.ambient", c, 5.0f, 0.6f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : posts) p.removeAt(level);
				posts.clear();
				for (KitCore.Prop p : fungus) p.removeAt(level);
				fungus.clear();
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude zoglinPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			KitCore.Playing sound;

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.zoglin.ambient", 0.5f, 4.5f),
						KitCore.roll(2, "entity.zoglin.step", 0.5f, 4.5f, 6, 5, 0.05f),
						KitCore.hit(30, "item.goat_horn.sound.5", 0.5f, 4.5f)));
					Vec3 from = KitCore.ahead(new Vec3(at.x, at.y + 0.15, at.z), new double[] {0.0, 1.0}, -7.0);
					Vec3 to = KitCore.ahead(new Vec3(at.x, at.y + 0.15, at.z), new double[] {0.0, 1.0}, 2.0);
					KitCore.drawAt(level, KitCore.Look.dust(ZG_EMBER, 1.5f), KitCore.line(from, to, 26));
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.4, at.z), 5.0, 4.5, 62, 5, true,
						KitCore.Look.of("minecraft:flame")));
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 5.0, 30,
						KitCore.Look.dust(ZG_CRIMSON, 1.3f)));
				}
				if (t >= 2 && t % 4 == 0 && t < 62) {
					double k = t / 70.0;
					Vec3 spot = KitCore.ahead(new Vec3(at.x, at.y + 0.4, at.z), new double[] {0.0, 1.0}, -6.0 + k * 8.0);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:flame").spread(0.5, 0.4, 0.5).speed(0.1).count(6), spot);
					KitCore.puffAt(level, KitCore.Look.dust(ZG_EMBER, 1.3f).spread(0.6, 0.4, 0.6).speed(0.08).count(6), spot);
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.wood.break", 0.5f, 5.0f),
						KitCore.hit(0, "entity.zoglin.attack", 0.5f, 5.0f),
						KitCore.roll(2, "entity.zoglin.step", 0.5f, 4.5f, 4, 2, 0.07f)));
					Vec3 c = new Vec3(at.x, at.y + 1.4, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:flame").spread(1.4, 1.3, 1.4).speed(0.16).count(36), c);
					KitCore.puffAt(level, KitCore.Look.dust(ZG_PALE, 1.6f).spread(1.2, 1.1, 1.2).count(26), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.of("minecraft:flame")));
				}
				if (sound != null && !sound.tick(level, new Vec3(root.x, root.y + 1.2, root.z))) sound = null;
			}
		};
	}

	// ---- ZOMBIFIED PIGLIN ----
	static final int ZP_WRATH = 0xD83A2A;
	static final int ZP_PALE = 0xFFD8B0;
	static final int ZP_GOLD = 0xE8B040;

	static KitRite zombifiedPiglinRite() {
		return new Show(100, Vec3.ZERO) {
			final List<KitCore.Prop> posts = new ArrayList<>();
			final List<KitCore.Prop> swords = new ArrayList<>();

			@Override
			String id() {
				return "zombified_piglin_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "entity.zombified_piglin.ambient", 0.55f, 4.5f),
					KitCore.roll(2, "block.nether_bricks.place", 0.6f, 3.5f, 4, 7, 0.05f),
					KitCore.hit(20, "entity.zombified_piglin.angry", 0.55f, 4.5f));
			}

			Vec3 swordAt(int i, int t, Vec3 at) {
				double a = i / 4.0 * KitCore.TAU + t * 0.1;
				double k = Math.max(0.0, Math.min(1.0, (t - 18) / 62.0));
				double r = 3.8 - k * 2.6;
				return new Vec3(at.x + Math.cos(a) * r, at.y + 4.4 - k * 2.2, at.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU + 0.4;
						Vec3 foot = new Vec3(at.x + Math.cos(a) * 3.1, at.y - 1.5, at.z + Math.sin(a) * 3.1);
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:red_nether_bricks", foot, 0f, 0f,
							KitCore.Pose.block(0.55f, 2.4f, 0.55f), KitCore.Style.glowing(ZP_WRATH).glide(8));
						if (p != null) {
							p.glideAt(level, new Vec3(foot.x, at.y + 1.2, foot.z));
							posts.add(p);
						}
					}
					KitCore.drawAt(level, KitCore.Look.dust(ZP_WRATH, 1.4f),
						KitCore.ring(new Vec3(at.x, at.y + 0.15, at.z), 3.0, 24, 0.0));
				}
				if (t == 18) {
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 3.8, at.y + 4.4, at.z + Math.sin(a) * 3.8);
						KitCore.Pose pose = KitCore.Pose.sized(1.5f)
							.turned(KitCore.quat(0.0f, 0.0f, 1.0f, (float) Math.PI));
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:golden_sword", spot, 0f, 0f, pose,
							KitCore.Style.glowing(ZP_GOLD).glide(5));
						if (p != null) swords.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.0, at.z), 4.8, 4.5, 62, 5, true,
						KitCore.Look.of("minecraft:flame")));
				}
				if (t >= 20 && t % 2 == 0 && t < 84) {
					for (int i = 0; i < swords.size(); i++) {
						swords.get(i).glideAt(level, swordAt(i, t, at), t * 28.0f + i * 50.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.of("minecraft:flame").spread(0.5, 0.4, 0.5).speed(0.05).count(4),
							new Vec3(at.x, at.y + 0.6, at.z));
						KitCore.puffAt(level, KitCore.Look.dust(ZP_WRATH, 1.3f).spread(0.6, 0.4, 0.6).speed(0.04).count(4),
							new Vec3(at.x, at.y + 2.0, at.z));
					}
				}
				if (t == 84) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "item.armor.equip_gold", 0.65f, 3.5f, 4, 6, 0.06f),
						KitCore.hit(16, "item.trident.throw", 0.55f, 4.5f),
						KitCore.hit(30, "entity.zombified_piglin.angry", 0.5f, 5.0f)));
					Vec3 c = new Vec3(at.x, at.y + 2.2, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:flame").spread(1.4, 1.3, 1.4).speed(0.15).count(34), c);
					KitCore.puffAt(level, KitCore.Look.dust(ZP_WRATH, 1.7f).spread(1.4, 1.3, 1.4).count(30), c);
					KitCore.puffAt(level, KitCore.Look.dust(ZP_PALE, 1.4f).spread(1.2, 1.2, 1.2).count(22), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.0, 22,
						KitCore.Look.of("minecraft:flame")));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 1.6, at.z);
				KitCore.puffAt(level, KitCore.Look.dust(ZP_WRATH, 1.6f).spread(1.2, 1.2, 1.2).speed(0.1).count(26), c);
				KitCore.sound(level, "entity.zombified_piglin.ambient", c, 5.0f, 0.6f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : posts) p.removeAt(level);
				posts.clear();
				for (KitCore.Prop p : swords) p.removeAt(level);
				swords.clear();
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude zombifiedPiglinPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			final List<KitCore.Prop> blades = new ArrayList<>();
			KitCore.Playing sound;

			Vec3 bladeAt(int i, int t) {
				double a = i / 4.0 * KitCore.TAU + t * 0.12;
				double k = Math.max(0.0, Math.min(1.0, t / 70.0));
				double r = 3.8 - k * 2.8;
				return new Vec3(root.x + Math.cos(a) * r, root.y + 3.8 - k * 1.6, root.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.zombified_piglin.ambient", 0.55f, 4.5f),
						KitCore.roll(2, "entity.blaze.shoot", 0.55f, 3.5f, 4, 7, 0.05f),
						KitCore.hit(30, "entity.zombified_piglin.angry", 0.5f, 5.0f)));
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 3.8, at.y + 3.8, at.z + Math.sin(a) * 3.8);
						KitCore.Pose pose = KitCore.Pose.sized(1.5f)
							.turned(KitCore.quat(0.0f, 0.0f, 0.6f, (float) Math.PI));
						KitCore.Prop p = KitCore.spawnItemAt(level, "minecraft:golden_sword", spot, 0f, 0f, pose,
							KitCore.Style.glowing(ZP_WRATH).glide(5));
						if (p != null) blades.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.8, at.z), 5.0, 4.0, 62, 5, true,
						KitCore.Look.of("minecraft:flame")));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.max(0.0, Math.min(1.0, t / 70.0));
					for (int i = 0; i < blades.size(); i++) {
						blades.get(i).glideAt(level, bladeAt(i, t), t * 30.0f + i * 55.0f, 0f, true);
					}
					for (int s = 0; s < 12; s++) {
						if (s % 2 == (t / 2) % 2) {
							double a = s / 12.0 * KitCore.TAU + t * 0.04;
							double r = 3.2 - k * 1.4;
							KitCore.puffAt(level, KitCore.Look.of("minecraft:flame").spread(0.05, 0.05, 0.05).count(1),
								new Vec3(at.x + Math.cos(a) * r, at.y + 0.3, at.z + Math.sin(a) * r));
						}
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "entity.zombified_piglin.angry", 0.5f, 5.0f),
						KitCore.hit(0, "entity.zombified_piglin.hurt", 0.55f, 5.0f),
						KitCore.roll(2, "entity.blaze.shoot", 0.55f, 4.5f, 4, 2, 0.08f)));
					Vec3 c = new Vec3(at.x, at.y + 1.8, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:flame").spread(1.4, 1.3, 1.4).speed(0.15).count(34), c);
					KitCore.puffAt(level, KitCore.Look.dust(ZP_WRATH, 1.7f).spread(1.4, 1.3, 1.4).count(30), c);
					KitCore.puffAt(level, KitCore.Look.dust(ZP_PALE, 1.4f).spread(1.2, 1.2, 1.2).count(22), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.of("minecraft:flame")));
					KitCore.sound(level, "entity.zombified_piglin.ambient", c, 5.0f, 0.6f);
				}
				if (sound != null && !sound.tick(level, new Vec3(root.x, root.y + 1.4, root.z))) sound = null;
			}

			@Override
			void clean(ServerLevel level) {
				for (KitCore.Prop p : blades) p.removeAt(level);
				blades.clear();
			}
		};
	}

	// ---- IRON GOLEM ----
	static final int IG_IRON = 0xB8C0C8;
	static final int IG_STEEL = 0xE8F0F8;

	static KitRite ironWardenRite() {
		return new Show(100, Vec3.ZERO) {
			final List<KitCore.Prop> plates = new ArrayList<>();
			KitCore.Prop head;

			@Override
			String id() {
				return "iron_golem_rite";
			}

			@Override
			KitCore.Note[] openScore() {
				return KitCore.score(
					KitCore.hit(0, "block.anvil.place", 0.55f, 4.5f),
					KitCore.roll(2, "block.iron.place", 0.6f, 3.5f, 4, 8, 0.05f),
					KitCore.hit(22, "block.anvil.use", 0.5f, 4.0f));
			}

			Vec3 plateAt(int i, int t, Vec3 at) {
				double a = i / 4.0 * KitCore.TAU + t * 0.1;
				double k = Math.max(0.0, Math.min(1.0, (t - 20) / 56.0));
				double r = 4.0 - k * 2.75;
				return new Vec3(at.x + Math.cos(a) * r, at.y + 2.2 + k * 0.4, at.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, String dim, Vec3 at, int t) {
				if (t == 0) {
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 4.0, at.y + 2.2, at.z + Math.sin(a) * 4.0);
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:iron_block", spot, 0f, 0f,
							KitCore.Pose.blockCentred(0.38f, 0.38f, 0.38f), KitCore.Style.glowing(IG_IRON).glide(5));
						if (p != null) plates.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 2.2, at.z), 4.8, 4.0, 66, 4, true,
						KitCore.Look.dust(IG_IRON, 1.3f)));
				}
				if (t >= 20 && t % 2 == 0 && t < 80) {
					for (int i = 0; i < plates.size(); i++) {
						plates.get(i).glideAt(level, plateAt(i, t, at), t * 22.0f + i * 60.0f, 0f, true);
					}
					if (t % 14 == 0) {
						KitCore.puffAt(level, KitCore.Look.of("minecraft:crit").spread(0.5, 0.5, 0.5).speed(0.05).count(4),
							new Vec3(at.x, at.y + 2.2, at.z));
					}
				}
				if (t == 60) {
					head = KitCore.spawnBlockAt(level, "minecraft:carved_pumpkin", new Vec3(at.x, at.y + 6.5, at.z), 0f, 0f,
						KitCore.Pose.blockCentred(0.7f, 0.7f, 0.7f), KitCore.Style.glowing(IG_STEEL).glide(12));
					if (head != null) head.glideAt(level, new Vec3(at.x, at.y + 3.3, at.z));
				}
				if (t == 82) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.roll(0, "block.anvil.land", 0.5f, 4.5f, 4, 6, 0.05f),
						KitCore.hit(18, "item.armor.equip_iron", 0.6f, 4.0f),
						KitCore.hit(30, "entity.iron_golem.hurt", 0.5f, 5.0f)));
					Vec3 c = new Vec3(at.x, at.y + 2.4, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:crit").spread(1.2, 1.2, 1.2).speed(0.14).count(30), c);
					KitCore.puffAt(level, KitCore.Look.dust(IG_STEEL, 1.6f).spread(1.2, 1.2, 1.2).count(26), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 7.5, 22,
						KitCore.Look.dust(IG_IRON, 1.4f)));
				}
			}

			@Override
			void finalStep(ServerLevel level, String dim, Vec3 at) {
				Vec3 c = new Vec3(at.x, at.y + 2.4, at.z);
				KitCore.puffAt(level, KitCore.Look.dust(IG_STEEL, 1.6f).spread(1.0, 1.2, 1.0).speed(0.1).count(24), c);
				KitCore.sound(level, "entity.iron_golem.ambient", c, 5.0f, 0.5f);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				for (KitCore.Prop p : plates) p.removeAt(level);
				plates.clear();
				if (head != null) { head.removeAt(level); head = null; }
				super.cleanUp(level);
			}
		};
	}

	static Phases.Prelude ironWardenPrelude() {
		return new PreludeBase(70) {
			Vec3 root;
			KitCore.Prop core;
			final List<KitCore.Prop> plates = new ArrayList<>();
			KitCore.Playing sound;

			Vec3 plateAt(int i, int t) {
				double a = i / 4.0 * KitCore.TAU + t * 0.09;
				double k = Math.max(0.0, Math.min(1.0, t / 70.0));
				double r = 3.8 - k * 2.6;
				return new Vec3(root.x + Math.cos(a) * r, root.y + 1.4 + k * 0.6, root.z + Math.sin(a) * r);
			}

			@Override
			void step(ServerLevel level, Vec3 at, int t) {
				if (t == 0) {
					root = at.add(0, -0.2, 0);
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.anvil.land", 0.5f, 4.5f),
						KitCore.roll(2, "block.iron.place", 0.6f, 3.5f, 4, 8, 0.05f),
						KitCore.hit(30, "item.armor.equip_iron", 0.6f, 4.5f)));
					core = KitCore.spawnBlockAt(level, "minecraft:iron_block", new Vec3(at.x, at.y - 1.8, at.z), 0f, 0f,
						KitCore.Pose.blockCentred(0.95f, 0.95f, 0.95f), KitCore.Style.glowing(IG_IRON).glide(12));
					if (core != null) core.glideAt(level, new Vec3(at.x, at.y + 1.6, at.z));
					for (int i = 0; i < 4; i++) {
						double a = i / 4.0 * KitCore.TAU;
						Vec3 spot = new Vec3(at.x + Math.cos(a) * 3.8, at.y + 1.4, at.z + Math.sin(a) * 3.8);
						KitCore.Prop p = KitCore.spawnBlockAt(level, "minecraft:iron_block", spot, 0f, 0f,
							KitCore.Pose.blockCentred(0.36f, 0.36f, 0.36f), KitCore.Style.glowing(IG_STEEL).glide(5));
						if (p != null) plates.add(p);
					}
					KitCore.stageAt(level, new KitCore.Vortex(new Vec3(at.x, at.y + 1.6, at.z), 4.8, 4.0, 62, 4, true,
						KitCore.Look.dust(IG_IRON, 1.3f)));
				}
				if (t >= 2 && t % 2 == 0 && t < 62) {
					double k = Math.max(0.0, Math.min(1.0, t / 70.0));
					for (int i = 0; i < plates.size(); i++) {
						plates.get(i).glideAt(level, plateAt(i, t), t * 24.0f + i * 58.0f, 0f, true);
					}
					if (t % 8 == 0) {
						KitCore.puffAt(level, KitCore.Look.of("minecraft:crit").spread(0.5, 0.5, 0.5).speed(0.05).count(4),
							new Vec3(at.x, at.y + 1.6, at.z));
					}
					if (t % 12 == 0 && core != null) {
						float grow = (float) (0.95 + k * 0.25);
						core.poseDirect(level, KitCore.Pose.blockCentred(grow, grow, grow), 6);
					}
				}
				if (t == 62) {
					sound = new KitCore.Playing(KitCore.score(
						KitCore.hit(0, "block.anvil.land", 0.5f, 5.0f),
						KitCore.hit(0, "entity.iron_golem.hurt", 0.5f, 5.0f),
						KitCore.roll(2, "block.iron.break", 0.6f, 4.5f, 4, 2, 0.08f)));
					Vec3 c = new Vec3(at.x, at.y + 1.6, at.z);
					KitCore.puffAt(level, KitCore.Look.of("minecraft:crit").spread(1.3, 1.3, 1.3).speed(0.15).count(32), c);
					KitCore.puffAt(level, KitCore.Look.dust(IG_STEEL, 1.6f).spread(1.2, 1.2, 1.2).count(26), c);
					KitCore.stageAt(level, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z), 6.5, 22,
						KitCore.Look.dust(IG_IRON, 1.4f)));
					KitCore.sound(level, "entity.iron_golem.ambient", c, 5.0f, 0.5f);
				}
				if (sound != null && !sound.tick(level, new Vec3(root.x, root.y + 1.4, root.z))) sound = null;
			}

			@Override
			void clean(ServerLevel level) {
				if (core != null) { core.removeAt(level); core = null; }
				for (KitCore.Prop p : plates) p.removeAt(level);
				plates.clear();
			}
		};
	}

	abstract static class PreludeBase implements Phases.Prelude {
		final int ticks;

		PreludeBase(int ticks) {
			this.ticks = ticks;
		}

		@Override
		public int ticks() {
			return ticks;
		}

		ServerLevel lastLevel;

		abstract void step(ServerLevel level, Vec3 at, int t);

		void clean(ServerLevel level) {
		}

		@Override
		public void tick(ServerLevel level, Vec3 at, int t) {
			lastLevel = level;
			step(level, at, t);
		}

		@Override
		public void cleanUp() {
			if (lastLevel != null) {
				clean(lastLevel);
				lastLevel = null;
			}
		}
	}

}
