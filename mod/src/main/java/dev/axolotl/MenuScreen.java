package dev.axolotl;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A card for every module, opened with Right Shift. */
public class MenuScreen extends Screen {
	private static final int CARD_W = 118, CARD_H = 62, GAP = 6;

	public MenuScreen() {
		super(Component.literal("Axolotl Client"));
	}

	private int columns() {
		return Math.max(2, Math.min(4, (width - 20) / (CARD_W + GAP)));
	}

	private int rows() {
		return (Module.values().length + columns() - 1) / columns();
	}

	private int left() {
		return (width - columns() * (CARD_W + GAP) + GAP) / 2;
	}

	private int top() {
		return Math.max(30, (height - rows() * (CARD_H + GAP) - 24) / 2);
	}

	@Override
	protected void init() {
		for (Module m : Module.values()) {
			int x = left() + m.ordinal() % columns() * (CARD_W + GAP);
			int y = top() + m.ordinal() / columns() * (CARD_H + GAP);
			addRenderableWidget(Button.builder(state(m), button -> {
				m.toggle();
				button.setMessage(state(m));
			}).bounds(x + 6, y + CARD_H - 22, CARD_W - 40, 18).build());
			addRenderableWidget(Button.builder(Component.literal("..."), button -> minecraft.setScreen(new OptionsScreen(m)))
					.bounds(x + CARD_W - 30, y + CARD_H - 22, 24, 18).build());
		}
		int y = top() + rows() * (CARD_H + GAP) + 2;
		addRenderableWidget(Button.builder(Component.literal("Move HUD"), button -> minecraft.setScreen(new MoveScreen()))
				.bounds(width / 2 - 104, y, 100, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
				.bounds(width / 2 + 4, y, 100, 20).build());
	}

	private static Component state(Module m) {
		return Component.literal(m.on() ? "§aON" : "§cOFF");
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		for (Module m : Module.values()) {
			int x = left() + m.ordinal() % columns() * (CARD_W + GAP);
			int y = top() + m.ordinal() / columns() * (CARD_H + GAP);
			g.fill(x, y, x + CARD_W, y + CARD_H, 0xE0221E2D);
			g.fill(x, y, x + CARD_W, y + 2, m.on() ? 0xFFF0B4DC : 0xFF4A4458);
		}
		super.render(g, mouseX, mouseY, delta);
		g.drawCenteredString(font, "§lAXOLOTL CLIENT", width / 2, top() - 16, 0xFFF0B4DC);
		for (Module m : Module.values()) {
			int x = left() + m.ordinal() % columns() * (CARD_W + GAP);
			int y = top() + m.ordinal() / columns() * (CARD_H + GAP);
			g.drawCenteredString(font, m.title, x + CARD_W / 2, y + 9, 0xFFFFFFFF);
			g.pose().pushMatrix();
			g.pose().translate(x + CARD_W / 2f, y + 24);
			g.pose().scale(0.75f, 0.75f);
			g.drawCenteredString(font, m.about, 0, 0, 0xFFB8B0C8);
			g.pose().popMatrix();
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
