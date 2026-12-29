package com.goodday360.justanotherbosses.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.goodday360.justanotherbosses.JustAnotherBossesMod;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.LevelResource;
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
	 * Brings a copied world's progress over to this player: own advancement progress, legacy
	 * Horizon data files (under the player's offline UUID or, in singleplayer, the world owner's
	 * UUID), and the persisted NeoForge/Just Another Bosses compounds. Missing vanilla
	 * advancements are then awarded from the recorded wins so the tab matches the compendium.
	 */
	public static void migrate(ServerPlayer player) {
		if (player == null) return;
		if (!(player.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
		MinecraftServer server = level.getServer();
		if (server == null) return;
		CompoundTag data = PlayerPersistentData.get(player.getUUID());
		CompoundTag persisted = data.getCompound("PlayerPersisted").orElseGet(CompoundTag::new);
		Set<Path> checked = new LinkedHashSet<>();
		int added = 0;

		for (BossAdvancement boss : all()) {
			if (won(persisted, boss.key)) continue;
			if (ownAdvancementDone(player, server, boss.key)) {
				persisted.putByte(WIN_PREFIX + boss.key, (byte) 1);
				added++;
			}
		}

		List<UUID> sources = new ArrayList<>();
		sources.add(player.getUUID());
		sources.addAll(legacyUuids(server, player));
		for (UUID legacyUuid : sources) {
			added += mergeLegacyPersisted(server, legacyUuid, persisted, checked);
			Set<String> done = legacyDoneAdvancements(server, legacyUuid, checked);
			if (done.isEmpty()) continue;
			for (BossAdvancement boss : all()) {
				if (won(persisted, boss.key)) continue;
				if (!done.contains(boss.key)) continue;
				persisted.putByte(WIN_PREFIX + boss.key, (byte) 1);
				added++;
			}
		}

		boolean hasWins = false;
		for (BossAdvancement boss : all()) {
			if (won(persisted, boss.key)) {
				hasWins = true;
				break;
			}
		}
		if (!hasWins) {
			// A copied save may sit outside the active world folder (a nested upload, a renamed
			// level, or a backup). Look for this player's files anywhere in the server directory.
			for (Path file : findCopiedPlayerFiles(server, player.getUUID(), checked)) {
				if (file.getFileName().toString().endsWith(".json")) {
					for (String key : readLegacyAdvancements(file)) {
						if (won(persisted, key)) continue;
						persisted.putByte(WIN_PREFIX + key, (byte) 1);
						added++;
					}
				} else {
					added += mergeLegacyDataFile(file, persisted);
				}
			}
		}

		if (added > 0) {
			data.put("PlayerPersisted", persisted);
			PlayerPersistentData.set(player.getUUID(), data);
			JustAnotherBossesMod.LOGGER.info("Migrated {} boss win(s) for {}", added, player.getScoreboardName());
		}

		// The player's advancement file may be keyed by their current account UUID while the wins
		// came from the copied world; award anything the tab is still missing.
		for (BossAdvancement boss : all()) {
			if (!won(persisted, boss.key)) continue;
			try {
				Identifier id = Identifier.fromNamespaceAndPath(ConfigManager.MOD_ID, boss.key);
				AdvancementHolder holder = server.getAdvancements().get(id);
				if (holder == null) continue;
				if (!player.getAdvancements().getOrStartProgress(holder).isDone()) {
					player.getAdvancements().award(holder, "defeated");
				}
			} catch (Throwable t) {
				JustAnotherBossesMod.LOGGER.debug("Advancement {} not available", boss.key, t);
			}
		}
	}

	private static boolean won(CompoundTag persisted, String key) {
		if (persisted == null) return false;
		return persisted.getByte(WIN_PREFIX + key).map(b -> b == 1).orElse(false);
	}

	private static boolean ownAdvancementDone(ServerPlayer player, MinecraftServer server, String key) {
		try {
			Identifier id = Identifier.fromNamespaceAndPath(ConfigManager.MOD_ID, key);
			AdvancementHolder holder = server.getAdvancements().get(id);
			return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
		} catch (Throwable t) {
			return false;
		}
	}

	/**
	 * UUIDs a copied world's player files may still be filed under when they do not match this
	 * player's account: the offline UUID of their name (Horizon singleplayer/Horizon servers) and,
	 * in singleplayer, the world's saved owner UUID.
	 */
	private static List<UUID> legacyUuids(MinecraftServer server, ServerPlayer player) {
		List<UUID> uuids = new ArrayList<>();
		String name = player.getScoreboardName();
		if (name != null && !name.isEmpty()) {
			UUID offline = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
			if (!offline.equals(player.getUUID())) uuids.add(offline);
		}
		if (server.isSingleplayer()) {
			try {
				UUID owner = server.getWorldData().getSinglePlayerUUID();
				if (owner != null && !owner.equals(player.getUUID()) && !uuids.contains(owner)) uuids.add(owner);
			} catch (Throwable ignored) {
			}
		}
		return uuids;
	}

	private static int mergeLegacyPersisted(MinecraftServer server, UUID legacyUuid, CompoundTag persisted,
			Set<Path> checked) {
		int added = 0;
		Path dataDir = server.getWorldPath(LevelResource.PLAYER_DATA_DIR);
		Path oldDir = server.getWorldPath(LevelResource.PLAYER_OLD_DATA_DIR);
		Path root = server.getWorldPath(LevelResource.ROOT);
		String name = legacyUuid.toString();
		Path[] candidates = {
			dataDir.resolve(name + ".dat"),
			dataDir.resolve(name + ".dat_old"),
			oldDir.resolve(name + ".dat"),
			root.resolve("playerdata").resolve(name + ".dat")
		};
		for (Path path : candidates) {
			if (path == null) continue;
			if (!checked.add(path.toAbsolutePath().normalize())) continue;
			added += mergeLegacyDataFile(path, persisted);
		}
		return added;
	}

	private static List<Path> findCopiedPlayerFiles(MinecraftServer server, UUID uuid, Set<Path> checked) {
		List<Path> found = new ArrayList<>();
		Path resolved;
		try {
			resolved = server.getServerDirectory();
		} catch (Throwable t) {
			resolved = server.getWorldPath(LevelResource.ROOT).getParent();
		}
		final Path root = resolved;
		if (root == null) return found;
		String dat = uuid + ".dat";
		String datOld = uuid + ".dat_old";
		String json = uuid + ".json";
		Set<String> skip = Set.of(
			"libraries", "mods", "logs", "versions", ".git", "node_modules", "cache", ".fabric",
			"config", "crash-reports", ".gradle", "region", "entities", "poi", "DIM-1", "DIM1", "dimensions");
		try {
			Files.walkFileTree(root, Set.of(), 7, new SimpleFileVisitor<Path>() {
				@Override
				public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
					if (!dir.equals(root) && skip.contains(dir.getFileName().toString())) {
						return FileVisitResult.SKIP_SUBTREE;
					}
					return FileVisitResult.CONTINUE;
				}

				@Override
				public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
					if (!attrs.isRegularFile()) return FileVisitResult.CONTINUE;
					String fileName = file.getFileName().toString();
					if (!fileName.equals(dat) && !fileName.equals(datOld) && !fileName.equals(json)) {
						return FileVisitResult.CONTINUE;
					}
					Path parent = file.getParent();
					if (parent == null || parent.getFileName() == null) return FileVisitResult.CONTINUE;
					String parentName = parent.getFileName().toString();
					if (fileName.equals(json)) {
						if (!parentName.equals("advancements")) return FileVisitResult.CONTINUE;
					} else if (!parentName.equals("data") && !parentName.equals("playerdata") && !parentName.equals("players")) {
						return FileVisitResult.CONTINUE;
					}
					Path key = file.toAbsolutePath().normalize();
					if (checked.add(key)) found.add(file);
					return FileVisitResult.CONTINUE;
				}

				@Override
				public FileVisitResult visitFileFailed(Path file, IOException exc) {
					return FileVisitResult.CONTINUE;
				}
			});
		} catch (Throwable ignored) {
		}
		return found;
	}

	static int mergeLegacyDataFile(Path path, CompoundTag persisted) {
		if (path == null || persisted == null || !Files.isRegularFile(path)) return 0;
		try {
			CompoundTag tag = NbtIo.readCompressed(path, NbtAccounter.unlimitedHeap());
			return mergeLegacyWins(tag.getCompound("NeoForgeData"), persisted)
				+ mergeLegacyWins(tag.getCompound(PlayerPersistentData.KEY), persisted);
		} catch (Throwable t) {
			return 0;
		}
	}

	private static int mergeLegacyWins(java.util.Optional<CompoundTag> container, CompoundTag persisted) {
		if (container.isEmpty()) return 0;
		CompoundTag source = container.get().getCompound("PlayerPersisted").orElse(null);
		if (source == null) return 0;
		int added = 0;
		for (String key : source.keySet()) {
			if (!key.startsWith(WIN_PREFIX)) continue;
			if (!source.getByte(key).map(b -> b == 1).orElse(false)) continue;
			if (persisted.getByte(key).map(b -> b == 1).orElse(false)) continue;
			persisted.putByte(key, (byte) 1);
			added++;
		}
		return added;
	}

	private static Set<String> legacyDoneAdvancements(MinecraftServer server, UUID legacyUuid, Set<Path> checked) {
		Set<String> done = new LinkedHashSet<>();
		try {
			Path dir = server.getWorldPath(LevelResource.PLAYER_ADVANCEMENTS_DIR);
			Path file = dir.resolve(legacyUuid + ".json");
			if (checked.add(file.toAbsolutePath().normalize())) {
				done.addAll(readLegacyAdvancements(file));
			}
			Path oldFile = server.getWorldPath(LevelResource.ROOT).resolve("advancements").resolve(legacyUuid + ".json");
			if (checked.add(oldFile.toAbsolutePath().normalize())) {
				done.addAll(readLegacyAdvancements(oldFile));
			}
		} catch (Throwable ignored) {
		}
		return done;
	}

	static Set<String> readLegacyAdvancements(Path file) {
		Set<String> done = new LinkedHashSet<>();
		try {
			if (file == null || !Files.isRegularFile(file)) return done;
			JsonElement root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
			if (!root.isJsonObject()) return done;
			String prefix = ConfigManager.MOD_ID + ":";
			for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject().entrySet()) {
				String id = entry.getKey();
				if (!id.startsWith(prefix)) continue;
				JsonElement node = entry.getValue();
				if (node == null || !node.isJsonObject()) continue;
				JsonElement flag = node.getAsJsonObject().get("done");
				if (flag == null || !flag.isJsonPrimitive() || !flag.getAsJsonPrimitive().isBoolean() || !flag.getAsBoolean()) continue;
				String key = id.substring(prefix.length());
				if (ROOT.equals(key) || SOULS_POWER.equals(key)) continue;
				done.add(key);
			}
		} catch (Throwable ignored) {
		}
		return done;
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
