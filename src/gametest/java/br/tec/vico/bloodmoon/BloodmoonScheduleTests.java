package br.tec.vico.bloodmoon;

import com.google.gson.JsonParseException;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.SharedConstants;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.MoonPhase;

import java.io.StringReader;

public class BloodmoonScheduleTests {
	@GameTest
	public void olderConfigsKeepTheirChance(GameTestHelper test) {
		var defaults = config("{}");
		test.assertTrue(defaults.nightlyChance() == 0.05 && defaults.moonPhase() == null
				&& defaults.nthNight() == 0 && defaults.sendWarning(), "New scheduling rules must be disabled by default");
		var oldConfig = config("{\"nightlyChance\":1.0}");
		test.assertTrue(oldConfig.nightlyChance() == 1 && oldConfig.moonPhase() == null && oldConfig.nthNight() == 0,
				"Keep the chance in an existing config");
		test.assertTrue(!config("{\"sendWarning\":false}").sendWarning(), "Allow the warning to be disabled");
		test.succeed();
	}

	@GameTest
	public void phaseAndIntervalAreAlternativeTriggers(GameTestHelper test) {
		var schedule = new BloodmoonSpawner(config("{\"nightlyChance\":0,\"moonPhase\":\"full_moon\",\"nthNight\":3}"));
		test.assertTrue(schedule.isBloodmoon(5, 18000, MoonPhase.FULL_MOON), "The selected phase must trigger with chance zero");
		test.assertTrue(!schedule.isBloodmoon(5, 42000, MoonPhase.WANING_GIBBOUS), "The second night does not satisfy either rule");
		test.assertTrue(schedule.isBloodmoon(5, 66000, MoonPhase.THIRD_QUARTER), "The third night must trigger outside the selected phase");
		test.assertTrue(!schedule.isBloodmoon(5, 72000, MoonPhase.WANING_CRESCENT), "A guaranteed event is still restricted to nighttime");
		var randomOnly = new BloodmoonSpawner(config("{\"nightlyChance\":1,\"moonPhase\":\"new_moon\"}"));
		test.assertTrue(randomOnly.isBloodmoon(5, 18000, MoonPhase.FULL_MOON), "The phase trigger must not filter the independent random roll");
		test.succeed();
	}

	@GameTest
	public void intervalUsesOneBasedWorldNights(GameTestHelper test) {
		var schedule = new BloodmoonSpawner(config("{\"nightlyChance\":0,\"nthNight\":4}"));
		for (int night = 1; night <= 12; night++) {
			long time = (long) (night - 1) * SharedConstants.TICKS_PER_GAME_DAY + 12000;
			test.assertTrue(schedule.isBloodmoon(5, time, MoonPhase.FULL_MOON) == (night % 4 == 0), "Incorrect interval at night " + night);
		}
		var everyNight = new BloodmoonSpawner(config("{\"nightlyChance\":0,\"nthNight\":1}"));
		test.assertTrue(everyNight.isBloodmoon(5, 12000, MoonPhase.FULL_MOON), "nthNight=1 must include the first sunset");
		test.succeed();
	}

	@GameTest
	public void lunarTriggerMatchesTheActualMoon(GameTestHelper test) {
		var level = test.getLevel();
		long previousTime = level.getOverworldClockTime();
		try {
			for (var phase : MoonPhase.values()) {
				test.setTime(phase.startTick() + 18000L);
				var actual = level.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, level.getRespawnData().pos());
				var schedule = new BloodmoonSpawner(config("{\"nightlyChance\":0,\"moonPhase\":\"" + phase.getSerializedName() + "\"}"));
				test.assertTrue(actual == phase && schedule.isBloodmoon(level.getSeed(), level.getOverworldClockTime(), actual),
						"The configured phase must match Minecraft's timeline: " + phase);
			}
		} finally {
			test.setTime(previousTime);
		}
		test.succeed();
	}

	@GameTest
	public void invalidSchedulingValuesAreRejected(GameTestHelper test) {
		for (String json : new String[]{"{\"nightlyChance\":-0.1}", "{\"nightlyChance\":1.1}",
				"{\"nthNight\":-1}", "{\"moonPhase\":\"unknown\"}", "{\"moonPhase\":null}", "null"}) {
			boolean rejected = false;
			try {
				config(json);
			} catch (JsonParseException expected) {
				rejected = true;
			}
			test.assertTrue(rejected, "Invalid config was accepted: " + json);
		}
		test.succeed();
	}

	private static BloodmoonConfig config(String json) {
		return BloodmoonConfig.read(new StringReader(json));
	}
}
