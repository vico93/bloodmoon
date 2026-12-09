package br.tec.vico.bloodmoon;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Bloodmoon implements ModInitializer {
	public static final String MOD_ID = "bloodmoon";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		var spawner = new BloodmoonSpawner(BloodmoonConfig.loadNightlyChance());
		ServerTickEvents.END_LEVEL_TICK.register(spawner::tick);
		LOGGER.info("Initializing Bloodmoon");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
