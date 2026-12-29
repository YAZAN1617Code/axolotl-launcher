package dev.axolotl.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.axolotl.Module;
import dev.axolotl.Settings;
import dev.axolotl.Shield;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves only the first-person picture of the shield. Blocking itself is untouched. */
@Mixin(ItemInHandRenderer.class)
public class ShieldMixin {
	@Inject(method = "renderArmWithItem", at = @At("HEAD"))
	private void axolotl$before(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand, float swing,
			ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo info) {
		pose.pushPose();
		if (!Module.SHIELD.on() || !stack.is(Items.SHIELD)) {
			return;
		}
		boolean blocking = player.isUsingItem() && player.getUsedItemHand() == hand;
		boolean right = (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT);
		float side = Settings.number("shield.side", 0) * 0.08f * (right ? 1 : -1);
		pose.translate(side, Shield.height(blocking) * 0.05f, Settings.number("shield.far", 0) * -0.15f);
	}

	@Inject(method = "renderArmWithItem", at = @At("RETURN"))
	private void axolotl$after(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand, float swing,
			ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo info) {
		pose.popPose();
	}
}
