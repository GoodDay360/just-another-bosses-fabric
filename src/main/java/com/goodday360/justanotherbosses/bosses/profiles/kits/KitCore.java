package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig;
import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Cine;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.PowerParticleOption;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Pure-Java port of the shared {@code common/cine} helpers (shape, look, prop, sound, tell,
 * stage, impact) plus combat strike helpers from {@code common/strike.rs}, all in the profile
 * kit package. Vanilla-only particles, displays and sounds.
 */
public final class KitCore {
	public static final double TAU = Math.PI * 2.0;

	private static final AtomicInteger DEBRIS_COUNT = new AtomicInteger();
	private static final AtomicInteger SPIKE_COUNT = new AtomicInteger();
	private static final int MAX_DEBRIS = 64;
	private static final int MAX_SPIKES = 64;

	private KitCore() {
	}

	// ---- geometry / maths ----

	public static Vec3 up(Vec3 at, double dy) {
		return new Vec3(at.x, at.y + dy, at.z);
	}

	public static Vec3 add(Vec3 a, double x, double y, double z) {
		return new Vec3(a.x + x, a.y + y, a.z + z);
	}

	public static double flatDist(Vec3 a, Vec3 b) {
		double dx = a.x - b.x;
		double dz = a.z - b.z;
		return Math.sqrt(dx * dx + dz * dz);
	}

	public static double dist(Vec3 a, Vec3 b) {
		return a.distanceTo(b);
	}

	/** Flat unit direction [x, z] from a to b (default [0,1] on top of each other). */
	public static double[] flatDir(Vec3 a, Vec3 b) {
		double dx = b.x - a.x;
		double dz = b.z - a.z;
		double l = Math.sqrt(dx * dx + dz * dz);
		if (l < 1e-6) return new double[] {0.0, 1.0};
		return new double[] {dx / l, dz / l};
	}

	public static double[] turn(double[] dir, double angle) {
		double s = Math.sin(angle), c = Math.cos(angle);
		return new double[] {dir[0] * c - dir[1] * s, dir[0] * s + dir[1] * c};
	}

	public static Vec3 ahead(Vec3 at, double[] dir, double d) {
		return new Vec3(at.x + dir[0] * d, at.y, at.z + dir[1] * d);
	}

	/** Minecraft yaw (degrees) facing along flat dir. */
	public static float yawOf(double[] dir) {
		return (float) Math.toDegrees(Math.atan2(-dir[0], dir[1]));
	}

	public static List<Vec3> ring(Vec3 center, double radius, int n, double phase) {
		List<Vec3> out = new ArrayList<>();
		int count = Math.max(1, n);
		for (int i = 0; i < count; i++) {
			double a = phase + i / (double) count * TAU;
			out.add(new Vec3(center.x + radius * Math.cos(a), center.y, center.z + radius * Math.sin(a)));
		}
		return out;
	}

	public static List<Vec3> arc(Vec3 center, double radius, double[] dir, double width, int n) {
		int steps = Math.max(2, n) - 1;
		double base = Math.atan2(dir[1], dir[0]);
		List<Vec3> out = new ArrayList<>();
		for (int i = 0; i <= steps; i++) {
			double a = base - width / 2.0 + width * i / (double) steps;
			out.add(new Vec3(center.x + radius * Math.cos(a), center.y, center.z + radius * Math.sin(a)));
		}
		return out;
	}

	public static List<Vec3> line(Vec3 from, Vec3 to, int n) {
		int steps = Math.max(2, n) - 1;
		List<Vec3> out = new ArrayList<>();
		for (int i = 0; i <= steps; i++) {
			double t = i / (double) steps;
			out.add(from.add(to.subtract(from).scale(t)));
		}
		return out;
	}

	public static List<Vec3> strip(Vec3 from, double[] dir, double length, double half, int perSide, int perEnd) {
		double sideX = -dir[1] * half, sideZ = dir[0] * half;
		Vec3 tip = ahead(from, dir, length);
		List<Vec3> points = new ArrayList<>();
		points.addAll(line(new Vec3(from.x + sideX, from.y, from.z + sideZ),
			new Vec3(tip.x + sideX, tip.y, tip.z + sideZ), perSide));
		points.addAll(line(new Vec3(from.x - sideX, from.y, from.z - sideZ),
			new Vec3(tip.x - sideX, tip.y, tip.z - sideZ), perSide));
		points.addAll(line(new Vec3(from.x + sideX, from.y, from.z + sideZ),
			new Vec3(from.x - sideX, from.y, from.z - sideZ), perEnd));
		points.addAll(line(new Vec3(tip.x + sideX, tip.y, tip.z + sideZ),
			new Vec3(tip.x - sideX, tip.y, tip.z - sideZ), perEnd));
		return points;
	}

	public static List<Vec3> lanePoints(Vec3 from, double[] dir, double length, double half) {
		List<Vec3> pts = new ArrayList<>(strip(up(from, 0.12), dir, length, half, 18, 3));
		double d = 0.8;
		while (d < length) {
			pts.add(up(ahead(from, dir, d), 0.12));
			d += 1.4;
		}
		return pts;
	}

	public static List<Vec3> wedge(Vec3 apex, double[] dir, double reach, double width, int n) {
		double[] left = turn(dir, width / 2.0);
		double[] right = turn(dir, -width / 2.0);
		List<Vec3> points = new ArrayList<>();
		points.addAll(line(apex, ahead(apex, left, reach), n / 3 + 2));
		points.addAll(line(apex, ahead(apex, right, reach), n / 3 + 2));
		points.addAll(arc(apex, reach, dir, width, n / 3 + 3));
		return points;
	}

	public static List<Vec3> helix(Vec3 center, double radius, double height, double turns, double phase, int n) {
		int steps = Math.max(2, n) - 1;
		List<Vec3> out = new ArrayList<>();
		for (int i = 0; i <= steps; i++) {
			double t = i / (double) steps;
			double a = phase + t * turns * TAU;
			out.add(new Vec3(center.x + radius * Math.cos(a), center.y + t * height, center.z + radius * Math.sin(a)));
		}
		return out;
	}

	public static List<Vec3> sphere(Vec3 center, double radius, int n) {
		double golden = Math.PI * (3.0 - Math.sqrt(5.0));
		List<Vec3> out = new ArrayList<>();
		int count = Math.max(1, n);
		for (int i = 0; i < count; i++) {
			double y = 1.0 - 2.0 * (i + 0.5) / count;
			double r = Math.sqrt(Math.max(0.0, 1.0 - y * y));
			double a = golden * i;
			out.add(new Vec3(center.x + radius * r * Math.cos(a), center.y + radius * y,
				center.z + radius * r * Math.sin(a)));
		}
		return out;
	}

	public static List<Vec3> crack(Vec3 from, Vec3 to, int n, double jag, Rng rng) {
		double[] dir = flatDir(from, to);
		double sideX = -dir[1], sideZ = dir[0];
		int steps = Math.max(2, n) - 1;
		List<Vec3> out = new ArrayList<>();
		for (int i = 0; i <= steps; i++) {
			double t = i / (double) steps;
			Vec3 p = from.add(to.subtract(from).scale(t));
			double k = (i == 0 || i == steps) ? 0.0 : rng.range(-jag, jag);
			out.add(new Vec3(p.x + sideX * k, p.y, p.z + sideZ * k));
		}
		return out;
	}

	public static Vec3 inDisc(Vec3 center, double radius, Random rng) {
		double r = radius * Math.sqrt(rng.nextDouble());
		double a = rng.nextDouble() * TAU;
		return new Vec3(center.x + r * Math.cos(a), center.y, center.z + r * Math.sin(a));
	}

	public static float[] quat(float ax, float ay, float az, float angle) {
		float s = (float) Math.sin(angle / 2.0);
		float c = (float) Math.cos(angle / 2.0);
		return new float[] {ax * s, ay * s, az * s, c};
	}

	public static float[] quatThen(float[] a, float[] b) {
		float ax = a[0], ay = a[1], az = a[2], aw = a[3];
		float bx = b[0], by = b[1], bz = b[2], bw = b[3];
		return new float[] {
			bw * ax + bx * aw + by * az - bz * ay,
			bw * ay - bx * az + by * aw + bz * ax,
			bw * az + bx * ay - by * ax + bz * aw,
			bw * aw - bx * ax - by * ay - bz * az
		};
	}

	public static double ease(double t) {
		t = Math.max(0.0, Math.min(1.0, t));
		return t * t * (3.0 - 2.0 * t);
	}

