package dev.axolotl.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.axolotl.Module;
import dev.axolotl.Settings;
//#if MC >= 12106
import net.minecraft.client.renderer.ScreenEffectRenderer;
//#else
import net.minecraft.client.renderer.GameRenderer;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** A smaller picture when a totem pops. */
//#if MC >= 12106
@Mixin(ScreenEffectRenderer.class)
//#else
@Mixin(GameRenderer.class)
//#endif
public class TotemMixin {
	@Redirect(method = "renderItemActivationAnimation",
			at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"))
	private void axolotl$smaller(PoseStack pose, float x, float y, float z) {
		float size = Module.TOTEM.on() ? Settings.number("totem.pop", 50) / 100f : 1;
		pose.scale(x * size, y * size, z * size);
	}
}
