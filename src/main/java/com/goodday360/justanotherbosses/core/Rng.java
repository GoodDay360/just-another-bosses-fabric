package com.goodday360.justanotherbosses.core;

import java.util.List;

/** SplitMix64-seeded xorshift random source, matching the Rust mod's deterministic RNG. */
public final class Rng {
	private long state;

	public Rng(long seed) {
		long z = seed + 0x9E3779B97F4A7C15L;
		z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
		this.state = (z ^ (z >>> 31)) | 1L;
	}

	public long nextU64() {
		long x = state;
		x ^= x << 13;
		x ^= x >>> 7;
		x ^= x << 17;
		state = x;
		return x;
	}

	/** A float in [0, 1). */
	public double unit() {
		return (nextU64() >>> 11) * 0x1.0p-53;
	}

	/** A float in [lo, hi). */
	public double range(double lo, double hi) {
		return lo + (hi - lo) * unit();
	}

	public boolean chance(double probability) {
		return unit() < probability;
	}

	/** Integer in [lo, hi] inclusive. */
	public int intRange(int lo, int hi) {
		if (hi <= lo) return lo;
		return lo + (int) Math.floor(unit() * (hi - lo + 1));
	}

	public <T> T pick(List<T> items) {
		if (items == null || items.isEmpty()) return null;
		return items.get(intRange(0, items.size() - 1));
	}
}
