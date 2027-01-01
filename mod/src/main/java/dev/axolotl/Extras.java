package dev.axolotl;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
//#if MC >= 12106
import net.minecraft.client.renderer.fog.FogRenderer;
//#endif
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The parts that belong to a fixed place: hunger bar, crosshair, armor. */
public final class Extras {
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static boolean fogRemoved;

	private Extras() {
	}

	/** Only touches the fog when the choice changes. */
	public static void syncFog() {
		//#if MC >= 12106
		boolean wanted = Module.BACTRO.on() && Settings.flag("bactro.nofog", false);
		if (wanted == fogRemoved) {
			return;
		}
		if (FogRenderer.toggleFog() == wanted) {
			FogRenderer.toggleFog();
		}
		fogRemoved = wanted;
		//#endif
	}

	public static int count(Item item) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return 0;
		}
		int n = 0;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (stack.is(item)) {
				n += stack.getCount();
			}
		}
		return n;
	}

	// drawn as slots of the hotbar, after uku's Armor HUD (see LICENSE-ukus-armor-hud.txt)
	private static final Identifier HOTBAR = Identifier.fromNamespaceAndPath("minecraft", "textures/gui/sprites/hud/hotbar.png");
	private static Picture warning;

	// what is worn, head first; while the HUD is being arranged, four samples
	private static List<ItemStack> worn() {
		Minecraft mc = Minecraft.getInstance();
		List<ItemStack> list = new ArrayList<>();
		for (EquipmentSlot slot : ARMOR) {
			ItemStack stack = mc.player == null ? ItemStack.EMPTY : mc.player.getItemBySlot(slot);
			if (!stack.isEmpty()) {
				list.add(stack);
			}
		}
		if (list.isEmpty() && mc.screen instanceof MoveScreen) {
			for (Item item : new Item[] {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS}) {
				list.add(new ItemStack(item));
			}
		}
		return list;
	}

	public static int armorWidth() {
		return Math.max(1, worn().size()) * 20 + 2;
	}

	public static void armor(GuiGraphics g, int x, int y, int color) {
		Minecraft mc = Minecraft.getInstance();
		List<ItemStack> list = worn();
		if (list.isEmpty()) {
			return;
		}
		int length = list.size() * 20 + 2;
		Compat.region(g, HOTBAR, x, y, 0, 0, length - 3, 22, 182, 22);
		Compat.region(g, HOTBAR, x + length - 3, y, 179, 0, 3, 22, 182, 22);
		if (warning == null) {
			warning = Picture.own("warn");
		}
		for (int i = 0; i < list.size(); i++) {
			ItemStack stack = list.get(i);
			int left = x + i * 20 + 3;
			g.renderItem(stack, left, y + 3);
			g.renderItemDecorations(mc.font, stack, left, y + 3);
			if (!stack.isDamageableItem()) {
				continue;
			}
			int remains = stack.getMaxDamage() - stack.getDamageValue();
			if (Settings.flag("armor.numbers", false)) {
				Compat.push(g, left, y - 7, 0.75f);
				g.drawString(mc.font, Integer.toString(remains), 0, 0, color, true);
				Compat.pop(g);
			}
			// a sign bobbing over a piece that is about to break
			if (warning != null && Settings.flag("armor.warn", true) && remains * 10 <= stack.getMaxDamage()) {
				int bob = (int) (System.currentTimeMillis() / 250 % 2);
				Compat.picture(g, warning.id(), left + 4, y - (Settings.flag("armor.numbers", false) ? 17 : 10) - bob, 8, 8);
			}
		}
	}

	public static void food(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (!Module.APPLE.on() || mc.gameMode == null || !mc.gameMode.canHurtPlayer()
				|| player.getVehicle() instanceof LivingEntity) {
			return;
		}
		int right = g.guiWidth() / 2 + 91, y = g.guiHeight() - 39;
		float saturation = player.getFoodData().getSaturationLevel();
		for (int i = 0; i < 10; i++) {
			int x = right - i * 8 - 9;
			if (saturation >= i * 2 + 2) {
				g.fill(x, y + 9, x + 9, y + 10, 0xFFFDE047);
			} else if (saturation > i * 2) {
				g.fill(x + 4, y + 9, x + 9, y + 10, 0xFFFDE047);
			}
		}
		for (InteractionHand hand : InteractionHand.values()) {
			FoodProperties food = player.getItemInHand(hand).get(DataComponents.FOOD);
			if (food != null) {
				g.drawString(mc.font, "+" + food.nutrition(), right + 3, y, 0xFFC08A52, true);
				g.drawString(mc.font, "+" + Math.round(food.saturation()), right + 18, y, 0xFFFDE047, true);
				return;
			}
		}
	}

	/** Whether Bactro keeps the view clear in "water" or "lava". */
	public static boolean clear(String fluid) {
		return Module.BACTRO.on() && Settings.flag("bactro." + fluid, true);
	}

	public static boolean lavaFire() {
		LocalPlayer player = Minecraft.getInstance().player;
		return player != null && player.isInLava() && clear("lava");
	}

	/** Under the crosshair: fills while the shield is being raised, green once it blocks. */
	public static void shieldBar(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		String state = Module.SHIELD.on() && Settings.flag("shield.bar", true) ? Shield.state() : null;
		boolean blocking = "BLOCKING".equals(state);
		if (mc.screen != null || !mc.options.getCameraType().isFirstPerson() || !blocking && !"RAISING".equals(state)) {
			return;
		}
		int x = g.guiWidth() / 2 - 8, y = g.guiHeight() / 2 + 23;
		int filled = blocking ? 16 : Math.min(16, mc.player.getTicksUsingItem() * 16 / 5);
		g.fill(x - 1, y - 1, x + 17, y + 3, 0xA0000000);
		g.fill(x, y, x + filled, y + 2, blocking ? 0xFF86EFAC : 0xFFFDE047);
	}
}
