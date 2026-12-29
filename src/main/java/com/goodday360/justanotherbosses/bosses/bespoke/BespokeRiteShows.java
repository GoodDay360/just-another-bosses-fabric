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
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Exact ports of the bespoke bosses' own rite cinematics from {@code rust/src/bosses/}
 * (QuiverFills, UnspokenRite, RaidAnswers, UnyokedBreaksFree, StallRises) plus the Hollow Lord's
 * custom flesh-assembly arrival/death bursts.
 */
final class BespokeRiteShows {
	private static final double TAU = Math.PI * 2.0;

	private BespokeRiteShows() {
	}

	interface Show {
		int length();

		void tick(ServerLevel level, String dimension, int t, Rng rng);

		void finale(ServerLevel level, String dimension, Entity boss, Rng rng);

		void cleanUp(ServerLevel level);
	}

	private static Prop block(ServerLevel level, String id, Vec3 at, float yaw, float pitch, Pose pose, Style style) {
		return KitCore.Prop.block(new BespokeHost(level), id, at, yaw, pitch, pose, style);
	}

	private static Prop item(ServerLevel level, String id, Vec3 at, float yaw, float pitch, Pose pose, Style style) {
		return KitCore.Prop.item(new BespokeHost(level), id, at, yaw, pitch, pose, style);
	}

	private static void glide(ServerLevel level, Prop prop, Vec3 at, float yaw, float pitch, boolean turn) {
		if (prop != null && level != null) prop.glide(new BespokeHost(level), at, yaw, pitch, turn);
	}

	private static boolean pose(ServerLevel level, Prop prop, Pose pose, int ticks) {
		return prop != null && level != null && prop.pose(new BespokeHost(level), pose, ticks);
	}

	private static void remove(ServerLevel level, Prop prop) {
		if (prop == null) return;
		if (level != null) prop.remove(new BespokeHost(level));
	}

	private static void draw(ServerLevel level, Look look, List<Vec3> points) {
		KitCore.drawAt(level, look, points);
	}

	private static void puff(ServerLevel level, Look look, Vec3 at) {
		KitCore.puffAt(level, look, at);
	}

	private static void sound(ServerLevel level, String id, Vec3 at, float volume, float pitch) {
		KitCore.sound(level, id, at, volume, pitch);
	}

	// ================= The Quiver Fills =================
	static final class QuiverFills implements Show {
		private static final int BONE = 0xE8E4D8;
		private static final int STEEL = 0xC8D4E0;
		private static final int WHITE = 0xFFFFFF;
		private static final int TICKS = 100;
		private static final Note[] OPEN = KitCore.score(
			KitCore.hit(0, "entity.skeleton.ambient", 0.6f, 4.5f),
			KitCore.roll(2, "block.bone_block.place", 0.6f, 3.5f, 4, 7, 0.05f),
			KitCore.hit(18, "item.crossbow.loading_middle", 0.6f, 4.0f));
		private static final Note[] DRAW = KitCore.score(
			KitCore.roll(0, "entity.skeleton.step", 0.65f, 3.5f, 6, 4, 0.04f),
			KitCore.hit(16, "entity.skeleton.hurt", 0.6f, 4.5f),
			KitCore.hit(28, "item.crossbow.shoot", 0.6f, 5.0f));
		private final Vec3 at;
		private final List<Prop> posts = new ArrayList<>();
		private final List<Prop> arrows = new ArrayList<>();
		private Prop bow;
		private Playing sound;

		QuiverFills(Vec3 at) {
			this.at = new Vec3(at.x, at.y - 0.6, at.z);
		}

		@Override
		public int length() {
			return TICKS;
		}

		private Vec3 arrowAt(int i, int t) {
			double a = i / 8.0 * TAU + t * 0.1;
			double k = Math.max(0.0, Math.min(1.0, (t - 18) / 62.0));
			double r = 4.2 - k * 3.4;
			return new Vec3(at.x + Math.cos(a) * r, at.y + 2.8 + (i % 2) * 0.5, at.z + Math.sin(a) * r);
		}

