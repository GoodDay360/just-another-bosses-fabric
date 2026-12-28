package com.goodday360.justanotherbosses.core;

/**
 * The gap between a boss's attacks: mostly a random wait between a least and a most (with a
 * middle-weighted distribution), and sometimes a quick chained follow-up, capped in a row.
 */
public final class Cadence {
	public static final String CONFIG = """
		# Seconds between signature attacks (after its recovery): any length in this range, most
		# often near the middle.
		min_cooldown_seconds = 1.5
		max_cooldown_seconds = 6
		# Chance (0 to 1) it follows an attack with another almost at once (this many seconds after
		# its recovery, at most), and how many of those it strings together before a full cooldown.
		chain_chance = 0.35
		chain_max_seconds = 1
		max_chain = 2
		""";

	private int chained;

	public static final class Settings {
		public final int minCooldown;
		public final int maxCooldown;
		public final double chainChance;
		public final int chainMax;
		public final int maxChain;

		public Settings(int minCooldown, int maxCooldown, double chainChance, int chainMax, int maxChain) {
			this.minCooldown = minCooldown;
			this.maxCooldown = maxCooldown;
			this.chainChance = chainChance;
			this.chainMax = chainMax;
			this.maxChain = maxChain;
		}

		public static Settings load(BossConfig values) {
			return new Settings(
				ticks(values, "min_cooldown_seconds", 1.5),
				ticks(values, "max_cooldown_seconds", 6.0),
				values.ranged("boss.chain_chance", 0.35, 0.0, 1.0),
				ticks(values, "chain_max_seconds", 1.0),
				(int) values.ranged("boss.max_chain", 2.0, 0.0, 10.0));
		}

		private static int ticks(BossConfig values, String key, double fallback) {
			return (int) Math.round(values.ranged("boss." + key, fallback, 0.0, 600.0) * 20.0);
		}
	}

	/** Ticks to the next attack. {@code rate} speeds up full waits; chains stay quick. */
	public int next(Rng rng, Settings settings, double rate) {
		if (chained < settings.maxChain && rng.unit() < settings.chainChance) {
			chained++;
			return (int) Math.round(rng.unit() * settings.chainMax) + 5;
		}
		chained = 0;
		double lo = Math.min(settings.minCooldown, settings.maxCooldown);
		double hi = Math.max(settings.minCooldown, settings.maxCooldown);
		double p = (rng.unit() + rng.unit()) / 2.0;
		int wait = (int) Math.round((lo + (hi - lo) * p) / Math.max(0.01, rate));
		return Math.max(20, wait);
	}

	public void reset() {
		chained = 0;
	}
}
