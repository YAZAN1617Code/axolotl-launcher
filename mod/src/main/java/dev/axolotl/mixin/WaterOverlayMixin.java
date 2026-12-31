package dev.axolotl.mixin;

import dev.axolotl.Extras;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The blue picture over the screen under water. */
@Mixin(ScreenEffectRenderer.class)
public class WaterOverlayMixin {
	@Inject(method = "renderWater", at = @At("HEAD"), cancellable = true)
	private static void axolotl$hide(CallbackInfo info) {
		if (Extras.clear("water")) {
			info.cancel();
		}
	}
}
