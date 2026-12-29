package com.goodday360.justanotherbosses.bosses.profiles.kits;

import java.util.function.Supplier;
import java.util.HashMap;
import java.util.Map;

/** Creates a dedicated kit for the profile bosses already ported 1:1. */
public final class KitRegistry {
	private static final Map<String, Supplier<Kit>> KITS = new HashMap<>();

	static {
		KITS.put("stray", StrayKit::new);
		KITS.put("parched", ParchedKit::new);
		KITS.put("vex", VexKit::new);
		KITS.put("guardian", GuardianKit::new);
		KITS.put("creaking", CreakingKit::new);
		KITS.put("drowned", DrownedKit::new);
		KITS.put("breeze", BreezeKit::new);
		KITS.put("blaze", BlazeKit::new);
		KITS.put("bogged", BoggedKit::new);
		KITS.put("cave_spider", CaveSpiderKit::new);
		KITS.put("copper_golem", CopperGolemKit::new);
		KITS.put("creeper", CreeperKit::new);
		KITS.put("enderman", EndermanKit::new);
		KITS.put("magma_cube", MagmaKit::new);
		KITS.put("endermite", EndermiteKit::new);
		KITS.put("ghast", GhastKit::new);
		KITS.put("hoglin", HoglinKit::new);
		KITS.put("husk", HuskKit::new);
		KITS.put("phantom", PhantomKit::new);
		KITS.put("piglin", PiglinKit::new);
		KITS.put("piglin_brute", PiglinBruteKit::new);
		KITS.put("polar_bear", PolarBearKit::new);
		KITS.put("silverfish", SilverfishKit::new);
		KITS.put("slime", SlimeKit::new);
		KITS.put("sniffer", SnifferKit::new);
		KITS.put("snow_golem", SnowGolemKit::new);
		KITS.put("spider", SpiderKit::new);
		KITS.put("vindicator", VindicatorKit::new);
		KITS.put("witch", WitchKit::new);
		KITS.put("wither_skeleton", WitherSkeletonKit::new);
		KITS.put("wolf", WolfKit::new);
		KITS.put("zoglin", ZoglinKit::new);
		KITS.put("zombified_piglin", ZombifiedPiglinKit::new);
		KITS.put("iron_golem", IronWardenKit::new);
	}

	private KitRegistry() {
	}

	public static Kit create(String profileName) {
		Supplier<Kit> s = KITS.get(profileName);
		return s == null ? null : s.get();
	}
}
