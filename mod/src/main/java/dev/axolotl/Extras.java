package dev.axolotl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
//#if MC >= 12106
import net.minecraft.client.renderer.fog.FogRenderer;
//#endif
import net.minecraft.core.component.DataComponents;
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

	public static void armor(GuiGraphics g, int x, int y, int color) {
		Minecraft mc = Minecraft.getInstance();
		for (int i = 0; i < ARMOR.length; i++) {
			ItemStack stack = mc.player == null ? ItemStack.EMPTY : mc.player.getItemBySlot(ARMOR[i]);
			if (stack.isEmpty()) {
				continue;
			}
			g.renderItem(stack, x, y + i * 18);
			if (stack.isDamageableItem()) {
				int left = stack.getMaxDamage() - stack.getDamageValue();
				int shade = left * 5 < stack.getMaxDamage() ? 0xFFFB7185 : color;
				g.drawString(mc.font, Integer.toString(left), x + 19, y + i * 18 + 4, shade, true);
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
