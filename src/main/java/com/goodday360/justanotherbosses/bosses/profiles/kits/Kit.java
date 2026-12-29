package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.core.Phases;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;

/** A profile boss's own kit: moves, presence, turn, death and clean-up. */
public interface Kit {
	default void init(KitHost h) {
	}

	/** Called once when the boss loads (before enter) to equip gear. */
	default void dress(KitHost h) {
	}

	/** Called when a phase starts or the boss is first summoned. */
	default void enter(KitHost h, int phase) {
	}

	/** True when a freshly risen later phase also plays the kit's `enter` (mob-brain presences). */
	default boolean enterOnRise() {
		return !variantBrain() && !neutralBrain();
	}

	/** Per-tick presence and state flavour. */
	default void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
	}

	/** Choose and start the next attack, or null to hold back. */
	KitAttack pick(KitHost h, int phase, boolean low, float frac);

	/** Cadence rate override (<0 uses the generic profile rate). */
	default double rate(int phase, float frac) {
		return -1.0;
	}

	/** Recovery ticks override (<0 uses the generic recovery). */
	default int recoveryTicks(KitHost h, int phase) {
		return -1;
	}

	/** True for the variant brain (stray/vex): no below-half turn, phase 2 uses the full kit. */
	default boolean variantBrain() {
		return false;
	}

	/** True for the neutral brain (drowned, iron_golem, ...): no half turn; phase 2 is enraged. */
	default boolean neutralBrain() {
		return false;
	}

	/** True when the kit handles its own below-half enrage turn (mob-brain presences). */
	default boolean handlesEnrage() {
		return false;
	}

	default int enrageTicks(KitHost h) {
		return 30;
	}

	default void enrageStart(KitHost h) {
	}

	default void enrageTick(KitHost h, int t, int total) {
	}

	/** Called when the boss's death is processed. {@code last}: final death. */
	default void death(KitHost h, boolean last) {
	}

	/** Remove everything the kit spawned. */
	default void clean(KitHost h) {
	}

	/** Extra shield gate (e.g. Vex untouchable outside swing windows, Guardian sealed shell). */
	default boolean shields(KitHost h) {
		return false;
	}

	/** Damage gate hook before a hit is applied. */
	default boolean acceptsDamage(KitHost h, DamageSource source) {
		return true;
	}

	default void onDamagePost(KitHost h, DamageSource source, float healthDamage) {
	}

	/** True while the kit locks the boss's facing (Shield Wall). */
	default boolean holdsFacing(KitHost h) {
		return false;
	}

	/** Called when the boss takes damage, before the health hook (for debt tracking). */
	default void onAttacked(KitHost h, DamageSource source) {
	}

	/** A boss-specific phase-rise prelude, or null for the shared one. */
	default Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return null;
	}

	/** A boss-specific rite show at the altar, or null for the shared rite. */
	default KitRite riteShow(ServerLevel level, Vec3 at) {
		return null;
	}
}
