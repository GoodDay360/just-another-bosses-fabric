package com.goodday360.justanotherbosses.bosses.bespoke;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** TOML-subset reader for config/just_another_bosses/&lt;name&gt;.toml with live reload. */
final class BespokeConfig {
	private static final Map<String, Map<String, String>> BUNDLED = new ConcurrentHashMap<>();
	private static volatile Path configRoot;
	private static volatile Path worldServerConfigRoot;

	private final String name;
	private Path file = Path.of("config", "just_another_bosses");
	private final Map<String, String> values = new HashMap<>();
	private long lastModified = Long.MIN_VALUE;
	private int refreshIn;

	BespokeConfig(String name) {
		this.name = name;
		Path p = resolve();
		if (p != null) this.file = p;
		reload();
	}

	/** Called by the core engine when the server roots are known. */
	static void setRoots(Path globalConfigRoot, Path worldServerConfigRoot) {
		configRoot = globalConfigRoot;
		worldServerConfigRoot = worldServerConfigRoot;
	}

	static void clearRoots() {
		configRoot = null;
		worldServerConfigRoot = null;
	}

	private Path resolve() {
		Path global = configRoot != null ? configRoot : Path.of("config");
		Path world = worldServerConfigRoot;
		String rel = "just_another_bosses/" + name + ".toml";
		if (world != null) {
			Path w = world.resolve(rel);
			if (Files.isRegularFile(w)) return w;
		}
		return global.resolve(rel);
	}

	void reload() {
		Path resolved = resolve();
		if (resolved != null) file = resolved;
		values.clear();
		if (!Files.isRegularFile(file)) {
			lastModified = Long.MIN_VALUE;
			return;
		}
		try {
			lastModified = Files.getLastModifiedTime(file).toMillis();
			parse(Files.readAllLines(file, StandardCharsets.UTF_8), values);
		} catch (IOException ignored) {
		}
	}

	static void parse(List<String> lines, Map<String, String> out) {
		String section = "";
		for (String raw : lines) {
			String line = stripComment(raw).trim();
			if (line.isEmpty()) continue;
			if (line.startsWith("[") && line.endsWith("]")) {
				section = line.substring(1, line.length() - 1).trim();
				continue;
			}
			int eq = line.indexOf('=');
			if (eq > 0) {
				out.put(section + "." + line.substring(0, eq).trim(), line.substring(eq + 1).trim());
			}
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

	private static Map<String, String> bundled(String name) {
		return BUNDLED.computeIfAbsent(name, n -> {
			Map<String, String> map = new HashMap<>();
			try (InputStream in = BespokeConfig.class.getResourceAsStream(
					"/defaults/just_another_bosses/" + n + ".toml")) {
				if (in != null) {
					String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
					parse(List.of(text.split("\\R", -1)), map);
				}
			} catch (IOException ignored) {
			}
			return map;
		});
	}

	/** Re-reads at most once a second so edits apply live, like the Rust config. */
	void tick() {
		if (--refreshIn > 0) return;
		refreshIn = 20;
		Path resolved = resolve();
		if (resolved != null && !resolved.equals(file)) {
			file = resolved;
			reload();
			return;
		}
		try {
			long mod = Files.isRegularFile(file) ? Files.getLastModifiedTime(file).toMillis() : Long.MIN_VALUE;
			if (mod != lastModified) reload();
		} catch (IOException ignored) {
		}
	}

	private String raw(String section, String key) {
		String k = section + "." + key;
		String v = values.get(k);
		if (v == null) v = bundled(name).get(k);
		if (v == null) return null;
		if (v.length() >= 2 && v.startsWith("\"") && v.endsWith("\"")) {
			return v.substring(1, v.length() - 1).replace("\\\"", "\"");
		}
		return v;
	}

	double d(String section, String key, double def) {
		String v = raw(section, key);
		if (v == null) return def;
		try {
			double parsed = Double.parseDouble(v.replace("_", ""));
			return Double.isFinite(parsed) ? parsed : def;
		} catch (NumberFormatException e) {
			return def;
		}
	}

	int i(String section, String key, int def) {
		return (int) Math.round(d(section, key, def));
	}

	boolean b(String section, String key, boolean def) {
		String v = raw(section, key);
		if (v == null) return def;
		if (v.equalsIgnoreCase("true")) return true;
		if (v.equalsIgnoreCase("false")) return false;
		try {
			return Double.parseDouble(v) != 0.0;
		} catch (NumberFormatException e) {
			return def;
		}
	}

	String s(String section, String key, String def) {
		String v = raw(section, key);
		return v == null ? def : v;
	}
}
