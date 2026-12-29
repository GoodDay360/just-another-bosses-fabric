package com.goodday360.justanotherbosses.bosses.profiles;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.Entity;

/** Tracks helpers spawned by profile bosses so cleanUp never leaves one behind. */
final class MoveRunnerState {
	private static final Map<UUID, List<Tracked>> HELPERS = new ConcurrentHashMap<>();
	private static final int MAX_AGE = 400;

	private MoveRunnerState() {
	}

	private record Tracked(Entity entity, long born) {
	}

	static void trackHelper(int bossId, Entity helper) {
		UUID key = bossKey(bossId);
		HELPERS.computeIfAbsent(key, k -> new ArrayList<>()).add(new Tracked(helper, System.currentTimeMillis()));
	}

	private static UUID bossKey(int id) {
		return new UUID(0x4a4142L, id);
	}

	static void tick(int bossId) {
		List<Tracked> list = HELPERS.get(bossKey(bossId));
		if (list == null) return;
		long now = System.currentTimeMillis();
		list.removeIf(t -> {
			if (t.entity().isRemoved() || now - t.born() > MAX_AGE) {
				if (!t.entity().isRemoved()) t.entity().discard();
				return true;
			}
			return false;
		});
	}

	static void cleanup(int bossId) {
		List<Tracked> list = HELPERS.remove(bossKey(bossId));
		if (list == null) return;
		for (Tracked t : list) {
			if (!t.entity().isRemoved()) t.entity().discard();
		}
	}

	static void clearAll() {
		for (UUID key : new ArrayList<>(HELPERS.keySet())) {
			List<Tracked> list = HELPERS.remove(key);
			if (list == null) continue;
			for (Tracked t : list) {
				if (!t.entity().isRemoved()) t.entity().discard();
			}
		}
	}
}
