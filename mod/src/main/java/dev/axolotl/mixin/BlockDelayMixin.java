package dev.axolotl.mixin;

import dev.axolotl.Shield;
import net.minecraft.world.entity.LivingEntity;
//#if MC >= 12105
import net.minecraft.world.item.ItemStack;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fix Shield: no wait between raising the shield and blocking, in the own world only. */
@Mixin(LivingEntity.class)
public class BlockDelayMixin {
	//#if MC >= 12105
	@Inject(method = "getItemBlockingWith", at = @At("HEAD"), cancellable = true)
	private void axolotl$now(CallbackInfoReturnable<ItemStack> info) {
		ItemStack shield = Shield.noDelay((LivingEntity) (Object) this);
		if (shield != null) {
			info.setReturnValue(shield);
		}
	}
	//#else
	@Inject(method = "isBlocking", at = @At("HEAD"), cancellable = true)
	private void axolotl$now(CallbackInfoReturnable<Boolean> info) {
		if (Shield.noDelay((LivingEntity) (Object) this) != null) {
			info.setReturnValue(true);
		}
	}
	//#endif
}
