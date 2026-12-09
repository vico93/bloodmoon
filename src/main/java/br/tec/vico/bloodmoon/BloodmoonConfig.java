package br.tec.vico.bloodmoon;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.level.MoonPhase;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;

final class BloodmoonConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final double DEFAULT_CHANCE = 0.05;
	private double nightlyChance = DEFAULT_CHANCE;
	private String moonPhase = "none";
	private int nthNight = 0;
	private boolean sendWarning = true;
	private transient @Nullable MoonPhase scheduledPhase;

	static BloodmoonConfig load() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve("bloodmoon.json");
		try {
			if (Files.notExists(file)) {
				writeDefaults(file);
			}
			try (var reader = Files.newBufferedReader(file)) {
				return read(reader);
			}
		} catch (IOException | JsonParseException e) {
			Bloodmoon.LOGGER.error("Could not load {}. Using the default Bloodmoon settings; the file was preserved.", file, e);
			return new BloodmoonConfig();
		}
	}

	static BloodmoonConfig read(Reader reader) {
		var config = GSON.fromJson(reader, BloodmoonConfig.class);
		if (config == null || !(config.nightlyChance >= 0 && config.nightlyChance <= 1)) {
			throw new JsonParseException("nightlyChance must be between 0 and 1");
		}
		if (config.nthNight < 0) {
			throw new JsonParseException("nthNight must be 0 (disabled) or a positive number of nights");
		}
		if (!"none".equals(config.moonPhase)) {
			for (var phase : MoonPhase.values()) {
				if (phase.getSerializedName().equals(config.moonPhase)) {
					config.scheduledPhase = phase;
					break;
				}
			}
			if (config.scheduledPhase == null) {
				throw new JsonParseException("moonPhase must be none or a vanilla moon phase name, such as full_moon");
			}
		}
		return config;
	}

	double nightlyChance() {
		return nightlyChance;
	}

	@Nullable MoonPhase moonPhase() {
		return scheduledPhase;
	}

	int nthNight() {
		return nthNight;
	}

	boolean sendWarning() {
		return sendWarning;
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
