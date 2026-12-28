package com.goodday360.justanotherbosses.bosses.profiles;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelResource;

/** Package-local reader for config/just_another_bosses/<boss>.toml (small TOML subset). */
final class ProfileConfig {
	private static final Map<String, Cached> CACHE = new ConcurrentHashMap<>();

	private ProfileConfig() {
	}

	static Values get(String boss) {
		return get(boss, null);
	}

	static Values get(String boss, ServerLevel level) {
		Path path = FabricLoader.getInstance().getConfigDir().resolve("just_another_bosses").resolve(boss + ".toml");
		if (level != null && level.getServer() != null) {
			try {
				Path world = level.getServer().getWorldPath(LevelResource.ROOT)
						.resolve("serverconfig").resolve("just_another_bosses").resolve(boss + ".toml");
				if (Files.isRegularFile(world)) path = world;
			} catch (Throwable ignored) {
			}
		}
		String cacheKey = path.toAbsolutePath().toString();
		long modified = 0;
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
		Values result = new Values(values);
		CACHE.put(cacheKey, new Cached(modified, result));
		return result;
	}

	static void invalidate() {
		CACHE.clear();
	}

	private static void parse(java.util.List<String> lines, Map<String, String> out) {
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
				value = value.substring(1, value.length() - 1);
			}
			out.put(section.isEmpty() ? key : section + "." + key, value);
		}
	}

	private static String stripComment(String line) {
		boolean quoted = false;
		for (int i = 0; i < line.length(); i++) {
			char c = line.charAt(i);
			if (c == '"') quoted = !quoted;
			if (c == '#' && !quoted) return line.substring(0, i);
		}
		return line;
	}

	private record Cached(long modified, Values values) {
	}

	static final class Values {
		private final Map<String, String> map;

		Values(Map<String, String> map) {
			this.map = map;
		}

		boolean has(String key) {
			return map.containsKey(key);
		}

		double number(String key, double def) {
			String v = map.get(key);
			if (v == null) return def;
			try {
				return Double.parseDouble(v);
			} catch (NumberFormatException e) {
				return def;
			}
		}

		double ranged(String key, double def, double lo, double hi) {
			return Math.max(lo, Math.min(hi, number(key, def)));
		}

		int count(String key, int def, int lo, int hi) {
			return (int) Math.max(lo, Math.min(hi, Math.round(number(key, def))));
		}

		boolean flag(String key, boolean def) {
			String v = map.get(key);
			if (v == null) return def;
			return v.equalsIgnoreCase("true") || v.equals("1");
		}

		String text(String key, String def) {
			return map.getOrDefault(key, def);
		}
	}
}
