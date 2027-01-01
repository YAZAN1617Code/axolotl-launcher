package dev.axolotl;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The mod menu: groups on the left, a search box, and a card for every module. */
public class MenuScreen extends Screen {
	private static final String[] GROUPS = {"All", "HUD", "PvP", "Visual", "Speed"};
	private static final int SIDE = 76, CARD_W = 90, CARD_H = 64, GAP = 6;
	private static int group, page;
	private static String query = "";

	private final List<Button> cardButtons = new ArrayList<>();
	private List<Module> found = new ArrayList<>();
	private int panelX, panelY, panelW, panelH, columns, rows;
	private Button back, next;

	public MenuScreen() {
		super(Component.literal("Axolotl Client"));
	}

	private static int group(Module m) {
		return switch (m) {
			case FPS, CPS, COORDS, KEYS, ARMOR, PING, APPLE, EFFECTS -> 1;
			case SHIELD, TOTEM, HOTBAR, CROSSHAIR, SPRINT, NAMETAG, HITBOX -> 2;
			case ZOOM, HURTCAM, LOWFIRE, CLEAN, VIEW, NODEATH, BACTRO, BLUR -> 3;
			case BOOST -> 4;
		};
	}

	@Override
	protected void init() {
		columns = Math.max(2, Math.min(4, (width - SIDE - 24) / (CARD_W + GAP)));
		rows = Math.max(1, Math.min(3, (height - 66) / (CARD_H + GAP)));
		panelW = SIDE + columns * (CARD_W + GAP) + GAP + 4;
		panelH = 30 + rows * (CARD_H + GAP) + 26;
		panelX = (width - panelW) / 2;
		panelY = Math.max(2, (height - panelH) / 2);

		for (int i = 0; i < GROUPS.length; i++) {
			int which = i;
			addRenderableWidget(Button.builder(Component.literal(GROUPS[i]), button -> {
				group = which;
				page = 0;
				cards();
			}).bounds(panelX + 6, panelY + 30 + i * 21, SIDE - 12, 19).build());
		}
		addRenderableWidget(Button.builder(Component.literal("Move HUD"), button -> minecraft.setScreen(new MoveScreen()))
				.bounds(panelX + 6, panelY + panelH - 45, SIDE - 12, 19).build());
		addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
				.bounds(panelX + 6, panelY + panelH - 24, SIDE - 12, 19).build());

		EditBox search = new EditBox(font, panelX + SIDE + 6, panelY + 8, columns * (CARD_W + GAP) - GAP - 2, 16,
				Component.literal("Search"));
		search.setValue(query);
		search.setHint(Component.literal("Search mods..."));
		search.setResponder(text -> {
			query = text;
			page = 0;
			cards();
		});
		addRenderableWidget(search);
		setInitialFocus(search);

		int bottom = panelY + panelH - 24;
		back = addRenderableWidget(Button.builder(Component.literal("<"), button -> turn(-1))
				.bounds(panelX + SIDE + 6, bottom, 20, 19).build());
		next = addRenderableWidget(Button.builder(Component.literal(">"), button -> turn(1))
				.bounds(panelX + panelW - 30, bottom, 20, 19).build());
		cards();
	}

	private int pages() {
		return Math.max(1, (found.size() + columns * rows - 1) / (columns * rows));
	}

	private void turn(int by) {
		page = Math.floorMod(page + by, pages());
		cards();
	}

	private List<Module> shown() {
		int size = columns * rows;
		return found.subList(Math.min(found.size(), page * size), Math.min(found.size(), (page + 1) * size));
	}

	private int cardX(int i) {
		return panelX + SIDE + 6 + i % columns * (CARD_W + GAP);
	}

	private int cardY(int i) {
		return panelY + 30 + i / columns * (CARD_H + GAP);
	}

	// only the cards change while typing, so the search box keeps the keyboard
	private void cards() {
		cardButtons.forEach(this::removeWidget);
		cardButtons.clear();
		String typed = query.trim().toLowerCase(Locale.ROOT);
		List<Module> starts = new ArrayList<>(), holds = new ArrayList<>();
		for (Module m : Module.values()) {
			if (!m.here() || group != 0 && group(m) != group) {
				continue;
			}
			String name = m.title.toLowerCase(Locale.ROOT);
			if (name.startsWith(typed)) {
				starts.add(m);
			} else if (name.contains(typed)) {
				holds.add(m);
			}
		}
		found = starts.isEmpty() ? holds : starts;
		page = Math.min(page, pages() - 1);
		List<Module> cards = shown();
		for (int i = 0; i < cards.size(); i++) {
			Module m = cards.get(i);
			cardButtons.add(addRenderableWidget(Button.builder(state(m), button -> {
				m.toggle();
				button.setMessage(state(m));
			}).bounds(cardX(i) + 3, cardY(i) + CARD_H - 19, CARD_W - 25, 16).build()));
			cardButtons.add(addRenderableWidget(Button.builder(Component.literal("..."),
					button -> minecraft.setScreen(new OptionsScreen(m)))
					.bounds(cardX(i) + CARD_W - 20, cardY(i) + CARD_H - 19, 17, 16).build()));
		}
		back.visible = next.visible = pages() > 1;
	}

	private static Component state(Module m) {
		return Component.literal(m.on() ? "\u00a7aON" : "\u00a7cOFF");
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, width, height, 0x60000000);
		g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xF0181420);
		g.fill(panelX, panelY, panelX + SIDE, panelY + panelH, 0xF0251A33);
		g.fillGradient(panelX, panelY, panelX + panelW, panelY + 2, 0xFFF0B4DC, 0xFFA855F7);
		List<Module> cards = shown();
		for (int i = 0; i < cards.size(); i++) {
			int x = cardX(i), y = cardY(i);
			boolean on = cards.get(i).on();
			boolean over = mouseX >= x && mouseX < x + CARD_W && mouseY >= y && mouseY < y + CARD_H;
			g.fill(x, y, x + CARD_W, y + CARD_H, over ? 0xFF3A2D4F : on ? 0xFF2E2340 : 0xFF221D2C);
			g.fill(x, y + CARD_H - 1, x + CARD_W, y + CARD_H, on ? 0xFFF0B4DC : 0xFF4A4458);
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		g.drawCenteredString(font, "\u00a7lAXOLOTL", panelX + SIDE / 2, panelY + 11, 0xFFF0B4DC);
		String tip = null;
		List<Module> cards = shown();
		for (int i = 0; i < cards.size(); i++) {
			Module m = cards.get(i);
			int x = cardX(i), y = cardY(i);
			Compat.item(g, new ItemStack(icon(m)), x + CARD_W / 2f - 12, y + 4, 1.5f);
			float scale = Math.min(1f, (CARD_W - 6f) / font.width(m.title));
			Compat.push(g, x + CARD_W / 2f, y + 32, scale);
			g.drawCenteredString(font, m.title, 0, 0, 0xFFFFFFFF);
			Compat.pop(g);
			if (mouseX >= x && mouseX < x + CARD_W && mouseY >= y && mouseY < y + CARD_H) {
				tip = m.about;
			}
		}
		int middle = panelX + SIDE + (panelW - SIDE) / 2;
		String foot = tip != null ? tip : found.isEmpty() ? "Nothing found" : (page + 1) + " / " + pages();
		g.drawCenteredString(font, foot, middle, panelY + panelH - 18, 0xFFC8BED8);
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
			case PING -> Items.REPEATER;
			case HITBOX -> Items.ARMOR_STAND;
			case EFFECTS -> Items.POTION;
		};
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
