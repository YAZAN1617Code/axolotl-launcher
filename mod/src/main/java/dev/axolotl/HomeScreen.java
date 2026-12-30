package dev.axolotl;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** The main menu in the launcher's look. */
public class HomeScreen extends Screen {
	private static final Identifier LOGO = Identifier.fromNamespaceAndPath("axolotl", "logo");
	private static int logoWidth, logoHeight;

	public HomeScreen() {
		super(Component.literal("Axolotl Client"));
	}

	private static void loadLogo() {
		if (logoWidth != 0) {
			return;
		}
		logoWidth = -1;
		try (InputStream in = HomeScreen.class.getResourceAsStream("/axolotl/logo.png")) {
			if (in != null) {
				NativeImage image = NativeImage.read(in);
				logoWidth = image.getWidth();
				logoHeight = image.getHeight();
				net.minecraft.client.Minecraft.getInstance().getTextureManager()
						//#if MC >= 12105
						.register(LOGO, new DynamicTexture(() -> "axolotl logo", image));
						//#else
						.register(LOGO, new DynamicTexture(image));
						//#endif
			}
		} catch (IOException ignored) {
			// the name is written as text instead
		}
	}

	@Override
	protected void init() {
		loadLogo();
		int x = width / 2 - 100;
		int y = height / 2 - 12;
		add("Singleplayer", x, y, 200, () -> minecraft.setScreen(new SelectWorldScreen(this)));
		add("Multiplayer", x, y + 24, 200, () -> minecraft.setScreen(new JoinMultiplayerScreen(this)));
		add("Axolotl Mods", x, y + 48, 200, () -> minecraft.setScreen(new MenuScreen()));
		add("Options", x, y + 72, 98, () -> minecraft.setScreen(
				new net.minecraft.client.gui.screens.options.OptionsScreen(this, minecraft.options)));
		add("Quit", x + 102, y + 72, 98, () -> minecraft.stop());
		add("Original menu", width - 104, 4, 100, () -> {
			Settings.set("menu.custom", false);
			Settings.save();
			minecraft.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
		});
	}

	private void add(String label, int x, int y, int w, Runnable run) {
		addRenderableWidget(Button.builder(Component.literal(label), button -> run.run()).bounds(x, y, w, 20).build());
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		g.fillGradient(0, 0, width, height, 0xFFA2559F, 0xFF2A1030);
		long now = System.currentTimeMillis();
		for (int i = 0; i < 40; i++) {
			int size = 1 + i % 3;
			int x = (int) ((i * 97L + 13) % Math.max(1, width));
			int y = height - (int) ((now / (30 + i % 5 * 12) + i * 53L) % Math.max(1, height));
			g.fill(x, y, x + size, y + size, 0x50FFFFFF);
		}
		for (int x = 0; x < width; x += 16) {
			g.fill(x, height - 16, x + 16, height, (x / 16 * 7) % 5 == 0 ? 0xFF6E5478 : 0xFFD9C98E);
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		if (logoWidth > 0) {
			int w = Math.min(192, width - 20);
			int h = w * logoHeight / logoWidth;
			int y = Math.max(4, (height / 2 - 12 - h) / 2);
			Compat.picture(g, LOGO, (width - w) / 2, y, w, h);
		} else {
			g.drawCenteredString(font, "§lAXOLOTL CLIENT", width / 2, height / 4, 0xFFF0B4DC);
		}
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}
}
