package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.api.BossRegistry;
import com.goodday360.justanotherbosses.core.BossHooks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;

/** Registers all pure-Java bespoke boss brains. Invoked reflectively by the engine. */
public final class BossesBespoke {
	private static boolean registered;

	private BossesBespoke() {
	}

	public static void register() {
		if (registered) return;
		registered = true;
		BossRegistry.register("minecraft:wither", e -> true, WitherBoss::new);
		BossRegistry.register("minecraft:ender_dragon", e -> true, EnderDragonBoss::new);
		BossRegistry.register("minecraft:warden", e -> !e.entityTags().contains(BespokeUtil.HELPER_TAG), WardenBoss::new);
		BossRegistry.register("minecraft:zombie", e -> marked(e, BespokeRites.HOLLOW_TAG), ZombieBoss::new);
		BossRegistry.register("minecraft:skeleton", e -> marked(e, BespokeRites.BONEWRIGHT_TAG), SkeletonBoss::new);
		BossRegistry.register("minecraft:villager", e -> marked(e, BespokeRites.GREEDY_TAG), ZombieVillagerBoss::new);
		BossRegistry.register("minecraft:evoker", e -> marked(e, "just_another_bosses.rite_unspoken"), EvokerBoss::new);
		BossRegistry.register("minecraft:elder_guardian", e -> marked(e, "just_another_bosses.tyrant_of_the_deep"), ElderGuardianBoss::new);
		BossRegistry.register("minecraft:pillager", e -> marked(e, BespokeRites.PILLAGER_TAG), PillagerBoss::new);
		BossRegistry.register("minecraft:ravager", e -> marked(e, BespokeRites.RAVAGER_TAG), RavagerBoss::new);
		// Wire the core's optional hooks so altar rites and server cleanup work automatically.
		try {
			BossHooks.onItemJoin((level, item) -> BespokeRites.onItem(level, item));
			BossHooks.onPlace((level, placer, pos, state, against) -> BespokeRites.placeKeystone(level, pos));
			BossHooks.onServerTick(BossesBespoke::onServerTick);
			BossHooks.onServerStopping(BossesBespoke::onServerStopping);
		} catch (Throwable ignored) {
		}
	}

	private static boolean marked(net.minecraft.world.entity.Entity e, String marker) {
		for (String tag : e.entityTags()) {
			if (tag.equals(marker) || tag.startsWith("just_another_bosses.phase_")) return true;
		}
		return false;
	}

	private static void onServerTick(MinecraftServer server) {
		for (ServerLevel level : server.getAllLevels()) BespokeRites.tick(level);
	}

	private static void onServerStopping(MinecraftServer server) {
		for (ServerLevel level : server.getAllLevels()) BespokeRites.cleanupAll(level);
		BespokeRites.cleanupAll(null);
	}

	/** Optional engine hook: call each server tick so altar offerings and rites are detected. */
	public static void tickRites(ServerLevel level) {
		BespokeRites.tick(level);
	}

	/** Optional engine hook: call on server stop / world unload. */
	public static void cleanup(ServerLevel level) {
		BespokeRites.cleanupAll(level);
	}
}
