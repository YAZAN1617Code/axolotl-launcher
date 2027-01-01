package dev.axolotl.mixin;

//#if MC >= 12106
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
//#endif
import dev.axolotl.HomeScreen;
import dev.axolotl.MenuScreen;
import dev.axolotl.MotionBlur;
import dev.axolotl.MoveScreen;
import dev.axolotl.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Swaps the title screen for ours when the player wants the launcher's look. */
@Mixin(Minecraft.class)
public class MinecraftMixin {
	@Shadow
	public Screen screen;

	@Unique
	private int axolotl$ticks;

	// the build machine starts the game once: every hook must fit, and the menu must draw
	@Inject(method = "tick", at = @At("HEAD"))
	private void axolotl$check(CallbackInfo info) {
		Minecraft mc = (Minecraft) (Object) this;
		if (System.getenv("AXOLOTL_CHECK") == null || mc.getOverlay() != null) {
			return;
		}
		axolotl$ticks++;
		if (axolotl$ticks == 1) {
			// with other people's mods in, only ours are judged: theirs load as the game needs them
			if (!"replay".equals(System.getenv("AXOLOTL_CHECK"))) {
				MixinEnvironment.getCurrentEnvironment().audit();
			}
			//#if MC >= 12106
			for (int i = 0; i < MotionBlur.STRENGTHS.length; i++) {
				System.out.println("AXOLOTL BLUR " + i + " " + MotionBlur.apply(i, GraphicsResourceAllocator.UNPOOLED));
			}
			//#endif
			mc.setScreen(new MenuScreen());
		} else if (axolotl$ticks == 100) {
			Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), message -> System.out.println("AXOLOTL SHOT"));
		} else if (axolotl$ticks == 150) {
			mc.setScreen(new HomeScreen());
		} else if (axolotl$ticks == 250) {
			Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), message -> System.out.println("AXOLOTL SHOT"));
		} else if (axolotl$ticks == 260) {
			mc.setScreen(new MoveScreen());
		} else if (axolotl$ticks == 285) {
			Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), message -> System.out.println("AXOLOTL SHOT"));
		} else if (axolotl$ticks == 290) {
			// every cape is painted once, so a mistake in one shows here
			for (int i = 0; i < dev.axolotl.Capes.NAMES.length; i++) {
				System.out.println("AXOLOTL CAPE " + dev.axolotl.Capes.texture(i));
			}
			mc.setScreen(new dev.axolotl.OptionsScreen(dev.axolotl.Module.CAPE));
		} else if (axolotl$ticks == 300) {
			System.out.println("AXOLOTL CHECK PASSED");
			mc.stop();
		}
	}

	@Inject(method = "setScreen", at = @At("TAIL"))
	private void axolotl$home(Screen next, CallbackInfo info) {
		Minecraft mc = (Minecraft) (Object) this;
		if (screen instanceof TitleScreen && !mc.isDemo() && Settings.flag("menu.custom", true)) {
			mc.setScreen(new HomeScreen());
		}
	}
}
