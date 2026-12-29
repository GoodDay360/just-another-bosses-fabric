package com.goodday360.justanotherbosses.core;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Anime magic circles: layers of vanilla dust particles drawn on the ground, one palette and
 * geometry per boss (ported from {@code rust/src/common/magic.rs}). Pure vanilla particles and
 * sounds; no custom content.
 */
public final class Magic {
	public record Style(String key, int core, int edge, int deep, int sides, int step, int runes,
			int spokes, double spin, String item, String glyphs) {
	}

	private static final Map<String, Style> STYLES = new LinkedHashMap<>();
	private static final Map<String, Double> HEIGHTS = new LinkedHashMap<>();

	static {
		style("blaze", 0xFF8A2A, 0xFFD070, 0x7A2A08, 6, 2, 8, 6, 4.2, "minecraft:blaze_powder", "ᚠᛁᚱᛖ✦ᚱᛟᛞ");
		style("bogged", 0x7CC850, 0xD8E04A, 0x3A5A22, 5, 2, 9, 5, 3.4, "minecraft:vine", "ᚱᛟᛟᛏ✦ᚠᛖᚾ");
		style("breeze", 0x7FC8FF, 0xC8E8FF, 0x2A4A88, 8, 3, 12, 8, 6.0, "minecraft:wind_charge", "ᚷᚨᛚᛖ✦ᚺᛁᚷᚺ");
		style("cave_spider", 0x3FA890, 0x8CFF4A, 0x123A30, 7, 3, 10, 7, 4.8, "minecraft:fermented_spider_eye", "ᚹᛖᚾᛟᛗ✦ᛒᚱᛟᛟᛞ");
		style("copper_golem", 0xD87840, 0xFFD860, 0x5A2A10, 12, 5, 12, 12, 2.6, "minecraft:copper_ingot", "ᛏᛁᛗᛖ✦ᛒᛖᛚᛚ✦ᚺᛟᚢᚱ");
		style("creaking", 0xE8E0C8, 0xFF9A2A, 0x4A4636, 4, 1, 8, 4, 1.8, "minecraft:resin_clump", "ᚹᚨᛏᚲᚺ✦ᛏᚱᛖᛖ");
		style("creeper", 0x5BD85B, 0xF0FFF0, 0x1A4A1A, 6, 1, 6, 6, 5.4, "minecraft:gunpowder", "ᚠᚢᛊᛖ✦ᛒᛚᚨᛊᛏ");
		style("drowned", 0x3FA890, 0xE0B040, 0x123A44, 8, 2, 11, 8, 3.2, "minecraft:prismarine_shard", "ᛏᛁᛞᛖ✦ᚨᚾᚲᚺᛟᚱ");
		style("elder_guardian", 0x2A6AC0, 0x9A5CFF, 0x0A1A44, 9, 4, 14, 9, 2.2, "minecraft:heart_of_the_sea", "ᚦᛖ✦ᚺᚨᛚᛚ✦ᚹᚨᚲᛖᛊ");
		style("enderman", 0x9A5CFF, 0xFF9CC8, 0x2A1048, 10, 3, 13, 10, 5.2, "minecraft:ender_pearl", "ᛊᛖᛖᚱ✦ᚷᚨᛉᛖ✦ᚱᛁᚠᛏ");
		style("endermite", 0x3FE0C0, 0xA8FFE0, 0x0A3A34, 6, 2, 9, 6, 6.4, "minecraft:ender_eye", "ᛈᛖᚨᚱᛚ✦ᚷᚨᛏᛖ");
		style("evoker", 0x7CC8A0, 0xF0F0E0, 0x244A38, 7, 2, 10, 7, 3.8, "minecraft:totem_of_undying", "ᚱᚢᚾᛖ✦ᚹᛟᛚᛟᛚᛟ");
		style("ghast", 0x6FD0FF, 0xFFFFFF, 0x1A3A5A, 5, 1, 8, 5, 2.0, "minecraft:ghast_tear", "ᚹᚨᛁᛚ✦ᛏᛖᚨᚱ✦ᚲᚱᛃ");
		style("guardian", 0x3FD0D0, 0xFF7A6A, 0x0A3A4A, 8, 2, 10, 8, 4.4, "minecraft:prismarine_crystals", "ᚨᛖᚷᛁᛊ✦ᛖᛃᛖ");
		style("hoglin", 0xC04050, 0xFFD8D0, 0x4A1018, 5, 2, 7, 5, 5.8, "minecraft:crimson_fungus", "ᚺᛖᚱᛞ✦ᚱᚢᚾ");
		style("husk", 0xD8A860, 0xFFF0D0, 0x6A4A20, 4, 1, 6, 4, 2.4, "minecraft:sandstone", "ᚦᛁᚱᛊᛏ✦ᛞᚢᚾᛖ");
		style("iron_golem", 0xB8C0C8, 0xE8F0F8, 0x3A4048, 4, 1, 8, 4, 1.4, "minecraft:iron_block", "ᚹᚨᚱᛞᛖᚾ✦ᚠᛟᚱᚷᛖ");
		style("magma_cube", 0xFFA020, 0xFF5A1A, 0x5A2008, 6, 2, 8, 6, 3.0, "minecraft:magma_cream", "ᚲᚱᚢᛊᛏ✦ᚲᛟᚱᛖ");
		style("parched", 0xF2C14E, 0xC03A2A, 0x5A2A10, 7, 3, 9, 7, 3.6, "minecraft:bone_meal", "ᛞᛖᛒᛏ✦ᛊᚢᚾ✦ᛞᚱᛃ");
		style("phantom", 0x7A5CFF, 0xF0F4FF, 0x1A1640, 9, 2, 11, 9, 4.0, "minecraft:phantom_membrane", "ᚾᛁᚷᚺᛏ✦ᛊᚲᛃ✦ᚲᚱᛃ");
		style("piglin", 0xF2C14E, 0xFFF0C0, 0x6A4A10, 10, 4, 12, 10, 2.8, "minecraft:gold_nugget", "ᚺᛟᚨᚱᛞ✦ᛏᛟᛚᛚ✦ᚷᛟᛚᛞ");
		style("piglin_brute", 0xD8A040, 0xFFF0C0, 0x5A3A10, 8, 3, 10, 8, 2.6, "minecraft:gilded_blackstone", "ᚲᚱᛟᚹᚾ✦ᚷᛁᛚᛞ✦ᚹᚨᚱᛞ");
		style("pillager", 0xB03028, 0xF2C14E, 0x3A0A08, 6, 2, 8, 6, 3.5, "minecraft:crossbow", "ᚱᚨᛁᛞ✦ᚺᛟᚱᚾ✦ᚹᛟᛚᛚᛖᛃ");
		style("polar_bear", 0xCFE8FF, 0x4A8AD0, 0x1A3A5A, 5, 1, 7, 5, 1.6, "minecraft:snowball", "ᚹᛁᚾᛏᛖᚱ✦ᚲᛟᛚᛞ✦ᚠᚱᛟᛊᛏ");
		style("ravager", 0x9C7B4A, 0xFFE0B0, 0x3A2A18, 4, 1, 6, 4, 2.2, "minecraft:leather_horse_armor", "ᚱᚨᛗᛈᚨᚷᛖ✦ᛊᛏᛟᛗᛈ");
		style("silverfish", 0x8E8A84, 0xB0562A, 0x3A3A36, 6, 3, 7, 6, 6.8, "minecraft:cracked_stone_bricks", "ᚾᛖᛊᛏ✦ᚺᛁᛞᛖ✦ᛒᚢᚱᛊᛏ");
		style("skeleton", 0xE8E4D8, 0xC8D4E0, 0x4A4636, 8, 1, 8, 8, 3.6, "minecraft:bone", "ᚲᚢᛁᚹᛖᚱ✦ᛒᛟᚾᛖ✦ᛊᚺᛟᛏ");
		style("slime", 0xB8F0C0, 0x6EE04A, 0x1A4A1A, 6, 1, 7, 6, 3.2, "minecraft:slime_ball", "ᚺᚢᚾᚷᛖᚱ✦ᛞᛖᚹᛟᚢᚱ");
		style("sniffer", 0xB08050, 0x7CC850, 0x3A2A10, 7, 1, 9, 7, 1.2, "minecraft:pitcher_pod", "ᚱᛟᛟᛏ✦ᛊᛖᛖᛞ✦ᛖᚨᚱᚦ");
		style("snow_golem", 0xE8F4FF, 0x8FD0FF, 0x2A4A6A, 6, 2, 8, 6, 2.0, "minecraft:snowball", "ᛊᚾᛟᚹ✦ᚹᚺᛁᛏᛖᛟᚢᛏ");
		style("spider", 0xE8E4D8, 0x7CE06A, 0x3A3A30, 8, 3, 10, 8, 4.6, "minecraft:string", "ᚹᛖᛒ✦ᛊᛁᛚᚲ✦ᛊᚾᚨᚱᛖ");
		style("stray", 0x7FB8FF, 0xE8F6FF, 0x1A3A6A, 6, 2, 7, 6, 3.0, "minecraft:blue_ice", "ᚱᛁᛗᛖ✦ᚠᚱᛟᛊᛏ✦ᛊᚺᛟᛏ");
		style("vex", 0x4EA8FF, 0xFFB020, 0x101A44, 5, 2, 9, 5, 6.2, "minecraft:gold_nugget", "ᚷᚱᚢᛞᚷᛖ✦ᚷᛚᛁᚾᛏ✦ᚹᚨᛁᛚ");
		style("vindicator", 0xA84030, 0xFFE2C8, 0x3A0E0A, 6, 2, 9, 6, 3.4, "minecraft:iron_axe", "ᛚᛁᛊᛏ✦ᚢᛖᚱᛞᛁᚲᛏ✦ᚨᚲᛊᛖ");
		style("witch", 0x8A3FD0, 0x7CE04A, 0x2A1050, 7, 2, 11, 7, 3.9, "minecraft:glass_bottle", "ᛒᚱᛖᚹ✦ᚲᚨᚢᛚᛞᚱᛟᚾ✦ᚺᛖᛪ");
		style("wither_skeleton", 0x7ED957, 0xE8F0D8, 0x1A2A18, 8, 3, 10, 8, 3.1, "minecraft:wither_skeleton_skull", "ᛟᚨᚦ✦ᛚᛁᚾᛖ✦ᛒᛚᛁᚷᚺᛏ");
		style("wolf", 0xCFE0FF, 0xFF8A3A, 0x2A2A3A, 5, 2, 8, 5, 4.9, "minecraft:rabbit_foot", "ᛈᚨᚲᚲ✦ᛗᛟᛟᚾ✦ᚺᚢᚾᛏ");
		style("zoglin", 0xFF7A1A, 0x8A1F1F, 0x4A1408, 6, 3, 8, 6, 5.6, "minecraft:warped_fungus", "ᚲᚺᚨᚱᚷᛖ✦ᚹᚨᛚᛚ✦ᛒᛟᚢᚾᚲᛖ");
		style("zombie", 0x9A6BFF, 0xBFE8FF, 0x2A2040, 10, 3, 12, 10, 2.8, "minecraft:crying_obsidian", "ᛖᚲᚺᛟ✦ᛚᛟᚱᛞ✦ᚲᛟᚢᚱᛏ");
		style("zombie_villager", 0x7CE86A, 0x4C7A3C, 0x1A3A18, 4, 1, 6, 4, 5.0, "minecraft:emerald", "ᛏᚱᚨᛞᛖ✦ᚱᛟᛏ✦ᛊᛏᚨᛚᛚ");
		style("zombified_piglin", 0xD83A2A, 0xFFD8B0, 0x4A0E0A, 7, 3, 12, 7, 4.3, "minecraft:golden_sword", "ᚹᚱᚨᚦ✦ᛖᛗᛒᛖᚱ✦ᚱᚨᚷᛖ");
		height("blaze", 3.6); height("bogged", 3.6); height("breeze", 3.6); height("cave_spider", 3.4);
		height("copper_golem", 3.6); height("creaking", 7.0); height("creeper", 3.6); height("drowned", 3.6);
		height("elder_guardian", 4.8); height("ender_dragon", 12.0); height("enderman", 3.5);
		height("endermite", 3.4); height("evoker", 3.4); height("ghast", 7.0); height("guardian", 3.6);
		height("hoglin", 4.5); height("husk", 3.6); height("iron_golem", 7.5); height("magma_cube", 3.6);
		height("parched", 3.6); height("phantom", 3.4); height("piglin", 3.8); height("piglin_brute", 4.5);
		height("pillager", 3.8); height("polar_bear", 4.5); height("ravager", 4.5); height("silverfish", 3.4);
		height("skeleton", 4.5); height("slime", 3.6); height("sniffer", 6.5); height("snow_golem", 3.6);
		height("spider", 3.6); height("stray", 3.6); height("vex", 3.4); height("vindicator", 3.5);
		height("witch", 3.6); height("wither_skeleton", 4.5); height("wolf", 3.6); height("zoglin", 4.5);
		height("zombie", 4.5); height("zombie_villager", 3.6); height("zombified_piglin", 4.0);
	}

