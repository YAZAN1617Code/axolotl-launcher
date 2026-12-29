package dev.axolotl.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.axolotl.Module;
import dev.axolotl.Settings;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the flames lower, so they cover less of the view. */
@Mixin(ScreenEffectRenderer.class)
public class FireMixin {
	@Inject(method = "renderFire", at = @At("HEAD"))
	private static void axolotl$lower(PoseStack pose, MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo info) {
		pose.pushPose();
		if (Module.LOWFIRE.on()) {
			pose.translate(0f, -0.12f * Settings.number("lowfire.height", 2), 0f);
		}
	}

	@Inject(method = "renderFire", at = @At("RETURN"))
	private static void axolotl$restore(PoseStack pose, MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo info) {
		pose.popPose();
	}
}
