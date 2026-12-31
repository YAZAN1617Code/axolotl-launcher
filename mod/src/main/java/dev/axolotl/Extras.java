package dev.axolotl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
//#if MC >= 12106
import net.minecraft.client.renderer.fog.FogRenderer;
//#endif
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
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

	public static void crosshair(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		if (!Module.CROSSHAIR.on() || mc.screen != null || mc.player == null || !mc.options.getCameraType().isFirstPerson()) {
			return;
		}
		// the game's crosshair is 15 wide, its middle pixel is (x, y)
		int x = (g.guiWidth() - 15) / 2 + 7, y = (g.guiHeight() - 15) / 2 + 7;
		elytra(g, mc, x, y);
		Entity target = mc.crosshairPickEntity;
		if (target instanceof Player && Settings.flag("crosshair.target", true)) {
			corners(g, x, y, 0xFFFF5555);
		} else if (target instanceof Enemy && Settings.flag("crosshair.mobs", true)) {
			corners(g, x, y, 0xFFFFAA00);
		}
		long age = System.currentTimeMillis() - arrowHit;
		if (age < 500 && Settings.flag("crosshair.hits", true)) {
			hitMarker(g, x, y, age);
		}
	}

	// small pictures of the elytra and, beside it, of the rockets left
	private static void elytra(GuiGraphics g, Minecraft mc, int x, int y) {
		if (!mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
			return;
		}
		boolean wings = Settings.flag("crosshair.elytra", true);
		int rockets = Settings.flag("crosshair.rockets", true) ? count(Items.FIREWORK_ROCKET) : 0;
		if (wings) {
			Compat.item(g, new ItemStack(Items.ELYTRA), rockets > 0 ? x - 10 : x - 4.5f, y + 9, 0.625f);
		}
		if (rockets > 0) {
			int left = wings ? x + 1 : x - 5;
			Compat.item(g, new ItemStack(Items.FIREWORK_ROCKET), left, y + 9, 0.625f);
			Compat.push(g, left + 10, y + 13, 0.75f);
			g.drawString(mc.font, Integer.toString(rockets), 0, 0, rockets < 8 ? 0xFFFF5555 : 0xFFFFFFFF, true);
			Compat.pop(g);
		}
	}

	// four small corners around the crosshair, each with a dark edge
	private static void corners(GuiGraphics g, int x, int y, int color) {
		for (int dx : new int[] {-1, 1}) {
			for (int dy : new int[] {-1, 1}) {
				int cx = x + dx * 7, cy = y + dy * 7;
				bar(g, cx, cy, cx - dx * 2, cy, 0xA0000000, 1);
				bar(g, cx, cy, cx, cy - dy * 2, 0xA0000000, 1);
				bar(g, cx, cy, cx - dx * 2, cy, color, 0);
				bar(g, cx, cy, cx, cy - dy * 2, color, 0);
			}
		}
	}

	// the pixels from one point to the other, grown by edge on every side
	private static void bar(GuiGraphics g, int x1, int y1, int x2, int y2, int color, int edge) {
		g.fill(Math.min(x1, x2) - edge, Math.min(y1, y2) - edge, Math.max(x1, x2) + 1 + edge, Math.max(y1, y2) + 1 + edge, color);
	}

	// a diagonal cross that jumps outwards and fades
	private static void hitMarker(GuiGraphics g, int x, int y, long age) {
		int alpha = (int) (255 - Math.max(0, age - 250) * 235 / 250);
		int start = age < 80 ? 3 : 4;
		for (int i = start; i < start + 4; i++) {
			for (int dx : new int[] {-i, i}) {
				for (int dy : new int[] {-i, i}) {
					g.fill(x + dx + 1, y + dy + 1, x + dx + 2, y + dy + 2, alpha / 2 << 24);
					g.fill(x + dx, y + dy, x + dx + 1, y + dy + 1, alpha << 24 | 0xFFFFFF);
				}
			}
		}
	}
}
