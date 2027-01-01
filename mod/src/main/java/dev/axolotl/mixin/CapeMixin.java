package dev.axolotl.mixin;

import dev.axolotl.Capes;
import dev.axolotl.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
//#if MC >= 12109
import net.minecraft.world.entity.player.PlayerSkin;
//#else
import net.minecraft.client.resources.PlayerSkin;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Our capes, on the player's own body only. */
@Mixin(AbstractClientPlayer.class)
public class CapeMixin {
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void axolotl$cape(CallbackInfoReturnable<PlayerSkin> info) {
		if (Module.CAPE.on() && (Object) this == Minecraft.getInstance().player) {
			info.setReturnValue(Capes.wear(info.getReturnValue()));
		}
	}
}
