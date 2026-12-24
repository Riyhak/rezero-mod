package com.rezeromod;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ReZeroMod implements ModInitializer {
	public static final String MOD_ID = "rezero";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModItems.init();
		ReZeroState.init();
		ReturnByDeath.init();
		ShamakZones.init();
		BetelgeuseBoss.init();
		ReZeroCommands.init();
		LOGGER.info("Re:Zero Magic yuklendi. Subaru, basarilar!");
	}
}
