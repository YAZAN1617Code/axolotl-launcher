package dev.axolotl.mixin;

import dev.axolotl.Badge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The launcher's mark over a player's head. */
@Mixin(Player.class)
public class BadgeMixin {
	@Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
	private void axolotl$mark(CallbackInfoReturnable<Component> info) {
		Player player = (Player) (Object) this;
		if (player.level().isClientSide()) {
			info.setReturnValue(Badge.mark(player.getName().getString(), info.getReturnValue()));
		}
	}
}
