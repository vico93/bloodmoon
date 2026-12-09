package br.tec.vico.bloodmoon;

import br.tec.vico.bloodmoon.client.BloodmoonVisuals;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector3f;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;

public class BloodmoonVisualsTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		// With the default 5% chance, seed 10 selects day 0 but not day 8. Both have a full moon.
		try (var world = context.worldBuilder().adjustSettings(settings -> settings.setSeed("10")).create()) {
			var server = world.getServer();
			server.runCommand("time set 210000");
			server.runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 -84");
			world.getConnection().waitForChunksRender();
			context.waitFor(client -> client.level != null && client.level.getOverworldClockTime() == 210000);
			Path ordinary = context.takeScreenshot("ordinary-midnight");
			Vector3f blockLight = context.computeOnClient(client -> {
				var frame = client.gameRenderer.gameRenderState();
				var sky = frame.levelRenderState.skyRenderState;
				if (sky.moonPhase != MoonPhase.FULL_MOON || BloodmoonVisuals.moonTint(sky) != 0) {
					throw new AssertionError("Expected an ordinary full moon");
				}
				return new Vector3f(frame.lightmapRenderState.blockLightTint);
			});

			server.runCommand("time set 12000");
			context.waitFor(client -> client.level != null && client.level.hasAttached(Bloodmoon.ACTIVE));
			context.waitFor(client -> {
				var warning = field(client.gui.hud, "overlayMessageString", Component.class);
				return warning != null && warning.getString().equals(Component.translatable("event.bloodmoon.warning").getString());
			});
			context.runOnClient(client -> {
				var warning = field(client.gui.hud, "overlayMessageString", Component.class);
				if (!TextColor.RED.equals(warning.getStyle().getColor())) {
					throw new AssertionError("Expected a red warning in the action bar");
				}
				List<?> messages = field(client.gui.hud.getChat(), "allMessages", List.class);
				if (messages.stream().anyMatch(message -> message.toString().contains("event.bloodmoon.warning"))) {
					throw new AssertionError("The sunset warning leaked into chat history");
				}
			});
			context.takeScreenshot("bloodmoon-sunset-warning");
			int warningTime = context.computeOnClient(client -> field(client.gui.hud, "overlayMessageTime", Integer.class));
			context.waitTicks(10);
			context.runOnClient(client -> {
				if (field(client.gui.hud, "overlayMessageTime", Integer.class) >= warningTime) {
					throw new AssertionError("The action-bar warning was refreshed instead of being sent once");
				}
			});

			server.runCommand("time set 18000");
			context.waitFor(client -> client.level.getOverworldClockTime() == 18000);
			context.waitTicks(3);
			Path bloodmoon = context.takeScreenshot("bloodmoon-midnight");
			context.runOnClient(client -> {
				var frame = client.gameRenderer.gameRenderState();
				var sky = frame.levelRenderState.skyRenderState;
				var fog = frame.levelRenderState.cameraRenderState.fogData.color;
				var skylight = frame.lightmapRenderState.skyLightColor;
				if (sky.moonPhase != MoonPhase.FULL_MOON || sky.skyColor.x() <= sky.skyColor.y() || sky.skyColor.x() <= sky.skyColor.z()) {
					throw new AssertionError("Expected a red sky with its original moon phase");
				}
				if (fog.x != 0 || fog.y != 0 || fog.z != 0 || skylight.x() <= skylight.z() || !blockLight.equals(frame.lightmapRenderState.blockLightTint)) {
					throw new AssertionError("Expected black air fog and red skylight with unchanged block light");
				}
			});
			assertMoonChangedColor(ordinary, bloodmoon);

			server.runCommand("time set 14000");
			server.runCommand("execute as @a at @s run tp @s ~ ~ ~ -90 -12");
			context.waitFor(client -> client.level.getOverworldClockTime() == 14000);
			context.waitTicks(2);
			context.takeScreenshot("bloodmoon-moonrise");

			server.runCommand("execute at @a run fill ~-1 ~ ~-1 ~1 ~2 ~1 minecraft:water");
			context.waitFor(client -> client.gameRenderer.mainCamera().getFogType() == FogType.WATER);
			context.takeScreenshot("bloodmoon-underwater");
			context.runOnClient(client -> {
				var water = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.fogData.color;
				if (water.x == 0 && water.y == 0 && water.z == 0) {
					throw new AssertionError("The atmospheric tint leaked into underwater fog");
				}
			});

			server.runCommand("execute in minecraft:the_nether run tp @a 0 96 0");
			context.waitFor(client -> client.level != null && client.level.dimension() == Level.NETHER && !client.level.hasAttached(Bloodmoon.ACTIVE));
			server.runCommand("execute in minecraft:overworld run tp @a 0 96 0");
			context.waitFor(client -> client.level != null && client.level.dimension() == Level.OVERWORLD && client.level.hasAttached(Bloodmoon.ACTIVE));
			server.runCommand("time set 24000");
			context.waitFor(client -> !client.level.hasAttached(Bloodmoon.ACTIVE));
			context.takeScreenshot("after-bloodmoon");
			context.runOnClient(client -> {
				if (BloodmoonVisuals.moonTint(client.gameRenderer.gameRenderState().levelRenderState.skyRenderState) != 0) {
					throw new AssertionError("Stale moon tint after sunrise");
				}
			});
		}
	}

	private static <T> T field(Object target, String name, Class<T> type) {
		try {
			var field = target.getClass().getDeclaredField(name);
			field.setAccessible(true);
			return type.cast(field.get(target));
		} catch (ReflectiveOperationException e) {
			throw new AssertionError("Cannot inspect the vanilla overlay field " + name, e);
		}
	}

	private static void assertMoonChangedColor(Path ordinary, Path bloodmoon) {
		try {
			var before = ImageIO.read(ordinary.toFile());
			var after = ImageIO.read(bloodmoon.toFile());
			int brightMoonPixels = 0;
			int redMoonPixels = 0;
			// Compare the same full moon, ignoring the HUD and the edges of the frame.
			for (int y = before.getHeight() / 4; y < 3 * before.getHeight() / 4; y++) {
				for (int x = before.getWidth() / 4; x < 3 * before.getWidth() / 4; x++) {
					int base = before.getRGB(x, y);
					if (ARGB.red(base) < 180 || ARGB.green(base) < 180 || ARGB.blue(base) < 180) {
						continue;
					}
					brightMoonPixels++;
					int tinted = after.getRGB(x, y);
					int red = ARGB.red(tinted);
					if (red > 150 && red > 2 * Math.max(ARGB.green(tinted), ARGB.blue(tinted))) {
						redMoonPixels++;
					}
				}
			}
			if (brightMoonPixels < 64 || redMoonPixels < brightMoonPixels / 2) {
				throw new AssertionError("Full moon did not turn red: " + redMoonPixels + " of " + brightMoonPixels + " bright pixels");
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
