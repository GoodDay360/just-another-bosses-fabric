package com.goodday360.justanotherbosses;

import com.goodday360.justanotherbosses.core.BossEngine;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JustAnotherBossesMod implements ModInitializer {
	public static final String MOD_ID = "just_another_bosses";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		BossEngine.initialize();
		BossEngine.prepareInitialDataPack();
		LOGGER.info("Just Another Bosses loaded (pure Java engine)");
	}
}
