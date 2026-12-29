package com.goodday360.justanotherbosses.bosses.bespoke;

import java.nio.file.Path;

/** Public bridge so the core engine can point BespokeConfig at the server's config roots. */
public final class BespokePaths {
	private BespokePaths() {
	}

	public static void set(Path configRoot, Path worldServerConfigRoot) {
		BespokeConfig.setRoots(configRoot, worldServerConfigRoot);
	}

	public static void clear() {
		BespokeConfig.clearRoots();
	}
}
