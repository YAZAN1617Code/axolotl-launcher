package dev.axolotl.mixin;

import dev.axolotl.Hud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {
	@Inject(method = "render", at = @At("TAIL"))
	private void axolotl$hud(GuiGraphics graphics, DeltaTracker delta, CallbackInfo info) {
		Hud.render(graphics, delta.getGameTimeDeltaPartialTick(true));
	}
}
