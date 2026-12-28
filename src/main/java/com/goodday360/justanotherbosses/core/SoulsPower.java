package com.goodday360.justanotherbosses.core;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Permanent per-player damage (and armor toughness) bonus from defeated bosses. */
public final class SoulsPower {
	public static final double TOUGHNESS_CAP = 15.0;
	private static final Map<Integer, Float> POWER = new ConcurrentHashMap<>();
	private static final Identifier TOUGHNESS_ID =
		Identifier.fromNamespaceAndPath(ConfigManager.MOD_ID, "souls_toughness");

	private SoulsPower() {
	}

	public static float power(int entityId) {
		return POWER.getOrDefault(entityId, 0.0f);
	}

	public static void forget(int entityId) {
		POWER.remove(entityId);
	}

	public static void clear() {
		POWER.clear();
	}

	public static float powerOf(CompoundTag data) {
		float total = 0.0f;
		for (Advancements.BossAdvancement boss : Advancements.all()) {
			if (Advancements.recorded(data, boss.key)) total += (float) boss.tier.bonus;
		}
		return total;
	}

	public static double toughnessOf(CompoundTag data) {
		double total = 0.0;
		for (Advancements.BossAdvancement boss : Advancements.all()) {
			if (Advancements.recorded(data, boss.key)) total += boss.tier.toughness;
		}
		return Math.min(TOUGHNESS_CAP, total);
	}

	public static float refresh(ServerPlayer player) {
		if (player == null) return 0.0f;
		CompoundTag data = PlayerPersistentData.get(player.getUUID());
		float power = powerOf(data);
		POWER.put(player.getId(), power);
		applyToughness(player, toughnessOf(data));
		return power;
	}

	public static void ensure(ServerPlayer player) {
		if (player != null && !POWER.containsKey(player.getId())) refresh(player);
	}

	public static void granted(List<ServerPlayer> players) {
		for (ServerPlayer player : players) refresh(player);
	}

	public static void announce(List<ServerPlayer> players, Advancements.BossAdvancement boss) {
		if (boss == null) return;
		String line = Advancements.bonusLine(boss.tier) + " from " + boss.title;
		for (ServerPlayer player : players) {
			BossUtil.tell(player, line, "light_purple");
		}
	}

	private static void applyToughness(ServerPlayer player, double toughness) {
		AttributeInstance instance = player.getAttribute(Attributes.ARMOR_TOUGHNESS);
		if (instance == null) return;
		try {
			AttributeModifier modifier = new AttributeModifier(TOUGHNESS_ID, toughness,
				AttributeModifier.Operation.ADD_VALUE);
			instance.addOrUpdateTransientModifier(modifier);
		} catch (Throwable ignored) {
		}
	}
}
