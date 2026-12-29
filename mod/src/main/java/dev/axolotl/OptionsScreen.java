package dev.axolotl;

import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The settings of one module. */
public class OptionsScreen extends Screen {
	private final Module module;
	private int row;

	public OptionsScreen(Module module) {
		super(Component.literal(module.title));
		this.module = module;
	}

	@Override
	protected void init() {
		row = 0;
		if (module.onScreen()) {
			String color = module.id + ".color";
			option(() -> "Color: " + Hud.COLOR_NAMES[Math.floorMod(Settings.number(color, 0), Hud.COLORS.length)],
					() -> Settings.set(color, (Settings.number(color, 0) + 1) % Hud.COLORS.length));
			String background = module.id + ".background";
			option(() -> "Background: " + onOff(Settings.flag(background, true)),
					() -> Settings.set(background, !Settings.flag(background, true)));
			option(() -> "Reset position", module::reset);
		} else if (module == Module.ZOOM) {
			option(() -> "Zoom: " + Settings.number("zoom.power", 4) + "x",
					() -> Settings.set("zoom.power", Settings.number("zoom.power", 4) >= 8 ? 2 : Settings.number("zoom.power", 4) * 2));
		} else if (module == Module.BOOST) {
			for (int i = 0; i < Booster.PARTS.length; i++) {
				String part = Booster.PARTS[i], name = Booster.NAMES[i];
				option(() -> name + ": " + onOff(Booster.wants(part)), () -> {
					Settings.set("boost." + part, !Booster.wants(part));
					Booster.apply();
				});
			}
		}
		addRenderableWidget(Button.builder(Component.literal("Back"), button -> onClose())
				.bounds(width / 2 - 100, height - 28, 200, 20).build());
	}

	private static String onOff(boolean on) {
		return on ? "ON" : "OFF";
	}

	// two columns, so that long lists fit a small window
	private void option(Supplier<String> label, Runnable change) {
		int x = width / 2 - 154 + row % 2 * 156;
		int y = 40 + row / 2 * 24;
		row++;
		addRenderableWidget(Button.builder(Component.literal(label.get()), button -> {
			change.run();
			Settings.save();
			button.setMessage(Component.literal(label.get()));
		}).bounds(x, y, 152, 20).build());
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		g.drawCenteredString(font, module.title + (row == 0 ? " has no settings" : " settings"), width / 2, 20, 0xFFF0B4DC);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(new MenuScreen());
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
