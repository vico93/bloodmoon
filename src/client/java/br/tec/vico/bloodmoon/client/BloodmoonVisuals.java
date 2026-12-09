package br.tec.vico.bloodmoon.client;

import br.tec.vico.bloodmoon.Bloodmoon;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.minecraft.SharedConstants;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class BloodmoonVisuals {
	private static final int FADE_TICKS = 1000;
	private static final Vector3fc NIGHT_SKY = new Vector3f(0.32F, 0.015F, 0.03F);
	private static final Vector3fc MOONLIGHT = new Vector3f(1.0F, 0.12F, 0.16F);
	private static final RenderStateDataKey<Float> MOON_TINT = RenderStateDataKey.create(() -> "bloodmoon:moon_tint");

	private BloodmoonVisuals() {
	}

	private static float strength(ClientLevel level) {
		if (level.dimension() != Level.OVERWORLD || !level.hasAttached(Bloodmoon.ACTIVE)) {
			return 0;
		}
		int dayLength = SharedConstants.TICKS_PER_GAME_DAY;
		int time = Math.floorMod(level.getOverworldClockTime(), dayLength);
		int ticksFromTwilight = Math.min(time - dayLength / 2, dayLength - time);
		return Math.clamp((float) ticksFromTwilight / FADE_TICKS, 0, 1);
	}

	static void extract(LevelExtractionContext context) {
		float strength = strength(context.level());
		if (strength == 0) {
			return;
		}

		var levelState = context.levelState();
		var sky = levelState.skyRenderState;
		if (sky.skybox == DimensionType.Skybox.OVERWORLD) {
			// Fabric clears sky render data at the start of each extraction.
			sky.setData(MOON_TINT, strength);
			// The vanilla midnight sky is black, so multiplying its channels cannot make it red.
			float weather = 0.4F + 0.6F * sky.rainBrightness;
			sky.skyColor = new Vector3f(NIGHT_SKY).mul(weather).lerp(sky.skyColor, 1 - strength);
		}
		var camera = levelState.cameraRenderState;
		if (camera.fogType == FogType.NONE || camera.fogType == FogType.ATMOSPHERIC) {
			float remaining = 1 - strength;
			camera.fogData.color.mul(remaining, remaining, remaining, 1.0F);
		}
		var lightmap = context.gameRenderer().gameRenderState().lightmapRenderState;
		if (lightmap.needsUpdate) {
			Vector3fc vanilla = lightmap.skyLightColor;
			float peak = Math.max(vanilla.x(), Math.max(vanilla.y(), vanilla.z()));
			lightmap.skyLightColor = new Vector3f(MOONLIGHT).mul(peak).lerp(vanilla, 1 - strength);
		}
	}

	public static float moonTint(SkyRenderState sky) {
		Float tint = sky.getData(MOON_TINT);
		return tint == null ? 0.0F : tint;
	}
}
