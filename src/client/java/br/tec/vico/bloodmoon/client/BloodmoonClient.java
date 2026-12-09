package br.tec.vico.bloodmoon.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;

public class BloodmoonClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		LevelExtractionEvents.END_EXTRACTION.register(BloodmoonVisuals::extract);
	}
}
