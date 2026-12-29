package com.goodday360.justanotherbosses.bosses.profiles.kits;

/** One profile kit attack, ticked once per server tick until it returns true. */
public interface KitAttack {
	/** One tick; return true when the attack is done. */
	boolean tick(KitHost h);

	/** True while this attack makes the boss untouchable (in addition to kit shields). */
	default boolean shields() {
		return false;
	}

	/** The attack ends or the boss leaves: remove anything it spawned. */
	default void cleanUp(KitHost h) {
	}
}
