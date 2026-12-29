package dev.axolotl.mixin;

import dev.axolotl.HomeScreen;
import dev.axolotl.Settings;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A button in the corner of the original menu that brings ours back. */
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
	private TitleScreenMixin() {
		super(Component.empty());
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void axolotl$switch(CallbackInfo info) {
		if (minecraft.isDemo()) {
			return;
		}
		addRenderableWidget(Button.builder(Component.literal("Axolotl menu"), button -> {
			Settings.set("menu.custom", true);
			Settings.save();
			minecraft.setScreen(new HomeScreen());
		}).bounds(width - 104, 4, 100, 20).build());
	}
}
