package dev.axolotl.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.axolotl.Module;
import dev.axolotl.Settings;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** A smaller picture when a totem pops. */
@Mixin(ScreenEffectRenderer.class)
public class TotemMixin {
	@Redirect(method = "renderItemActivationAnimation",
			at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"))
	private void axolotl$smaller(PoseStack pose, float x, float y, float z) {
		float size = Module.TOTEM.on() ? Settings.number("totem.pop", 50) / 100f : 1;
		pose.scale(x * size, y * size, z * size);
	}
}
