package com.goodday360.justanotherbosses.bosses.profiles.kits;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** A boss-specific rite cinematic (rust RiteShow), ticked at the altar before the summon. */
public interface KitRite {
	int length();

	void tick(ServerLevel level, String dimension, Vec3 at, int t);

	default void finale(ServerLevel level, String dimension, Vec3 at) {
	}

	default void cleanUp(ServerLevel level) {
	}
}
