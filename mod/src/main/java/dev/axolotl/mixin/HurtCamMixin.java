package dev.axolotl.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.axolotl.Module;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stops the camera tilting when the player is hurt. */
@Mixin(GameRenderer.class)
public class HurtCamMixin {
	@Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
	private void axolotl$steady(PoseStack pose, float partial, CallbackInfo info) {
		if (Module.HURTCAM.on()) {
			info.cancel();
		}
	}
}
