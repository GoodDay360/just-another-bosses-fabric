package com.goodday360.justanotherbosses.bosses.profiles;

import java.util.Map;

/**
 * A rite altar: rows north-first, up to 5x5, {@code @} the middle, {@code .} any block.
 * Wakes from an offering dropped in the middle or a keystone placed there last.
 */
public record AltarSpec(String[] rows, Map<Character, String> key, String triggerItem, int triggerCount,
		String keystone) {
	public boolean offering() {
		return triggerItem != null;
	}

	public static AltarSpec offering(String triggerItem, int count, Map<Character, String> key, String... rows) {
		return new AltarSpec(rows, key, triggerItem, count, null);
	}

	public static AltarSpec keystone(String block, Map<Character, String> key, String... rows) {
		return new AltarSpec(rows, key, null, 0, block);
	}
}
