package com.goodday360.justanotherbosses;

import com.goodday360.justanotherbosses.core.BossEngine;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Compatibility facade kept for mixins and external callers. All calls go straight to the
 * pure-Java {@link BossEngine}; there is no native bridge or wire protocol.
 */
public final class HorizonHost {
	private HorizonHost() {
	}

	public static void setPendingEntity(Entity entity) {
		BossEngine.setPendingEntity(entity);
	}

	public static void clearPendingEntity() {
		BossEngine.clearPendingEntity();
	}

	public static void markNaturalSpawn(Entity entity) {
		BossEngine.markNaturalSpawn(entity);
	}

	public static boolean onEntityJoin(ServerLevel level, Entity entity, boolean loadedFromDisk) {
		return BossEngine.onEntityJoin(level, entity, loadedFromDisk);
	}

	public static void onMobSpawned(ServerLevel level, Entity entity) {
		BossEngine.onMobSpawned(level, entity);
	}

	public static void onEntityLeave(Entity entity, Entity.RemovalReason reason) {
		BossEngine.onEntityLeave(entity, reason);
	}

	public static void onPlayerLogin(ServerPlayer player) {
		BossEngine.onPlayerLogin(player);
	}

	public static boolean onLivingIncomingDamage(LivingEntity entity, DamageSource source, float amount) {
		return BossEngine.onLivingIncomingDamage(entity, source, amount);
	}

	public static float onLivingDamagePre(LivingEntity entity, DamageSource source, float amount) {
		return BossEngine.onLivingDamagePre(entity, source, amount);
	}

	public static void onLivingDamagePost(LivingEntity entity, DamageSource source) {
		BossEngine.onLivingDamagePost(entity, source);
	}

	public static void markDamageBefore(LivingEntity entity) {
		BossEngine.markDamageBefore(entity);
	}

	public static boolean onLivingDeath(LivingEntity entity, DamageSource source) {
		return BossEngine.onLivingDeath(entity, source);
	}

	public static boolean onLivingDrops(LivingEntity entity, DamageSource source) {
		return BossEngine.onLivingDrops(entity, source);
	}

	public static int onLivingExperienceDrop(LivingEntity entity, int original) {
		return BossEngine.onLivingExperienceDrop(entity, original);
	}

	public static boolean onLivingKnockback(LivingEntity entity, DamageSource source) {
		return BossEngine.onLivingKnockback(entity, source);
	}

	public static void onLivingHeal(LivingEntity entity, float amount) {
		BossEngine.onLivingHeal(entity, amount);
	}

	public static boolean onAttackEntity(Player player, Entity target) {
		return BossEngine.onAttackEntity(player, target);
	}

	public static boolean onEntityTravel(Entity entity, ServerLevel destination) {
		return BossEngine.onEntityTravel(entity, destination);
	}

	public static void onEntityPlace(ServerLevel level, Player placer, BlockPos pos, BlockState state, BlockState against) {
		BossEngine.onEntityPlace(level, placer, pos, state, against);
	}

	public static boolean onMenuClicked(ServerPlayer player, int containerId, int slot, int button, int mode) {
		return BossEngine.onMenuClicked(player, containerId, slot, button, mode);
	}

	public static void onMenuClosed(Player player, int containerId) {
		BossEngine.onMenuClosed(player, containerId);
	}

	public static void ensureServer(MinecraftServer server) {
		BossEngine.ensureServer(server);
	}

	public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
		BossEngine.registerCommands(dispatcher);
	}

	public static void prepareInitialDataPack() {
		BossEngine.prepareInitialDataPack();
	}

	public static void onServerTick() {
		BossEngine.onServerTick();
	}

	public static void onReload() {
		BossEngine.onReload();
	}

	public static void onServerStopping() {
		BossEngine.onServerStopping();
	}

	public static void onServerStopped() {
		BossEngine.onServerStopped();
	}

	public static void savePlayerPersisted(ServerPlayer player, ValueOutput out) {
		BossEngine.savePlayerPersisted(player, out);
	}

	public static void loadPlayerPersisted(ServerPlayer player, ValueInput in) {
		BossEngine.loadPlayerPersisted(player, in);
	}
}
