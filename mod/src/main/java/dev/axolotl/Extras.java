package dev.axolotl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.fog.FogRenderer;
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
	private static long arrowHit;
	private static boolean fogRemoved;

	private Extras() {
	}

	public static void arrowHit() {
		arrowHit = System.currentTimeMillis();
	}

	/** Only touches the fog when the choice changes. */
	public static void syncFog() {
		boolean wanted = Module.BACTRO.on() && Settings.flag("bactro.nofog", false);
		if (wanted == fogRemoved) {
			return;
		}
		if (FogRenderer.toggleFog() == wanted) {
			FogRenderer.toggleFog();
		}
		fogRemoved = wanted;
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

	public static void crosshair(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		if (!Module.CROSSHAIR.on() || mc.screen != null || !mc.options.getCameraType().isFirstPerson()) {
			return;
		}
		int x = g.guiWidth() / 2, y = g.guiHeight() / 2;
		if (Settings.flag("crosshair.elytra", true) && mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
			g.pose().pushMatrix();
			g.pose().translate(x - 5, y + 9);
			g.pose().scale(0.65f, 0.65f);
			g.renderItem(new ItemStack(Items.ELYTRA), 0, 0);
			g.pose().popMatrix();
			if (Settings.flag("crosshair.rockets", true)) {
				g.drawString(mc.font, Integer.toString(count(Items.FIREWORK_ROCKET)), x + 8, y + 11, 0xFFFFFFFF, true);
			}
		}
		if (Settings.flag("crosshair.target", true) && mc.crosshairPickEntity instanceof LivingEntity) {
			for (int dx : new int[] {-7, 6}) {
				for (int dy : new int[] {-7, 6}) {
					g.fill(x + dx, y + dy, x + dx + 2, y + dy + 2, 0xFFFB7185);
				}
			}
		}
		if (Settings.flag("crosshair.hits", true) && System.currentTimeMillis() - arrowHit < 450) {
			for (int i = 3; i < 8; i++) {
				for (int dx : new int[] {-i, i}) {
					for (int dy : new int[] {-i, i}) {
						g.fill(x + dx, y + dy, x + dx + 1, y + dy + 1, 0xFFFFFFFF);
					}
				}
			}
		}
	}
}
