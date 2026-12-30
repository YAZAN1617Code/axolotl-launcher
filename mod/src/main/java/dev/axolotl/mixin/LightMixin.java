package dev.axolotl.mixin;

import dev.axolotl.Module;
import dev.axolotl.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Fullbright: the game is told the brightness is far above its limit. */
@Mixin(LightTexture.class)
public class LightMixin {
	@Redirect(method = "updateLightTexture",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
	private Object axolotl$bright(OptionInstance<?> option) {
		if (option == Minecraft.getInstance().options.gamma() && Module.BACTRO.on() && Settings.flag("bactro.bright", false)) {
			return 16.0;
		}
		return option.get();
	}
}
