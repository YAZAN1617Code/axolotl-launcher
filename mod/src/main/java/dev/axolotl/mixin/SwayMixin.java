package dev.axolotl.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.axolotl.Hitbox;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells the hitboxes how the picture is swaying, so they stay on their owners. */
@Mixin(GameRenderer.class)
public class SwayMixin {
	@Inject(method = "bobHurt", at = @At("TAIL"))
	private void axolotl$hurt(PoseStack pose, float partial, CallbackInfo info) {
		Hitbox.sway(pose.last().pose());
	}

	@Inject(method = "bobView", at = @At("TAIL"))
	private void axolotl$walk(PoseStack pose, float partial, CallbackInfo info) {
		Hitbox.sway(pose.last().pose());
	}
}
