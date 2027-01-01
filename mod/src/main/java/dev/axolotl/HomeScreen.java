package dev.axolotl;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

/**
 * The main menu in the launcher's look: a blurred lush cave that turns slowly,
 * between two black bars, and words that lie on it like shadows and light up
 * under the mouse.
 */
public class HomeScreen extends Screen {
	private static Picture icon;

	/** One word to press; its button takes the clicks and draws nothing itself. */
	private static final class Word {
		Button button;
		String about;
		float size, grown = 1, lit;
		// the words of the big column make room for each other
		boolean column;
	}

	private final List<Word> words = new ArrayList<>();
	private String[] panel;
	private long last;

	public HomeScreen() {
		super(Component.literal("Axolotl Client"));
	}

	private int bar() {
		return height * 11 / 100;
	}

	@Override
	protected void init() {
		if (icon == null) {
			icon = Picture.own("icon");
		}
		words.clear();
		int right = width - width * 18 / 100, left = width * 11 / 100;
		big("Play", "Your own worlds", right, 0.29f, 3.2f, () -> minecraft.setScreen(new SelectWorldScreen(this)));
		big("Multiplayer", "Join a server", right, 0.46f, 2.2f, () -> minecraft.setScreen(new JoinMultiplayerScreen(this)));
		big("Settings", "Video, sound and keys", right, 0.61f, 2.2f, () -> minecraft.setScreen(
				new net.minecraft.client.gui.screens.options.OptionsScreen(this, minecraft.options)));
		big("Axolotl Mods", "Turn the client's mods on and off", right, 0.75f, 1.7f,
				() -> minecraft.setScreen(new MenuScreen()));
		word("Store", "Coming soon", left, (int) (height * 0.50f), 1.6f,
				() -> show("Store", "Nothing here yet.", "It is coming soon."));
		word("Credits", "Who made this", left, (int) (height * 0.62f), 1.6f,
				() -> show("Credits", "Axolotl Launcher, made for YAZAN with Claude",
						"Shield Fix and Crosshair Addons: after Walksy (MIT)", "Armor HUD: after uku's Armor HUD (MIT)"));
		word("Quit", "Close the game", width - 30, height - bar() / 2, 1, () -> minecraft.stop());
		word("Original menu", "The game's own menu", width - 50, bar() / 2, 1, () -> {
			Settings.set("menu.custom", false);
			Settings.save();
			minecraft.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
		});
	}

	// pressing the same word again closes the panel
	private void show(String... lines) {
		panel = panel != null && panel[0].equals(lines[0]) ? null : lines;
	}

	private void big(String label, String about, int x, float at, float size, Runnable run) {
		float scale = Math.min(size, width * 0.30f / font.width(label));
		word(label, about, x, (int) (height * at), scale, run).column = true;
	}

