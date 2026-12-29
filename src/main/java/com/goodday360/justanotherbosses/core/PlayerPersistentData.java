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
		in.read(KEY, CompoundTag.CODEC).ifPresent(tag -> STORE.put(player.getUUID(), tag.copy()));
	}
}
