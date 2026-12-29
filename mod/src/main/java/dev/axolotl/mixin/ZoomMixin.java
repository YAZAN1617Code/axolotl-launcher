package dev.axolotl.mixin;

import dev.axolotl.Hud;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class ZoomMixin {
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void axolotl$zoom(CallbackInfoReturnable<Float> info) {
		float power = Hud.zoom();
		if (power > 1) {
			info.setReturnValue(info.getReturnValueF() / power);
		}
	}
}
