package dev.axolotl.mixin;

import dev.axolotl.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A dead body is not drawn, so it does not stand in the way. */
@Mixin(EntityRenderDispatcher.class)
public class DeathMixin {
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void axolotl$gone(Entity entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> info) {
		if (Module.NODEATH.on() && entity != Minecraft.getInstance().player
				&& entity instanceof LivingEntity living && living.isDeadOrDying()) {
			info.setReturnValue(false);
		}
	}
}
