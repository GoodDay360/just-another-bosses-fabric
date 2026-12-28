package com.goodday360.justanotherbosses.core;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Parsed values of one boss config file, keyed by {@code section.key}. */
public final class BossConfig {
	public static final BossConfig EMPTY = new BossConfig(Map.of());

	private sealed interface Value permits NumberValue, TextValue {
	}

	private record NumberValue(double value) implements Value {
	}

	private record TextValue(String value) implements Value {
	}

	private final Map<String, Value> values;

	BossConfig(Map<String, Value> values) {
		this.values = values;
	}

	public boolean has(String key) {
		return values.containsKey(key);
	}

	public double number(String key, double defaultValue) {
		Value v = values.get(key);
		return v instanceof NumberValue n ? n.value() : defaultValue;
	}

	public int intValue(String key, int defaultValue) {
		return (int) Math.round(number(key, defaultValue));
	}

	public String text(String key, String defaultValue) {
		Value v = values.get(key);
		return v instanceof TextValue t ? t.value() : defaultValue;
	}

	public int count(String key, int defaultValue, int min, int max) {
		double value = number(key, defaultValue);
		if (!Double.isFinite(value)) return defaultValue;
		long rounded = Math.round(Math.max(0.0, value));
		if (rounded < min) rounded = min;
		if (rounded > max) rounded = max;
		return (int) rounded;
	}

	public boolean flag(String key, boolean defaultValue) {
		Value v = values.get(key);
		return v instanceof NumberValue n ? n.value() != 0.0 : defaultValue;
	}

	public double ranged(String key, double defaultValue, double min, double max) {
		double value = number(key, defaultValue);
		if (!Double.isFinite(value)) return defaultValue;
		return Math.max(min, Math.min(max, value));
	}

	public Set<String> keys() {
		return Collections.unmodifiableSet(values.keySet());
	}

	// Parsing lives here so the map representation stays private.
	static BossConfig parse(String text, java.util.List<String> warnings) {
		Map<String, Value> map = new HashMap<>();
		String section = "";
		if (text == null) text = "";
		String[] lines = text.split("\\R", -1);
		for (int i = 0; i < lines.length; i++) {
			String raw = lines[i];
			String line = stripComment(raw).trim();
			if (line.isEmpty()) continue;
			if (line.startsWith("[") && line.endsWith("]")) {
				section = line.substring(1, line.length() - 1).trim();
				continue;
			}
			int eq = line.indexOf('=');
			if (eq < 0) {
				warnings.add("line " + (i + 1) + ": expected `key = value`: " + raw);
				continue;
			}
			String key = line.substring(0, eq).trim();
			String rawValue = line.substring(eq + 1).trim();
			Value value;
			if (rawValue.equals("true")) {
				value = new NumberValue(1.0);
			} else if (rawValue.equals("false")) {
				value = new NumberValue(0.0);
			} else if (rawValue.length() >= 2 && rawValue.startsWith("\"") && rawValue.endsWith("\"")) {
				value = new TextValue(rawValue.substring(1, rawValue.length() - 1).replace("\\\"", "\""));
			} else {
				try {
					double parsed = Double.parseDouble(rawValue.replace("_", ""));
					if (!Double.isFinite(parsed)) throw new NumberFormatException();
					value = new NumberValue(parsed);
				} catch (NumberFormatException e) {
					warnings.add("line " + (i + 1) + ": not a number or \"string\": " + raw);
					continue;
				}
			}
			String full = section.isEmpty() ? key : section + "." + key;
			map.put(full, value);
		}
		return new BossConfig(map);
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
}
