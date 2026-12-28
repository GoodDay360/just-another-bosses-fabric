package com.goodday360.justanotherbosses.api;

import net.minecraft.world.damagesource.DamageSource;

/** Pure-Java replacement for the Rust {@code common::boss::Boss} trait. */
public interface BossBrain {
	/** One server tick of this boss. */
	void tick(BossContext cx);

	/** Remove helpers, release bars/tickets and undo saved entity changes. */
	default void cleanUp(BossContext cx) {
	}

	/** True while the boss cannot be hurt (shield phase). */
	default boolean shields(BossContext cx) {
		return false;
	}

	/** Optional hook: true holds the boss's death back (e.g. a dragon phase transition). */
	default boolean holdsDeath(BossContext cx, DamageSource source) {
		return false;
	}

	/** Optional hook: the boss just took health damage. */
	default void onDamagePost(BossContext cx, DamageSource source, float healthDamage) {
	}

	/** Optional hook: the boss just healed. */
	default void onHeal(BossContext cx, float amount) {
	}
}
