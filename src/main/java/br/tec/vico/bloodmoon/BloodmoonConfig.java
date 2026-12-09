package br.tec.vico.bloodmoon;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;

final class BloodmoonConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final double DEFAULT_CHANCE = 0.05;
	private double nightlyChance = DEFAULT_CHANCE;

	static double loadNightlyChance() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("bloodmoon.json");
		try {
			if (Files.notExists(file)) {
				writeDefaults(file);
			}
			try (var reader = Files.newBufferedReader(file)) {
				var config = GSON.fromJson(reader, BloodmoonConfig.class);
				if (config == null || !(config.nightlyChance >= 0 && config.nightlyChance <= 1)) {
					throw new JsonParseException("nightlyChance must be between 0 and 1");
				}
				return config.nightlyChance;
			}
		} catch (IOException | JsonParseException e) {
			Bloodmoon.LOGGER.error("Could not load {}. Using a 5% nightly chance.", file, e);
			return DEFAULT_CHANCE;
		}
	}

	private static void writeDefaults(Path file) throws IOException {
		Files.createDirectories(file.getParent());
		Path temporary = Files.createTempFile(file.getParent(), "bloodmoon-", ".tmp");
		try {
			Files.writeString(temporary, GSON.toJson(new BloodmoonConfig()) + "\n");
			try {
				Files.move(temporary, file);
			} catch (FileAlreadyExistsException ignored) {
				// Another instance created the config first; read its settings.
			}
		} finally {
			Files.deleteIfExists(temporary);
		}
	}
}
