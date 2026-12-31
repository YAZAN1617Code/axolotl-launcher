package dev.axolotl;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

/**
 * The main menu in the launcher's look: a purple side with the axolotl, a lush
 * cave between two black bars, and large words to press on the right.
 */
public class HomeScreen extends Screen {
	private static final int PURPLE = 0xFFB55EC8;
	private static Picture icon, own;
	private static boolean loaded;

	// the large words: each is a button that draws nothing itself
	private final List<Button> words = new ArrayList<>();
	private final List<Float> sizes = new ArrayList<>();

	public HomeScreen() {
		super(Component.literal("Axolotl Client"));
	}

	private static void load() {
		if (loaded) {
			return;
		}
		loaded = true;
		icon = Picture.own("icon");
		// the player's own screenshot, if one was put there, replaces the drawn cave
		Path file = Path.of("config", "axolotl-menu.png").toAbsolutePath();
		if (Files.exists(file)) {
			try (InputStream in = Files.newInputStream(file)) {
				own = Picture.load("menu", in);
			} catch (IOException ignored) {
				// the drawn cave stays
			}
		}
	}

	private int side() {
		return width / 5;
	}

	private int bar() {
		return height * 11 / 100;
	}

	@Override
	protected void init() {
		load();
		words.clear();
		sizes.clear();
		word("Play", 0.29f, 3.2f, () -> minecraft.setScreen(new SelectWorldScreen(this)));
		word("Multiplayer", 0.46f, 2.2f, () -> minecraft.setScreen(new JoinMultiplayerScreen(this)));
		word("Settings", 0.61f, 2.2f, () -> minecraft.setScreen(
				new net.minecraft.client.gui.screens.options.OptionsScreen(this, minecraft.options)));
		word("Axolotl Mods", 0.74f, 1.7f, () -> minecraft.setScreen(new MenuScreen()));
		int h = Math.min(20, Math.max(14, bar() - 6));
		addRenderableWidget(Button.builder(Component.literal("Quit"), button -> minecraft.stop())
				.bounds(width - 54, height - (bar() + h) / 2, 50, h).build());
		addRenderableWidget(Button.builder(Component.literal("Original menu"), button -> {
			Settings.set("menu.custom", false);
			Settings.save();
			minecraft.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
		}).bounds(width - 94, (bar() - h) / 2, 90, h).build());
	}

	private void word(String label, float at, float size, Runnable run) {
		int column = width * 28 / 100;
		float scale = Math.min(size, (column - 8f) / font.width(label));
		int w = (int) (font.width(label) * scale) + 8, h = (int) (9 * scale) + 6;
		int middle = width - width * 17 / 100;
		Button button = Button.builder(Component.literal(label), b -> run.run())
				.bounds(middle - w / 2, (int) (height * at) - h / 2, w, h).build();
		addWidget(button);
		words.add(button);
		sizes.add(scale);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		int side = side(), bar = bar();
		g.fill(0, 0, width, height, 0xFF050505);
		if (own != null) {
			// filling the space, cut at the edges rather than stretched
			float scale = Math.max((width - side) / (float) own.width(), (height - 2 * bar) / (float) own.height());
			int w = (int) Math.ceil(own.width() * scale), h = (int) Math.ceil(own.height() * scale);
			g.enableScissor(side, bar, width, height - bar);
			Compat.picture(g, own.id(), side + (width - side - w) / 2, bar + (height - 2 * bar - h) / 2, w, h);
			g.disableScissor();
		} else {
			CaveScene.draw(g, side, bar, width, height - bar);
		}
		g.fill(side, bar, width, height - bar, 0x30000000);
		g.fill(0, 0, side, height, PURPLE);
		if (icon != null) {
			int size = side * 4 / 5;
			Compat.picture(g, icon.id(), (side - size) / 2, 4, size, size);
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		for (int i = 0; i < words.size(); i++) {
			Button button = words.get(i);
			boolean over = button.isMouseOver(mouseX, mouseY) || button.isFocused();
			float scale = sizes.get(i);
			String label = button.getMessage().getString();
			Compat.push(g, button.getX() + (over ? 1 : 4), button.getY() + 3, scale);
			g.drawString(font, label, 0, 0, over ? 0xFFF0B4DC : 0xFFFFFFFF, true);
			Compat.pop(g);
			if (over) {
				g.fill(button.getX() + 2, button.getY() + button.getHeight() - 1,
						button.getX() + button.getWidth() - 2, button.getY() + button.getHeight(), PURPLE);
			}
		}
		// the build machine looks at the crosshair icons here, having no world to show them in
		if (System.getenv("AXOLOTL_CHECK") != null) {
			CrosshairAddons.preview(g, side() / 2 - 7, height / 2);
		}
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}
}
