package com.goodday360.justanotherbosses.core;

import com.goodday360.justanotherbosses.api.BossContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Transient armor a boss puts on below a share of health, ported from {@code common/armor.rs}
 * (attribute modifiers, never saved; removed in clean-up).
 */
public final class WornArmor {
	private static final Identifier ARMOR_ID =
		Identifier.fromNamespaceAndPath(ConfigManager.MOD_ID, "worn_armor");
	private static final Identifier TOUGHNESS_ID =
		Identifier.fromNamespaceAndPath(ConfigManager.MOD_ID, "worn_armor_toughness");

	private boolean worn;
	private int refreshIn;

	public static final class Settings {
		public final double belowHealth;
		public final double armor;
		public final double toughness;

		public Settings(double belowHealth, double armor, double toughness) {
			this.belowHealth = belowHealth;
			this.armor = armor;
			this.toughness = toughness;
		}

		public static Settings load(BossConfig values) {
			return new Settings(
				values.ranged("boss.armor_below_health", 0.5, 0.0, 1.0),
				values.ranged("boss.armor", 12.0, 0.0, 30.0),
				values.ranged("boss.armor_toughness", 6.0, 0.0, 20.0));
		}
	}

	public boolean worn() {
		return worn;
	}

	public void tick(BossContext cx, Settings settings) {
		LivingEntity entity = cx.entity();
		double frac = entity.getMaxHealth() <= 0.0f ? 0.0
			: entity.getHealth() / (double) entity.getMaxHealth();
		boolean wear = settings.belowHealth > 0.0 && frac <= settings.belowHealth;
		refreshIn--;
		if (wear == worn && refreshIn > 0) return;
		refreshIn = 20;
		if (wear) {
			set(entity, Attributes.ARMOR, ARMOR_ID, settings.armor);
			set(entity, Attributes.ARMOR_TOUGHNESS, TOUGHNESS_ID, settings.toughness);
		} else {
			remove(entity);
		}
		if (wear != worn) {
			worn = wear;
			show(cx, wear);
		}
	}

	public void clear(LivingEntity entity) {
		worn = false;
		refreshIn = 0;
		if (entity != null) remove(entity);
	}

	private static void set(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr,
			Identifier id, double amount) {
		AttributeInstance inst = entity.getAttribute(attr);
		if (inst == null) return;
		if (amount <= 0.0) {
			inst.removeModifier(id);
			return;
		}
		inst.addOrUpdateTransientModifier(new AttributeModifier(id, amount,
			AttributeModifier.Operation.ADD_VALUE));
	}

	private static void remove(LivingEntity entity) {
		AttributeInstance armor = entity.getAttribute(Attributes.ARMOR);
		if (armor != null) armor.removeModifier(ARMOR_ID);
		AttributeInstance tough = entity.getAttribute(Attributes.ARMOR_TOUGHNESS);
		if (tough != null) tough.removeModifier(TOUGHNESS_ID);
	}

	private static void show(BossContext cx, boolean on) {
		var at = cx.position().add(0, 1.5, 0);
		if (on) {
			BossUtil.sound(cx.level(), "minecraft:item.armor.equip_netherite", at, 3.0f, 0.6f);
			BossUtil.sound(cx.level(), "minecraft:block.anvil.place", at, 1.5f, 0.5f);
			cx.level().sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 20, 0.8, 1.2, 0.8, 0.02);
			cx.level().sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 15, 0.8, 1.2, 0.8, 0.04);
		} else {
			BossUtil.sound(cx.level(), "minecraft:item.armor.equip_generic", at, 2.0f, 0.5f);
		}
	}
}
