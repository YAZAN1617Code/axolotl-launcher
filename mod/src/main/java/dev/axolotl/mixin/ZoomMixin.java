package dev.axolotl.mixin;

import dev.axolotl.Hitbox;
import dev.axolotl.Hud;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class ZoomMixin {
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	//#if MC >= 12102
	private void axolotl$zoom(Camera camera, float partial, boolean setting, CallbackInfoReturnable<Float> info) {
	//#else
	private void axolotl$zoom(Camera camera, float partial, boolean setting, CallbackInfoReturnable<Double> info) {
	//#endif
		float power = Hud.zoom();
		if (power > 1) {
			//#if MC >= 12102
			info.setReturnValue(info.getReturnValueF() / power);
			//#else
			info.setReturnValue(info.getReturnValueD() / power);
			//#endif
		}
		//#if MC >= 12102
		Hitbox.view(info.getReturnValue(), setting);
		//#else
		Hitbox.view(info.getReturnValue().floatValue(), setting);
		//#endif
	}
}
