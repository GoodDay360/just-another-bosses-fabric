package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Look;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Note;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Playing;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Cine;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Magic;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Exact pure-Java port of {@code rust/src/common/magic.rs}: the dust-particle circle, the
 * staged {@link MagicCircle} and the display-entity {@link Sigil}. Uses the shared style table
 * from {@code core.Magic} but follows Rust's geometry, bloom/fade, runes, star polygon, spokes
 * and scores.
 */
final class BespokeMagic {
	private static final double TAU = Math.PI * 2.0;

	private static final Note[] OPEN = KitCore.score(
		KitCore.hit(0, "block.conduit.activate", 0.5f, 3.5f),
		KitCore.hit(0, "block.beacon.activate", 0.5f, 3.0f),
		KitCore.roll(2, "block.amethyst_block.resonate", 0.6f, 3.0f, 3, 4, 0.08f),
		KitCore.hit(8, "entity.evoker.cast_spell", 0.55f, 4.0f),
		KitCore.roll(12, "block.amethyst_block.chime", 0.65f, 2.5f, 3, 4, 0.07f));
	private static final Note[] CAST = KitCore.score(
		KitCore.hit(0, "entity.warden.sonic_boom", 0.4f, 3.5f),
		KitCore.hit(0, "block.respawn_anchor.deplete", 0.5f, 4.5f),
		KitCore.roll(1, "block.amethyst_block.resonate", 0.5f, 4.0f, 4, 2, 0.09f),
		KitCore.hit(6, "entity.evoker.cast_spell", 0.5f, 5.0f),
		KitCore.hit(10, "item.trident.thunder", 0.6f, 4.0f));
	private static final Note[] FADE = KitCore.score(
		KitCore.roll(0, "block.enchantment_table.use", 0.5f, 2.5f, 2, 8, 0.05f),
		KitCore.hit(4, "block.amethyst_block.chime", 0.6f, 3.0f),
		KitCore.hit(10, "block.beacon.deactivate", 0.5f, 3.0f));

	private BespokeMagic() {
	}

	static void castSound(ServerLevel level, Vec3 at) {
		if (level == null || at == null) return;
		Cine.play(BossUtil.dimensionId(level), KitCore.scoreEffect(at, CAST));
	}

	static void openSound(ServerLevel level, Vec3 at) {
		if (level == null || at == null) return;
		Cine.play(BossUtil.dimensionId(level), KitCore.scoreEffect(at, OPEN));
	}

	private static Vec3 ground(Vec3 at, double dy) {
		return new Vec3(at.x, at.y + dy, at.z);
	}

	private static List<Vec3> ringPoints(Vec3 center, double radius, int count, double phase) {
		int n = Math.max(8, count);
		List<Vec3> out = new ArrayList<>(n);
		for (int i = 0; i < n; i++) {
			double a = phase + i / (double) n * TAU;
			out.add(new Vec3(center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius));
		}
		return out;
	}

	private static List<Vec3> starPoints(Vec3 center, double radius, int sidesRaw, int stepRaw, double phase) {
		int sides = Math.max(3, sidesRaw);
		int step = Math.max(1, stepRaw) % sides;
		if (step == 0) step = 1;
		int samples = Math.max(5, Math.min(14, (int) (radius * 1.25)));
		List<Vec3> pts = new ArrayList<>(sides * samples);
		for (int i = 0; i < sides; i++) {
			double a0 = phase + i / (double) sides * TAU;
			double a1 = phase + ((i + step) % sides) / (double) sides * TAU;
			Vec3 a = new Vec3(center.x + Math.cos(a0) * radius, center.y, center.z + Math.sin(a0) * radius);
			Vec3 b = new Vec3(center.x + Math.cos(a1) * radius, center.y, center.z + Math.sin(a1) * radius);
			for (int s = 0; s < samples; s++) {
				double k = s / (double) samples;
				pts.add(new Vec3(a.x + (b.x - a.x) * k, center.y, a.z + (b.z - a.z) * k));
			}
		}
		return pts;
	}

