package com.goodday360.justanotherbosses.bosses.profiles;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Package-local reader for config/just_another_bosses/&lt;boss&gt;.toml (small TOML subset).
 * Values missing from a saved file fall back to the bundled Rust-generated default text, so an
 * older file behaves exactly like Rust's "using defaults for" path.
 */
public final class ProfileConfig {
	private static final Map<String, Cached> CACHE = new ConcurrentHashMap<>();
	private static final Map<String, Values> BUNDLED = new ConcurrentHashMap<>();

	private ProfileConfig() {
	}

	public static Values get(String boss) {
		return get(boss, null);
	}

	public static Values get(String boss, ServerLevel level) {
		Path path = resolvePath(boss, level);
		String cacheKey = path.toAbsolutePath().toString();
		long modified = -1;
		try {
			if (Files.exists(path)) modified = Files.getLastModifiedTime(path).toMillis();
		} catch (IOException ignored) {
		}
		Cached cached = CACHE.get(cacheKey);
		if (cached != null && cached.modified == modified) return cached.values;
		Map<String, String> values = new HashMap<>();
		if (Files.isRegularFile(path)) {
			try {
				parse(Files.readAllLines(path, StandardCharsets.UTF_8), values);
			} catch (IOException ignored) {
			}
		}
		Values result = new Values(values, bundled(boss).map);
		CACHE.put(cacheKey, new Cached(modified, result));
		return result;
	}

	private static Path resolvePath(String boss, ServerLevel level) {
		Path globalRoot = null;
		Path worldRoot = null;
		if (level != null && level.getServer() != null) {
			globalRoot = level.getServer().getServerDirectory().resolve("config");
			worldRoot = level.getServer().getWorldPath(LevelResource.ROOT).resolve("serverconfig");
		}
		if (globalRoot == null) {
			try {
				globalRoot = FabricLoader.getInstance().getConfigDir();
			} catch (Throwable t) {
				globalRoot = Path.of("config");
			}
		}
		String rel = "just_another_bosses/" + boss + ".toml";
		if (worldRoot != null) {
			Path world = worldRoot.resolve(rel);
			if (Files.isRegularFile(world)) return world;
		}
		return globalRoot.resolve(rel);
	}

	/** The bundled Rust default values for {@code boss}, parsed once. */
	public static Values bundled(String boss) {
		return BUNDLED.computeIfAbsent(boss, name -> {
			Map<String, String> values = new HashMap<>();
			try (InputStream in = ProfileConfig.class.getResourceAsStream(
					"/defaults/just_another_bosses/" + name + ".toml")) {
				if (in != null) {
					String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
					parse(List.of(text.split("\\R", -1)), values);
				}
			} catch (IOException ignored) {
			}
			return new Values(values, Map.of());
		});
	}

	static void invalidate() {
		CACHE.clear();
	}

	static void invalidate(String boss, ServerLevel level) {
		CACHE.remove(resolvePath(boss, level).toAbsolutePath().toString());
	}

	private static void parse(List<String> lines, Map<String, String> out) {
		String section = "";
		for (String raw : lines) {
			String line = stripComment(raw).trim();
			if (line.isEmpty()) continue;
			if (line.startsWith("[") && line.endsWith("]")) {
				section = line.substring(1, line.length() - 1).trim();
				continue;
			}
			int eq = line.indexOf('=');
			if (eq <= 0) continue;
			String key = line.substring(0, eq).trim();
			String value = line.substring(eq + 1).trim();
			if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
				value = value.substring(1, value.length() - 1).replace("\\\"", "\"");
			}
			out.put(section.isEmpty() ? key : section + "." + key, value);
		}
	}

	private static String stripComment(String line) {
		boolean quoted = false;
		boolean escaped = false;
		for (int i = 0; i < line.length(); i++) {
			char c = line.charAt(i);
			if (c == '\\' && quoted) {
				escaped = !escaped;
				continue;
			}
			if (c == '"' && !escaped) quoted = !quoted;
			if (c == '#' && !quoted) return line.substring(0, i);
			if (c != '\\') escaped = false;
		}
		return line;
	}

	private record Cached(long modified, Values values) {
	}

	public static final class Values {
		private final Map<String, String> map;
		private final Map<String, String> fallback;

		Values(Map<String, String> map) {
			this(map, Map.of());
		}

		Values(Map<String, String> map, Map<String, String> fallback) {
			this.map = map;
			this.fallback = fallback;
		}

		public boolean has(String key) {
			return map.containsKey(key) || fallback.containsKey(key);
		}

		/** True when the saved file itself carries {@code key} (not merely the bundled default). */
		public boolean present(String key) {
			return map.containsKey(key);
		}

		private String raw(String key) {
			String v = map.get(key);
			return v != null ? v : fallback.get(key);
		}

		public double number(String key, double def) {
			String v = raw(key);
			if (v == null) return def;
			try {
				return Double.parseDouble(v.replace("_", ""));
			} catch (NumberFormatException e) {
				return def;
			}
		}

		public double ranged(String key, double def, double lo, double hi) {
			double value = number(key, def);
			if (!Double.isFinite(value)) return def;
			return Math.max(lo, Math.min(hi, value));
		}

		public int count(String key, int def, int lo, int hi) {
			double value = number(key, def);
			if (!Double.isFinite(value)) return def;
			return (int) Math.max(lo, Math.min(hi, Math.round(value)));
		}

		public boolean flag(String key, boolean def) {
			String v = raw(key);
			if (v == null) return def;
			if (v.equalsIgnoreCase("true")) return true;
			if (v.equalsIgnoreCase("false")) return false;
			try {
				return Double.parseDouble(v) != 0.0;
			} catch (NumberFormatException e) {
				return def;
			}
		}

		public String text(String key, String def) {
			String v = raw(key);
			return v == null ? def : v;
		}
	}
}