	public static double easeIn(double t) {
		t = Math.max(0.0, Math.min(1.0, t));
		return t * t * t;
	}

	public static double easeOut(double t) {
		double u = 1.0 - Math.max(0.0, Math.min(1.0, t));
		return 1.0 - u * u * u;
	}

	// ---- looks (particles) ----

	public static final class Look {
		public final String particle;
		public int rgb = 0xFFFFFF;
		public int toRgb = -1;
		public float scale = 1.0f;
		public String block;
		public double sx, sy, sz;
		public double speed;
		public int count = 1;

		private Look(String particle) {
			this.particle = particle;
		}

		public static Look of(String particle) {
			return new Look(normalize(particle));
		}

		public static Look dust(int rgb, float scale) {
			Look l = new Look("minecraft:dust");
			l.rgb = rgb;
			l.scale = scale;
			return l;
		}

		public static Look fade(int from, int to, float scale) {
			Look l = new Look("minecraft:dust_color_transition");
			l.rgb = from;
			l.toRgb = to;
			l.scale = scale;
			return l;
		}

		public static Look block(String block) {
			Look l = new Look("minecraft:block");
			l.block = block;
			return l;
		}

		public static Look tinted(String particle, int rgb) {
			Look l = new Look(normalize(particle));
			l.rgb = rgb;
			return l;
		}

		public Look spread(double x, double y, double z) {
			this.sx = x;
			this.sy = y;
			this.sz = z;
			return this;
		}

		public Look speed(double speed) {
			this.speed = speed;
			return this;
		}

		public Look count(int count) {
			this.count = count;
			return this;
		}

		public Look sized(float scale) {
			this.scale = scale;
			return this;
		}
	}

	public static String normalize(String id) {
		if (id == null || id.isEmpty()) return "minecraft:smoke";
		return id.indexOf(':') >= 0 ? id : "minecraft:" + id;
	}

	public static final Look PtSnowflake() {
		return Look.of("minecraft:snowflake");
	}

	public static final Look PtLargeSmoke() {
		return Look.of("minecraft:large_smoke");
	}

