package com.goodday360.justanotherbosses.core;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The End's seal: unworthy players are turned back from the End with a line in chat. */
public final class Gate {
	public static final String ENTRY_NOTICE = "The End will not open for you. The Corrupted must fall first.";
	private static final int NOTICE_EVERY = 200;
	private static final Map<Integer, Integer> QUEUED = new ConcurrentHashMap<>();
	private static final Map<Integer, Integer> NOTICED = new HashMap<>();

	private Gate() {
	}

	public static boolean playerWorthy(ServerPlayer player) {
		if (player == null) return true;
		CompoundTag data = PlayerPersistentData.get(player.getUUID());
		for (String key : Advancements.gateKeys()) {
			if ("ender_dragon".equals(key)) continue;
			if (!Advancements.recorded(data, key)) return false;
		}
		return true;
	}

	public static void refuseEntry(int playerEntityId) {
		QUEUED.put(playerEntityId, 1);
	}

	public static boolean checkTravel(ServerPlayer player, String destinationDimension) {
		if (player == null || !"minecraft:the_end".equals(destinationDimension)) return true;
		if (playerWorthy(player)) return true;
		refuseEntry(player.getId());
		return false;
	}

	public static void tick(net.minecraft.server.MinecraftServer server) {
		if (server == null || QUEUED.isEmpty() && NOTICED.isEmpty()) return;
		NOTICED.entrySet().removeIf(e -> {
			int left = e.getValue() - 1;
			e.setValue(left);
			return left <= 0;
		});
		for (Integer id : List.copyOf(QUEUED.keySet())) {
			QUEUED.remove(id);
			if (NOTICED.containsKey(id)) continue;
			NOTICED.put(id, NOTICE_EVERY);
			Entity entity = BossUtil.findEntity(server, id);
			if (entity instanceof ServerPlayer player) {
				var style = BossUtil.styleFor("dark_purple").withItalic(true);
				player.sendSystemMessage(Component.literal(ENTRY_NOTICE).setStyle(style));
				Vec3 at = player.position();
				BossUtil.sound(player.level() instanceof net.minecraft.server.level.ServerLevel l ? l : server.overworld(),
					"minecraft:block.respawn_anchor.deplete", at, 1.0f, 0.6f);
			}
		}
	}

	public static void forgetPlayer(int playerEntityId) {
		QUEUED.remove(playerEntityId);
		NOTICED.remove(playerEntityId);
	}

	public static void clear() {
		QUEUED.clear();
		NOTICED.clear();
	}
}
