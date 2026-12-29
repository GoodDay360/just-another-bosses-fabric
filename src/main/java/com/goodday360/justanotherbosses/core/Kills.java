package com.goodday360.justanotherbosses.core;

import java.util.HashMap;
import java.util.Map;

/** Players a boss's blow killed since its last tick, ported from {@code common/kills.rs}. */
public final class Kills {
	private static final Map<Integer, Integer> KILLS = new HashMap<>();

	private Kills() {
	}

	public static synchronized void note(int bossId) {
		KILLS.merge(bossId, 1, Integer::sum);
	}

	public static synchronized int take(int bossId) {
		Integer v = KILLS.remove(bossId);
		return v == null ? 0 : v;
	}

	public static synchronized void forget(int bossId) {
		KILLS.remove(bossId);
	}

	public static synchronized void clear() {
		KILLS.clear();
	}
}
