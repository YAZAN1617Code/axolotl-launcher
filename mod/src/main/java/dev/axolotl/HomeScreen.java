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
	private final List<Float> grown = new ArrayList<>();
	private long last;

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
		grown.clear();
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
		grown.add(1f);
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
		g.fill(side, bar, width, height - bar, 0x12000000);
		g.fill(0, 0, side, height, PURPLE);
		if (icon != null) {
			int size = side * 4 / 5;
			Compat.picture(g, icon.id(), (side - size) / 2, 4, size, size);
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		dock(g, mouseX, mouseY);
		// the build machine looks at the crosshair icons here, having no world to show them in
		if (System.getenv("AXOLOTL_CHECK") != null) {
			CrosshairAddons.preview(g, side() / 2 - 7, height / 2);
		}
	}

	// like a dock: the words near the mouse grow, and the others make room
	private void dock(GuiGraphics g, int mouseX, int mouseY) {
		long now = System.nanoTime();
		float step = (float) (1 - Math.exp(-Math.min(now - last, 200_000_000L) / 70_000_000.0));
		last = now;
		int middle = width - width * 17 / 100;
		if (System.getenv("AXOLOTL_CHECK") != null) {
			mouseX = middle;
			mouseY = height * 46 / 100;
		}
		float[] extra = new float[words.size()];
		for (int i = 0; i < words.size(); i++) {
			Button button = words.get(i);
			float centre = button.getY() + button.getHeight() / 2f;
			float near = Math.abs(mouseX - middle) > width * 0.18f ? 0
					: Math.max(0, 1 - Math.abs(mouseY - centre) / (height * 0.2f));
			if (button.isFocused()) {
				near = 1;
			}
			float wanted = 1 + 0.4f * near * near * (3 - 2 * near);
			grown.set(i, grown.get(i) + (wanted - grown.get(i)) * step);
			extra[i] = (grown.get(i) - 1) * 9 * sizes.get(i);
		}
		for (int i = 0; i < words.size(); i++) {
			Button button = words.get(i);
			String label = button.getMessage().getString();
			float scale = Math.min(sizes.get(i) * grown.get(i), (width * 0.34f - 6) / font.width(label));
			float push = 0;
			for (int j = 0; j < words.size(); j++) {
				push += j < i ? extra[j] / 2 : j > i ? -extra[j] / 2 : 0;
			}
			float x = middle - font.width(label) * scale / 2;
			float y = button.getY() + button.getHeight() / 2f - 4 * scale + push;
			boolean over = button.isMouseOver(mouseX, mouseY) || button.isFocused();
			Compat.push(g, x, y, scale);
			g.drawString(font, label, 0, 0, over ? 0xFFF0B4DC : 0xFFFFFFFF, true);
			Compat.pop(g);
			if (over) {
				int bottom = (int) (y + 9 * scale) + 1;
				g.fill((int) x, bottom, (int) (x + font.width(label) * scale), bottom + 1, PURPLE);
			}
		}
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}
}
