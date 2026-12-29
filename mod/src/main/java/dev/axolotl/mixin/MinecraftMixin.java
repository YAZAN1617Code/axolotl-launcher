package dev.axolotl.mixin;

import dev.axolotl.HomeScreen;
import dev.axolotl.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Swaps the title screen for ours when the player wants the launcher's look. */
@Mixin(Minecraft.class)
public class MinecraftMixin {
	@Shadow
	public Screen screen;

	@Inject(method = "setScreen", at = @At("TAIL"))
	private void axolotl$home(Screen next, CallbackInfo info) {
		Minecraft mc = (Minecraft) (Object) this;
		if (screen instanceof TitleScreen && !mc.isDemo() && Settings.flag("menu.custom", true)) {
			mc.setScreen(new HomeScreen());
		}
	}
}
