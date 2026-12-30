package dev.axolotl.mixin;

import dev.axolotl.Bright;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fullbright: the light table is told the brightness is far above its limit. The saved value is untouched. */
@Mixin(OptionInstance.class)
public class GammaMixin {
	@Inject(method = "get", at = @At("HEAD"), cancellable = true)
	private void axolotl$bright(CallbackInfoReturnable<Object> info) {
		if (Bright.now && (Object) this == Minecraft.getInstance().options.gamma()) {
			info.setReturnValue(16.0);
		}
	}
}
