package dev.axolotl.mixin;

import dev.axolotl.Module;
import dev.axolotl.Settings;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class PumpkinMixin {
	@Inject(method = "renderTextureOverlay", at = @At("HEAD"), cancellable = true)
	private void axolotl$clear(GuiGraphics graphics, Identifier texture, float alpha, CallbackInfo info) {
		if (Module.BACTRO.on() && Settings.flag("bactro.pumpkin", true) && texture.getPath().contains("pumpkin")) {
			info.cancel();
		}
	}
}
