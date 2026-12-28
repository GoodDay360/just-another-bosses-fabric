package com.goodday360.justanotherbosses.core;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Optional global hook listeners for boss packages (rites watching dropped offerings, world
 * spawn promotion, custom attack/puzzle handling). The engine dispatches to these in addition
 * to its own tracking.
 */
public final class BossHooks {
	@FunctionalInterface
	public interface JoinHook {
		/** Return false to cancel the entity joining the level. */
		boolean onEntityJoin(ServerLevel level, Entity entity, boolean loadedFromDisk);
	}

	@FunctionalInterface
	public interface MobSpawnedHook {
		void onMobSpawned(ServerLevel level, Mob mob, boolean natural);
	}

	@FunctionalInterface
	public interface ItemHook {
		void onItemJoin(ServerLevel level, ItemEntity item);
	}

	@FunctionalInterface
	public interface AttackHook {
		/** Return false to cancel the player's attack. */
		boolean onAttack(Player player, Entity target);
	}

	@FunctionalInterface
	public interface PlaceHook {
		void onPlace(ServerLevel level, Player placer, BlockPos pos, BlockState state, BlockState against);
	}

	@FunctionalInterface
	public interface TickHook {
		void onServerTick(MinecraftServer server);
	}

	@FunctionalInterface
	public interface StopHook {
		void onServerStopping(MinecraftServer server);
	}

	private static final List<JoinHook> JOIN = new CopyOnWriteArrayList<>();
	private static final List<MobSpawnedHook> SPAWNED = new CopyOnWriteArrayList<>();
	private static final List<ItemHook> ITEMS = new CopyOnWriteArrayList<>();
	private static final List<AttackHook> ATTACKS = new CopyOnWriteArrayList<>();
	private static final List<PlaceHook> PLACES = new CopyOnWriteArrayList<>();
	private static final List<TickHook> TICKS = new CopyOnWriteArrayList<>();
	private static final List<StopHook> STOPS = new CopyOnWriteArrayList<>();

	private BossHooks() {
	}

	public static void onEntityJoin(JoinHook hook) {
		add(JOIN, hook, "entity join");
	}

	public static void onMobSpawned(MobSpawnedHook hook) {
		add(SPAWNED, hook, "mob spawned");
	}

	public static void onItemJoin(ItemHook hook) {
		add(ITEMS, hook, "item join");
	}

	public static void onAttack(AttackHook hook) {
		add(ATTACKS, hook, "attack");
	}

	public static void onPlace(PlaceHook hook) {
		add(PLACES, hook, "place");
	}

	public static void onServerTick(TickHook hook) {
		add(TICKS, hook, "server tick");
	}

	public static void onServerStopping(StopHook hook) {
		add(STOPS, hook, "server stopping");
	}

	private static <T> void add(List<T> list, T hook, String name) {
		if (hook == null) return;
		if (list.contains(hook)) {
			com.goodday360.justanotherbosses.JustAnotherBossesMod.LOGGER.warn(
				"Ignoring duplicate {} hook instance", name);
			return;
		}
		list.add(hook);
	}

	static boolean dispatchJoin(ServerLevel level, Entity entity, boolean loadedFromDisk) {
		for (JoinHook hook : JOIN) {
			try {
				if (!hook.onEntityJoin(level, entity, loadedFromDisk)) return false;
			} catch (Throwable t) {
				com.goodday360.justanotherbosses.JustAnotherBossesMod.LOGGER.error("Join hook failed", t);
			}
		}
		return true;
	}

	static void dispatchMobSpawned(ServerLevel level, Mob mob, boolean natural) {
		for (MobSpawnedHook hook : SPAWNED) {
			try {
				hook.onMobSpawned(level, mob, natural);
			} catch (Throwable t) {
				com.goodday360.justanotherbosses.JustAnotherBossesMod.LOGGER.error("Mob spawned hook failed", t);
			}
		}
	}

	static void dispatchItemJoin(ServerLevel level, ItemEntity item) {
		for (ItemHook hook : ITEMS) {
			try {
				hook.onItemJoin(level, item);
			} catch (Throwable t) {
				com.goodday360.justanotherbosses.JustAnotherBossesMod.LOGGER.error("Item hook failed", t);
			}
		}
	}

	static boolean dispatchAttack(Player player, Entity target) {
		for (AttackHook hook : ATTACKS) {
			try {
				if (!hook.onAttack(player, target)) return false;
			} catch (Throwable t) {
				com.goodday360.justanotherbosses.JustAnotherBossesMod.LOGGER.error("Attack hook failed", t);
			}
		}
		return true;
	}

	static void dispatchPlace(ServerLevel level, Player placer, BlockPos pos, BlockState state, BlockState against) {
		for (PlaceHook hook : PLACES) {
			try {
				hook.onPlace(level, placer, pos, state, against);
			} catch (Throwable t) {
				com.goodday360.justanotherbosses.JustAnotherBossesMod.LOGGER.error("Place hook failed", t);
			}
		}
	}

	static void dispatchTick(MinecraftServer server) {
		for (TickHook hook : TICKS) {
			try {
				hook.onServerTick(server);
			} catch (Throwable t) {
				com.goodday360.justanotherbosses.JustAnotherBossesMod.LOGGER.error("Tick hook failed", t);
			}
		}
	}

	static void dispatchStopping(MinecraftServer server) {
		for (StopHook hook : STOPS) {
			try {
				hook.onServerStopping(server);
			} catch (Throwable t) {
				com.goodday360.justanotherbosses.JustAnotherBossesMod.LOGGER.error("Stop hook failed", t);
			}
		}
	}

	public static void clear() {
		JOIN.clear();
		SPAWNED.clear();
		ITEMS.clear();
		ATTACKS.clear();
		PLACES.clear();
		TICKS.clear();
		STOPS.clear();
	}
}
