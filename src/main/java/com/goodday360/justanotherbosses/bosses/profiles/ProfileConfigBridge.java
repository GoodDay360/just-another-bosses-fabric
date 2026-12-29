package com.goodday360.justanotherbosses.bosses.profiles;

/** Public bridge so the core engine can drop per-path config caches on reload/server stop. */
public final class ProfileConfigBridge {
	private ProfileConfigBridge() {
	}

	public static void invalidate() {
		ProfileConfig.invalidate();
	}
}
