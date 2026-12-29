package dev.axolotl;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A card for every module, opened with Right Shift. */
public class MenuScreen extends Screen {
	private static final int CARD_W = 74, CARD_H = 66, GAP = 6;

	public MenuScreen() {
		super(Component.literal("Axolotl Client"));
	}

	private int columns() {
		return Math.max(2, Math.min(5, (width - 20) / (CARD_W + GAP)));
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
			}).bounds(x + 4, y + CARD_H - 22, CARD_W - 30, 18).build());
			addRenderableWidget(Button.builder(Component.literal("..."), button -> minecraft.setScreen(new OptionsScreen(m)))
					.bounds(x + CARD_W - 24, y + CARD_H - 22, 20, 18).build());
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
		String header = "§lAXOLOTL CLIENT";
		for (Module m : Module.values()) {
			int x = left() + m.ordinal() % columns() * (CARD_W + GAP);
			int y = top() + m.ordinal() / columns() * (CARD_H + GAP);
			// the picture stands for the module; its name shows while pointing at it
			g.pose().pushMatrix();
			g.pose().translate(x + CARD_W / 2f - 16, y + 8);
			g.pose().scale(2, 2);
			g.renderItem(new ItemStack(icon(m)), 0, 0);
			g.pose().popMatrix();
			if (mouseX >= x && mouseX < x + CARD_W && mouseY >= y && mouseY < y + CARD_H) {
				header = m.title + " - " + m.about;
			}
		}
		g.drawCenteredString(font, header, width / 2, top() - 16, 0xFFF0B4DC);
	}

	private static Item icon(Module m) {
		return switch (m) {
			case FPS -> Items.CLOCK;
			case CPS -> Items.IRON_SWORD;
			case COORDS -> Items.COMPASS;
			case KEYS -> Items.STONE_BUTTON;
			case SHIELD -> Items.SHIELD;
			case ZOOM -> Items.SPYGLASS;
			case SPRINT -> Items.FEATHER;
			case BOOST -> Items.FIREWORK_ROCKET;
			case HURTCAM -> Items.REDSTONE;
			case LOWFIRE -> Items.FLINT_AND_STEEL;
		};
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