	private Magic() {
	}

	private static void style(String key, int core, int edge, int deep, int sides, int step, int runes,
			int spokes, double spin, String item, String glyphs) {
		STYLES.put(key, new Style(key, core, edge, deep, sides, step, runes, spokes, spin, item, glyphs));
	}

	private static void height(String key, double h) {
		HEIGHTS.put(key, h);
	}

	public static Style style(String key) {
		Style s = key == null ? null : STYLES.get(key);
		return s != null ? s : STYLES.values().iterator().next();
	}

	public static double radius(String key) {
		double height = HEIGHTS.getOrDefault(key == null ? "" : key, 4.0);
		return Math.max(7.5, Math.min(12.5, height * 2.0));
	}

	public static void draw(ServerLevel level, Vec3 at, String key, double radius, int t, int total) {
		if (level == null || at == null) return;
		Style style = style(key);
		double life = Math.max(0.0, Math.min(1.0, t / (double) Math.max(1, total)));
		double grow = Math.max(0.0, Math.min(1.0, life / 0.18));
		double fade = life > 0.82 ? Math.max(0.0, Math.min(1.0, (1.0 - life) / 0.18)) : 1.0;
		if (fade < 0.2) return;
		double pulse = 1.0 + 0.03 * Math.sin(t * 0.24);
		double r = radius * (0.15 + 0.85 * grow) * pulse;
		Vec3 ground = new Vec3(at.x, at.y + 0.06, at.z);
		double spin = style.spin() * t;
		ParticleOptions core = new net.minecraft.core.particles.DustColorTransitionOptions(style.core() & 0xFFFFFF, style.edge() & 0xFFFFFF, 1.25f);
		ParticleOptions edge = new net.minecraft.core.particles.DustColorTransitionOptions(style.edge() & 0xFFFFFF, style.core() & 0xFFFFFF, 1.1f);
		ParticleOptions halo = new DustParticleOptions(style.deep() & 0xFFFFFF, 1.7f);
		// Outer double ring.
		drawPoints(level, core, ringPoints(ground, r, density(r, 1.0), Math.toRadians(spin)));
		drawPoints(level, halo, ringPoints(ground, r * 0.93, density(r, 0.85), Math.toRadians(spin) + 0.02));
		// Rune band: a small diamond mark at each rune angle.
		int runes = Math.max(4, style.runes());
		java.util.List<Vec3> marks = new java.util.ArrayList<>(runes * 4);
		for (int i = 0; i < runes; i++) {
			double a = Math.toRadians(spin) + i / (double) runes * Math.PI * 2.0;
			double rr = r * 0.84, w = r * 0.04, h = r * 0.065;
			double sn = Math.sin(a), cs = Math.cos(a);
			double cx = ground.x + cs * rr, cz = ground.z + sn * rr;
			marks.add(new Vec3(cx + cs * h, ground.y, cz + sn * h));
			marks.add(new Vec3(cx - sn * w, ground.y, cz + cs * w));
			marks.add(new Vec3(cx - cs * h, ground.y, cz - sn * h));
			marks.add(new Vec3(cx + sn * w, ground.y, cz - cs * w));
		}
		drawPoints(level, edge, marks);
		// Counter-rotating star polygon.
		drawPoints(level, edge, starPoints(ground, r * 0.69, style.sides(), style.step(), Math.toRadians(-(spin * 0.75))));
		// Inner double ring.
		drawPoints(level, core, ringPoints(ground, r * 0.47, density(r, 0.55), Math.toRadians(-(spin * 1.1))));
		drawPoints(level, halo, ringPoints(ground, r * 0.42, density(r, 0.5), Math.toRadians(-(spin * 1.1))));
		// Compass spokes.
		int spokes = Math.max(2, style.spokes());
		java.util.List<Vec3> ticks = new java.util.ArrayList<>(spokes * 3);
		for (int i = 0; i < spokes; i++) {
			double a = Math.toRadians(spin * 1.6) + i / (double) spokes * Math.PI * 2.0;
			double sn = Math.sin(a), cs = Math.cos(a);
			for (int k = 0; k < 3; k++) {
				double rr = r * (0.24 + 0.18 * k / 2.0);
				ticks.add(new Vec3(ground.x + cs * rr, ground.y, ground.z + sn * rr));
			}
		}
		drawPoints(level, edge, ticks);
		// Central sigil.
		drawPoints(level, core, ringPoints(ground, r * 0.14, 10, Math.toRadians(spin) * 2.0));
		drawPoints(level, edge, java.util.List.of(
			new Vec3(ground.x + r * 0.14, ground.y, ground.z),
			new Vec3(ground.x - r * 0.14, ground.y, ground.z),
			new Vec3(ground.x, ground.y, ground.z + r * 0.14),
			new Vec3(ground.x, ground.y, ground.z - r * 0.14)));
	}