		@Override
		public void tick(ServerLevel level, String dimension, int t, Rng rng) {
			if (t == 0) {
				sound = new Playing(OPEN);
				for (int i = 0; i < 4; i++) {
					double a = i / 4.0 * TAU + 0.4;
					Vec3 foot = new Vec3(at.x + Math.cos(a) * 3.1, at.y - 1.5, at.z + Math.sin(a) * 3.1);
					Prop p = block(level, "minecraft:bone_block", foot, 0f, 0f,
						Pose.block(0.5f, 2.4f, 0.5f), Style.glowing(BONE).glide(8));
					if (p != null) {
						glide(level, p, new Vec3(foot.x, at.y + 1.2, foot.z), 0f, 0f, false);
						posts.add(p);
					}
				}
			}
			if (t == 18) {
				for (int i = 0; i < 8; i++) {
					double a = i / 8.0 * TAU;
					Vec3 spot = new Vec3(at.x + Math.cos(a) * 4.2, at.y + 2.8, at.z + Math.sin(a) * 4.2);
					Prop arrow = item(level, "minecraft:spectral_arrow", spot, 0f, 0f,
						Pose.sized(0.85f).turned(KitCore.quat(1f, 0f, 0f, 0.5f)),
						Style.glowing(STEEL).glide(5));
					if (arrow != null) arrows.add(arrow);
				}
				bow = item(level, "minecraft:bow", new Vec3(at.x, at.y + 6.0, at.z), 0f, 0f,
					Pose.sized(1.9f).turned(KitCore.quat(0f, 0f, 1f, 0.5f)),
					Style.glowing(STEEL).glide(12));
				glide(level, bow, new Vec3(at.x, at.y + 2.4, at.z), 0f, 0f, false);
				Cine.play(dimension, new KitCore.Vortex(new Vec3(at.x, at.y + 2.2, at.z),
					5.0, 4.5, 64, 6, true, Look.block("minecraft:bone_block")));
			}
			if (t >= 20 && t % 2 == 0 && t < 84) {
				double k = Math.max(0.0, Math.min(1.0, (t - 20) / 64.0));
				for (int i = 0; i < arrows.size(); i++) {
					glide(level, arrows.get(i), arrowAt(i, t), t * 30.0f + i * 45.0f, 0f, true);
				}
				if (t % 8 == 0) {
					puff(level, Look.dust(BONE, 1.4f).spread(0.7, 0.5, 0.7).speed(0.05).count(5),
						new Vec3(at.x, at.y + 2.4, at.z));
				}
				if (t % 12 == 0 && bow != null) {
					pose(level, bow, Pose.sized(1.9f + (float) k * 0.4f).turned(
						KitCore.quat(0f, 0f, 1f, 0.5f)), 6);
				}
			}
			if (t == 84) {
				sound = new Playing(DRAW);
				Vec3 core = new Vec3(at.x, at.y + 2.4, at.z);
				puff(level, Look.block("minecraft:bone_block").spread(1.4, 1.2, 1.4).speed(0.14).count(34), core);
				puff(level, Look.dust(STEEL, 1.7f).spread(1.4, 1.3, 1.4).count(32), core);
				puff(level, Look.dust(WHITE, 1.4f).spread(1.2, 1.2, 1.2).count(24), core);
				Cine.play(dimension, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z),
					7.0, 22, Look.block("minecraft:bone_block")));
			}
			if (sound != null && !sound.tick(level, at)) sound = null;
		}

		@Override
		public void finale(ServerLevel level, String dimension, Entity boss, Rng rng) {
			Vec3 at = new Vec3(this.at.x, this.at.y + 1.8, this.at.z);
			puff(level, Look.block("minecraft:bone_block").spread(1.0, 1.1, 1.0).speed(0.1).count(24), at);
			sound(level, "entity.skeleton.ambient", at, 5.0f, 0.6f);
		}

		@Override
		public void cleanUp(ServerLevel level) {
			for (Prop p : posts) remove(level, p);
			posts.clear();
			for (Prop p : arrows) remove(level, p);
			arrows.clear();
			if (bow != null) {
				remove(level, bow);
				bow = null;
			}
		}
	}

	// ================= The Unspoken Rite (Rift Evoker) =================
	static final class UnspokenRite implements Show {
		private static final int JADE = 0x2FD3A0;
		private static final int BONE = 0xFFF2C2;
		private static final int RITE_TICKS = 110;
		private static final Note[] RITE_OPEN = KitCore.score(
			KitCore.hit(0, "block.enchantment_table.use", 0.5f, 3.5f),
			KitCore.roll(0, "entity.evoker.cast_spell", 0.5f, 2.5f, 4, 8, 0.05f),
			KitCore.hit(8, "item.goat_horn.sound.5", 0.5f, 3.5f));
		private static final Note[] RITE_GATHER = KitCore.score(
			KitCore.roll(0, "block.respawn_anchor.charge", 0.5f, 2.5f, 5, 8, 0.08f),
			KitCore.roll(12, "block.end_portal_frame.fill", 0.5f, 2.5f, 4, 10, 0.06f));
		private static final Note[] RITE_FINALE = KitCore.score(
			KitCore.hit(0, "entity.evoker.cast_spell", 0.5f, 5.0f),
			KitCore.hit(0, "block.beacon.activate", 0.5f, 4.5f),
			KitCore.hit(0, "entity.generic.explode", 0.5f, 4.0f),
			KitCore.roll(4, "entity.evoker.prepare_wololo", 0.5f, 3.0f, 2, 6, -0.05f));
		private final Vec3 at;
		private Prop totem;
		private final List<Prop> echoes = new ArrayList<>();
		private Playing sound;

		UnspokenRite(Vec3 at) {
			this.at = new Vec3(at.x, at.y - 0.6, at.z);
		}

		private Vec3 center() {
			return new Vec3(at.x, at.y + 2.4, at.z);
		}

		@Override
		public int length() {
			return RITE_TICKS;
		}

		@Override
		public void tick(ServerLevel level, String dimension, int t, Rng rng) {
			Vec3 center = center();
			if (t == 0) {
				sound = new Playing(RITE_OPEN);
				totem = item(level, "minecraft:totem_of_undying", new Vec3(at.x, at.y + 0.4, at.z), 0f, 0f,
					Pose.sized(0.3f), Style.glowing(0x55FF88).glide(3));
				for (int i = 0; i < 6; i++) {
					double a = i / 6.0 * TAU;
					Vec3 spot = new Vec3(at.x + Math.cos(a) * 3.4, at.y + 0.6, at.z + Math.sin(a) * 3.4);
					Prop p = item(level, "minecraft:bone_block", spot, 0f, 0f, Pose.sized(0.35f),
						Style.glowing(0xB8FFD8).glide(2));
					if (p != null) echoes.add(p);
				}
				Cine.play(dimension, new KitCore.Column(at, 5.0, 0.6, 20, 40,
					Look.of("minecraft:enchant").spread(0.15, 0.3, 0.15)));
			}
			if (t == 3 && totem != null) {
				pose(level, totem, Pose.sized(1.4f).turned(KitCore.quat(0f, 1f, 0f, 0.8f)), 40);
			}
			if (t == 45) {
				sound = new Playing(RITE_GATHER);
				Cine.play(dimension, new KitCore.Vortex(at, 6.0, 4.5, 55, 5, true, Look.dust(JADE, 1.5f)));
			}
			if (t >= 10 && t < RITE_TICKS - 12) {
				double p = Math.min(1.0, (t - 10) / (double) (RITE_TICKS - 22));
				if (totem != null) {
					glide(level, totem, new Vec3(at.x, at.y + 0.4 + 2.0 * KitCore.ease(p), at.z), 0f, 0f, false);
				}
				double radius = 3.4 * (1.0 - 0.72 * KitCore.ease(p));
				for (int i = 0; i < echoes.size(); i++) {
					double a = i / 6.0 * TAU + t * 0.12;
					glide(level, echoes.get(i), new Vec3(at.x + radius * Math.cos(a),
						at.y + 0.6 + 1.4 * KitCore.ease(p), at.z + radius * Math.sin(a)), 0f, 0f, false);
				}
				if (t % 3 == 0) {
					List<Vec3> ring = KitCore.ring(new Vec3(at.x, at.y + 0.12, at.z),
						4.6 * (1.0 - 0.6 * p), 18, t * 0.15);
					draw(level, Look.dust(JADE, 1.5f), ring);
					List<Vec3> inner = KitCore.ring(center, 2.2 * (1.0 - 0.5 * p), 12, -t * 0.2);
					draw(level, Look.dust(BONE, 1.4f), inner);
				}
			}
			if (t > RITE_TICKS - 30 && t % 4 == 0) {
				puff(level, Look.dust(BONE, 2.0f).spread(0.6, 0.6, 0.6).count(5), center);
				if (rng.unit() < 0.5) sound(level, "block.end_portal_frame.fill", center, 2.0f, 0.7f);
			}
			if (sound != null && !sound.tick(level, center)) sound = null;
		}

		@Override
		public void finale(ServerLevel level, String dimension, Entity boss, Rng rng) {
			Vec3 center = center();
			if (totem != null) {
				remove(level, totem);
				totem = null;
			}
			for (Prop p : echoes) {
				Cine.play(dimension, new KitCore.Keyframed(p,
					List.of(new int[] {10}), List.of(Pose.sized(0.01f)), 0));
			}
			echoes.clear();
			puff(level, Look.tinted("minecraft:flash", BONE), center);
			KitCore.blastAt(level, null, new Vec3(at.x, at.y + 0.6, at.z), new KitCore.Blast(
				5.5f, "minecraft:explosion_emitter", "minecraft:item.mace.smash_ground",
				new Object[] {"minecraft:crit", 3},
				new Object[] {"minecraft:enchanted_hit", 2},
				new Object[] {"minecraft:large_smoke", 1}));
			Cine.play(dimension, KitCore.scoreEffect(center, RITE_FINALE));
			Cine.play(dimension, new KitCore.Column(at, 12.0, 0.7, 6, 16,
				Look.of("minecraft:enchant").spread(0.25, 0.4, 0.25)));
			Cine.play(dimension, new KitCore.Shockwave(at, 9.0, 16, Look.dust(JADE, 1.8f))
				.trail(Look.of("minecraft:soul_fire_flame")));
		}

		@Override
		public void cleanUp(ServerLevel level) {
			if (totem != null) {
				remove(level, totem);
				totem = null;
			}
			for (Prop p : echoes) remove(level, p);
			echoes.clear();
		}
	}

	// ================= The Raid Answers =================
	static final class RaidAnswers implements Show {
		private static final int RAID = 0xB03028;
		private static final int GOLD = 0xF2C14E;
		private static final int RITE_TICKS = 100;
		private static final Note[] RITE_OPEN = KitCore.score(
			KitCore.hit(0, "item.goat_horn.sound.0", 0.5f, 4.5f),
			KitCore.roll(6, "block.wood.place", 0.55f, 3.5f, 4, 8, 0.05f),
			KitCore.hit(26, "event.raid.horn", 0.7f, 3.5f));
		private static final Note[] RITE_VOLLEY = KitCore.score(
			KitCore.hit(0, "item.crossbow.loading_middle", 0.6f, 4.0f),
			KitCore.roll(2, "item.crossbow.shoot", 0.6f, 3.5f, 4, 4, 0.07f));
		private static final Note[] RITE_BURST = KitCore.score(
			KitCore.hit(0, "entity.firework_rocket.launch", 0.6f, 5.0f),
			KitCore.hit(0, "entity.firework_rocket.large_blast", 0.5f, 5.0f),
			KitCore.hit(4, "entity.pillager.ambient", 0.55f, 5.0f));
		private final Vec3 at;
		private final List<Prop> banners = new ArrayList<>();
		private final List<Prop> arrows = new ArrayList<>();
		private Prop horn;
		private Playing sound;

		RaidAnswers(Vec3 at) {
			this.at = new Vec3(at.x, at.y - 0.6, at.z);
		}

		@Override
		public int length() {
			return RITE_TICKS;
		}

		private Vec3 arrowAt(int i, int t) {
			double a = i / 10.0 * TAU + t * 0.08;
			double k = Math.max(0.0, Math.min(1.0, (t - 30.0) / 30.0));
			double r = 4.6 - k * 3.8;
			return new Vec3(at.x + Math.cos(a) * r, at.y + 5.0 - k * 3.2, at.z + Math.sin(a) * r);
		}

		@Override
		public void tick(ServerLevel level, String dimension, int t, Rng rng) {
			if (t == 0) {
				sound = new Playing(RITE_OPEN);
				for (int i = 0; i < 5; i++) {
					double a = i / 5.0 * TAU;
					Vec3 foot = new Vec3(at.x + Math.cos(a) * 3.2, at.y, at.z + Math.sin(a) * 3.2);
					Prop banner = block(level, "minecraft:red_concrete", foot, 0f, 0f,
						Pose.block(0.35f, 2.6f, 0.35f), Style.glowing(RAID).glide(5));
					if (banner != null) banners.add(banner);
				}
			}
			if (t == 8) {
				for (int i = 0; i < banners.size(); i++) {
					double a = i / 5.0 * TAU;
					glide(level, banners.get(i), new Vec3(at.x + Math.cos(a) * 3.2, at.y + 1.3,
						at.z + Math.sin(a) * 3.2), 0f, 0f, false);
				}
				puff(level, Look.block("minecraft:red_wool").spread(1.4, 0.2, 1.4).speed(0.08).count(8),
					new Vec3(at.x, at.y + 0.1, at.z));
			}
			if (t == 26) {
				Vec3 high = new Vec3(at.x, at.y + 5.0, at.z);
				Prop hornProp = item(level, "minecraft:goat_horn", high, 0f, 0f,
					Pose.sized(1.8f).turned(KitCore.quat(0f, 0f, 1f, 0.7f)),
					Style.glowing(GOLD).glide(10));
				if (hornProp != null) {
					glide(level, hornProp, new Vec3(at.x, at.y + 2.6, at.z), 0f, 0f, false);
					horn = hornProp;
				}
				Cine.play(dimension, new KitCore.Vortex(new Vec3(at.x, at.y + 2.2, at.z),
					5.0, 4.5, 56, 6, true, Look.dust(RAID, 1.3f)));
			}
			if (t == 34) {
				sound = new Playing(RITE_VOLLEY);
				for (int i = 0; i < 10; i++) {
					double a = i / 10.0 * TAU;
					Vec3 spot = new Vec3(at.x + Math.cos(a) * 4.6, at.y + 5.0, at.z + Math.sin(a) * 4.6);
					Prop arrow = item(level, "minecraft:arrow", spot, 0f, 0f,
						Pose.sized(0.9f).turned(KitCore.quat(1f, 0f, 0f, 0.5f)),
						Style.glowing(GOLD).glide(4));
					if (arrow != null) arrows.add(arrow);
				}
			}
			if (t >= 34 && t <= 74 && t % 2 == 0) {
				for (int i = 0; i < arrows.size(); i++) {
					glide(level, arrows.get(i), arrowAt(i, t), t * 22.0f + i * 36.0f, 0f, true);
				}
				if (t % 10 == 0) {
					puff(level, Look.dust(GOLD, 1.1f).spread(0.8, 0.8, 0.8).count(6),
						new Vec3(at.x, at.y + 2.4, at.z));
				}
			}
			if (t == 76) {
				sound = new Playing(RITE_BURST);
				Vec3 burst = new Vec3(at.x, at.y + 2.4, at.z);
				puff(level, Look.tinted("minecraft:firework", RAID).spread(1.4, 1.4, 1.4).speed(0.16).count(24), burst);
				puff(level, Look.tinted("minecraft:firework", GOLD).spread(1.2, 1.2, 1.2).speed(0.12).count(20), burst);
				Cine.play(dimension, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z),
					7.0, 22, Look.dust(RAID, 1.2f)));
				for (Prop p : arrows) remove(level, p);
				arrows.clear();
			}
			if (sound != null && !sound.tick(level, at)) sound = null;
		}

		@Override
		public void finale(ServerLevel level, String dimension, Entity boss, Rng rng) {
			Vec3 at = new Vec3(this.at.x, this.at.y + 1.6, this.at.z);
			puff(level, Look.of("minecraft:firework").spread(1.0, 1.2, 1.0).speed(0.1).count(24), at);
			sound(level, "entity.pillager.celebrate", at, 5.0f, 0.6f);
		}

		@Override
		public void cleanUp(ServerLevel level) {
			for (Prop p : banners) remove(level, p);
			banners.clear();
			for (Prop p : arrows) remove(level, p);
			arrows.clear();
			if (horn != null) {
				remove(level, horn);
				horn = null;
			}
		}
	}

	// ================= The Unyoked Breaks Free =================
	static final class UnyokedBreaksFree implements Show {
		private static final int HAY = 0xE0C25A;
		private static final int DUST = 0x9C7B4A;
		private static final int RITE_TICKS = 100;
		private static final Note[] RITE_OPEN = KitCore.score(
			KitCore.hit(0, "entity.ravager.ambient", 0.45f, 4.5f),
			KitCore.roll(4, "block.hay.place", 0.6f, 3.5f, 4, 8, 0.05f),
			KitCore.hit(22, "item.goat_horn.sound.5", 0.5f, 4.0f));
		private static final Note[] RITE_RAM = KitCore.score(
			KitCore.hit(0, "block.wood.break", 0.5f, 4.5f),
			KitCore.roll(4, "entity.ravager.step", 0.5f, 4.0f, 5, 4, 0.04f),
			KitCore.hit(26, "entity.ravager.roar", 0.4f, 5.0f));
		private final Vec3 at;
		private final List<Prop> hayList = new ArrayList<>();
		private final List<Prop> rails = new ArrayList<>();
		private Prop saddle;
		private Playing sound;

		UnyokedBreaksFree(Vec3 at) {
			this.at = new Vec3(at.x, at.y - 0.6, at.z);
		}

		@Override
		public int length() {
			return RITE_TICKS;
		}

		@Override
		public void tick(ServerLevel level, String dimension, int t, Rng rng) {
			if (t == 0) {
				sound = new Playing(RITE_OPEN);
				for (int i = 0; i < 6; i++) {
					double a = i / 6.0 * TAU;
					Vec3 spot = new Vec3(at.x + Math.cos(a) * 3.0, at.y, at.z + Math.sin(a) * 3.0);
					Prop hay = block(level, "minecraft:hay_block", spot, 0f, 0f,
						Pose.block(1f, 1f, 1f), Style.plain().glide(4));
					if (hay != null) {
						glide(level, hay, new Vec3(spot.x, at.y + 0.5, spot.z), 0f, 0f, false);
						hayList.add(hay);
					}
				}
			}
			if (t == 14) {
				for (int i = 0; i < 4; i++) {
					double a = i / 4.0 * TAU + 0.3;
					Vec3 high = new Vec3(at.x + Math.cos(a) * 2.4, at.y + 7.0, at.z + Math.sin(a) * 2.4);
					Prop rail = block(level, "minecraft:dark_oak_log", high, 0f, 0f,
						Pose.block(0.4f, 2.6f, 0.4f), Style.glowing(DUST).glide(6));
					if (rail != null) {
						glide(level, rail, new Vec3(high.x, at.y + 1.4, high.z), 0f, 0f, false);
						rails.add(rail);
					}
				}
			}
			if (t == 24) {
				Vec3 high = new Vec3(at.x, at.y + 6.0, at.z);
				saddle = item(level, "minecraft:leather_horse_armor", high, 0f, 0f,
					Pose.sized(1.4f).turned(KitCore.quat(1f, 0f, 0f, 0.4f)),
					Style.glowing(HAY).glide(12));
				glide(level, saddle, new Vec3(at.x, at.y + 1.8, at.z), 0f, 0f, false);
				puff(level, Look.block("minecraft:hay_block").spread(1.6, 0.3, 1.6).speed(0.1).count(12),
					new Vec3(at.x, at.y + 0.2, at.z));
			}
			if (t == 40) {
				if (saddle != null) {
					remove(level, saddle);
					saddle = null;
				}
				sound = new Playing(RITE_RAM);
				Cine.play(dimension, new KitCore.Vortex(new Vec3(at.x, at.y + 1.4, at.z),
					5.5, 4.0, 56, 6, true, Look.block("minecraft:hay_block")));
				puff(level, Look.dust(DUST, 1.6f).spread(1.4, 1.0, 1.4).speed(0.14).count(30),
					new Vec3(at.x, at.y + 1.6, at.z));
			}
			if (t >= 44 && t % 6 == 0) {
				double a = (t * 0.5) % TAU;
				puff(level, Look.block("minecraft:hay_block").spread(0.5, 0.2, 0.5).speed(0.12).count(5),
					new Vec3(at.x + Math.cos(a) * 2.4, at.y + 0.4, at.z + Math.sin(a) * 2.4));
			}
			if (t == 86) {
				puff(level, Look.of("minecraft:explosion").spread(1.0, 0.8, 1.0).count(4),
					new Vec3(at.x, at.y + 1.0, at.z));
				puff(level, Look.dust(HAY, 2.0f).spread(1.8, 0.8, 1.8).count(40),
					new Vec3(at.x, at.y + 0.8, at.z));
				Cine.play(dimension, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z),
					7.5, 22, Look.block("minecraft:hay_block")));
				for (Prop p : hayList) remove(level, p);
				hayList.clear();
				for (Prop p : rails) remove(level, p);
				rails.clear();
			}
			if (sound != null && !sound.tick(level, at)) sound = null;
		}

		@Override
		public void finale(ServerLevel level, String dimension, Entity boss, Rng rng) {
			Vec3 at = new Vec3(this.at.x, this.at.y + 1.4, this.at.z);
			puff(level, Look.dust(DUST, 1.8f).spread(1.2, 1.2, 1.2).speed(0.1).count(26), at);
			sound(level, "entity.ravager.roar", at, 5.0f, 0.5f);
		}

		@Override
		public void cleanUp(ServerLevel level) {
			for (Prop p : hayList) remove(level, p);
			hayList.clear();
			for (Prop p : rails) remove(level, p);
			rails.clear();
			if (saddle != null) {
				remove(level, saddle);
				saddle = null;
			}
		}
	}

	// ================= The Stall Rises =================
	static final class StallRises implements Show {
		private static final int GOOD = 0x7CE86A;
		private static final int PALE = 0xA8FFB0;
		private static final int EMERALDS = 12;
		private static final int RITE_TICKS = 110;
		private static final Note[] RITE_OPEN = KitCore.score(
			KitCore.hit(0, "entity.villager.ambient", 0.6f, 4.0f),
			KitCore.roll(2, "block.wood.place", 0.55f, 3.5f, 4, 5, 0.06f),
			KitCore.hit(14, "block.amethyst_block.chime", 0.6f, 3.0f));
		private static final Note[] RITE_DROP = KitCore.score(
			KitCore.hit(0, "block.brewing_stand.brew", 0.5f, 4.0f),
			KitCore.roll(2, "block.gravel.break", 0.6f, 3.0f, 4, 8, 0.05f),
			KitCore.hit(18, "entity.villager.trade", 0.55f, 4.0f));
		private static final Note[] RITE_BURST = KitCore.score(
			KitCore.hit(0, "block.amethyst_block.resonate", 0.5f, 5.0f),
			KitCore.hit(0, "entity.villager.celebrate", 0.6f, 4.5f),
			KitCore.hit(4, "entity.villager.ambient", 0.5f, 5.0f),
			KitCore.roll(6, "block.wood.break", 0.55f, 3.5f, 4, 3, 0.05f));
		private final Vec3 at;
		private final List<Prop> posts = new ArrayList<>();
		private final List<Prop> emeralds = new ArrayList<>();
		private Prop core;
		private Playing sound;

		StallRises(Vec3 at) {
			this.at = new Vec3(at.x, at.y - 0.6, at.z);
		}

		@Override
		public int length() {
			return RITE_TICKS;
		}

		private Vec3 postAt(int corner) {
			double s = corner % 2 == 0 ? 1.0 : -1.0;
			double t = corner / 2 == 0 ? 1.0 : -1.0;
			return new Vec3(at.x + s * 2.1, at.y, at.z + t * 2.1);
		}

		private Vec3 orbit(int i, int t) {
			double a = i / (double) EMERALDS * TAU + t * 0.11;
			double k = Math.max(0.0, Math.min(1.0, t / (double) RITE_TICKS));
			double r = 4.4 - k * 3.0;
			return new Vec3(at.x + Math.cos(a) * r,
				at.y + 3.4 + (i % 3) * 0.5 - (t / (double) RITE_TICKS) * 1.0,
				at.z + Math.sin(a) * r);
		}

		@Override
		public void tick(ServerLevel level, String dimension, int t, Rng rng) {
			if (t == 0) {
				sound = new Playing(RITE_OPEN);
				for (int corner = 0; corner < 4; corner++) {
					Vec3 here = postAt(corner);
					Vec3 below = new Vec3(here.x, at.y - 1.5, here.z);
					Prop post = block(level, "minecraft:oak_fence", below, 0f, 0f,
						Pose.blockCentred(0.24f, 2.0f, 0.24f), Style.glowing(GOOD).glide(8));
					if (post != null) posts.add(post);
				}
			}
			if (t == 4) {
				for (int corner = 0; corner < 4; corner++) {
					Vec3 here = postAt(corner);
					if (corner < posts.size()) {
						glide(level, posts.get(corner), new Vec3(here.x, here.y + 1.1, here.z), 0f, 0f, false);
					}
				}
				puff(level, Look.block("minecraft:oak_planks").spread(0.9, 0.15, 0.9).speed(0.12).count(5),
					new Vec3(at.x, at.y + 0.1, at.z));
			}
			if (t == 18) {
				Cine.play(dimension, new KitCore.Rain(at, 4.5, 7.0, 4, 64,
					Look.dust(GOOD, 1.2f).count(2)));
				for (int i = 0; i < EMERALDS; i++) {
					double a = i / (double) EMERALDS * TAU;
					Vec3 high = new Vec3(at.x + Math.cos(a) * 4.4, at.y + 6.0 + (i % 3) * 0.8,
						at.z + Math.sin(a) * 4.4);
					Prop gem = item(level, "minecraft:emerald", high, 0f, 0f,
						Pose.sized(0.7f).turned(KitCore.quat(0f, 1f, 0f, i * 0.5f)),
						Style.glowing(GOOD).glide(6));
					if (gem != null) emeralds.add(gem);
				}
			}
			if (t == 26) {
				Vec3 high = new Vec3(at.x, at.y + 7.5, at.z);
				core = block(level, "minecraft:emerald_block", high, 0f, 0f,
					Pose.blockCentred(0.85f, 0.85f, 0.85f), Style.glowing(GOOD).glide(20));
			}
			if (t >= 18 && t < 104 && t % 2 == 0) {
				for (int i = 0; i < emeralds.size(); i++) {
					glide(level, emeralds.get(i), orbit(i, t), t * 12.0f + i * 30.0f, 0f, true);
				}
			}
			if (t == 44 && core != null) {
				glide(level, core, new Vec3(at.x, at.y + 2.1, at.z), 0f, 0f, false);
				sound = new Playing(RITE_DROP);
				Cine.play(dimension, new KitCore.Vortex(new Vec3(at.x, at.y + 2.0, at.z),
					5.0, 4.0, 50, 5, true, Look.dust(GOOD, 1.3f)));
			}
			if (t >= 60 && t < 100 && t % 8 == 0 && core != null) {
				float grow = 0.9f + (t - 60) * 0.006f;
				pose(level, core, Pose.blockCentred(grow, grow, grow).turned(
					KitCore.quat(0f, 1f, 0f, t * 0.08f)), 6);
				Vec3 coreAt = new Vec3(at.x, at.y + 2.1, at.z);
				puff(level, Look.of("minecraft:totem_of_undying").spread(0.5, 0.5, 0.5).speed(0.05).count(5), coreAt);
				puff(level, Look.of("minecraft:witch").spread(0.5, 0.5, 0.5).speed(0.04).count(3), coreAt);
				if (rng.unit() < 0.5) {
					sound(level, "block.amethyst_block.chime", coreAt, 1.6f, 1.4f - t * 0.004f);
				}
			}
			if (t >= 60 && t % 10 == 0) {
				Vec3 coreAt = new Vec3(at.x, at.y + 0.2, at.z);
				Cine.play(dimension, new KitCore.Column(coreAt, 3.4, 0.5, 26, 12,
					Look.dust(GOOD, 1.1f).spread(0.2, 0.2, 0.2).count(2)));
			}
			if (t == 100) {
				sound = new Playing(RITE_BURST);
				Vec3 coreAt = new Vec3(at.x, at.y + 2.1, at.z);
				puff(level, Look.of("minecraft:totem_of_undying").spread(0.9, 0.9, 0.9).speed(0.12).count(30), coreAt);
				puff(level, Look.dust(PALE, 1.6f).spread(0.9, 0.9, 0.9).count(26), coreAt);
				Cine.play(dimension, new KitCore.Shockwave(new Vec3(at.x, at.y + 0.1, at.z),
					7.0, 26, Look.dust(GOOD, 1.3f)));
			}
			if (sound != null && !sound.tick(level, at)) sound = null;
		}

		@Override
		public void finale(ServerLevel level, String dimension, Entity boss, Rng rng) {
			Vec3 at = new Vec3(this.at.x, this.at.y + 1.4, this.at.z);
			puff(level, Look.of("minecraft:witch").spread(1.0, 1.2, 1.0).speed(0.08).count(34), at);
			puff(level, Look.dust(GOOD, 1.5f).spread(1.0, 1.2, 1.0).count(24), at);
			sound(level, "block.amethyst_block.chime", at, 5.0f, 0.6f);
		}

		@Override
		public void cleanUp(ServerLevel level) {
			for (Prop p : posts) remove(level, p);
			posts.clear();
			for (Prop p : emeralds) remove(level, p);
			emeralds.clear();
			if (core != null) {
				remove(level, core);
				core = null;
			}
		}
	}

	// ================= The Hollow Lord's own rite (flesh assembly + death burst) =================
	static final class HollowSpawn {
		private static final int SPAWN_TICKS = 100;
		private static final int SPAWN_FLESH = 18;
		private static final double[][] BODY = {
			{0.0, 4.0, 0.0}, {0.0, 2.6, 0.0}, {-0.9, 2.5, 0.0},
			{0.9, 2.5, 0.0}, {-0.35, 1.0, 0.0}, {0.35, 1.0, 0.0}
		};
		final String dimension;
		final Vec3 at;
		int tick;
		final List<Integer> pieces = new ArrayList<>();

		HollowSpawn(String dimension, Vec3 center) {
			this.dimension = dimension;
			this.at = new Vec3(center.x, center.y, center.z);
		}

		static Vec3 start(Vec3 center, int index) {
			double angle = index / (double) SPAWN_FLESH * TAU + 0.7;
			double radius = 1.3 + (index % 4) * 0.28;
			return new Vec3(center.x + Math.cos(angle) * radius,
				center.y - 1.3 + (index % 5) * 0.22, center.z + Math.sin(angle) * radius);
		}

		static Vec3 target(Vec3 center, int index) {
			double[] body = BODY[index % BODY.length];
			double jx = ((index * 37) % 7) / 7.0 - 0.5;
			double jy = ((index * 53) % 5) / 5.0 - 0.5;
			double jz = ((index * 71) % 7) / 7.0 - 0.5;
			return new Vec3(center.x + body[0] + jx * 0.4, center.y + body[1] + jy * 0.4,
				center.z + body[2] + jz * 0.4);
		}

		static void lightning(ServerLevel level, Vec3 center, double angle, boolean last) {
			double radius = last ? 0.0 : 5.0;
			Vec3 at = new Vec3(center.x + Math.cos(angle) * radius, center.y,
				center.z + Math.sin(angle) * radius);
			Vec3 top = new Vec3(at.x, at.y + 16.0, at.z);
			Vec3 bottom = new Vec3(at.x, at.y + 0.3, at.z);
			KitCore.drawAt(level, Look.of("minecraft:electric_spark"), KitCore.line(top, bottom, 28));
			level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,
				bottom.x, bottom.y, bottom.z, 25, 0.8, 0.8, 0.8, 0.05);
			level.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION,
				bottom.x, bottom.y, bottom.z, 2, 0.5, 0.5, 0.5, 0.0);
			sound(level, "minecraft:entity.lightning_bolt.thunder", at, 4.5f, 0.7f);
			sound(level, "minecraft:entity.lightning_bolt.impact", at, 2.5f, 0.6f);
		}
	}

	static final class HollowDeath {
		final String dimension;
		final Vec3 center;
		int tick;
		final List<Integer> pieces = new ArrayList<>();

		HollowDeath(String dimension, Vec3 center) {
			this.dimension = dimension;
			this.center = center;
		}
	}

	private static final int DEATH_IMPLODE = 15;
	private static final int DEATH_EXPLODE = 35;
	private static final int DEATH_FLESH = 24;
	private static final List<HollowSpawn> HOLLOW_SPAWNS = new ArrayList<>();
	private static final List<HollowDeath> HOLLOW_DEATHS = new ArrayList<>();

	static void startHollowSpawn(ServerLevel level, Vec3 center) {
		Vec3 c = center;
		HollowSpawn spawn = new HollowSpawn(BossUtil.dimensionId(level), c);
		for (int index = 0; index < 18; index++) {
			Vec3 here = HollowSpawn.start(c, index);
			net.minecraft.nbt.CompoundTag nbt = Fx.itemDisplay("minecraft:rotten_flesh", 1.2f, 0, 0);
			nbt.putBoolean("Glowing", false);
			Entity e = Fx.summonHelper(level, "minecraft:item_display", here, nbt);
			if (e != null) spawn.pieces.add(e.getId());
		}
		sound(level, "minecraft:entity.warden.heartbeat", c, 3.0f, 0.5f);
		sound(level, "minecraft:block.slime_block.place", c, 2.0f, 0.5f);
		HOLLOW_SPAWNS.add(spawn);
	}

	static void startHollowDeath(ServerLevel level, Vec3 center) {
		HollowDeath death = new HollowDeath(BossUtil.dimensionId(level), center);
		for (int index = 0; index < DEATH_FLESH; index++) {
			double angle = index / (double) DEATH_FLESH * TAU;
			Vec3 here = new Vec3(center.x + Math.cos(angle) * 1.7, center.y + (index % 5) * 0.42,
				center.z + Math.sin(angle) * 1.7);
			net.minecraft.nbt.CompoundTag nbt = Fx.itemDisplay("minecraft:rotten_flesh", 0.9f, 0, 0);
			nbt.putBoolean("Glowing", false);
			Entity e = Fx.summonHelper(level, "minecraft:item_display", here, nbt);
			if (e != null) death.pieces.add(e.getId());
		}
		level.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL, center.x, center.y, center.z,
			50, 1.4, 1.4, 1.4, 0.1);
		sound(level, "minecraft:entity.warden.heartbeat", center, 3.0f, 0.5f);
		HOLLOW_DEATHS.add(death);
	}

	static void tickHollow(ServerLevel level) {
		if (!HOLLOW_SPAWNS.isEmpty()) {
			List<HollowSpawn> keep = new ArrayList<>();
			List<HollowSpawn> running = new ArrayList<>(HOLLOW_SPAWNS);
			HOLLOW_SPAWNS.clear();
			String dim = BossUtil.dimensionId(level);
			for (HollowSpawn spawn : running) {
				if (!spawn.dimension.equals(dim)) {
					keep.add(spawn);
					continue;
				}
				spawn.tick++;
				Vec3 center = spawn.at;
				double p = Math.min(1.0, spawn.tick / 100.0);
				double pull = p * p;
				for (int index = 0; index < spawn.pieces.size(); index++) {
					Entity display = level.getEntity(spawn.pieces.get(index));
					if (display == null) continue;
					Vec3 start = HollowSpawn.start(center, index);
					Vec3 target = HollowSpawn.target(center, index);
					double wobble = (1.0 - pull) * 0.6;
					double angle = index / 18.0 * TAU + spawn.tick * 0.22;
					Vec3 at = new Vec3(
						start.x + (target.x - start.x) * pull + Math.cos(angle) * wobble,
						start.y + (target.y - start.y) * pull,
						start.z + (target.z - start.z) * pull + Math.sin(angle) * wobble);
					setRotAndPos(display, at, spawn.tick * 20.0f + index * 40.0f);
				}
				if (spawn.tick % 3 == 0) {
					level.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL, center.x, center.y,
						center.z, 6, 1.8, 1.0, 1.8, 0.03);
				}
				if (spawn.tick % 10 == 0) {
					List<Vec3> points = new ArrayList<>();
					for (double[] body : new double[][] {
						{0.0, 4.0, 0.0}, {0.0, 2.6, 0.0}, {-0.9, 2.5, 0.0},
						{0.9, 2.5, 0.0}, {-0.35, 1.0, 0.0}, {0.35, 1.0, 0.0}}) {
						points.add(new Vec3(center.x + body[0], center.y + body[1], center.z + body[2]));
					}
					KitCore.drawAt(level, Look.of("minecraft:soul"), points);
				}
				if (spawn.tick % 15 == 0 && spawn.tick < 100) {
					double angle = spawn.tick / 15.0 * 2.4 + 0.6;
					HollowSpawn.lightning(level, center, angle, false);
				}
				if (spawn.tick % 20 == 0) {
					sound(level, "minecraft:entity.warden.heartbeat", center, 2.5f, 0.5f + (float) p * 0.4f);
					sound(level, "minecraft:block.slime_block.place", center, 1.8f, 0.6f);
				}
				if (spawn.tick >= 100) {
					Vec3 feet = new Vec3(center.x, center.y + 0.5, center.z);
					net.minecraft.nbt.CompoundTag nbt = new net.minecraft.nbt.CompoundTag();
					nbt.putBoolean("PersistenceRequired", true);
					net.minecraft.nbt.ListTag tags = new net.minecraft.nbt.ListTag();
					tags.add(net.minecraft.nbt.StringTag.valueOf(BespokeRites.HOLLOW_TAG));
					nbt.put("Tags", tags);
					com.goodday360.justanotherbosses.core.Fx.summon(level, "minecraft:zombie", feet, nbt);
					for (int id : spawn.pieces) {
						Entity e = level.getEntity(id);
						if (e != null) Fx.discardHelper(level, e);
					}
					HollowSpawn.lightning(level, center, 0.0, true);
					level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,
						center.x, center.y, center.z, 80, 2.2, 2.2, 2.2, 0.1);
					level.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL,
						center.x, center.y, center.z, 50, 1.8, 1.8, 1.8, 0.1);
					level.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION,
						center.x, center.y, center.z, 3, 1.0, 1.0, 1.0, 0.0);
					continue;
				}
				keep.add(spawn);
			}
			HOLLOW_SPAWNS.addAll(keep);
		}
		if (!HOLLOW_DEATHS.isEmpty()) {
			List<HollowDeath> keep = new ArrayList<>();
			List<HollowDeath> running = new ArrayList<>(HOLLOW_DEATHS);
			HOLLOW_DEATHS.clear();
			String dim = BossUtil.dimensionId(level);
			for (HollowDeath death : running) {
				if (!death.dimension.equals(dim)) {
					keep.add(death);
					continue;
				}
				death.tick++;
				int t = death.tick;
				for (int index = 0; index < death.pieces.size(); index++) {
					Entity display = level.getEntity(death.pieces.get(index));
					if (display == null) continue;
					double angle = index / (double) DEATH_FLESH * TAU;
					Vec3 at;
					if (t <= 15) {
						double p = t / 15.0;
						at = new Vec3(death.center.x + Math.cos(angle) * 1.7 * (1.0 - p),
							death.center.y + (index % 5) * 0.42 * (1.0 - p),
							death.center.z + Math.sin(angle) * 1.7 * (1.0 - p));
					} else {
						double e = t - 15;
						double speed = 0.25 + (index % 4) * 0.12;
						double up = 0.15 + (index % 3) * 0.1;
						at = new Vec3(death.center.x + Math.cos(angle) * speed * e,
							death.center.y + up * e - 0.015 * e * e,
							death.center.z + Math.sin(angle) * speed * e);
					}
					setRotAndPos(display, at, t * 30.0f + index * 17.0f);
				}
				if (death.tick >= 15 + 35) {
					for (int id : death.pieces) {
						Entity e = level.getEntity(id);
						if (e != null) Fx.discardHelper(level, e);
					}
					level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,
						death.center.x, death.center.y, death.center.z, 40, 1.5, 1.5, 1.5, 0.05);
					continue;
				}
				if (death.tick == 15) {
					level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE,
						death.center.x, death.center.y, death.center.z, 60, 1.3, 1.3, 1.3, 0.1);
					level.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL,
						death.center.x, death.center.y, death.center.z, 50, 1.5, 1.5, 1.5, 0.1);
					sound(level, "minecraft:entity.generic.explode", death.center, 4.0f, 0.6f);
					sound(level, "minecraft:entity.zombie.death", death.center, 2.5f, 0.5f);
				}
				keep.add(death);
			}
			HOLLOW_DEATHS.addAll(keep);
		}
	}

	private static void setRotAndPos(Entity e, Vec3 at, float yaw) {
		e.setYRot(yaw);
		e.setXRot(0f);
		e.teleportTo(at.x, at.y, at.z);
	}

	static void cleanHollow() {
		HOLLOW_SPAWNS.clear();
		HOLLOW_DEATHS.clear();
	}
}
