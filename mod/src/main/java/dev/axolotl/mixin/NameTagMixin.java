package dev.axolotl.mixin;

import dev.axolotl.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Your own name over your head, seen from outside with F5. */
@Mixin(AvatarRenderer.class)
public class NameTagMixin {
	@Inject(method = "shouldShowName(Lnet/minecraft/world/entity/Avatar;D)Z", at = @At("HEAD"), cancellable = true)
	private void axolotl$own(Avatar entity, double distance, CallbackInfoReturnable<Boolean> info) {
		Minecraft mc = Minecraft.getInstance();
		if (Module.NAMETAG.on() && entity == mc.player && !mc.options.hideGui && !mc.options.getCameraType().isFirstPerson()) {
			info.setReturnValue(true);
		}
	}
}
