package dev.axolotl.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.axolotl.Module;
import dev.axolotl.Settings;
import dev.axolotl.Shield;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
//#if MC >= 12109
import net.minecraft.client.renderer.SubmitNodeCollector;
//#else
import net.minecraft.client.renderer.MultiBufferSource;
//#endif
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves only the first-person picture of the shield. Blocking itself is untouched. */
@Mixin(ItemInHandRenderer.class)
public class ShieldMixin {
	@Inject(method = "renderArmWithItem", at = @At("HEAD"))
	private void axolotl$before(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand, float swing,
			//#if MC >= 12109
			ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo info) {
			//#else
			ItemStack stack, float equip, PoseStack pose, MultiBufferSource collector, int light, CallbackInfo info) {
			//#endif
		pose.pushPose();
		boolean right = (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT);
		if (Module.VIEW.on() && !stack.isEmpty() && !stack.is(Items.FILLED_MAP)) {
			view(pose, right ? 1 : -1);
		}
		if (!Module.SHIELD.on() || !stack.is(Items.SHIELD)) {
			return;
		}
		boolean blocking = player.isUsingItem() && player.getUsedItemHand() == hand;
		float side = Settings.number("shield.side", 0) * 0.08f * (right ? 1 : -1);
		pose.translate(side, Shield.height(blocking) * 0.05f, Settings.number("shield.far", 0) * -0.15f);
	}

	// turned and sized around the place of the item, not around the eye
	@Unique
	private static void view(PoseStack pose, int mirror) {
		float x = 0.56f * mirror, y = -0.52f, z = -0.72f;
		pose.translate(x + Settings.number("view.side", 0) * 0.05f * mirror, y + Settings.number("view.up", 0) * 0.05f,
				z - Settings.number("view.away", 0) * 0.05f);
		pose.mulPose(Axis.XP.rotationDegrees(Settings.number("view.rx", 0)));
		pose.mulPose(Axis.YP.rotationDegrees(Settings.number("view.ry", 0) * mirror));
		pose.mulPose(Axis.ZP.rotationDegrees(Settings.number("view.rz", 0) * mirror));
		float size = Settings.number("view.size", 100) / 100f;
		pose.scale(size, size, size);
		pose.translate(-x, -y, -z);
	}

	@Inject(method = "renderArmWithItem", at = @At("RETURN"))
	private void axolotl$after(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand, float swing,
			//#if MC >= 12109
			ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo info) {
			//#else
			ItemStack stack, float equip, PoseStack pose, MultiBufferSource collector, int light, CallbackInfo info) {
			//#endif
		pose.popPose();
	}
}