	private static int density(double r, double scale) {
		return Math.max(24, Math.min(96, (int) Math.round(r * 10.0 * scale)));
	}

	private static java.util.List<Vec3> ringPoints(Vec3 center, double radius, int count, double phase) {
		int n = Math.max(8, count);
		java.util.List<Vec3> out = new java.util.ArrayList<>(n);
		for (int i = 0; i < n; i++) {
			double a = phase + i / (double) n * Math.PI * 2.0;
			out.add(new Vec3(center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius));
		}
		return out;
	}

	private static java.util.List<Vec3> starPoints(Vec3 center, double radius, int sidesRaw, int stepRaw, double phase) {
		int sides = Math.max(3, sidesRaw);
		int step = Math.max(1, stepRaw) % sides;
		if (step == 0) step = 1;
		int samples = Math.max(5, Math.min(14, (int) (radius * 1.25)));
		java.util.List<Vec3> pts = new java.util.ArrayList<>(sides * samples);
		for (int i = 0; i < sides; i++) {
			double a0 = phase + i / (double) sides * Math.PI * 2.0;
			double a1 = phase + ((i + step) % sides) / (double) sides * Math.PI * 2.0;
			Vec3 a = new Vec3(center.x + Math.cos(a0) * radius, center.y, center.z + Math.sin(a0) * radius);
			Vec3 b = new Vec3(center.x + Math.cos(a1) * radius, center.y, center.z + Math.sin(a1) * radius);
			for (int s = 0; s < samples; s++) {
				double k = s / (double) samples;
				pts.add(new Vec3(a.x + (b.x - a.x) * k, center.y, a.z + (b.z - a.z) * k));
			}
		}
		return pts;
	}

