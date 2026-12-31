package dev.axolotl.mixin;

import dev.axolotl.CrosshairAddons;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** How long the rocket that pushes the player still has. */
@Mixin(FireworkRocketEntity.class)
public class RocketMixin {
	@Shadow
	private int life;
	@Shadow
	private LivingEntity attachedToEntity;

	@Inject(method = "tick", at = @At("TAIL"))
	private void axolotl$boost(CallbackInfo info) {
		FireworkRocketEntity rocket = (FireworkRocketEntity) (Object) this;
		if (rocket.level().isClientSide() && attachedToEntity != null && attachedToEntity == Minecraft.getInstance().player) {
			CrosshairAddons.rocket(rocket.getItem(), life);
		}
	}
}
