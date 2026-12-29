package com.goodday360.justanotherbosses.core;

import com.goodday360.justanotherbosses.JustAnotherBossesMod;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * The mod's advancement tab and per-player wins. Wins are stored in the death-surviving player
 * persistent compound; vanilla advancements are granted too when the data pack is present.
 */
public final class Advancements {
	public enum Tier {
		MOB_BOSS(0.015, 1.0),
		MINI_BOSS(0.03, 2.0),
		MAJOR_BOSS(0.05, 3.0),
		FINAL_BOSS(0.05, 3.0);

		public final double bonus;
		public final double toughness;

		Tier(double bonus, double toughness) {
			this.bonus = bonus;
			this.toughness = toughness;
		}
	}

	public static final class Encounter {
		public enum Kind { LINGERING, SUMMONED, RITE, ALTAR }

		private static final String[] OFFERING_NOTE = {
			"Lay it flat on the ground", "Drop the offering in the middle"
		};
		private static final String[] KEYSTONE_NOTE = {
			"Lay it flat on the ground", "Place the keystone in the middle last"
		};

		public final Kind kind;
		public final String hint;
		public final String[] grid;
		public final String[] note;
		public final String offering;
		public final int offeringCount;
		public final String[] rows;
		public final Map<Character, String> key;
		public final String keystone;

		private Encounter(Kind kind, String hint, String[] grid, String[] note, String offering, int offeringCount,
				String[] rows, Map<Character, String> key, String keystone) {
			this.kind = kind;
			this.hint = hint == null ? "" : hint;
			this.grid = grid == null ? new String[0] : grid;
			this.note = note == null ? new String[0] : note;
			this.offering = offering;
			this.offeringCount = offeringCount;
			this.rows = rows == null ? new String[0] : rows;
			this.key = key == null ? Map.of() : key;
			this.keystone = keystone;
		}

		public static Encounter lingering(String hint) {
			return new Encounter(Kind.LINGERING, hint, null, null, null, 0, null, null, null);
		}

		public static Encounter summoned(String hint) {
			return new Encounter(Kind.SUMMONED, hint, null, null, null, 0, null, null, null);
		}

		public static Encounter rite(String hint, String[] grid, String[] note, String offering, int count) {
			return new Encounter(Kind.RITE, hint, grid, note, offering, count, null, null, null);
		}

		public static Encounter rite(String[] grid, String[] note, String offering, int count) {
			return rite("", grid, note, offering, count);
		}

		public static Encounter altar(String hint, String offering, int count) {
			String[] note = offering != null ? OFFERING_NOTE : new String[0];
			return new Encounter(Kind.ALTAR, hint, null, note, offering, count, null, null, null);
		}

		public static Encounter altar(String[] rows, Map<Character, String> key, String offering, int count,
				String keystone) {
			String[] note = keystone != null ? KEYSTONE_NOTE : OFFERING_NOTE;
			return new Encounter(Kind.ALTAR, "", null, note, offering, count, rows, key, keystone);
		}

		public boolean hasRite() {
			return kind == Kind.RITE || kind == Kind.ALTAR;
		}

		/** The altar's 5x5 board as shown by the rite page (null for empty cells). */
		public String[][] altarBoard() {
			String[][] board = new String[5][5];
			if (kind != Kind.ALTAR) return board;
			int h = rows.length;
			for (int r = 0; r < h; r++) {
				String line = rows[r];
				if (line == null) continue;
				int w = line.length();
				for (int c = 0; c < w; c++) {
					char ch = line.charAt(c);
					if (ch == '.' || ch == '@') continue;
					String block = key.get(ch);
					if (block == null) continue;
					int dx = c - w / 2;
					int dz = r - h / 2;
					int bx = dx + 2;
					int bz = dz + 2;
					if (bx >= 0 && bx < 5 && bz >= 0 && bz < 5) board[bz][bx] = block;
				}
			}
			board[2][2] = keystone;
			return board;
		}
	}

	public static final class BossAdvancement {
		public final String key;
		public final String title;
		public final String description;
		public final String icon;
		public final String head;
		public final Tier tier;
		public final Encounter encounter;

		public BossAdvancement(String key, String title, String description, String icon, String head,
				Tier tier, Encounter encounter) {
			this.key = key;
			this.title = title;
			this.description = description;
			this.icon = icon;
			this.head = head;
			this.tier = tier;
			this.encounter = encounter == null ? Encounter.lingering("") : encounter;
		}
	}

	public static final String ROOT = "root";
	public static final String SOULS_POWER = "souls_power";
	private static final String WIN_PREFIX = "just_another_bosses.";
	private static final Map<String, BossAdvancement> ENTRIES = new LinkedHashMap<>();
	private static final Map<String, List<Integer>> HURT = new ConcurrentHashMap<>();
	private static boolean defaultsLoaded;

	private Advancements() {
	}

