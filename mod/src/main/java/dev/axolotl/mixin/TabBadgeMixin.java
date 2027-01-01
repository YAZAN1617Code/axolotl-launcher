package dev.axolotl.mixin;

import dev.axolotl.Badge;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The same mark in the player list. */
@Mixin(PlayerTabOverlay.class)
public class TabBadgeMixin {
	@Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
	private void axolotl$mark(PlayerInfo player, CallbackInfoReturnable<Component> info) {
		//#if MC >= 12109
		String name = player.getProfile().name();
		//#else
		String name = player.getProfile().getName();
		//#endif
		info.setReturnValue(Badge.mark(name, info.getReturnValue()));
	}
}
