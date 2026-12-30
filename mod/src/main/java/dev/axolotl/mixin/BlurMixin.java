//#if MC >= 12106
package dev.axolotl.mixin;

import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import dev.axolotl.Module;
import dev.axolotl.MotionBlur;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs right after the world is drawn, before the HUD and menus. */
@Mixin(GameRenderer.class)
public class BlurMixin {
	@Shadow
	@Final
	private CrossFrameResourcePool resourcePool;

	@Inject(method = "render", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V",
			shift = At.Shift.AFTER))
	private void axolotl$blur(DeltaTracker delta, boolean level, CallbackInfo info) {
		if (Module.BLUR.on()) {
			MotionBlur.apply(MotionBlur.strength(), resourcePool);
		}
	}
}
//#endif
