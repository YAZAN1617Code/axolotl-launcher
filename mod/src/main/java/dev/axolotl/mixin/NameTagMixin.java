package dev.axolotl.mixin;

import dev.axolotl.Module;
import net.minecraft.client.Minecraft;
//#if MC >= 12109
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.Avatar;
//#else
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Your own name over your head, seen from outside with F5. */
//#if MC >= 12109
@Mixin(AvatarRenderer.class)
//#else
@Mixin(LivingEntityRenderer.class)
//#endif
public class NameTagMixin {
	//#if MC >= 12109
	@Inject(method = "shouldShowName(Lnet/minecraft/world/entity/Avatar;D)Z", at = @At("HEAD"), cancellable = true)
	private void axolotl$own(Avatar entity, double distance, CallbackInfoReturnable<Boolean> info) {
	//#else
	//#if MC < 12102
	@Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
	private void axolotl$own(LivingEntity entity, CallbackInfoReturnable<Boolean> info) {
	//#else
	@Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true)
	private void axolotl$own(LivingEntity entity, double distance, CallbackInfoReturnable<Boolean> info) {
	//#endif
	//#endif
		Minecraft mc = Minecraft.getInstance();
		if (Module.NAMETAG.on() && entity == mc.player && !mc.options.hideGui && !mc.options.getCameraType().isFirstPerson()) {
			info.setReturnValue(true);
		}
	}
}
