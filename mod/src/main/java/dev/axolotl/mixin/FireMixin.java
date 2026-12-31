package dev.axolotl.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.axolotl.Extras;
import dev.axolotl.Module;
import dev.axolotl.Settings;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
//#if MC >= 12109
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
//#endif
//#if MC < 12104
import net.minecraft.client.Minecraft;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the flames lower, so they cover less of the view. */
@Mixin(ScreenEffectRenderer.class)
public class FireMixin {
	//#if MC >= 12109
	@Inject(method = "renderFire", at = @At("HEAD"), cancellable = true)
	private static void axolotl$lower(PoseStack pose, MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo info) {
		if (Extras.lavaFire()) {
			info.cancel();
			return;
		}
		pose.pushPose();
		if (Module.LOWFIRE.on()) {
			pose.translate(0f, -0.12f * Settings.number("lowfire.height", 2), 0f);
		}
	}

	@Inject(method = "renderFire", at = @At("RETURN"))
	private static void axolotl$restore(PoseStack pose, MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo info) {
		pose.popPose();
	}
	//#else
	//#if MC >= 12104
	@Inject(method = "renderFire", at = @At("HEAD"), cancellable = true)
	private static void axolotl$lower(PoseStack pose, MultiBufferSource buffers, CallbackInfo info) {
		if (Extras.lavaFire()) {
			info.cancel();
			return;
		}
		pose.pushPose();
		if (Module.LOWFIRE.on()) {
			pose.translate(0f, -0.12f * Settings.number("lowfire.height", 2), 0f);
		}
	}

	@Inject(method = "renderFire", at = @At("RETURN"))
	private static void axolotl$restore(PoseStack pose, MultiBufferSource buffers, CallbackInfo info) {
		pose.popPose();
	}
	//#else
	@Inject(method = "renderFire", at = @At("HEAD"), cancellable = true)
	private static void axolotl$lower(Minecraft mc, PoseStack pose, CallbackInfo info) {
		if (Extras.lavaFire()) {
			info.cancel();
			return;
		}
		pose.pushPose();
		if (Module.LOWFIRE.on()) {
			pose.translate(0f, -0.12f * Settings.number("lowfire.height", 2), 0f);
		}
	}

	@Inject(method = "renderFire", at = @At("RETURN"))
	private static void axolotl$restore(Minecraft mc, PoseStack pose, CallbackInfo info) {
		pose.popPose();
	}
	//#endif
	//#endif
}
