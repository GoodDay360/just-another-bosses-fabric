package com.goodday360.justanotherbosses.core;

import com.goodday360.justanotherbosses.JustAnotherBossesMod;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Server config store: one TOML-ish file per boss under
 * {@code config/just_another_bosses/<boss>.toml}, with a world's
 * {@code serverconfig/just_another_bosses/<boss>.toml} taking priority. Bundled defaults are
 * written on first use; edits are picked up within a second.
 */
public final class ConfigManager {
	public static final String MOD_ID = "just_another_bosses";
	private static final String DEFAULTS_ROOT = "/defaults/just_another_bosses/";

	private static final Map<String, BossConfig> CURRENT = new ConcurrentHashMap<>();
	private static final Map<String, String> BUNDLED_DEFAULTS = new ConcurrentHashMap<>();
	private static final Map<String, String> REGISTERED_DEFAULTS = new LinkedHashMap<>();
	private static final Map<String, Path> LOADED_PATHS = new HashMap<>();
	private static final Map<String, Long> MTIMES = new HashMap<>();
	private static final Map<String, String> LAST_DEFAULTS = new HashMap<>();
	private static Path configRoot;
	private static Path worldServerConfigRoot;
	private static boolean bundledScanned;

	private ConfigManager() {
	}

	public static BossConfig current(String name) {
		if (name == null) return BossConfig.EMPTY;
		return CURRENT.getOrDefault(name, BossConfig.EMPTY);
	}

	public static BossConfig parse(String text) {
		return BossConfig.parse(text, new ArrayList<>());
	}

	public static List<String> load(String name, String text) {
		List<String> warnings = new ArrayList<>();
		BossConfig parsed = BossConfig.parse(text, warnings);
		CURRENT.put(name, parsed);
		return warnings;
	}

	public static void unload(String name) {
		CURRENT.remove(name);
	}

	public static void unloadAll() {
		CURRENT.clear();
		LOADED_PATHS.clear();
		MTIMES.clear();
		LAST_DEFAULTS.clear();
		configRoot = null;
		worldServerConfigRoot = null;
	}

	public static String fileOf(String name) {
		return MOD_ID + "/" + name + ".toml";
	}

	public static String nameOf(String file) {
		String prefix = MOD_ID + "/";
		if (file == null || !file.startsWith(prefix) || !file.endsWith(".toml")) return null;
		return file.substring(prefix.length(), file.length() - ".toml".length());
	}

	public static List<String> missing(String text, String defaults) {
		BossConfig have = parse(text);
		BossConfig want = parse(defaults);
		List<String> out = new ArrayList<>();
		for (String key : want.keys()) {
			if (!have.has(key)) out.add(key);
		}
		Collections.sort(out);
		return out;
	}

	/** A boss package may supply its own default text for a config file name. */
	public static void registerDefault(String name, String text) {
		REGISTERED_DEFAULTS.put(name, text);
	}

	public static void setRoots(MinecraftServer server) {
		if (server == null) return;
		configRoot = server.getServerDirectory().resolve("config");
		worldServerConfigRoot = server.getWorldPath(LevelResource.ROOT).resolve("serverconfig");
	}

	public static void loadAll(MinecraftServer server) {
		setRoots(server);
		scanBundled();
		// A new server/world must not inherit stale values, file paths or mtimes.
		CURRENT.clear();
		LOADED_PATHS.clear();
		MTIMES.clear();
		LAST_DEFAULTS.clear();
		LinkedHashMap<String, String> defaults = defaults();
		for (Map.Entry<String, String> e : defaults.entrySet()) {
			LAST_DEFAULTS.put(e.getKey(), e.getValue());
			loadFile(e.getKey(), e.getValue());
		}
	}

	private static LinkedHashMap<String, String> defaults() {
		LinkedHashMap<String, String> defaults = new LinkedHashMap<>();
		for (Map.Entry<String, String> e : BUNDLED_DEFAULTS.entrySet()) defaults.put(e.getKey(), e.getValue());
		for (Map.Entry<String, String> e : REGISTERED_DEFAULTS.entrySet()) defaults.putIfAbsent(e.getKey(), e.getValue());
		return defaults;
	}

	/** Loads one config, writing its default text if no file exists yet. */
	public static void loadFile(String name, String defaultText) {
		if (configRoot == null) return;
		Path worldFile = worldServerConfigRoot == null ? null : worldServerConfigRoot.resolve(fileOf(name));
		Path globalFile = configRoot.resolve(fileOf(name));
		try {
			Path chosen;
			String text;
			if (worldFile != null && Files.exists(worldFile)) {
				chosen = worldFile;
				text = Files.readString(worldFile, StandardCharsets.UTF_8);
			} else {
				chosen = globalFile;
				if (!Files.exists(globalFile)) {
					if (globalFile.getParent() != null) Files.createDirectories(globalFile.getParent());
					Files.writeString(globalFile, defaultText, StandardCharsets.UTF_8);
				}
				text = Files.readString(globalFile, StandardCharsets.UTF_8);
			}
			List<String> warnings = load(name, text);
			for (String warning : warnings) {
				JustAnotherBossesMod.LOGGER.warn("{}: {}", fileOf(name), warning);
			}
			List<String> missing = missing(text, defaultText);
			if (!missing.isEmpty()) {
				JustAnotherBossesMod.LOGGER.info(
					"{}: saved by an older version, using defaults for {}. Delete the file to get them written in.",
					fileOf(name), String.join(", ", missing));
			}
			setLoadedPath(name, chosen);
		} catch (IOException e) {
			JustAnotherBossesMod.LOGGER.warn("Could not read config {}", fileOf(name), e);
			load(name, defaultText);
			setLoadedPath(name, globalFile);
		}
	}