	public static ParticleOptions particleOptions(Look l) {
		Identifier id = BossUtil.id(l.particle);
		ParticleType<?> type = id == null ? null : BuiltInRegistries.PARTICLE_TYPE.getOptional(id).orElse(null);
		if (type == null) return ParticleTypes.SMOKE;
		if (type == ParticleTypes.DUST) return new DustParticleOptions(l.rgb & 0xFFFFFF, l.scale);
		if (type == ParticleTypes.DUST_COLOR_TRANSITION) {
			int to = l.toRgb < 0 ? l.rgb : l.toRgb;
			return new DustColorTransitionOptions(l.rgb & 0xFFFFFF, to & 0xFFFFFF, l.scale);
		}
		if (type == ParticleTypes.BLOCK || type == ParticleTypes.FALLING_DUST) {
			BlockState state = blockState(l.block);
			if (state == null) return null;
			return new BlockParticleOption((ParticleType<BlockParticleOption>) type, state);
		}
		if (type == ParticleTypes.FLASH) return ColorParticleOption.create(ParticleTypes.FLASH, l.rgb & 0xFFFFFF);
		if (type == ParticleTypes.ENTITY_EFFECT) {
			return ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, l.rgb & 0xFFFFFF);
		}
		if (type == ParticleTypes.TINTED_LEAVES) {
			return ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, l.rgb & 0xFFFFFF);
		}
		if (type == ParticleTypes.DRAGON_BREATH) {
			return PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0f);
		}
		if (type instanceof ParticleOptions opts) return opts;
		return ParticleTypes.SMOKE;
	}

	private static BlockState blockState(String block) {
		if (block == null) return null;
		String name = block;
		int br = block.indexOf('[');
		if (br >= 0) name = block.substring(0, br);
		Identifier id = BossUtil.id(name);
		var holder = id == null ? null : BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
		return holder == null ? null : holder.defaultBlockState();
	}

	/** Draws look at every point (one send per point, like Rust). */
	public static void draw(KitHost h, Look look, List<Vec3> points, boolean danger) {
		if (h == null || look == null || points == null || points.isEmpty()) return;
		ParticleOptions opts = particleOptions(look);
		if (opts == null) return;
		ServerLevel level = h.level();
		int count = Math.max(1, look.count);
		for (Vec3 p : points) {
			level.sendParticles(opts, p.x, p.y, p.z, count, look.sx, look.sy, look.sz, look.speed);
		}
	}

	public static void puff(KitHost h, Look look, Vec3 at, boolean danger) {
		draw(h, look, List.of(at), danger);
	}

	public static void drawAt(ServerLevel level, Look look, List<Vec3> points) {
		if (level == null || look == null || points == null || points.isEmpty()) return;
		ParticleOptions opts = particleOptions(look);
		if (opts == null) return;
		int count = Math.max(1, look.count);
		for (Vec3 p : points) {
			level.sendParticles(opts, p.x, p.y, p.z, count, look.sx, look.sy, look.sz, look.speed);
		}
	}

	public static void puffAt(ServerLevel level, Look look, Vec3 at) {
		drawAt(level, look, List.of(at));
	}

	// ---- sound scores ----

	public static final class Note {
		public final int at;
		public final String sound;
		public final float pitch;
		public final float volume;
		public final int times;
		public final int every;
		public final float step;

		public Note(int at, String sound, float pitch, float volume, int times, int every, float step) {
			this.at = at;
			this.sound = normalize(sound);
			this.pitch = pitch;
			this.volume = volume;
			this.times = Math.max(1, times);
			this.every = Math.max(1, every);
			this.step = step;
		}
	}

	public static Note hit(int at, String sound, float pitch, float volume) {
		return new Note(at, sound, pitch, volume, 1, 1, 0.0f);
	}

	public static Note roll(int at, String sound, float pitch, float volume, int times, int every, float step) {
		return new Note(at, sound, pitch, volume, times, every, step);
	}

	public static Note[] score(Note... notes) {
		return notes;
	}

	public static int scoreLength(Note[] score) {
		int max = 0;
		for (Note n : score) {
			max = Math.max(max, n.at + (Math.max(1, n.times) - 1) * n.every);
		}
		return max + 1;
	}

	public static void sound(ServerLevel level, String id, Vec3 at, float volume, float pitch) {
		if (level == null || at == null) return;
		BossUtil.sound(level, normalize(id), at, SoundSource.HOSTILE, volume,
			Math.max(0.5f, Math.min(2.0f, pitch)));
	}

	public static final class Playing {
		private final Note[] score;
		private int tick;
		private final boolean danger;

		public Playing(Note[] score) {
			this(score, false);
		}

		public Playing(Note[] score, boolean danger) {
			this.score = score;
			this.danger = danger;
		}

		/** Plays this tick's layers at {@code at}; false once over. */
		public boolean tick(ServerLevel level, Vec3 at) {
			int t = tick;
			tick++;
			for (Note note : score) {
				int since = t - note.at;
				if (since < 0) continue;
				int k = since / note.every;
				if (since % note.every != 0 || k >= note.times) continue;
				sound(level, note.sound, at, note.volume, note.pitch + note.step * k);
			}
			return tick < scoreLength(score);
		}
	}

	public static final class Voices {
		private final List<Object[]> voices = new ArrayList<>();

		public void play(Vec3 at, Note[] score) {
			voices.add(new Object[] {at, new Playing(score)});
		}

		public void tick(ServerLevel level) {
			voices.removeIf(v -> !((Playing) v[1]).tick(level, (Vec3) v[0]));
		}

		public boolean isEmpty() {
			return voices.isEmpty();
		}
	}

	// ---- telegraphs ----

	public static final class Palette {
		public final Look aim;
		public final Look locked;
		public final int lock;

		public Palette(Look aim, Look locked, int lock) {
			this.aim = aim;
			this.locked = locked;
			this.lock = lock;
		}

		public void draw(KitHost h, List<Vec3> points, int left) {
			Look look = left <= lock ? locked : aim;
			KitCore.draw(h, look, points, true);
		}

		public void drawAt(ServerLevel level, List<Vec3> points, int left) {
			Look look = left <= lock ? locked : aim;
			KitCore.drawAt(level, look, points);
		}
	}

	/** A wind-up: least + up to jitter ticks, sometimes (holdChance) held 10-20 ticks longer. */
	public static int windup(Rng rng, int least, int jitter, double holdChance) {
		int base = least + (int) (rng.unit() * Math.max(0, jitter));
		if (rng.unit() < holdChance) {
			return base + 10 + (int) (rng.unit() * 10.0);
		}
		return base;
	}

	/** Rust mark_points (boss-specific palettes): outer radius*8 clamped 12-52, inner grows. */
	public static List<Vec3> markPoints(Vec3 at, double radius, int left, int total) {
		Vec3 ground = up(at, 0.12);
		int n = Math.max(10, Math.min(56, (int) (radius * 7.0)));
		List<Vec3> points = new ArrayList<>(ring(ground, radius, n, 0.0));
		double grow = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
		double inner = Math.max(0.25, radius * grow);
		points.addAll(ring(ground, inner, (int) (n * grow) + 4, left * 0.15));
		return points;
	}

	public static double scaleFor(KitHost h, String name, String phaseKey, double fallback) {
		Values sizes = ProfileConfig.get("sizes", h.level());
		double v = sizes.number("sizes." + name + "." + phaseKey, -1.0);
		if (v <= 0.0) v = sizes.number("sizes." + name, -1.0);
		return v > 0.0 ? v : fallback;
	}

	public static final class Mark {
		public Vec3 at;
		public final double radius;
		public int left;
		public final int total;
		public final int tag;

		public Mark(Vec3 at, double radius, int ticks, int tag) {
			this.at = at;
			this.radius = radius;
			this.left = Math.max(1, ticks);
			this.total = Math.max(1, ticks);
			this.tag = tag;
		}

		public List<Vec3> points() {
			Vec3 ground = up(at, 0.12);
			int n = Math.max(10, Math.min(56, (int) (radius * 7.0)));
			List<Vec3> points = new ArrayList<>(ring(ground, radius, n, 0.0));
			double grow = 1.0 - Math.max(0, left - 1) / (double) total;
			double inner = Math.max(0.25, radius * grow);
			points.addAll(ring(ground, inner, (int) (n * grow) + 4, left * 0.15));
			return points;
		}
	}

	/** Ticks marks: draws each in palette, decrements, returns those that landed. */
	public static List<Mark> tickMarks(KitHost h, Palette palette, List<Mark> marks) {
		List<Mark> landed = new ArrayList<>();
		for (Mark mark : marks) {
			palette.draw(h, mark.points(), mark.left);
			mark.left--;
			if (mark.left <= 0) landed.add(mark);
		}
		marks.removeAll(landed);
		return landed;
	}

	// ---- display props ----

	public static final class Pose {
		public final float[] rot;
		public final float[] scale;
		public final float[] offset;
		public final float[] spin;

		public Pose(float[] rot, float[] scale, float[] offset, float[] spin) {
			this.rot = rot;
			this.scale = scale;
			this.offset = offset;
			this.spin = spin;
		}

		public static Pose sized(float scale) {
			return new Pose(new float[] {0, 0, 0, 1}, new float[] {scale, scale, scale},
				new float[] {0, 0, 0}, new float[] {0, 0, 0, 1});
		}

		public static Pose block(float x, float y, float z) {
			return new Pose(new float[] {0, 0, 0, 1}, new float[] {x, y, z},
				new float[] {-x / 2f, 0f, -z / 2f}, new float[] {0, 0, 0, 1});
		}

		public static Pose blockCentred(float x, float y, float z) {
			return new Pose(new float[] {0, 0, 0, 1}, new float[] {x, y, z},
				new float[] {-x / 2f, -y / 2f, -z / 2f}, new float[] {0, 0, 0, 1});
		}

		public Pose turned(float[] rot) {
			return new Pose(rot, scale, offset, spin);
		}

		public Pose spun(float[] spin) {
			return new Pose(rot, scale, offset, spin);
		}

		public Pose moved(float x, float y, float z) {
			return new Pose(rot, scale, new float[] {x, y, z}, spin);
		}

		String snbt() {
			return "{left_rotation:" + floats(rot) + ",right_rotation:" + floats(spin)
				+ ",translation:" + floats(offset) + ",scale:" + floats(scale) + "}";
		}

		public boolean sameAs(Pose o) {
			if (o == null) return false;
			return java.util.Arrays.equals(rot, o.rot) && java.util.Arrays.equals(scale, o.scale)
				&& java.util.Arrays.equals(offset, o.offset) && java.util.Arrays.equals(spin, o.spin);
		}
	}

	private static String floats(float[] v) {
		StringBuilder b = new StringBuilder("[");
		for (int i = 0; i < v.length; i++) {
			if (i > 0) b.append(',');
			b.append(String.format(java.util.Locale.ROOT, "%.4ff", v[i]));
		}
		return b.append(']').toString();
	}

	public static final class Style {
		public Integer glow;
		public boolean lit;
		public int glideTicks = 2;
		public float viewRange = 2.0f;

		public static Style plain() {
			return new Style();
		}

		public static Style lit() {
			Style s = new Style();
			s.lit = true;
			return s;
		}

		public static Style glowing(int rgb) {
			Style s = new Style();
			s.glow = rgb;
			s.lit = true;
			return s;
		}

		public Style glide(int ticks) {
			this.glideTicks = ticks;
			return this;
		}
	}

	public static final class Prop {
		public final int id;
		private Pose pose;

		private Prop(int id, Pose pose) {
			this.id = id;
			this.pose = pose;
		}

		public static Prop spawn(KitHost h, String body, Vec3 at, float yaw, float pitch, Pose pose, Style style) {
			if (h == null || h.level() == null) return null;
			return spawnAt(h.level(), body, at, yaw, pitch, pose, style);
		}

		public static Prop spawnAt(ServerLevel level, String body, Vec3 at, float yaw, float pitch, Pose pose, Style style) {
			if (level == null) return null;
			String kind;
			CompoundTag nbt = new CompoundTag();
			if (body.contains("item:") || body.endsWith(":item")) {
				String item = body.substring(body.indexOf(':') + 1);
				kind = "minecraft:item_display";
				CompoundTag stack = new CompoundTag();
				stack.putString("id", normalize(item));
				stack.putInt("count", 1);
				nbt.put("item", stack);
			} else if (body.startsWith("block:")) {
				String b = body.substring(6);
				kind = "minecraft:block_display";
				CompoundTag state = new CompoundTag();
				state.putString("Name", b);
				nbt.put("block_state", state);
			} else if (body.startsWith("item:")) {
				String item = body.substring(5);
				kind = "minecraft:item_display";
				CompoundTag stack = new CompoundTag();
				stack.putString("id", normalize(item));
				stack.putInt("count", 1);
				nbt.put("item", stack);
			} else {
				// default: block body path passed as "block:<id>"
				kind = "minecraft:block_display";
				CompoundTag state = new CompoundTag();
				state.putString("Name", body);
				nbt.put("block_state", state);
			}
			CompoundTag transform = new CompoundTag();
			transform.put("left_rotation", floatList(pose.rot));
			transform.put("right_rotation", floatList(pose.spin));
			transform.put("translation", floatList(pose.offset));
			transform.put("scale", floatList(pose.scale));
			nbt.put("transformation", transform);
			nbt.putInt("teleport_duration", Math.max(0, Math.min(59, style.glideTicks)));
			nbt.putInt("interpolation_duration", 0);
			nbt.putFloat("view_range", style.viewRange);
			ListTag rotation = new ListTag();
			rotation.add(FloatTag.valueOf(yaw));
			rotation.add(FloatTag.valueOf(pitch));
			nbt.put("Rotation", rotation);
			if (style.lit) {
				CompoundTag brightness = new CompoundTag();
				brightness.putInt("sky", 15);
				brightness.putInt("block", 15);
				nbt.put("brightness", brightness);
			}
			if (style.glow != null) {
				nbt.putBoolean("Glowing", true);
				nbt.putInt("glow_color_override", style.glow);
			}
			ListTag tags = new ListTag();
			tags.add(StringTag.valueOf(Fx.FX_TAG));
			nbt.put("Tags", tags);
			Entity e = Fx.summonHelper(level, kind, at, nbt);
			if (e == null) return null;
			e.setYRot(yaw);
			e.setXRot(pitch);
			return new Prop(e.getId(), pose);
		}

		private static ListTag floatList(float[] values) {
			ListTag list = new ListTag();
			for (float v : values) list.add(FloatTag.valueOf(v));
			return list;
		}

		public static Prop block(KitHost h, String block, Vec3 at, float yaw, float pitch, Pose pose, Style style) {
			return spawn(h, "block:" + block, at, yaw, pitch, pose, style);
		}

		public static Prop item(KitHost h, String item, Vec3 at, float yaw, float pitch, Pose pose, Style style) {
			return spawn(h, "item:" + item, at, yaw, pitch, pose, style);
		}

		public boolean pose(KitHost h, Pose pose, int ticks) {
			if (pose.sameAs(this.pose)) return true;
			Entity e = h.level().getEntity(id);
			if (e == null) return false;
			String line = "data merge entity @s {start_interpolation:0,interpolation_duration:"
				+ Math.max(0, Math.min(59, ticks)) + ",transformation:" + pose.snbt() + "}";
			boolean ok = BossUtil.runCommandAs(e, line, 2);
			if (ok) this.pose = pose;
			return ok;
		}

		public boolean poseDirect(ServerLevel level, Pose pose, int ticks) {
			if (pose.sameAs(this.pose)) return true;
			Entity e = level == null ? null : level.getEntity(id);
			if (e == null) return false;
			String line = "data merge entity @s {start_interpolation:0,interpolation_duration:"
				+ Math.max(0, Math.min(59, ticks)) + ",transformation:" + pose.snbt() + "}";
			boolean ok = BossUtil.runCommandAs(e, line, 2);
			if (ok) this.pose = pose;
			return ok;
		}

		public void glide(KitHost h, Vec3 at, float yaw, float pitch, boolean turn) {
			Entity e = h.level().getEntity(id);
			if (e == null) return;
			e.setPos(at.x, at.y, at.z);
			if (turn) {
				e.setYRot(yaw);
				e.setXRot(pitch);
			}
		}

		public void glide(KitHost h, Vec3 at) {
			glide(h, at, 0, 0, false);
		}

		public void glideAt(ServerLevel level, Vec3 at) {
			Entity e = level == null ? null : level.getEntity(id);
			if (e != null) e.setPos(at.x, at.y, at.z);
		}

		public void glideAt(ServerLevel level, Vec3 at, float yaw, float pitch, boolean turn) {
			Entity e = level == null ? null : level.getEntity(id);
			if (e == null) return;
			e.setPos(at.x, at.y, at.z);
			if (turn) {
				e.setYRot(yaw);
				e.setXRot(pitch);
			}
		}

		public void removeAt(ServerLevel level) {
			Entity e = level == null ? null : level.getEntity(id);
			if (e != null) Fx.discardHelper(level, e);
		}

		public Vec3 positionAt(ServerLevel level) {
			Entity e = level == null ? null : level.getEntity(id);
			return e == null ? null : e.position();
		}

		public boolean poseAt(ServerLevel level, Pose pose, int ticks) {
			return poseDirect(level, pose, ticks);
		}

		public Vec3 position(KitHost h) {
			Entity e = h.level().getEntity(id);
			return e == null ? null : e.position();
		}

		public boolean setBlock(KitHost h, String block) {
			Entity e = h.level().getEntity(id);
			if (e == null) return false;
			String name = block;
			int br = block.indexOf('[');
			String props = "";
			if (br >= 0) {
				name = block.substring(0, br);
				String rest = block.substring(br + 1).replace("]", "");
				StringBuilder pb = new StringBuilder();
				for (String kv : rest.split(",")) {
					int eq = kv.indexOf('=');
					if (eq > 0) {
						if (pb.length() > 0) pb.append(',');
						pb.append(kv.substring(0, eq)).append(":\"").append(kv.substring(eq + 1)).append('"');
					}
				}
				props = pb.toString();
			}
			String line = props.isEmpty()
				? "data merge entity @s {block_state:{Name:\"" + name + "\"}}"
				: "data merge entity @s {block_state:{Name:\"" + name + "\",Properties:{" + props + "}}}";
			return BossUtil.runCommandAs(e, line, 2);
		}

		public void remove(KitHost h) {
			Entity e = h.level().getEntity(id);
			if (e != null) Fx.discardHelper(h.level(), e);
		}

		public static void removeAll(KitHost h, List<Prop> props) {
			for (Prop p : props) p.remove(h);
			props.clear();
		}

		public static void removeAll(ServerLevel level, List<Prop> props) {
			for (Prop p : props) {
				Entity e = level == null ? null : level.getEntity(p.id);
				if (e != null) Fx.discardHelper(level, e);
			}
			props.clear();
		}
	}

	public static Prop spawnBlock(KitHost h, String block, Vec3 at, float yaw, float pitch, Pose pose, Style style) {
		return Prop.block(h, block, at, yaw, pitch, pose, style);
	}

	public static Prop spawnItem(KitHost h, String item, Vec3 at, float yaw, float pitch, Pose pose, Style style) {
		return Prop.item(h, item, at, yaw, pitch, pose, style);
	}

	// ---- stage effects (on the core Cine stage) ----

	public interface StageEffect extends Cine.Effect {
	}

	public static void stage(KitHost h, Cine.Effect effect) {
		if (h != null) Cine.play(h.dimension(), effect);
	}

	public static void stageLater(KitHost h, int delay, Cine.Effect effect) {
		if (h != null) Cine.later(h.dimension(), delay, effect);
	}

	public static void stageAt(ServerLevel level, Cine.Effect effect) {
		if (level != null) Cine.play(BossUtil.dimensionId(level), effect);
	}

	public static void stageLaterAt(ServerLevel level, int delay, Cine.Effect effect) {
		if (level != null) Cine.later(BossUtil.dimensionId(level), delay, effect);
	}

	public static Prop spawnBlockAt(ServerLevel level, String block, Vec3 at, float yaw, float pitch, Pose pose, Style style) {
		return Prop.spawnAt(level, "block:" + block, at, yaw, pitch, pose, style);
	}

	public static Prop spawnItemAt(ServerLevel level, String item, Vec3 at, float yaw, float pitch, Pose pose, Style style) {
		return Prop.spawnAt(level, "item:" + item, at, yaw, pitch, pose, style);
	}

	public static Cine.Effect scoreEffect(Vec3 at, Note[] notes) {
		Playing playing = new Playing(notes);
		return new Cine.Effect() {
			@Override
			public boolean tick(ServerLevel level, int age) {
				return playing.tick(level, at);
			}
		};
	}

	public static final class Shockwave implements Cine.Effect {
		final Vec3 center;
		final double from, to;
		final int ticks;
		final Look look;
		Look trail;
		final double density;
		int t;
		final Random rng = new Random(0x5EED);

		public Shockwave(Vec3 center, double to, int ticks, Look look) {
			this(center, 0.5, to, Math.max(1, ticks), look, null, 3.0);
		}

		public Shockwave(Vec3 center, double from, double to, int ticks, Look look, Look trail, double density) {
			this.center = center;
			this.from = from;
			this.to = to;
			this.ticks = Math.max(1, ticks);
			this.look = look;
			this.trail = trail;
			this.density = density;
		}

		public Shockwave trail(Look trail) {
			this.trail = trail;
			return this;
		}

		@Override
		public boolean tick(ServerLevel level, int age) {
			double k = easeOut((t + 1) / (double) ticks);
			double r = from + (to - from) * k;
			int n = Math.max(8, (int) (r * TAU * density / 3.0) + 8);
			List<Vec3> ring = KitCore.ring(up(center, 0.15), r, n, rng.nextDouble());
			drawAt(level, look, ring);
			if (trail != null) {
				List<Vec3> back = KitCore.ring(up(center, 0.2), Math.max(0.2, r - 0.6), Math.max(4, n / 3),
					rng.nextDouble());
				drawAt(level, trail, back);
			}
			t++;
			return t < ticks;
		}
	}

	public static final class Column implements Cine.Effect {
		final Vec3 base;
		final double height, radius;
		final int ticks, hold;
		final Look look;
		int t;
		final Random rng = new Random(0xC01);

		public Column(Vec3 base, double height, double radius, int ticks, int hold, Look look) {
			this.base = base;
			this.height = height;
			this.radius = radius;
			this.ticks = Math.max(1, ticks);
			this.hold = hold;
			this.look = look;
		}

		@Override
		public boolean tick(ServerLevel level, int age) {
			double k = easeOut(Math.min(1.0, (t + 1) / (double) ticks));
			double top = height * k;
			int rings = Math.max(1, (int) (top / 1.5) + 1);
			int per = Math.max(3, Math.min(10, (int) (radius * 5.0)));
			List<Vec3> points = new ArrayList<>();
			for (int i = 0; i < rings; i++) {
				double y = top * (i + rng.nextDouble()) / rings;
				points.addAll(ring(up(base, y), radius, per, rng.nextDouble() * 6.3));
			}
			drawAt(level, look, points);
			t++;
			return t < ticks + hold;
		}
	}

	public static final class Vortex implements Cine.Effect {
		final Vec3 center;
		final double radius, height;
		final int ticks, arms;
		final boolean inward;
		final Look look;
		int t;

		public Vortex(Vec3 center, double radius, double height, int ticks, int arms, boolean inward, Look look) {
			this.center = center;
			this.radius = radius;
			this.height = height;
			this.ticks = Math.max(1, ticks);
			this.arms = arms;
			this.inward = inward;
			this.look = look;
		}

		@Override
		public boolean tick(ServerLevel level, int age) {
			double k = Math.min(1.0, t / (double) ticks);
			double reach = inward ? 1.0 - k : k;
			double r = Math.max(0.2, radius * reach);
			double spin = t * 0.45;
			List<Vec3> points = new ArrayList<>();
			for (int a = 0; a < arms; a++) {
				double base = spin + a / (double) arms * TAU;
				for (int j = 0; j < 3; j++) {
					double rr = r * (1.0 - j * 0.18);
					double ang = base - j * 0.35;
					double y = height * (1.0 - reach) + j * 0.15;
					points.add(new Vec3(center.x + rr * Math.cos(ang), center.y + y, center.z + rr * Math.sin(ang)));
				}
			}
			drawAt(level, look, points);
			t++;
			return t < ticks;
		}
	}

	public static final class Rain implements Cine.Effect {
		final Vec3 center;
		final double radius, height;
		final int rate, ticks;
		final Look look;
		int t;
		final Random rng = new Random(0x5A1);

		public Rain(Vec3 center, double radius, double height, int rate, int ticks, Look look) {
			this.center = center;
			this.radius = radius;
			this.height = height;
			this.rate = rate;
			this.ticks = ticks;
			this.look = look;
		}

		@Override
		public boolean tick(ServerLevel level, int age) {
			List<Vec3> points = new ArrayList<>();
			for (int i = 0; i < rate; i++) {
				points.add(up(inDisc(center, radius, rng), height * rng.nextDouble()));
			}
			drawAt(level, look, points);
			t++;
			return t < ticks;
		}
	}

	public static final class Debris implements Cine.Effect {
		final String block;
		Prop prop;
		Vec3 at;
		Vec3 velocity;
		final double floor;
		final float size;
		final float[] spinAxis;
		float angle;
		int t;
		final int life = 60;

		private Debris(String block, Prop prop, Vec3 at, Vec3 velocity, double floor, float size, float[] spinAxis) {
			this.block = block;
			this.prop = prop;
			this.at = at;
			this.velocity = velocity;
			this.floor = floor;
			this.size = size;
			this.spinAxis = spinAxis;
		}

		public static void fling(KitHost h, String block, Vec3 from, Vec3 velocity, double floor, float size, Rng rng) {
			if (DEBRIS_COUNT.get() >= MAX_DEBRIS) return;
			Vec3 axis = new Vec3(rng.range(-1, 1), rng.range(-0.3, 0.3), rng.range(-1, 1));
			double len = axis.length();
			if (len > 1e-6) axis = axis.scale(1.0 / len);
			float[] spinAxis = {(float) axis.x, (float) axis.y, (float) axis.z};
			Pose pose = Pose.blockCentred(size, size, size);
			Prop prop = spawnBlock(h, block, from, 0, 0, pose, Style.plain().glide(3));
			if (prop == null) return;
			DEBRIS_COUNT.incrementAndGet();
			Cine.play(h.dimension(), new Debris(block, prop, from, velocity, floor, size, spinAxis));
		}

		public static void burst(KitHost h, String block, Vec3 center, int n, double power, float size, Rng rng) {
			for (int i = 0; i < n; i++) {
				double a = rng.unit() * TAU;
				double out = power * rng.range(0.25, 0.6);
				Vec3 v = new Vec3(Math.cos(a) * out, power * rng.range(0.6, 1.1), Math.sin(a) * out);
				float s = (float) (size * rng.range(0.6, 1.2));
				fling(h, block, up(center, 0.4), v, center.y, s, rng);
			}
		}

		public static void burstAt(ServerLevel level, String block, Vec3 center, int n, double power, float size, Rng rng) {
			if (level == null) return;
			for (int i = 0; i < n; i++) {
				double a = rng.unit() * TAU;
				double out = power * rng.range(0.25, 0.6);
				Vec3 v = new Vec3(Math.cos(a) * out, power * rng.range(0.6, 1.1), Math.sin(a) * out);
				float s = (float) (size * rng.range(0.6, 1.2));
				if (DEBRIS_COUNT.get() >= MAX_DEBRIS) return;
				Vec3 axis = new Vec3(rng.range(-1, 1), rng.range(-0.3, 0.3), rng.range(-1, 1));
				double len = axis.length();
				if (len > 1e-6) axis = axis.scale(1.0 / len);
				float[] spinAxis = {(float) axis.x, (float) axis.y, (float) axis.z};
				Prop prop = spawnBlockAt(level, block, up(center, 0.4), 0f, 0f,
					Pose.blockCentred(s, s, s), Style.plain().glide(3));
				if (prop == null) return;
				DEBRIS_COUNT.incrementAndGet();
				Cine.play(BossUtil.dimensionId(level), new Debris(block, prop, up(center, 0.4), v, center.y, s, spinAxis));
			}
		}

		@Override
		public boolean tick(ServerLevel level, int age) {
			t++;
			if (t % 2 == 0) {
				for (int i = 0; i < 2; i++) {
					at = at.add(velocity);
					velocity = velocity.add(0, -0.08, 0);
				}
				if (prop != null) {
					Entity e = level.getEntity(prop.id);
					if (e != null) e.setPos(at.x, at.y, at.z);
				}
			}
			if (t % 6 == 3) {
				angle += 1.2f;
				Pose pose = Pose.blockCentred(size, size, size).turned(quat(spinAxis[0], spinAxis[1], spinAxis[2], angle));
				if (prop != null) prop.poseDirect(level, pose, 6);
			}
			boolean landed = velocity.y < 0.0 && at.y <= floor + 0.2;
			if (landed || t >= life) {
				puffAt(level, Look.block(block).spread(0.3, 0.2, 0.3).speed(0.1).count(8), at);
				if (landed) sound(level, "block.stone.break", at, 0.6f, 0.6f);
				return false;
			}
			return true;
		}

		@Override
		public void cleanUp(ServerLevel level) {
			if (prop != null) {
				Entity e = level == null ? null : level.getEntity(prop.id);
				if (e != null) Fx.discardHelper(level, e);
				prop = null;
				DEBRIS_COUNT.decrementAndGet();
			}
		}
	}

	public static final class Keyframed implements Cine.Effect {
		Prop prop;
		final List<int[]> ticks = new ArrayList<>();
		final List<Pose> poses = new ArrayList<>();
		final int hold;
		int next;
		int wait = 2;

		public Keyframed(Prop prop, List<int[]> keyTicks, List<Pose> keyPoses, int hold) {
			this.prop = prop;
			this.ticks.addAll(keyTicks);
			this.poses.addAll(keyPoses);
			this.hold = hold;
		}

		@Override
		public boolean tick(ServerLevel level, int age) {
			if (wait > 0) {
				wait--;
				return true;
			}
			if (next >= ticks.size()) return false;
			int dt = ticks.get(next)[0];
			Pose pose = poses.get(next);
			if (prop != null) prop.poseDirect(level, pose, dt);
			next++;
			wait = next == ticks.size() ? dt + hold : dt;
			return true;
		}

		@Override
		public void cleanUp(ServerLevel level) {
			if (prop != null) {
				Entity e = level == null ? null : level.getEntity(prop.id);
				if (e != null) Fx.discardHelper(level, e);
				prop = null;
			}
		}
	}

	public static final class Spikes implements Cine.Effect {
		final List<Prop> props = new ArrayList<>();
		final List<Pose> fullPoses = new ArrayList<>();
		final int rise, hold, sink;
		int t;

		private Spikes(List<Prop> props, List<Pose> full, int rise, int hold, int sink) {
			this.props.addAll(props);
			this.fullPoses.addAll(full);
			this.rise = Math.max(1, rise);
			this.hold = hold;
			this.sink = Math.max(1, sink);
		}

		public static void erupt(KitHost h, String block, List<Vec3> points, float height, float width, int rise, int hold,
				int sink, Rng rng) {
			List<Prop> props = new ArrayList<>();
			List<Pose> fulls = new ArrayList<>();
			for (Vec3 at : points) {
				if (SPIKE_COUNT.get() >= MAX_SPIKES) break;
				float[] lean = quat((float) rng.range(-1, 1), 0.0f, (float) rng.range(-1, 1), (float) rng.range(0.05, 0.3));
				float w = (float) (width * rng.range(0.75, 1.2));
				float hh = (float) (height * rng.range(0.7, 1.15));
				Pose flat = Pose.block(w, 0.01f, w).turned(lean);
				Pose full = Pose.block(w, hh, w).turned(lean);
				Vec3 sunk = up(at, -0.3);
				Prop prop = spawnBlock(h, block, sunk, (float) rng.range(0.0, 360.0), 0.0f, flat, Style.plain());
				if (prop != null) {
					SPIKE_COUNT.incrementAndGet();
					props.add(prop);
					fulls.add(full);
				}
			}
			if (!props.isEmpty()) Cine.play(h.dimension(), new Spikes(props, fulls, rise, hold, sink));
		}

		public static void eruptAt(ServerLevel level, String block, List<Vec3> points, float height, float width,
				int rise, int hold, int sink, Rng rng) {
			if (level == null) return;
			List<Prop> props = new ArrayList<>();
			List<Pose> fulls = new ArrayList<>();
			for (Vec3 at : points) {
				if (SPIKE_COUNT.get() >= MAX_SPIKES) break;
				float[] lean = quat((float) rng.range(-1, 1), 0.0f, (float) rng.range(-1, 1), (float) rng.range(0.05, 0.3));
				float w = (float) (width * rng.range(0.75, 1.2));
				float hh = (float) (height * rng.range(0.7, 1.15));
				Pose flat = Pose.block(w, 0.01f, w).turned(lean);
				Pose full = Pose.block(w, hh, w).turned(lean);
				Prop prop = spawnBlockAt(level, block, up(at, -0.3), (float) rng.range(0.0, 360.0), 0.0f, flat,
					Style.plain());
				if (prop != null) {
					SPIKE_COUNT.incrementAndGet();
					props.add(prop);
					fulls.add(full);
				}
			}
			if (!props.isEmpty()) Cine.play(BossUtil.dimensionId(level), new Spikes(props, fulls, rise, hold, sink));
		}

		@Override
		public boolean tick(ServerLevel level, int age) {
			if (t == 1) {
				for (int i = 0; i < props.size(); i++) props.get(i).poseDirect(level, fullPoses.get(i), rise);
			}
			if (t == 1 + rise + hold) {
				for (int i = 0; i < props.size(); i++) {
					Pose full = fullPoses.get(i);
					Pose flat = new Pose(full.rot, new float[] {full.scale[0] * 0.6f, 0.01f, full.scale[2] * 0.6f},
						full.offset, full.spin);
					props.get(i).poseDirect(level, flat, sink);
				}
			}
			t++;
			return t < 2 + rise + hold + sink;
		}

		@Override
		public void cleanUp(ServerLevel level) {
			for (Prop p : props) {
				Entity e = level == null ? null : level.getEntity(p.id);
				if (e != null) Fx.discardHelper(level, e);
				SPIKE_COUNT.decrementAndGet();
			}
			props.clear();
		}
	}

	public static final class Slash implements Cine.Effect {
		final Vec3 center;
		final double radius;
		final double[] from;
		final double sweep;
		final int ticks, depth;
		final Look look;
		int t;

		public Slash(Vec3 center, double radius, double[] from, double sweep, int ticks, Look look, int depth) {
			this.center = center;
			this.radius = radius;
			this.from = from;
			this.sweep = sweep;
			this.ticks = Math.max(1, ticks);
			this.look = look;
			this.depth = Math.max(1, depth);
		}

		@Override
		public boolean tick(ServerLevel level, int age) {
			double k0 = easeOut(t / (double) ticks);
			double k1 = easeOut((t + 1) / (double) ticks);
			double a0 = sweep * k0, a1 = sweep * k1;
			int steps = (int) (Math.abs(a1 - a0) * radius * 2.0) + 3;
			List<Vec3> points = new ArrayList<>();
			for (int i = 0; i < steps; i++) {
				double a = a0 + (a1 - a0) * i / Math.max(1, steps - 1);
				double[] dir = turn(from, a);
				for (int d = 0; d < depth; d++) {
					double r = radius * (1.0 - d * 0.18);
					points.add(ahead(center, dir, r));
				}
			}
			drawAt(level, look, points);
			t++;
			return t < ticks;
		}
	}

	public static final class Beam implements Cine.Effect {
		final Vec3 from, to;
		final int ticks;
		final Look look;
		final double density;
		int t;
		final Random rng = new Random(0xBEA);

		public Beam(Vec3 from, Vec3 to, int ticks, Look look, double density) {
			this.from = from;
			this.to = to;
			this.ticks = ticks;
			this.look = look;
			this.density = density;
		}

		@Override
		public boolean tick(ServerLevel level, int age) {
			int n = Math.max(2, (int) (from.distanceTo(to) * density) + 2);
			double jitter = rng.nextDouble() * 0.3;
			List<Vec3> points = new ArrayList<>();
			for (int i = 0; i < n; i++) {
				double tt = (i + jitter) / n;
				points.add(from.add(to.subtract(from).scale(tt)));
			}
			drawAt(level, look, points);
			t++;
			return t < ticks;
		}
	}

	public static final class Fissure implements Cine.Effect {
		final List<Vec3> path;
		final int ticks, linger;
		final Look look, glow;
		int t;

		public Fissure(List<Vec3> path, int ticks, int linger, Look look, Look glow) {
			this.path = path;
			this.ticks = Math.max(1, ticks);
			this.linger = linger;
			this.look = look;
			this.glow = glow;
		}

		@Override
		public boolean tick(ServerLevel level, int age) {
			int n = path.size();
			if (n == 0) return false;
			double k = Math.min(1.0, (t + 1) / (double) ticks);
			int head = Math.max(1, Math.min(n, (int) Math.ceil(n * k)));
			if (t < ticks) drawAt(level, look, path.subList(Math.max(0, head - 2), head));
			if (t % 2 == 0) drawAt(level, glow, path.subList(0, head));
			t++;
			return t < ticks + linger;
		}
	}

	// Hook prop direct pose by command from stage effects.
	private static void poseDirect(Prop p, ServerLevel level, Pose pose, int ticks) {
		Entity e = level == null ? null : level.getEntity(p.id);
		if (e == null) return;
		String line = "data merge entity @s {start_interpolation:0,interpolation_duration:"
			+ Math.max(0, Math.min(59, ticks)) + ",transformation:" + pose.snbt() + "}";
		BossUtil.runCommandAs(e, line, 2);
	}

	// ---- impact / blast ----

	public static final class Blast {
		public final float radius;
		public final String centre;
		public final List<Object[]> scatter;
		public final String sound;

		public Blast(float radius, String centre, String sound, Object[]... scatter) {
			this.radius = radius;
			this.centre = normalize(centre);
			this.sound = normalize(sound);
			this.scatter = new ArrayList<>();
			for (Object[] pair : scatter) this.scatter.add(pair);
		}
	}

	public static void blast(KitHost h, Vec3 at, Blast b) {
		blastAt(h.level(), h.entity(), at, b);
	}

	public static void blastAt(ServerLevel level, Entity source, Vec3 at, Blast b) {
		if (level == null || at == null || b == null) return;
		try {
			ExplosionDamageCalculator calc = new ExplosionDamageCalculator() {
				@Override
				public boolean shouldDamageEntity(net.minecraft.world.level.Explosion explosion, Entity entity) {
					return false;
				}

				@Override
				public float getKnockbackMultiplier(Entity entity) {
					return 0.0f;
				}

				@Override
				public boolean shouldBlockExplode(net.minecraft.world.level.Explosion explosion,
						net.minecraft.world.level.BlockGetter reader, BlockPos pos, BlockState state, float power) {
					return false;
				}

				@Override
				public java.util.Optional<Float> getBlockExplosionResistance(net.minecraft.world.level.Explosion explosion,
						net.minecraft.world.level.BlockGetter reader, BlockPos pos, BlockState state,
						net.minecraft.world.level.material.FluidState fluid) {
					return java.util.Optional.empty();
				}
			};
			ParticleOptions centre = particleOptions(Look.of(b.centre));
			WeightedList.Builder<ExplosionParticleInfo> scatter = WeightedList.builder();
			for (Object[] pair : b.scatter) {
				String particle = normalize((String) pair[0]);
				int weight = Math.max(1, ((Number) pair[1]).intValue());
				ParticleOptions opts = particleOptions(Look.of(particle));
				if (opts != null) {
					scatter.add(new ExplosionParticleInfo(opts, 0.6f, 1.0f), weight);
				}
			}
			WeightedList<ExplosionParticleInfo> list = scatter.build();
			Holder<SoundEvent> sound = Holder.direct(BossUtil.soundEvent(b.sound));
			net.minecraft.world.damagesource.DamageSource ds = source instanceof LivingEntity le
				? level.damageSources().mobAttack(le) : level.damageSources().generic();
			level.explode(source, ds, calc, at.x, at.y, at.z, Math.max(0.5f, Math.min(8.0f, b.radius)),
				false, Level.ExplosionInteraction.NONE, centre, centre, list, sound);
		} catch (Throwable t) {
			level.sendParticles(particleOptions(Look.of(b.centre)) == null ? ParticleTypes.EXPLOSION
				: particleOptions(Look.of(b.centre)), at.x, at.y, at.z, 1, 0, 0, 0, 0);
			sound(level, b.sound, at, 3.0f, 1.0f);
		}
	}

	// ---- strike / hit helpers ----

	public static final class Blow {
		public final float damage;
		public final boolean soul;
		public final double push;
		public final double lift;

		public Blow(float damage, boolean soul) {
			this(damage, soul, 0.6, 0.3);
		}

		public Blow(float damage, boolean soul, double push, double lift) {
			this.damage = damage;
			this.soul = soul;
			this.push = push;
			this.lift = lift;
		}

		public Blow push(double push, double lift) {
			return new Blow(damage, soul, push, lift);
		}

		public Blow scale(float k) {
			return new Blow(damage * k, soul, push, lift);
		}
	}

	public static boolean isAlly(KitHost h, Entity e) {
		Entity boss = h.entity();
		if (e == boss) return true;
		if (e.entityTags().contains("just_another_bosses.helper")) return true;
		if (e.entityTags().contains(Fx.FX_TAG)) return true;
		return BossUtil.kind(e).equals(BossUtil.kind(boss));
	}

	public static boolean hits(KitHost h, LivingEntity e) {
		if (!e.isAlive() || isAlly(h, e)) return false;
		if (e instanceof Player p) return !p.isCreative() && !p.isSpectator();
		LivingEntity target = h.cx().target();
		return target != null && target == e;
	}

	public static boolean shieldBlocks(LivingEntity victim, Vec3 from) {
		if (!(victim instanceof Player)) return false;
		if (!victim.isBlocking()) return false;
		ItemStack use = victim.getUseItem();
		if (!use.is(Items.SHIELD)) return false;
		Vec3 at = victim.getEyePosition();
		Vec3 look = victim.getViewVector(1.0f);
		double tx = from.x - at.x, tz = from.z - at.z;
		double len = Math.sqrt(tx * tx + tz * tz);
		if (len < 0.5) return true;
		if (look.x * tx + look.z * tz > 0.0) return true;
		return look.y > 0.5;
	}

	public static boolean land(KitHost h, LivingEntity entity, Vec3 from, Blow blow) {
		if (entity == null || !entity.isAlive()) return false;
		Vec3 at = entity.position();
		boolean took;
		if (!blow.soul && shieldBlocks(entity, from)) {
			sound(h.level(), "minecraft:item.shield.block", at, 1.0f, 0.8f);
			took = false;
		} else {
			if (blow.soul) {
				took = BossUtil.soul(h.level(), entity, blow.damage, h.entity());
			} else {
				took = BossUtil.physical(h.level(), h.entity(), entity, blow.damage);
			}
		}
		double[] dir = flatDir(from, at);
		double k = took ? 1.0 : 0.35;
		if (blow.push > 0.0 || blow.lift > 0.0) {
			entity.push(dir[0] * blow.push * k, blow.lift * k, dir[1] * blow.push * k);
		}
		if (took) com.goodday360.justanotherbosses.core.SoulFx.onHit(h.entity().getId(), entity.getId());
		return took;
	}

	private static List<LivingEntity> near(KitHost h, Vec3 center, double reach, double below, double above) {
		AABB box = new AABB(center.x - reach, center.y - below, center.z - reach,
			center.x + reach, center.y + above, center.z + reach);
		List<LivingEntity> out = new ArrayList<>();
		for (Entity e : h.level().getEntities((Entity) null, box, e -> true)) {
			if (e instanceof LivingEntity le && hits(h, le)) out.add(le);
		}
		LivingEntity target = h.cx().target();
		if (target != null && target.isAlive() && hits(h, target) && !out.contains(target)) {
			Vec3 p = target.position();
			if (Math.abs(p.x - center.x) <= reach && Math.abs(p.z - center.z) <= reach
				&& p.y >= center.y - below && p.y <= center.y + above) out.add(target);
		}
		return out;
	}

	public static List<LivingEntity> within(KitHost h, Vec3 at, double radius, double height) {
		List<LivingEntity> out = new ArrayList<>();
		for (LivingEntity e : near(h, at, radius + 0.5, 1.0, height)) {
			Vec3 p = e.position();
			if (flatDist(p, at) <= radius && p.y >= at.y - 1.0 && p.y <= at.y + height) out.add(e);
		}
		return out;
	}

	public static List<LivingEntity> disc(KitHost h, Vec3 center, double radius, double height, Blow blow, float edge) {
		List<LivingEntity> struck = new ArrayList<>();
		for (LivingEntity e : near(h, center, radius + 1.0, 1.0, height)) {
			Vec3 at = e.position();
			double d = flatDist(at, center);
			if (d > radius || at.y < center.y - 1.0 || at.y > center.y + height) continue;
			float k = 1.0f - (1.0f - edge) * (float) (d / Math.max(0.01, radius));
			land(h, e, center, blow.scale(k));
			struck.add(e);
		}
		return struck;
	}

	public static List<LivingEntity> hitDisc(KitHost h, Vec3 center, double radius, double height, Vec3 from, Blow blow,
			float edge) {
		List<LivingEntity> struck = new ArrayList<>();
		for (LivingEntity e : within(h, center, radius, height)) {
			double d = flatDist(e.position(), center);
			float k = 1.0f - (1.0f - edge) * (float) (d / Math.max(0.01, radius));
			land(h, e, from, blow.scale(k));
			struck.add(e);
		}
		return struck;
	}

	public static List<LivingEntity> band(KitHost h, Vec3 center, double inner, double outer, double height, Blow blow) {
		List<LivingEntity> struck = new ArrayList<>();
		for (LivingEntity e : near(h, center, outer + 1.0, 1.0, height)) {
			Vec3 at = e.position();
			double d = flatDist(at, center);
			if (d < inner || d > outer || at.y < center.y - 1.0 || at.y > center.y + height) continue;
			land(h, e, center, blow);
			struck.add(e);
		}
		return struck;
	}

	public static boolean onLane(Vec3 from, double[] dir, double length, double half, Vec3 at) {
		double dx = at.x - from.x, dz = at.z - from.z;
		double along = dx * dir[0] + dz * dir[1];
		double across = Math.abs(dz * dir[0] - dx * dir[1]);
		return along >= 0.0 && along <= length && across <= half;
	}

	public static List<LivingEntity> lane(KitHost h, Vec3 from, double[] dir, double length, double half, double height,
			Blow blow) {
		Vec3 mid = ahead(from, dir, length / 2.0);
		List<LivingEntity> struck = new ArrayList<>();
		for (LivingEntity e : near(h, mid, length / 2.0 + half + 1.0, 1.0, height)) {
			Vec3 at = e.position();
			if (!onLane(from, dir, length, half, at) || at.y < from.y - 1.0 || at.y > from.y + height) continue;
			double across = (at.z - from.z) * dir[0] - (at.x - from.x) * dir[1];
			double side = across >= 0.0 ? 1.0 : -1.0;
			Vec3 source = new Vec3(at.x + dir[1] * side, at.y, at.z - dir[0] * side);
			if (!blow.soul) source = from;
			land(h, e, source, blow);
			struck.add(e);
		}
		return struck;
	}

	// ---- target / aim / world helpers ----

	public static double NEAR_WEIGHT = 12.0;

	/** Rust Ctx::pick_target: players in the fight plus current target, weighted toward near. */
	public static LivingEntity pickTarget(KitHost h, double reach, LivingEntity last) {
		Vec3 from = h.entity().position();
		List<LivingEntity> options = new ArrayList<>();
		for (ServerPlayer p : h.cx().fighters(reach)) {
			if (p.isCreative() || p.isSpectator() || !p.isAlive()) continue;
			options.add(p);
		}
		LivingEntity target = h.cx().target();
		if (target != null && target.isAlive() && !options.contains(target) && hits(h, target)
			&& target.position().distanceTo(from) <= reach) {
			options.add(target);
		}
		if (options.isEmpty()) return null;
		double total = 0;
		double[] weights = new double[options.size()];
		for (int i = 0; i < options.size(); i++) {
			LivingEntity e = options.get(i);
			double d = e.position().distanceTo(from);
			double near = 1.0 / (1.0 + d / NEAR_WEIGHT);
			if (e == last && options.size() > 1) near *= 0.35;
			weights[i] = near;
			total += near;
		}
		if (total <= 0) return options.get(0);
		double pick = h.rng().unit() * total;
		for (int i = 0; i < options.size(); i++) {
			pick -= weights[i];
			if (pick < 0) {
				LivingEntity chosen = options.get(i);
				if (h.mob() != null) h.mob().setTarget(chosen);
				return chosen;
			}
		}
		LivingEntity chosen = options.get(options.size() - 1);
		if (h.mob() != null) h.mob().setTarget(chosen);
		return chosen;
	}

	/** Rust Ctx::aim_at: focus entity's position when alive/in range else nearest fighter. */
	public static Vec3 aimAt(KitHost h, LivingEntity focus, double reach) {
		Vec3 from = h.entity().position();
		if (focus != null && focus.isAlive() && focus.position().distanceTo(from) <= reach) {
			return focus.position();
		}
		Vec3 best = null;
		double bestD = Double.MAX_VALUE;
		for (ServerPlayer p : h.cx().fighters(reach)) {
			double d = p.position().distanceTo(from);
			if (d < bestD) {
				bestD = d;
				best = p.position();
			}
		}
		if (best != null) return best;
		LivingEntity target = h.cx().target();
		if (target != null && target.isAlive() && hits(h, target)
			&& target.position().distanceTo(from) <= reach) {
			return target.position();
		}
		return null;
	}

	public static Vec3 groundAt(KitHost h, Vec3 spot) {
		Vec3 g = BossUtil.groundBelow(h.level(), up(spot, 0.5), 2.0, 8.0);
		return g == null ? spot : g;
	}

	public static Vec3 landing(KitHost h, Vec3 target) {
		Vec3 g = BossUtil.groundBelow(h.level(), up(target, 0.5), 2.0, 6.0);
		return g == null ? target : g;
	}

	public static Vec3 aimGround(KitHost h, Vec3 spot) {
		Vec3 g = BossUtil.groundBelow(h.level(), up(spot, 1.0), 3.0, 8.0);
		return g == null ? spot : g;
	}

	public static boolean sight(KitHost h, Vec3 from, Vec3 to) {
		Vec3 d = to.subtract(from);
		double len = d.length();
		if (len < 0.5) return true;
		int steps = Math.max(1, (int) Math.ceil(len / 0.4));
		for (int i = 1; i < steps; i++) {
			Vec3 p = from.add(d.scale(i / (double) steps));
			AABB box = new AABB(p.x - 0.12, p.y - 0.12, p.z - 0.12, p.x + 0.12, p.y + 0.12, p.z + 0.12);
			if (BossUtil.hasCollisions(h.level(), box)) return false;
		}
		return true;
	}

	public static boolean clearSight(ServerLevel level, Vec3 from, Vec3 to) {
		if (level == null) return false;
		BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
			net.minecraft.world.phys.shapes.CollisionContext.empty()));
		return hit.getType() == HitResult.Type.MISS;
	}

	public static double laneCover(KitHost h, Vec3 from, double[] dir, double max, double height) {
		double d = 0.5;
		while (d <= max) {
			Vec3 p = ahead(from, dir, d);
			AABB box = new AABB(p.x - 0.18, p.y + 0.25, p.z - 0.18, p.x + 0.18, p.y + height, p.z + 0.18);
			if (BossUtil.hasCollisions(h.level(), box)) {
				return Math.max(0.5, Math.min(max, d - 0.5));
			}
			d += 0.5;
		}
		return max;
	}

	public static boolean nearHeat(KitHost h, Vec3 at) {
		int bx = (int) Math.floor(at.x), by = (int) Math.floor(at.y), bz = (int) Math.floor(at.z);
		for (int dx : new int[] {-2, 0, 2}) {
			for (int dz : new int[] {-2, 0, 2}) {
				for (int dy = -1; dy <= 1; dy++) {
					BlockPos pos = new BlockPos(bx + dx, by + dy, bz + dz);
					if (!BossUtil.isLoaded(h.level(), pos)) continue;
					BlockState state = h.level().getBlockState(pos);
					Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
					String base = id == null ? "" : id.toString();
					switch (base) {
						case "minecraft:campfire", "minecraft:soul_campfire", "minecraft:fire",
							"minecraft:soul_fire", "minecraft:lava", "minecraft:magma_block",
							"minecraft:torch", "minecraft:wall_torch", "minecraft:soul_torch",
							"minecraft:soul_wall_torch", "minecraft:lantern", "minecraft:soul_lantern",
							"minecraft:furnace", "minecraft:blast_furnace", "minecraft:smoker",
							"minecraft:shroomlight", "minecraft:glowstone", "minecraft:jack_o_lantern",
							"minecraft:lava_cauldron" -> {
							return true;
						}
						default -> {
						}
					}
				}
			}
		}
		return false;
	}

	public static void lightningVisual(ServerLevel level, Vec3 at) {
		if (level == null) return;
		try {
			net.minecraft.world.entity.Entity bolt = net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT
				.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			if (bolt instanceof net.minecraft.world.entity.LightningBolt lb) {
				lb.setVisualOnly(true);
				lb.snapTo(at.x, at.y, at.z, 0f, 0f);
				level.addFreshEntity(lb);
			}
		} catch (Throwable ignored) {
		}
	}

	public static void applyEffect(LivingEntity victim, String effectId, int ticks, int amp) {
		if (victim == null || effectId == null || ticks <= 0) return;
		var holder = BuiltInRegistries.MOB_EFFECT.get(BossUtil.id(normalize(effectId))).orElse(null);
		if (holder == null) return;
		victim.addEffect(new MobEffectInstance(holder, ticks, Math.max(0, amp), false, true, true));
	}

	public static boolean hasEffect(LivingEntity victim, String effectId) {
		if (victim == null) return false;
		var holder = BuiltInRegistries.MOB_EFFECT.get(BossUtil.id(normalize(effectId))).orElse(null);
		return holder != null && victim.hasEffect(holder);
	}

	public static void removeEffect(LivingEntity victim, String effectId) {
		if (victim == null) return;
		var holder = BuiltInRegistries.MOB_EFFECT.get(BossUtil.id(normalize(effectId))).orElse(null);
		if (holder != null) victim.removeEffect(holder);
	}

	public static int effectAmp(LivingEntity victim, String effectId) {
		if (victim == null) return -1;
		var holder = BuiltInRegistries.MOB_EFFECT.get(BossUtil.id(normalize(effectId))).orElse(null);
		if (holder == null) return -1;
		try {
			MobEffectInstance inst = victim.getEffect(holder);
			return inst == null ? -1 : inst.getAmplifier();
		} catch (Throwable t) {
			return -1;
		}
	}

	/** Spawns adds in a ring around the boss on the ground (Rust moves::summon_adds). */
	public static List<Integer> summonAdds(KitHost h, String kind, int count, double radius) {
		List<Integer> out = new ArrayList<>();
		Vec3 at = h.entity().position();
		for (int i = 0; i < count; i++) {
			double angle = i / (double) Math.max(1, count) * TAU;
			Vec3 spot = new Vec3(at.x + Math.cos(angle) * radius, at.y, at.z + Math.sin(angle) * radius);
			Vec3 g = BossUtil.groundBelow(h.level(), up(spot, 4.0), 0, 10.0);
			if (g != null) spot = g;
			int id = h.spawnAdd(kind, spot);
			if (id >= 0) out.add(id);
		}
		return out;
	}

	public static boolean isAlive(KitHost h, int entityId) {
		Entity e = h.level().getEntity(entityId);
		return e instanceof LivingEntity le && le.isAlive();
	}
}
