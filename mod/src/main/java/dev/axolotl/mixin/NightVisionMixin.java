package dev.axolotl.mixin;

import dev.axolotl.Module;
import dev.axolotl.Settings;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Night vision no longer flashes when it is about to end. */
@Mixin(GameRenderer.class)
public class NightVisionMixin {
	@Inject(method = "getNightVisionScale", at = @At("HEAD"), cancellable = true)
	private static void axolotl$steady(LivingEntity entity, float partial, CallbackInfoReturnable<Float> info) {
		if (Module.BACTRO.on() && Settings.flag("bactro.night", true)) {
			info.setReturnValue(1f);
		}
	}
}
