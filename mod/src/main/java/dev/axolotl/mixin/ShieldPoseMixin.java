package dev.axolotl.mixin;

import dev.axolotl.CrosshairAddons;
import dev.axolotl.ShieldFix;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Other players whose shield is up sometimes look as if it were down, because
 * this computer lost track of the item they use. It is put back every tick.
 * Adapted from Shield Fixes by Walksy (MIT licence).
 */
@Mixin(LivingEntity.class)
public abstract class ShieldPoseMixin {
	@Shadow
	protected ItemStack useItem;
	@Shadow
	protected int useItemRemaining;

	@Inject(method = "tick", at = @At("HEAD"))
	private void axolotl$keepShield(CallbackInfo info) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (!(self instanceof Player player) || !player.level().isClientSide() || player.isLocalPlayer()
				|| !self.isUsingItem() || !ShieldFix.on()) {
			return;
		}
		InteractionHand hand = self.getUsedItemHand();
		ItemStack held = self.getItemInHand(hand);
		if (held.is(Items.SHIELD) && !useItem.is(Items.SHIELD)) {
			useItem = held;
			useItemRemaining = held.getUseDuration(self);
		}
	}

	@Inject(method = "handleEntityEvent", at = @At("HEAD"))
	private void axolotl$disabled(byte event, CallbackInfo info) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (event == 30 && self.level().isClientSide()) {
			ShieldFix.disabled(self);
			CrosshairAddons.shieldDown(self);
		}
	}
}
