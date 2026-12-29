package com.goodday360.justanotherbosses.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;

/**
 * Keeps a boss fighting whatever the simulation distance, ported from {@code common/vigil.rs}:
 * holds a transient entity-ticking ticket on the boss's chunk (the ticket's 3x3 footprint loads
 * its neighbours) while a player is within bow reach, leashes a target beyond 256 blocks and
 * releases everything on leave/stop. Tickets are runtime-only; nothing is saved.
 */
public final class Vigil {
	private static final double TICKET_RADIUS = 128.0;
	private static final double LEASH = 256.0;
	private static final int CHECK_EVERY = 5;
	private static final TicketType VIGIL_TICKET = new TicketType(TicketType.NO_TIMEOUT,
		TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_CAN_EXPIRE_IF_UNLOADED);

	private static final Map<Integer, State> STATES = new HashMap<>();
	private static final Map<String, Integer> TICKET_REFS = new HashMap<>();

	private static final class State {
		boolean hasTicket;
		boolean activated;
		String dimension;
		long chunk;
		int checkIn;
	}

	private Vigil() {
	}

	private static long chunkKey(int x, int z) {
		return ((long) x << 32) ^ (z & 0xffffffffL);
	}

	/** Called each tick while the boss is loaded. */
	public static void hold(ServerLevel level, Entity entity) {
		if (level == null || entity == null) return;
		State st = STATES.computeIfAbsent(entity.getId(), k -> new State());
		if (!st.activated) {
			st.activated = true;
			if (entity instanceof Mob m) m.setPersistenceRequired();
		}
		st.checkIn--;
		if (st.checkIn > 0) return;
		st.checkIn = CHECK_EVERY - 1;
		Vec3Pos pos = new Vec3Pos(entity.getX(), entity.getY(), entity.getZ());
		if (entity instanceof Mob mob && mob.getTarget() != null
				&& mob.getTarget().distanceToSqr(pos.x, pos.y, pos.z) > LEASH * LEASH) {
			mob.setTarget(null);
		}
		boolean near = false;
		for (var player : level.players()) {
			if (player.distanceToSqr(pos.x, pos.y, pos.z) <= TICKET_RADIUS * TICKET_RADIUS) {
				near = true;
				break;
			}
		}
		if (!near) {
			release(entity.getId(), level);
			return;
		}
		ChunkPos chunk = entity.chunkPosition();
		long key = chunkKey(chunk.x(), chunk.z());
		if (st.hasTicket && st.chunk == key && level.dimension().identifier().toString().equals(st.dimension)) {
			return;
		}
		release(entity.getId(), level);
		// A chunk the player's simulation distance already ticks needs no ticket from us.
		if (level.isPositionEntityTicking(BlockPos.containing(entity.position()))) return;
		ServerChunkCache cache = level.getChunkSource();
		String dim = level.dimension().identifier().toString();
		String refKey = dim + "|" + key;
		TICKET_REFS.merge(refKey, 1, Integer::sum);
		cache.addTicketWithRadius(VIGIL_TICKET, new ChunkPos(chunk.x(), chunk.z()), 1);
		st.hasTicket = true;
		st.dimension = dim;
		st.chunk = key;
	}

	public static void release(int entityId, ServerLevel level) {
		State st = STATES.get(entityId);
		if (st == null || !st.hasTicket) return;
		st.hasTicket = false;
		String refKey = st.dimension + "|" + st.chunk;
		Integer cur = TICKET_REFS.get(refKey);
		boolean last = cur == null || cur <= 1;
		if (last) TICKET_REFS.remove(refKey);
		else TICKET_REFS.put(refKey, cur - 1);
		if (last && level != null && level.dimension().identifier().toString().equals(st.dimension)) {
			int x = (int) (st.chunk >> 32);
			int z = (int) st.chunk;
			level.getChunkSource().removeTicketWithRadius(VIGIL_TICKET, new ChunkPos(x, z), 1);
		}
	}

	public static void forget(int entityId) {
		State st = STATES.remove(entityId);
		if (st != null && st.hasTicket) {
			// Without a level reference we can only drop our refcount; server stop clears all.
			String refKey = st.dimension + "|" + st.chunk;
			Integer cur = TICKET_REFS.get(refKey);
			if (cur != null && cur > 1) TICKET_REFS.put(refKey, cur - 1);
			else TICKET_REFS.remove(refKey);
		}
	}

	public static void clear(MinecraftServer server) {
		if (server != null) {
			java.util.Set<String> removed = new java.util.HashSet<>();
			for (State st : new ArrayList<>(STATES.values())) {
				if (!st.hasTicket) continue;
				String refKey = st.dimension + "|" + st.chunk;
				if (!removed.add(refKey)) continue;
				ServerLevel level = BossUtil.levelByDimension(server, st.dimension);
				if (level == null) continue;
				int x = (int) (st.chunk >> 32);
				int z = (int) st.chunk;
				try {
					level.getChunkSource().removeTicketWithRadius(VIGIL_TICKET, new ChunkPos(x, z), 1);
				} catch (Throwable ignored) {
				}
			}
		}
		STATES.clear();
		TICKET_REFS.clear();
	}

	private record Vec3Pos(double x, double y, double z) {
	}
}
