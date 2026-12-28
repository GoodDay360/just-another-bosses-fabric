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
		BossRegistry.register("minecraft:zombie", e -> e.entityTags().contains(BespokeRites.HOLLOW_TAG), ZombieBoss::new);
		BossRegistry.register("minecraft:skeleton", e -> e.entityTags().contains(BespokeRites.BONEWRIGHT_TAG), SkeletonBoss::new);
		BossRegistry.register("minecraft:villager", e -> e.entityTags().contains(BespokeRites.GREEDY_TAG), ZombieVillagerBoss::new);
		BossRegistry.register("minecraft:zombie_villager", e -> e.entityTags().contains(BespokeRites.GREEDY_TAG), ZombieVillagerBoss::new);
		BossRegistry.register("minecraft:evoker", e -> e.entityTags().contains("just_another_bosses.evoker"), EvokerBoss::new);
		BossRegistry.register("minecraft:elder_guardian", e -> true, ElderGuardianBoss::new);
		BossRegistry.register("minecraft:pillager", e -> e.entityTags().contains(BespokeRites.PILLAGER_TAG), PillagerBoss::new);
		BossRegistry.register("minecraft:ravager", e -> e.entityTags().contains(BespokeRites.RAVAGER_TAG), RavagerBoss::new);
		// Wire the core's optional hooks so altar rites and server cleanup work automatically.
		try {
			BossHooks.onItemJoin((level, item) -> BespokeRites.onItem(level, item));
			BossHooks.onPlace((level, placer, pos, state, against) -> BespokeRites.placeKeystone(level, pos));
			BossHooks.onServerTick(BossesBespoke::onServerTick);
			BossHooks.onServerStopping(BossesBespoke::onServerStopping);
			BossHooks.onMobSpawned((level, mob, natural) -> {
				if (natural && mob.getType() == EntityTypes.EVOKER && !mob.entityTags().contains("just_another_bosses.evoker")) {
					java.util.Random rng = new java.util.Random(mob.getUUID().getMostSignificantBits() ^ mob.getUUID().getLeastSignificantBits());
					if (rng.nextDouble() < 0.40) {
						mob.addTag("just_another_bosses.evoker");
						if (mob instanceof Mob m) m.setPersistenceRequired();
					}
				}
			});
		} catch (Throwable ignored) {
		}
	}

	private static void onServerTick(MinecraftServer server) {
		for (ServerLevel level : server.getAllLevels()) BespokeRites.tick(level);
	}

	private static void onServerStopping(MinecraftServer server) {
		for (ServerLevel level : server.getAllLevels()) BespokeRites.cleanupAll(level);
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
