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

	/**
	 * Called after {@code Phases.onDeath} when the boss's death is allowed through. A false-end
	 * brain (profile bosses) schedules its next phase here; everything else reacts to its final
	 * death or lets vanilla die and cleans up when the entity leaves.
	 */
	default void onDeath(BossContext cx, DamageSource source) {
	}

	/** Whether this death ends the fight (the last phase). */
	default boolean isFinalPhase(BossContext cx) {
		return true;
	}

	/** Optional per-hit gate (e.g. the Hollow Lord turning projectiles below half health). */
	default boolean acceptsDamage(BossContext cx, DamageSource source) {
		return true;
	}

	/** Optional hook: this boss's blow killed a player. */
	default void onPlayerKilled(BossContext cx) {
	}

	/**
	 * Optional damage adjustment after health scaling (Rust's dragon guard): returning the
	 * adjusted amount. Runs before the hit is applied.
	 */
	default float adjustDamage(BossContext cx, DamageSource source, float damage) {
		return damage;
	}

	/** Optional hook: the boss just took health damage. */
	default void onDamagePost(BossContext cx, DamageSource source, float healthDamage) {
	}

	/** Optional hook: the boss just healed. */
	default void onHeal(BossContext cx, float amount) {
	}

	/** Reach used when granting the boss's advancement on its final death. */
	default double advancementReach(BossContext cx) {
		return 40.0;
	}
}