	static void draw(ServerLevel level, Vec3 at, String key, double radius, int t, int total) {
		if (level == null || at == null) return;
		Magic.Style style = Magic.style(key);
		double life = Math.max(0.0, Math.min(1.0, t / (double) Math.max(1, total)));
		double grow = Math.max(0.0, Math.min(1.0, life / 0.18));
		double fade = life > 0.82 ? Math.max(0.0, Math.min(1.0, (1.0 - life) / 0.18)) : 1.0;
		if (fade < 0.2) return;
		double pulse = 1.0 + 0.03 * Math.sin(t * 0.24);
		double r = radius * (0.15 + 0.85 * grow) * pulse;
		Vec3 ground = ground(at, 0.06);
		double spin = style.spin() * t;
		Look core = Look.fade(style.core(), style.edge(), 1.25f);
		Look edge = Look.fade(style.edge(), style.core(), 1.1f);
		Look halo = Look.dust(style.deep(), 1.7f);

		// Outer double ring.
		KitCore.drawAt(level, core, ringPoints(ground, r, density(r, 1.0), Math.toRadians(spin)));
		KitCore.drawAt(level, halo, ringPoints(ground, r * 0.93, density(r, 0.85), Math.toRadians(spin) + 0.02));
		// Rune band: a small diamond mark at each rune angle.
		int runes = Math.max(4, style.runes());
		List<Vec3> marks = new ArrayList<>(runes * 4);
		for (int i = 0; i < runes; i++) {
			double a = Math.toRadians(spin) + i / (double) runes * TAU;
			double rr = r * 0.84;
			double w = r * 0.04;
			double h = r * 0.065;
			double s = Math.sin(a), c = Math.cos(a);
			double cx = ground.x + c * rr, cz = ground.z + s * rr;
			marks.add(new Vec3(cx + c * h, ground.y, cz + s * h));
			marks.add(new Vec3(cx - s * w, ground.y, cz + c * w));
			marks.add(new Vec3(cx - c * h, ground.y, cz - s * h));
			marks.add(new Vec3(cx + s * w, ground.y, cz - c * w));
		}
		KitCore.drawAt(level, edge, marks);
		// Counter-rotating star polygon.
		List<Vec3> star = starPoints(ground, r * 0.69, style.sides(), style.step(),
			Math.toRadians(-(spin * 0.75)));
		KitCore.drawAt(level, edge, star);
		// Inner double ring.
		KitCore.drawAt(level, core, ringPoints(ground, r * 0.47, density(r, 0.55), Math.toRadians(-(spin * 1.1))));
		KitCore.drawAt(level, halo, ringPoints(ground, r * 0.42, density(r, 0.5), Math.toRadians(-(spin * 1.1))));
		// Compass spokes.
		int spokes = Math.max(2, style.spokes());
		List<Vec3> ticks = new ArrayList<>(spokes * 3);
		for (int i = 0; i < spokes; i++) {
			double a = Math.toRadians(spin * 1.6) + i / (double) spokes * TAU;
			double s = Math.sin(a), c = Math.cos(a);
			for (int k = 0; k < 3; k++) {
				double rr = r * (0.24 + 0.18 * k / 2.0);
				ticks.add(new Vec3(ground.x + c * rr, ground.y, ground.z + s * rr));
			}
		}
		KitCore.drawAt(level, edge, ticks);
		// Central sigil.
		KitCore.drawAt(level, core, ringPoints(ground, r * 0.14, 10, Math.toRadians(spin) * 2.0));
		KitCore.drawAt(level, edge, List.of(
			new Vec3(ground.x + r * 0.14, ground.y, ground.z),
			new Vec3(ground.x - r * 0.14, ground.y, ground.z),
			new Vec3(ground.x, ground.y, ground.z + r * 0.14),
			new Vec3(ground.x, ground.y, ground.z - r * 0.14)));
	}

	private static int density(double r, double scale) {
		return Math.max(24, Math.min(96, (int) Math.round(r * 10.0 * scale)));
	}

	static final class MagicCircle implements Cine.Effect {
		private final Vec3 at;
		private final String key;
		private final int ticks;
		private double radius = 8.0;
		private boolean sound;
		private int t;
		private Playing playing;
		private boolean fading;

		MagicCircle(Vec3 at, String key, int ticks) {
			this.at = at;
			this.key = key;
			this.ticks = Math.max(1, ticks);
		}

		MagicCircle withSound() {
			this.sound = true;
			this.playing = new Playing(OPEN);
			return this;
		}

		MagicCircle sized(double radius) {
			this.radius = radius;
			return this;
		}

		@Override
		public boolean tick(ServerLevel level, int age) {
			draw(level, at, key, radius, t, ticks);
			if (t / (double) ticks >= 0.82 && !fading) {
				fading = true;
				playing = new Playing(FADE);
			}
			if (playing != null && !playing.tick(level, at)) playing = null;
			t++;
			return t < ticks;
		}
	}

	static final class Sigil implements Cine.Effect {
		private final Vec3 at;
		private final String key;
		private final double radius;
		private final int ticks;
		private int t;
		private float yaw;
		private Entity text;
		private final List<Entity> motes = new ArrayList<>();
		private boolean spawned;

