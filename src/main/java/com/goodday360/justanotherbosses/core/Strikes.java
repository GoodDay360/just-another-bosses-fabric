package com.goodday360.justanotherbosses.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Helpers a player can strike (puzzle targets), ported from {@code common/strikes.rs}. The
 * attack hook notes a blow on a watched entity and cancels it; the boss reads it from its tick.
 */
public final class Strikes {
	private static final List<Entry> WATCHED = new ArrayList<>();

	private static final class Entry {
		final int id;
		boolean struck;

		Entry(int id) {
			this.id = id;
		}
	}

	private Strikes() {
	}

	public static synchronized void watch(int entityId) {
		for (Entry e : WATCHED) {
			if (e.id == entityId) return;
		}
		WATCHED.add(new Entry(entityId));
	}

	public static synchronized void forget(int entityId) {
		WATCHED.removeIf(e -> e.id == entityId);
	}

	/** A player struck {@code id}: true when it is watched (the blow is taken). */
	public static synchronized boolean onAttack(int entityId) {
		for (Entry e : WATCHED) {
			if (e.id == entityId) {
				e.struck = true;
				return true;
			}
		}
		return false;
	}

	public static synchronized boolean take(int entityId) {
		for (Entry e : WATCHED) {
			if (e.id == entityId) {
				boolean was = e.struck;
				e.struck = false;
				return was;
			}
		}
		return false;
	}

	public static synchronized void clear() {
		WATCHED.clear();
	}
}
