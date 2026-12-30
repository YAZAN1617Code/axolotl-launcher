package dev.axolotl.mixin;

import dev.axolotl.Bright;
import dev.axolotl.Module;
import dev.axolotl.Settings;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Marks the moment the light table is computed, the only time Fullbright applies. */
@Mixin(LightTexture.class)
public class LightMixin {
	@Inject(method = "updateLightTexture", at = @At("HEAD"))
	private void axolotl$start(float partial, CallbackInfo info) {
		Bright.now = Module.BACTRO.on() && Settings.flag("bactro.bright", false);
	}

	@Inject(method = "updateLightTexture", at = @At("RETURN"))
	private void axolotl$end(float partial, CallbackInfo info) {
		Bright.now = false;
	}
}