	/** Ensures the known roster exists; packages may register richer entries beforehand. */
	public static synchronized void ensureDefaults() {
		if (defaultsLoaded) return;
		defaultsLoaded = true;
		for (BossAdvancement entry : AdvancementData.entries()) {
			if (!ENTRIES.containsKey(entry.key)) register(entry);
		}
	}

	public static synchronized void register(BossAdvancement entry) {
		if (entry == null || entry.key == null) return;
		ENTRIES.put(entry.key, entry);
	}

	public static synchronized Collection<BossAdvancement> all() {
		ensureDefaults();
		return List.copyOf(ENTRIES.values());
	}

	public static synchronized BossAdvancement byKey(String key) {
		ensureDefaults();
		BossAdvancement entry = ENTRIES.get(key);
		if (entry == null && "skeleton".equals(key)) entry = ENTRIES.get("bonewright");
		return entry;
	}

	public static List<String> gateKeys() {
		List<String> keys = new ArrayList<>();
		for (BossAdvancement entry : all()) {
			if (entry.encounter != null && entry.encounter.kind != Encounter.Kind.SUMMONED) keys.add(entry.key);
		}
		return keys;
	}

	public static String bonusLine(Tier tier) {
		double percent = tier.bonus * 100.0;
		String p = Math.abs(percent - Math.round(percent)) < 0.05
			? Integer.toString((int) Math.round(percent))
			: String.format(java.util.Locale.ROOT, "%.1f", percent);
		return "+" + p + "% Souls Power";
	}

	public static boolean recorded(CompoundTag data, String key) {
		if (data == null) return false;
		return data.getCompound("PlayerPersisted")
			.map(w -> w.getByte(WIN_PREFIX + key).map(b -> b == 1).orElse(false))
			.orElse(false);
	}

	public static boolean hasEarned(ServerPlayer player, String key) {
		return recorded(PlayerPersistentData.get(player.getUUID()), key);
	}

	public static boolean mark(ServerPlayer player, String key) {
		CompoundTag data = PlayerPersistentData.get(player.getUUID());
		CompoundTag persisted = data.getCompound("PlayerPersisted").orElseGet(CompoundTag::new);
		persisted.putByte(WIN_PREFIX + key, (byte) 1);
		data.put("PlayerPersisted", persisted);
		PlayerPersistentData.set(player.getUUID(), data);
		return true;
	}

	/**
	 * Seeds any missing win records from the vanilla advancement progress already in the player's
	 * file: a world copied from the Horizon version keeps players/advancements/&lt;uuid&gt;.json,
	 * and this makes /boss, Souls Power and the End gate match what the advancement tab shows.
	 */
	public static void migrate(ServerPlayer player) {
		if (player == null) return;
		if (!(player.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
		MinecraftServer server = level.getServer();
		if (server == null) return;
		CompoundTag data = PlayerPersistentData.get(player.getUUID());
		CompoundTag persisted = data.getCompound("PlayerPersisted").orElseGet(CompoundTag::new);
		boolean changed = false;
		for (BossAdvancement boss : all()) {
			if (recorded(data, boss.key)) continue;
			try {
				Identifier id = Identifier.fromNamespaceAndPath(ConfigManager.MOD_ID, boss.key);
				AdvancementHolder holder = server.getAdvancements().get(id);
				if (holder == null) continue;
				if (!player.getAdvancements().getOrStartProgress(holder).isDone()) continue;
			} catch (Throwable t) {
				continue;
			}
			persisted.putByte(WIN_PREFIX + boss.key, (byte) 1);
			changed = true;
		}
		if (changed) {
			data.put("PlayerPersisted", persisted);
			PlayerPersistentData.set(player.getUUID(), data);
		}
	}

	public static void hurt(String key, int playerId) {
		List<Integer> list = HURT.computeIfAbsent(key, k -> new ArrayList<>());
		synchronized (list) {
			if (list.size() < 128 && !list.contains(playerId)) list.add(playerId);
		}
	}

	public static void forget(String key) {
		HURT.remove(key);
	}

	private static List<Integer> takeHurt(String key) {
		List<Integer> list = HURT.remove(key);
		if (list == null) return List.of();
		synchronized (list) {
			return List.copyOf(list);
		}
	}

	public static void forgetAll() {
		HURT.clear();
	}

	/** A player left: drop their id from every boss's contributor list (ids may be reused). */
	public static void forgetPlayer(int playerEntityId) {
		for (List<Integer> list : HURT.values()) {
			synchronized (list) {
				list.removeIf(id -> id == playerEntityId);
			}
		}
		HURT.entrySet().removeIf(e -> {
			List<Integer> list = e.getValue();
			synchronized (list) {
				return list.isEmpty();
			}
		});
	}

	public static List<ServerPlayer> grant(MinecraftServer server, Entity source, double reach, BossAdvancement boss) {
		List<ServerPlayer> earned = new ArrayList<>();
		if (server == null || boss == null) return earned;
		Vec3 at = source != null ? source.position() : null;
		List<Integer> hurtIds = takeHurt(boss.key);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.isSpectator()) continue;
			boolean near = at != null && player.position().distanceTo(at) <= reach;
			if (!near && !hurtIds.contains(player.getId())) continue;
			if (hasEarned(player, boss.key)) continue;
			Identifier id = Identifier.fromNamespaceAndPath(ConfigManager.MOD_ID, boss.key);
			boolean awarded = false;
			try {
				AdvancementHolder holder = server.getAdvancements().get(id);
				if (holder != null) {
					awarded = player.getAdvancements().award(holder, "defeated");
				}
			} catch (Throwable t) {
				JustAnotherBossesMod.LOGGER.debug("Advancement {} not available", id, t);
			}
			if (awarded && mark(player, boss.key)) earned.add(player);
		}
		return earned;
	}

