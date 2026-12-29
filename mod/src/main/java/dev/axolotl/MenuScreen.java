package dev.axolotl;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The list of parts, opened with Right Shift. */
public class MenuScreen extends Screen {
	private static final String[] LABELS = {"FPS", "CPS", "Keystrokes", "Coordinates"};

	public MenuScreen() {
		super(Component.literal("Axolotl Client"));
	}

	@Override
	protected void init() {
		for (int i = 0; i < Settings.NAMES.length; i++) {
			String name = Settings.NAMES[i];
			String label = LABELS[i];
			addRenderableWidget(Button.builder(text(label, name), button -> {
				Settings.toggle(name);
				button.setMessage(text(label, name));
			}).bounds(width / 2 - 100, height / 4 + i * 24, 200, 20).build());
		}
		addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
				.bounds(width / 2 - 100, height / 4 + Settings.NAMES.length * 24 + 12, 200, 20).build());
	}

	private static Component text(String label, String name) {
		return Component.literal(label + ": " + (Settings.on(name) ? "ON" : "OFF"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