	private static void drawPoints(ServerLevel level, ParticleOptions option, java.util.List<Vec3> points) {
		for (Vec3 p : points) level.sendParticles(option, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
	}

	private record Note(int at, String sound, float pitch, float volume, int times, int every, float step) {
	}

	private static final Note[] OPEN = {
		new Note(0, "block.conduit.activate", 3.5f, 0.5f, 1, 1, 0f),
		new Note(0, "block.beacon.activate", 3.0f, 0.5f, 1, 1, 0f),
		new Note(2, "block.amethyst_block.resonate", 3.0f, 0.6f, 3, 4, 0.08f),
		new Note(8, "entity.evoker.cast_spell", 4.0f, 0.55f, 1, 1, 0f),
		new Note(12, "block.amethyst_block.chime", 2.5f, 0.65f, 3, 4, 0.07f),
	};
	private static final Note[] CAST = {
		new Note(0, "entity.warden.sonic_boom", 3.5f, 0.4f, 1, 1, 0f),
		new Note(0, "block.respawn_anchor.deplete", 4.5f, 0.5f, 1, 1, 0f),
		new Note(1, "block.amethyst_block.resonate", 4.0f, 0.5f, 4, 2, 0.09f),
		new Note(6, "entity.evoker.cast_spell", 5.0f, 0.5f, 1, 1, 0f),
		new Note(10, "item.trident.thunder", 4.0f, 0.6f, 1, 1, 0f),
	};
	private static final Note[] FADE = {
		new Note(0, "block.enchantment_table.use", 2.5f, 0.5f, 2, 8, 0.05f),
		new Note(4, "block.amethyst_block.chime", 3.0f, 0.6f, 1, 1, 0f),
		new Note(10, "block.beacon.deactivate", 3.0f, 0.5f, 1, 1, 0f),
	};

	private static void playScore(ServerLevel level, Vec3 at, Note[] score) {
		if (level == null || at == null) return;
		String dim = BossUtil.dimensionId(level);
		for (Note note : score) {
			for (int k = 0; k < Math.max(1, note.times()); k++) {
				int delay = note.at() + k * note.every();
				float pitch = Math.max(0.5f, Math.min(2.0f, note.pitch() + note.step() * k));
				Cine.later(dim, delay, (lvl, age) -> {
					if (lvl != null) BossUtil.sound(lvl, "minecraft:" + note.sound(), at, note.volume(), pitch);
					return false;
				});
			}
		}
	}

	public static void castSound(ServerLevel level, Vec3 at) {
		playScore(level, at, CAST);
	}

	public static void openSound(ServerLevel level, Vec3 at) {
		playScore(level, at, OPEN);
	}

	public static void fadeSound(ServerLevel level, Vec3 at) {
		playScore(level, at, FADE);
	}

}
