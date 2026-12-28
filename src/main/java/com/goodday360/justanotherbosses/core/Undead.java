package com.goodday360.justanotherbosses.core;

import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Undead bosses never burn in the sun: a non-damageable head item keeps the daylight off. */
public final class Undead {
	public static final Set<String> UNDEAD_KINDS = Set.of(
		"minecraft:zombie", "minecraft:zombie_villager", "minecraft:husk", "minecraft:drowned",
		"minecraft:skeleton", "minecraft:stray", "minecraft:bogged", "minecraft:wither_skeleton",
		"minecraft:phantom", "minecraft:zombified_piglin", "minecraft:zoglin", "minecraft:wither");

	private Undead() {
	}

	public static boolean isUndead(String kind) {
		return UNDEAD_KINDS.contains(kind);
	}

	public static boolean entityIsUndead(net.minecraft.world.entity.Entity entity) {
		return isUndead(BossUtil.kind(entity));
	}

	public static String headItem(String kind) {
		return switch (kind) {
			case "minecraft:zombie" -> "minecraft:zombie_head";
			case "minecraft:zombie_villager", "minecraft:husk", "minecraft:drowned",
				"minecraft:skeleton", "minecraft:stray", "minecraft:bogged",
				"minecraft:wither_skeleton", "minecraft:phantom", "minecraft:zombified_piglin",
				"minecraft:zoglin" -> "minecraft:carved_pumpkin";
			default -> null;
		};
	}

	public static boolean ward(net.minecraft.world.entity.Entity entity) {
		if (!(entity instanceof LivingEntity living)) return false;
		String itemId = headItem(BossUtil.kind(entity));
		if (itemId == null) return false;
		ItemStack current = living.getItemBySlot(EquipmentSlot.HEAD);
		if (!current.isEmpty()) return false;
		Identifier id = BossUtil.id(itemId);
		if (id == null) return false;
		Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
		if (item == null) return false;
		living.setItemSlot(EquipmentSlot.HEAD, new ItemStack(item));
		return true;
	}
}