	private static void setLoadedPath(String name, Path chosen) {
		LOADED_PATHS.put(name, chosen);
		try {
			MTIMES.put(name, Files.exists(chosen) ? Files.getLastModifiedTime(chosen).toMillis() : -1L);
		} catch (IOException ignored) {
			MTIMES.put(name, -1L);
		}
	}

	public static void reloadAll(MinecraftServer server) {
		setRoots(server);
		scanBundled();
		LinkedHashMap<String, String> defaults = defaults();
		java.util.Set<String> names = new java.util.HashSet<>(defaults.keySet());
		for (Map.Entry<String, String> e : defaults.entrySet()) {
			LAST_DEFAULTS.put(e.getKey(), e.getValue());
			loadFile(e.getKey(), e.getValue());
		}
		// Configs that exist only on disk (custom names not registered as defaults).
		for (Map.Entry<String, Path> e : new ArrayList<>(LOADED_PATHS.entrySet())) {
			String name = e.getKey();
			if (defaults.containsKey(name)) continue;
			try {
				if (Files.exists(e.getValue())) {
					names.add(name);
					load(name, Files.readString(e.getValue(), StandardCharsets.UTF_8));
				}
			} catch (IOException ignored) {
			}
		}
		CURRENT.keySet().removeIf(name -> !names.contains(name));
	}

	/**
	 * Polls loaded files every second and reloads those whose mtime changed, and picks up a
	 * world serverconfig file that appeared after startup.
	 */
	public static void reloadIfChanged() {
		for (Map.Entry<String, Path> e : new ArrayList<>(LOADED_PATHS.entrySet())) {
			String name = e.getKey();
			Path path = e.getValue();
			try {
				Path worldFile = worldServerConfigRoot == null ? null : worldServerConfigRoot.resolve(fileOf(name));
				boolean worldExists = worldFile != null && Files.isRegularFile(worldFile);
				if (worldExists && !path.equals(worldFile)) {
					loadFile(name, LAST_DEFAULTS.getOrDefault(name, ""));
					continue;
				}
				if (!worldExists && worldFile != null && path.equals(worldFile)) {
					// The world override was removed: fall back to the global file.
					loadFile(name, LAST_DEFAULTS.getOrDefault(name, ""));
					continue;
				}
				if (!Files.exists(path)) continue;
				long mtime = Files.getLastModifiedTime(path).toMillis();
				Long prev = MTIMES.get(name);
				if (prev == null || prev != mtime) {
					MTIMES.put(name, mtime);
					String text = Files.readString(path, StandardCharsets.UTF_8);
					List<String> warnings = load(name, text);
					for (String warning : warnings) {
						JustAnotherBossesMod.LOGGER.warn("{}: {}", fileOf(name), warning);
					}
					String defaults = LAST_DEFAULTS.get(name);
					if (defaults != null) {
						List<String> missing = missing(text, defaults);
						if (!missing.isEmpty()) {
							JustAnotherBossesMod.LOGGER.info(
								"{}: saved by an older version, using defaults for {}. Delete the file to get them written in.",
								fileOf(name), String.join(", ", missing));
						}
					}
				}
			} catch (IOException ignored) {
			}
		}
	}

	private static void scanBundled() {
		if (bundledScanned) return;
		bundledScanned = true;
		// The index is shipped beside the default files; fall back to a static list if absent.
		try (InputStream in = ConfigManager.class.getResourceAsStream(DEFAULTS_ROOT + "index.txt")) {
			if (in != null) {
				String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
				for (String line : text.split("\\R")) {
					String name = line.trim();
					if (!name.isEmpty()) putBundled(name);
				}
			}
		} catch (IOException ignored) {
		}
		for (String name : FALLBACK_NAMES) putBundled(name);
		for (String name : REGISTERED_DEFAULTS.keySet()) putBundled(name);
	}

	private static void putBundled(String name) {
		if (BUNDLED_DEFAULTS.containsKey(name)) return;
		try (InputStream in = ConfigManager.class.getResourceAsStream(DEFAULTS_ROOT + name + ".toml")) {
			if (in != null) {
				BUNDLED_DEFAULTS.put(name, new String(in.readAllBytes(), StandardCharsets.UTF_8));
			}
		} catch (IOException ignored) {
		}
	}

	/** Registers bundled defaults for a config name that appears only at runtime. */
	public static void registerBundledIfPresent(String name) {
		scanBundled();
		putBundled(name);
	}

	public static List<String> bundledNames() {
		scanBundled();
		List<String> names = new ArrayList<>(BUNDLED_DEFAULTS.keySet());
		Collections.sort(names);
		return names;
	}

	private static final String[] FALLBACK_NAMES = {
		"blaze", "bogged", "breeze", "cave_spider", "copper_golem", "creaking", "creeper",
		"drowned", "elder_guardian", "ender_dragon", "enderman", "endermite", "evoker", "ghast",
		"guardian", "hoglin", "husk", "iron_golem", "magma_cube", "parched", "phantom", "piglin",
		"piglin_brute", "pillager", "polar_bear", "ravager", "silverfish", "skeleton", "slime",
		"sniffer", "snow_golem", "spider", "stray", "vex", "vindicator", "warden", "witch",
		"wither", "wither_skeleton", "wolf", "zoglin", "zombie", "zombie_villager",
		"zombified_piglin"
	};
}
