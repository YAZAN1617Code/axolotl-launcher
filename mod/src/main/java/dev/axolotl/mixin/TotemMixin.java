package dev.axolotl.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.axolotl.Module;
import dev.axolotl.Settings;
//#if MC >= 12106
import net.minecraft.client.renderer.ScreenEffectRenderer;
//#else
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
//#endif
//#if MC >= 12109
import net.minecraft.client.renderer.SubmitNodeCollector;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A smaller picture when a totem pops. */
//#if MC >= 12106
@Mixin(ScreenEffectRenderer.class)
//#else
@Mixin(GameRenderer.class)
//#endif
public class TotemMixin {
	@Inject(method = "renderItemActivationAnimation", at = @At(value = "INVOKE",
			target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V", shift = At.Shift.AFTER))
	//#if MC >= 12109
	private void axolotl$smaller(PoseStack pose, float partial, SubmitNodeCollector collector, CallbackInfo info) {
	//#else
	//#if MC >= 12106
	private void axolotl$smaller(PoseStack pose, float partial, CallbackInfo info) {
	//#else
	private void axolotl$smaller(GuiGraphics graphics, float partial, CallbackInfo info) {
		PoseStack pose = graphics.pose();
	//#endif
	//#endif
		float size = Module.TOTEM.on() ? Settings.number("totem.pop", 50) / 100f : 1;
		pose.scale(size, size, size);
	}
}