		Sigil(Vec3 at, String key, int ticks, double radius) {
			this.at = at;
			this.key = key;
			this.ticks = Math.max(1, ticks);
			this.radius = radius;
		}

		private static String glyphRing(String glyphs, int target) {
			StringBuilder out = new StringBuilder();
			int count = 0;
			while (count < target) {
				if (out.length() > 0) {
					out.append('\u3000');
					count++;
				}
				out.append(glyphs);
				count += glyphs.codePointCount(0, glyphs.length());
			}
			return out.toString();
		}

		private static ListTag floats(float... values) {
			ListTag list = new ListTag();
			for (float v : values) list.add(FloatTag.valueOf(v));
			return list;
		}

		private static CompoundTag textDisplayNbt(Magic.Style style, float scale) {
			String ring = glyphRing(style.glyphs(), 14);
			String colour = String.format("#%06X", style.core() & 0xFFFFFF);
			CompoundTag text = new CompoundTag();
			text.putString("text", ring);
			text.putString("color", colour);
			text.putBoolean("bold", true);
			CompoundTag transform = new CompoundTag();
			transform.put("left_rotation", floats(0f, 0f, 0f, 1f));
			transform.put("right_rotation", floats(0f, 0f, 0f, 1f));
			transform.put("translation", floats(0f, 0f, 0f));
			transform.put("scale", floats(scale, scale, scale));
			CompoundTag brightness = new CompoundTag();
			brightness.putInt("sky", 15);
			brightness.putInt("block", 15);
			ListTag tags = new ListTag();
			tags.add(StringTag.valueOf(Fx.FX_TAG));
			CompoundTag nbt = new CompoundTag();
			nbt.put("text", text);
			nbt.putInt("line_width", 1000);
			nbt.putInt("background", 0);
			nbt.putString("alignment", "center");
			nbt.putString("billboard", "fixed");
			nbt.put("Rotation", floats(0f, 90f));
			nbt.put("transformation", transform);
			nbt.putInt("teleport_duration", 2);
			nbt.putFloat("view_range", 2.0f);
			nbt.put("brightness", brightness);
			nbt.putBoolean("Glowing", true);
			nbt.putInt("glow_color_override", style.core());
			nbt.put("Tags", tags);
			return nbt;
		}

		private void spawn(ServerLevel level) {
			spawned = true;
			Magic.Style style = Magic.style(key);
			Vec3 g = ground(at, 0.07);
			text = Fx.summonHelper(level, "minecraft:text_display", g, textDisplayNbt(style, (float) (radius * 0.27)));
			int count = Math.max(4, Math.min(10, style.sides()));
			for (int i = 0; i < count; i++) {
				Entity actual = spawnItemMote(level, style, g);
				if (actual != null) motes.add(actual);
			}
		}

		private Entity spawnItemMote(ServerLevel level, Magic.Style style, Vec3 at) {
			CompoundTag nbt = Fx.itemDisplay(style.item(), (float) (radius * 0.14), style.core(), 2);
			return Fx.summonHelper(level, "minecraft:item_display", at, nbt);
		}

		private void discard(ServerLevel level) {
			if (text != null) {
				Fx.discardHelper(level, text);
				text = null;
			}
			for (Entity e : motes) Fx.discardHelper(level, e);
			motes.clear();
		}

		@Override
		public boolean tick(ServerLevel level, int age) {
			if (!spawned) spawn(level);
			if (t >= ticks) {
				discard(level);
				return false;
			}
			Magic.Style style = Magic.style(key);
			yaw = (float) ((yaw + style.spin()) % 360.0);
			Vec3 g = ground(at, 0.07);
			if (text != null && !text.isRemoved()) {
				text.setYRot(yaw);
				text.setXRot(90f);
				text.teleportTo(g.x, g.y, g.z);
			}
			int n = Math.max(1, motes.size());
			double spin = Math.sin(t * 0.08);
			for (int i = 0; i < motes.size(); i++) {
				Entity e = motes.get(i);
				if (e == null || e.isRemoved()) continue;
				double a = Math.toRadians(yaw) + i / (double) n * TAU;
				double r = radius * 0.82;
				Vec3 pos = new Vec3(at.x + Math.cos(a) * r, at.y + 1.1 + (spin + i) * 0.08,
					at.z + Math.sin(a) * r);
				e.setYRot(-yaw * 2.0f);
				e.setXRot(0f);
				e.teleportTo(pos.x, pos.y, pos.z);
			}
			t++;
			return true;
		}

		@Override
		public void cleanUp(ServerLevel level) {
			if (level != null) discard(level);
			else {
				text = null;
				motes.clear();
			}
		}
	}
}
