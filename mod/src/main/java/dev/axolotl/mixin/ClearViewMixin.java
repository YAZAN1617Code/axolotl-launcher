package dev.axolotl.mixin;

import dev.axolotl.Extras;
import net.minecraft.client.Camera;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Under water or in lava the view is drawn as clear as in air. */
@Mixin(Camera.class)
public class ClearViewMixin {
	@Inject(method = "getFluidInCamera", at = @At("RETURN"), cancellable = true)
	private void axolotl$clear(CallbackInfoReturnable<FogType> info) {
		FogType fluid = info.getReturnValue();
		if (fluid == FogType.WATER && Extras.clear("water") || fluid == FogType.LAVA && Extras.clear("lava")) {
			info.setReturnValue(FogType.NONE);
		}
	}
}
