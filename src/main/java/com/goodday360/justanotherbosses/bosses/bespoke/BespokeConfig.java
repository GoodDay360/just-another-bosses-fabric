package com.goodday360.justanotherbosses.bosses.bespoke;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Tiny package-local TOML reader for config/just_another_bosses/&lt;name&gt;.toml. */
final class BespokeConfig {
	private final Path file;
	private final Map<String, String> values = new HashMap<>();
	private long lastModified = Long.MIN_VALUE;
	private int refreshIn;

	BespokeConfig(String name) {
		this.file = Path.of("config", "just_another_bosses", name + ".toml");
		reload();
	}

	void reload() {
		values.clear();
		if (!Files.isRegularFile(file)) return;
		try {
			lastModified = Files.getLastModifiedTime(file).toMillis();
			String section = "";
			for (String raw : Files.readAllLines(file, StandardCharsets.UTF_8)) {
				String line = raw.trim();
				if (line.isEmpty() || line.startsWith("#")) continue;
				int comment = line.indexOf(" #");
				if (comment >= 0) line = line.substring(0, comment).trim();
				if (line.startsWith("[") && line.endsWith("]")) {
					section = line.substring(1, line.length() - 1).trim();
				} else {
					int eq = line.indexOf('=');
					if (eq > 0) values.put(section + "." + line.substring(0, eq).trim(), line.substring(eq + 1).trim());
				}
			}
		} catch (IOException ignored) {
		}
	}

	/** Re-reads at most once a second so edits apply live, like the Rust config. */
	void tick() {
		if (--refreshIn > 0) return;
		refreshIn = 20;
		try {
			long mod = Files.isRegularFile(file) ? Files.getLastModifiedTime(file).toMillis() : -1L;
			if (mod != lastModified) reload();
		} catch (IOException ignored) {
		}
	}

	private String raw(String section, String key) {
		String v = values.get(section + "." + key);
		if (v == null) return null;
		if (v.length() >= 2 && v.startsWith("\"") && v.endsWith("\"")) return v.substring(1, v.length() - 1);
		return v;
	}

	double d(String section, String key, double def) {
		String v = raw(section, key);
		if (v == null) return def;
		try {
			return Double.parseDouble(v);
		} catch (NumberFormatException e) {
			return def;
		}
	}

	int i(String section, String key, int def) {
		String v = raw(section, key);
		if (v == null) return def;
		try {
			return (int) Math.round(Double.parseDouble(v));
		} catch (NumberFormatException e) {
			return def;
		}
	}

	boolean b(String section, String key, boolean def) {
		String v = raw(section, key);
		if (v == null) return def;
		return v.equalsIgnoreCase("true") || v.equals("1");
	}

	String s(String section, String key, String def) {
		String v = raw(section, key);
		return v == null ? def : v;
	}
}
