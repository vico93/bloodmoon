package br.tec.vico.bloodmoon.client.mixin;

import br.tec.vico.bloodmoon.client.BloodmoonVisuals;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// SkyRenderState exposes phase and brightness, but vanilla has no color field or Fabric callback for the moon itself.
@Mixin(SkyRenderer.class)
abstract class SkyRendererMixin {
	@Unique
	private float bloodmoon$moonTint;

	@Inject(method = "render", at = @At("HEAD"))
	private void bloodmoon$readMoonTint(SkyRenderState sky, RenderPass pass, Vector4f fogColor, CallbackInfo ci) {
		bloodmoon$moonTint = BloodmoonVisuals.moonTint(sky);
	}

	@ModifyArg(method = "renderMoon", index = 1, at = @At(value = "INVOKE", target =
			"Lnet/minecraft/client/renderer/DynamicGpuData;writeTransform(Lorg/joml/Matrix4f;Lorg/joml/Vector4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"))
	private Vector4f bloodmoon$tintMoon(Vector4f color) {
		if (bloodmoon$moonTint == 0) {
			return color;
		}
		return new Vector4f(color.x, color.y * (1 - 0.92F * bloodmoon$moonTint), color.z * (1 - 0.88F * bloodmoon$moonTint), color.w);
	}
}
