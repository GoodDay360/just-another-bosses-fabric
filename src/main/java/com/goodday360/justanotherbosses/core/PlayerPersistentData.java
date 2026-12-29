package com.goodday360.justanotherbosses.core;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Small per-player persisted compound, saved with the player entity. */
public final class PlayerPersistentData {
	public static final String KEY = "JustAnotherBossesPersisted";
	/** The key NeoForge (the Horizon mod) saved the same wins under in a copied world. */
	public static final String LEGACY_KEY = "NeoForgeData";
	private static final String PERSISTED = "PlayerPersisted";
	private static final Map<UUID, CompoundTag> STORE = new ConcurrentHashMap<>();

	private PlayerPersistentData() {
	}

	public static CompoundTag get(UUID uuid) {
		if (uuid == null) return new CompoundTag();
		CompoundTag tag = STORE.get(uuid);
		return tag == null ? new CompoundTag() : tag.copy();
	}

	public static void set(UUID uuid, CompoundTag tag) {
		if (uuid == null) return;
		if (tag == null || tag.isEmpty()) STORE.remove(uuid);
		else STORE.put(uuid, tag.copy());
	}

	public static void clear() {
		STORE.clear();
	}

	public static void forget(UUID uuid) {
		if (uuid != null) STORE.remove(uuid);
	}

	public static void save(ServerPlayer player, ValueOutput out) {
		CompoundTag tag = STORE.get(player.getUUID());
		if (tag != null && !tag.isEmpty()) out.store(KEY, CompoundTag.CODEC, tag.copy());
	}

	public static void load(ServerPlayer player, ValueInput in) {
		CompoundTag tag = in.read(KEY, CompoundTag.CODEC).map(CompoundTag::copy).orElseGet(CompoundTag::new);
		// A world copied from the Horizon (NeoForge) version keeps its wins in NeoForgeData; carry
		// that PlayerPersisted compound over so a copied world shows the same defeated bosses.
		in.read(LEGACY_KEY, CompoundTag.CODEC).ifPresent(legacy -> mergeLegacy(tag, legacy));
		if (!tag.isEmpty()) STORE.put(player.getUUID(), tag.copy());
	}

	private static void mergeLegacy(CompoundTag tag, CompoundTag legacy) {
		CompoundTag from = legacy.getCompound(PERSISTED).orElse(null);
		if (from == null) return;
		CompoundTag to = tag.getCompound(PERSISTED).orElseGet(CompoundTag::new);
		for (String key : from.keySet()) {
			boolean won = from.getByte(key).map(b -> b == 1).orElse(false);
			if (won && to.getByte(key).isEmpty()) to.putByte(key, (byte) 1);
		}
		tag.put(PERSISTED, to);
	}
}