	private Word word(String label, String about, int x, int y, float size, Runnable run) {
		int w = (int) (font.width(label) * size) + 8, h = (int) (9 * size) + 4;
		Word word = new Word();
		word.button = Button.builder(Component.literal(label), b -> run.run()).bounds(x - w / 2, y - h / 2, w, h).build();
		word.about = about;
		word.size = size;
		addWidget(word.button);
		words.add(word);
		return word;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		int bar = bar();
		g.fill(0, 0, width, height, 0xFF050505);
		CavePanorama.draw(g, 0, bar, width, height - bar);
		g.fill(0, bar, width, height - bar, 0x30000000);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		if (icon != null) {
			int size = width / 7;
			Compat.picture(g, icon.id(), width * 11 / 100 - size / 2, bar() + 4, size, size);
		}
		long now = System.nanoTime();
		float step = (float) (1 - Math.exp(-Math.min(now - last, 200_000_000L) / 80_000_000.0));
		last = now;
		// the build machine has no mouse: it points at Multiplayer
		if (System.getenv("AXOLOTL_CHECK") != null) {
			mouseX = width - width * 18 / 100;
			mouseY = height * 46 / 100;
		}
		float[] extra = new float[words.size()];
		for (int i = 0; i < words.size(); i++) {
			Word word = words.get(i);
			boolean over = word.button.isMouseOver(mouseX, mouseY) || word.button.isFocused();
			word.lit += ((over ? 1 : 0) - word.lit) * step;
			// like a dock: a word near the mouse grows, and the others make room
			float centre = word.button.getY() + word.button.getHeight() / 2f;
			float near = !word.column || Math.abs(mouseX - (word.button.getX() + word.button.getWidth() / 2f)) > width * 0.18f
					? 0 : Math.max(0, 1 - Math.abs(mouseY - centre) / (height * 0.2f));
			float wanted = 1 + 0.35f * near * near * (3 - 2 * near) + (word.column ? 0 : 0.15f * word.lit);
			word.grown += (wanted - word.grown) * step;
			extra[i] = word.column ? (word.grown - 1) * 9 * word.size + 11 * word.lit : 0;
		}
		for (int i = 0; i < words.size(); i++) {
			Word word = words.get(i);
			float push = 0;
			for (int j = 0; word.column && j < words.size(); j++) {
				push += j < i ? extra[j] / 2 : j > i ? -extra[j] / 2 : 0;
			}
			String label = word.button.getMessage().getString();
			float scale = Math.min(word.size * word.grown, (width * 0.34f - 6) / font.width(label));
			float x = word.button.getX() + word.button.getWidth() / 2f;
			float y = word.button.getY() + word.button.getHeight() / 2f + push - (word.column ? 5 * word.lit : 0);
			glowing(g, label, x, y, scale, word.lit);
			int alpha = (int) (word.lit * 255);
			if (alpha > 8) {
				// the words in the black bars say what they do beside the bar
				boolean low = y > height - bar(), high = y < bar();
				float ay = low ? y - 14 : high ? y + 14 : y + 5 * scale + 6;
				float ax = Math.max(font.width(word.about) / 2f + 2, Math.min(width - font.width(word.about) / 2f - 2, x));
				text(g, word.about, ax, ay, 1, alpha << 24 | 0xF4D9F7, true);
			}
		}
		if (panel != null) {
			panel(g);
		}
	}

	private void panel(GuiGraphics g) {
		int w = Math.min(width - 20, 280), h = 14 + panel.length * 13;
		int x = (width - w) / 2, y = (height - h) / 2;
		g.fill(x, y, x + w, y + h, 0xE0101014);
		g.fill(x, y, x + w, y + 1, 0xFFB55EC8);
		for (int i = 0; i < panel.length; i++) {
			g.drawCenteredString(font, panel[i], width / 2, y + 8 + i * 13, i == 0 ? 0xFFF0B4DC : 0xFFE8E8E8);
		}
	}

	// a shadow of a word until the mouse comes; then it is bright, with a halo
	private void glowing(GuiGraphics g, String label, float x, float y, float scale, float lit) {
		if (lit > 0.03f) {
			for (int ring = 3; ring >= 1; ring--) {
				int alpha = (int) (lit * (ring == 1 ? 70 : ring == 2 ? 38 : 18));
				if (alpha < 5) {
					continue;
				}
				for (int side = 0; side < 8; side++) {
					double turn = side * Math.PI / 4;
					float reach = ring * Math.max(1, scale * 0.6f);
					text(g, label, x + (float) Math.cos(turn) * reach, y + (float) Math.sin(turn) * reach, scale,
							alpha << 24 | 0xF29BFF, false);
				}
			}
		}
		text(g, label, x + scale, y + scale, scale, (int) (0x90 * (1 - lit)) << 24 | 0x000000, false);
		text(g, label, x, y, scale, mix(0x8CD6DCD8, 0xFFFFFFFF, lit), false);
	}

	private void text(GuiGraphics g, String text, float x, float y, float scale, int color, boolean shadow) {
		// the game draws an almost see-through colour as a solid one
		if (color >>> 24 < 5) {
			return;
		}
		Compat.push(g, x - font.width(text) * scale / 2, y - 4 * scale, scale);
		g.drawString(font, text, 0, 0, color, shadow);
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
