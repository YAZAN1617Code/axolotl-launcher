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
	private final List<Float> lit = new ArrayList<>();
	// the two small ones, in the black bars
	private final List<Button> small = new ArrayList<>();
	private final float[] smallLit = new float[2];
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
		lit.clear();
		small.clear();
		word("Play", 0.29f, 3.2f, () -> minecraft.setScreen(new SelectWorldScreen(this)));
		word("Multiplayer", 0.46f, 2.2f, () -> minecraft.setScreen(new JoinMultiplayerScreen(this)));
		word("Settings", 0.61f, 2.2f, () -> minecraft.setScreen(
				new net.minecraft.client.gui.screens.options.OptionsScreen(this, minecraft.options)));
		word("Axolotl Mods", 0.74f, 1.7f, () -> minecraft.setScreen(new MenuScreen()));
		int h = Math.min(20, Math.max(14, bar() - 6));
		small("Quit", width - 54, height - (bar() + h) / 2, 50, h, () -> minecraft.stop());
		small("Original menu", width - 94, (bar() - h) / 2, 90, h, () -> {
			Settings.set("menu.custom", false);
			Settings.save();
			minecraft.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
		});
	}

	private void small(String label, int x, int y, int w, int h, Runnable run) {
		Button button = Button.builder(Component.literal(label), b -> run.run()).bounds(x, y, w, h).build();
		addWidget(button);
		small.add(button);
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
		lit.add(0f);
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
			float push = 0;
			for (int j = 0; j < words.size(); j++) {
				push += j < i ? extra[j] / 2 : j > i ? -extra[j] / 2 : 0;
			}
			float wide = Math.min(width * 0.29f * grown.get(i), width * 0.33f);
			float scale = Math.min(sizes.get(i) * grown.get(i), (wide - 12) / font.width(label));
			float high = 9 * scale + 8;
			float centre = button.getY() + button.getHeight() / 2f + push;
			boolean over = button.isMouseOver(mouseX, mouseY) || button.isFocused();
			lit.set(i, lit.get(i) + ((over ? 1 : 0) - lit.get(i)) * step);
			shade(g, middle - wide / 2, centre - high / 2, wide, high, lit.get(i));
			label(g, label, middle, centre, scale, lit.get(i));
		}
		for (int i = 0; i < small.size(); i++) {
			Button button = small.get(i);
			boolean over = button.isMouseOver(mouseX, mouseY) || button.isFocused();
			smallLit[i] += ((over ? 1 : 0) - smallLit[i]) * step;
			shade(g, button.getX(), button.getY(), button.getWidth(), button.getHeight(), smallLit[i]);
			label(g, button.getMessage().getString(), button.getX() + button.getWidth() / 2f,
					button.getY() + button.getHeight() / 2f, 1, smallLit[i]);
		}
	}

	// a shadow with soft corners that turns white as the mouse comes onto it
	private static void shade(GuiGraphics g, float x, float y, float w, float h, float white) {
		int left = Math.round(x), top = Math.round(y), right = Math.round(x + w), bottom = Math.round(y + h);
		rounded(g, left + 2, top + 3, right + 2, bottom + 3, 0x50000000);
		rounded(g, left, top, right, bottom, mix(0x90000000, 0xF5FFFFFF, white));
	}

	private static void rounded(GuiGraphics g, int left, int top, int right, int bottom, int color) {
		g.fill(left + 2, top, right - 2, top + 1, color);
		g.fill(left + 1, top + 1, right - 1, top + 2, color);
		g.fill(left, top + 2, right, bottom - 2, color);
		g.fill(left + 1, bottom - 2, right - 1, bottom - 1, color);
		g.fill(left + 2, bottom - 1, right - 2, bottom, color);
	}

	// white words on the shadow, dark ones once it is white
	private void label(GuiGraphics g, String text, float x, float y, float scale, float white) {
		Compat.push(g, x - font.width(text) * scale / 2, y - 4 * scale, scale);
		g.drawString(font, text, 0, 0, mix(0xFFFFFFFF, 0xFF3A1845, white), white < 0.5f);
		Compat.pop(g);
	}

	private static int mix(int from, int to, float share) {
		int out = 0;
		for (int shift = 0; shift < 32; shift += 8) {
			int a = from >>> shift & 255, b = to >>> shift & 255;
			out |= Math.round(a + (b - a) * share) << shift;
		}
		return out;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}
}