	public static void writeDataPack(Path packRoot) {
		if (packRoot == null) return;
		try {
			writeFile(packRoot, ROOT, rootJson());
			writeFile(packRoot, SOULS_POWER, soulsPowerJson());
			for (BossAdvancement boss : all()) writeFile(packRoot, boss.key, defeatJson(boss));
			cleanStale(packRoot);
			Path meta = packRoot.resolve("pack.mcmeta");
			String metaText = "{\"pack\":{\"pack_format\":48,\"description\":\"Just Another Bosses advancements\"}}\n";
			if (!Files.exists(meta) || !metaText.equals(Files.readString(meta, StandardCharsets.UTF_8))) {
				Files.createDirectories(packRoot);
				Files.writeString(meta, metaText, StandardCharsets.UTF_8);
			}
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("Could not write advancement data pack", t);
		}
	}

	private static void cleanStale(Path packRoot) {
		try {
			Path dir = packRoot.resolve("data").resolve(ConfigManager.MOD_ID).resolve("advancement");
			if (!Files.isDirectory(dir)) return;
			java.util.Set<String> keep = new java.util.HashSet<>();
			keep.add(ROOT);
			keep.add(SOULS_POWER);
			for (BossAdvancement boss : all()) keep.add(boss.key);
			try (var stream = Files.list(dir)) {
				for (Path file : (Iterable<Path>) stream::iterator) {
					String name = file.getFileName().toString();
					if (!name.endsWith(".json")) continue;
					if (!keep.contains(name.substring(0, name.length() - 5))) Files.deleteIfExists(file);
				}
			}
		} catch (Throwable ignored) {
		}
	}

	private static void writeFile(Path packRoot, String key, String json) throws IOException {
		Path target = packRoot.resolve("data").resolve(ConfigManager.MOD_ID).resolve("advancement").resolve(key + ".json");
		if (!Files.exists(target) || !json.equals(Files.readString(target, StandardCharsets.UTF_8))) {
			Files.createDirectories(target.getParent());
			Files.writeString(target, json, StandardCharsets.UTF_8);
		}
	}

	private static String rootJson() {
		return """
			{
			  "criteria": { "joined": { "trigger": "minecraft:tick" } },
			  "display": {
			    "icon": { "id": "minecraft:wither_skeleton_skull" },
			    "title": { "text": "Just Another Bosses", "color": "dark_purple" },
			    "description": { "text": "Old terrors, awakened. Every one of them must fall.", "color": "gray", "extra": [{ "text": "\\nUse /boss to open the boss compendium", "color": "gold" }] },
			    "background": "minecraft:block/soul_soil",
			    "show_toast": false,
			    "announce_to_chat": false
			  },
			  "requirements": [["joined"]]
			}
			""".stripTrailing();
	}

	private static String soulsPowerJson() {
		return """
			{
			  "parent": "just_another_bosses:root",
			  "criteria": { "joined": { "trigger": "minecraft:tick" } },
			  "display": {
			    "icon": { "id": "minecraft:experience_bottle" },
			    "title": { "text": "Souls Power", "color": "light_purple" },
			    "description": { "text": "Every unique boss you defeat feeds you Souls Power.", "color": "gray" },
			    "frame": "goal",
			    "show_toast": false,
			    "announce_to_chat": false
			  },
			  "requirements": [["joined"]]
			}
			""".stripTrailing();
	}

	private static String defeatJson(BossAdvancement boss) {
		return """
			{
			  "parent": "just_another_bosses:souls_power",
			  "criteria": { "defeated": { "trigger": "minecraft:impossible" } },
			  "display": {
			    "icon": { "id": "%s" },
			    "title": { "text": "%s", "color": "red" },
			    "description": { "text": "%s", "color": "gray", "extra": [{ "text": "\\n%s", "color": "light_purple" }] },
			    "frame": "challenge",
			    "show_toast": true,
			    "announce_to_chat": true
			  },
			  "requirements": [["defeated"]]
			}
			""".stripTrailing().formatted(escape(boss.icon), escape(boss.title), escape(boss.description),
			escape(bonusLine(boss.tier)));
	}

	private static String escape(String s) {
		if (s == null) return "";
		return s.replace("\\", "\\\\").replace("\"", "\\\"");
	}
}
