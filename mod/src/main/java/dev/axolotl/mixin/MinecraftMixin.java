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
import net.minecraft.server.MinecraftServer;
//#if MC >= 12111
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
//#endif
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
		} else if (axolotl$ticks == 300) {
			//#if MC >= 12111
			if (System.getenv("AXOLOTL_WORLD") != null) {
				// a real world, to look at what is only drawn there
				mc.options.pauseOnLostFocus = false;
				mc.createWorldOpenFlows().createFreshLevel("axolotl-check", MinecraftServer.DEMO_SETTINGS,
						WorldOptions.DEMO_OPTIONS, WorldPresets::createNormalWorldDimensions, new TitleScreen());
				return;
			}
			//#endif
			System.out.println("AXOLOTL CHECK PASSED");
			mc.stop();
		} else if (axolotl$ticks > 300) {
			axolotl$inWorld(mc);
		}
	}

	@Unique
	private int axolotl$world;

	@Unique
	private void axolotl$inWorld(Minecraft mc) {
		if (mc.level != null && mc.player != null && mc.getSingleplayerServer() != null) {
			axolotl$world++;
		}
		if (axolotl$world == 60) {
			Settings.set("hitbox.on", true);
			MinecraftServer server = mc.getSingleplayerServer();
			server.execute(() -> {
				for (String command : new String[] {"time set day", "weather clear", "execute at @p run tp @p ~ ~ ~ 0 0",
						"execute at @p run fill ~-4 ~ ~-1 ~4 ~4 ~9 air", "execute at @p run fill ~-4 ~-1 ~-1 ~4 ~-1 ~9 stone",
						"execute at @p run summon husk ~ ~ ~2.5 {NoAI:1b,Silent:1b}",
						"execute at @p run summon cow ~2 ~ ~5 {NoAI:1b,Silent:1b}", "effect give @p speed 90",
						"effect give @p strength 45"}) {
					server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
				}
			});
		} else if (axolotl$world == 200) {
			mc.setScreen(null);
		} else if (axolotl$world == 220) {
			Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), message -> System.out.println("AXOLOTL SHOT"));
		} else if (axolotl$world == 240) {
			System.out.println("AXOLOTL CHECK PASSED");
			mc.stop();
		}
		if (axolotl$ticks > 4000) {
			System.out.println("AXOLOTL WORLD did not load, screen " + mc.screen);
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
