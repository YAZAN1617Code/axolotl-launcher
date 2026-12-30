package dev.axolotl;

import java.util.Arrays;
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

	private static int page;

	// as many rows as the window holds; the rest are on further pages
	private int rows() {
		int fit = Math.max(1, (height - 56) / (CARD_H + GAP));
		return Math.min(fit, (Module.values().length + columns() - 1) / columns());
	}

	private int pages() {
		return (Module.values().length + rows() * columns() - 1) / (rows() * columns());
	}

	private Module[] shown() {
		int size = rows() * columns();
		int from = Math.min(page, pages() - 1) * size;
		return Arrays.copyOfRange(Module.values(), from, Math.min(Module.values().length, from + size));
	}

	private int left() {
		return (width - columns() * (CARD_W + GAP) + GAP) / 2;
	}

	private int top() {
		return Math.max(28, (height - rows() * (CARD_H + GAP) - 24) / 2);
	}

	@Override
	protected void init() {
		page = Math.min(page, pages() - 1);
		Module[] cards = shown();
		for (int i = 0; i < cards.length; i++) {
			Module m = cards[i];
			int x = left() + i % columns() * (CARD_W + GAP);
			int y = top() + i / columns() * (CARD_H + GAP);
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
		if (pages() > 1) {
			addRenderableWidget(Button.builder(Component.literal("<"), button -> turn(-1))
					.bounds(width / 2 - 128, y, 20, 20).build());
			addRenderableWidget(Button.builder(Component.literal(">"), button -> turn(1))
					.bounds(width / 2 + 108, y, 20, 20).build());
		}
	}

	private void turn(int by) {
		page = Math.floorMod(page + by, pages());
		rebuildWidgets();
	}

	private static Component state(Module m) {
		return Component.literal(m.on() ? "§aON" : "§cOFF");
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		Module[] cards = shown();
		for (int i = 0; i < cards.length; i++) {
			int x = left() + i % columns() * (CARD_W + GAP);
			int y = top() + i / columns() * (CARD_H + GAP);
			g.fill(x, y, x + CARD_W, y + CARD_H, 0xE0221E2D);
			g.fill(x, y, x + CARD_W, y + 2, cards[i].on() ? 0xFFF0B4DC : 0xFF4A4458);
		}
		super.render(g, mouseX, mouseY, delta);
		String header = "§lAXOLOTL CLIENT" + (pages() > 1 ? "  " + (page + 1) + "/" + pages() : "");
		for (int i = 0; i < cards.length; i++) {
			int x = left() + i % columns() * (CARD_W + GAP);
			int y = top() + i / columns() * (CARD_H + GAP);
			// the picture stands for the module; its name shows while pointing at it
			g.pose().pushMatrix();
			g.pose().translate(x + CARD_W / 2f - 16, y + 8);
			g.pose().scale(2, 2);
			g.renderItem(new ItemStack(icon(cards[i])), 0, 0);
			g.pose().popMatrix();
			if (mouseX >= x && mouseX < x + CARD_W && mouseY >= y && mouseY < y + CARD_H) {
				header = cards[i].title + " - " + cards[i].about;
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
			case APPLE -> Items.GOLDEN_APPLE;
			case CLEAN -> Items.GLASS;
			case VIEW -> Items.DIAMOND_SWORD;
			case TOTEM -> Items.TOTEM_OF_UNDYING;
			case ARMOR -> Items.DIAMOND_CHESTPLATE;
			case NODEATH -> Items.SKELETON_SKULL;
			case HOTBAR -> Items.LEVER;
			case BACTRO -> Items.LANTERN;
			case CROSSHAIR -> Items.TARGET;
			case NAMETAG -> Items.NAME_TAG;
			case BLUR -> Items.ENDER_PEARL;
		};
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
