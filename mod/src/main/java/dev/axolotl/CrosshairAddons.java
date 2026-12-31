package dev.axolotl;

import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Fireworks;

/**
 * Small white pixel icons around the crosshair. The icons and what they show are
 * those of Crosshair Addons by Walksy (MIT licence, see
 * LICENSE-CrosshairAddons.txt).
 */
public final class CrosshairAddons {
	// each pixel as {x, y} in a square of 15, the size of the game's crosshair
	private static final int[][] ELYTRA = {{1, 4}, {1, 5}, {1, 6}, {1, 7}, {2, 3}, {2, 8}, {2, 9}, {3, 3}, {3, 10}, {3, 11}, {4, 2}, {4, 11}, {5, 2}, {5, 10}, {6, 2}, {6, 3}, {6, 4}, {6, 5}, {6, 6}, {6, 7}, {6, 8}, {6, 9}, {7, 2}, {7, 3}, {8, 2}, {8, 3}, {8, 4}, {8, 5}, {8, 6}, {8, 7}, {8, 8}, {8, 9}, {9, 2}, {9, 10}, {10, 2}, {10, 11}, {11, 3}, {11, 10}, {11, 11}, {12, 3}, {12, 8}, {12, 9}, {13, 4}, {13, 5}, {13, 6}, {13, 7}};
	private static final int[][] ROCKET = {{12, 5}, {2, 6}, {3, 6}, {4, 6}, {5, 6}, {6, 6}, {7, 6}, {8, 6}, {9, 6}, {10, 6}, {11, 6}, {12, 6}, {13, 6}, {1, 7}, {2, 7}, {3, 7}, {4, 7}, {5, 7}, {6, 7}, {7, 7}, {8, 7}, {9, 7}, {10, 7}, {11, 7}, {12, 7}, {13, 7}, {1, 8}, {12, 8}, {2, 9}, {2, 10}};
	private static final int[][] TARGET = {{4, 4}, {5, 4}, {9, 4}, {10, 4}, {4, 5}, {10, 5}, {4, 10}, {5, 10}, {9, 10}, {10, 10}, {4, 9}, {10, 9}};
	private static final int[][] HIT = {{3, 3}, {11, 3}, {4, 4}, {10, 4}, {5, 5}, {9, 5}, {5, 9}, {9, 9}, {4, 10}, {10, 10}, {3, 11}, {11, 11}};
	private static final int[][] SHIELD = {{4, 5}, {5, 5}, {6, 5}, {7, 5}, {8, 5}, {9, 5}, {10, 5}, {4, 6}, {10, 6}, {4, 7}, {10, 7}, {4, 8}, {10, 8}, {4, 9}, {10, 9}, {4, 10}, {10, 10}, {5, 11}, {9, 11}, {6, 12}, {7, 12}, {8, 12}};
	private static final int[][][] BREAK = {SHIELD, {{3, 5}, {4, 5}, {5, 5}, {9, 5}, {10, 5}, {11, 5}, {3, 6}, {11, 6}, {3, 7}, {11, 7}, {3, 8}, {11, 8}, {3, 9}, {11, 9}, {3, 10}, {11, 10}, {4, 11}, {10, 11}, {5, 12}, {9, 12}, {6, 12}, {8, 12}},
			{{2, 5}, {4, 5}, {10, 5}, {11, 5}, {2, 6}, {12, 6}, {2, 7}, {12, 7}, {12, 8}, {2, 9}, {12, 9}, {2, 10}, {12, 10}, {3, 11}, {10, 12}},
			{{1, 5}, {3, 5}, {11, 5}, {1, 7}, {13, 7}, {1, 9}, {13, 9}, {13, 10}, {2, 11}, {10, 12}},
			{{2, 5}, {0, 7}, {14, 7}, {14, 9}, {1, 11}, {12, 12}}};

	private static long hit, broken, rocketSeen;
	private static Picture white;
	private static float rocketLeft;

	private CrosshairAddons() {
	}

	/** An arrow of the player's has hit. */
	public static void hit() {
		hit = System.currentTimeMillis();
	}

	public static void attack(Player target) {
		if (Settings.flag("crosshair.melee", false)) {
			hit();
		}
	}

	/** A shield was knocked down; shown when it is the one being aimed at. */
	public static void shieldDown(Entity entity) {
		if (entity == Minecraft.getInstance().crosshairPickEntity) {
			broken = System.currentTimeMillis();
		}
	}

	/** Called every tick by a rocket that is pushing the player. */
	public static void rocket(ItemStack item, int life) {
		long now = System.currentTimeMillis();
		Fireworks fireworks = item.get(DataComponents.FIREWORKS);
		float lifetime = 10f * (1 + (fireworks == null ? 0 : fireworks.flightDuration())) + 5.5f;
		float left = Math.max(0f, Math.min(1f, (lifetime - life) / lifetime));
		// with two rockets the one that lasts longer counts
		rocketLeft = now - rocketSeen < 150 ? Math.max(rocketLeft - 0.05f, left) : left;
		rocketSeen = now;
	}

	public static void draw(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (!Module.CROSSHAIR.on() || mc.screen != null || player == null || !mc.options.getCameraType().isFirstPerson()) {
			return;
		}
		// the top left corner of the game's crosshair
		int x = (g.guiWidth() - 15) / 2, y = (g.guiHeight() - 15) / 2;
		long now = System.currentTimeMillis();
		// makes room for the game's own attack cooldown bar
		int down = mc.options.attackIndicator().get() == AttackIndicatorStatus.CROSSHAIR
				&& player.getAttackStrengthScale(0f) < 1f ? 8 : 0;
		boolean wings = player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
		if (wings && Settings.flag("crosshair.elytra", true)) {
			icon(g, ELYTRA, x, y + 11 + down, 1f);
		}
		if ((wings || !Settings.flag("crosshair.rocketwings", true)) && now - rocketSeen < 150
				&& Settings.flag("crosshair.rockets", true)) {
			// the rocket wears away from its end as the boost runs out
			icon(g, ROCKET, x, y + 19 + down, rocketLeft);
		}
		Entity target = mc.crosshairPickEntity;
		if (target instanceof Player && Settings.flag("crosshair.target", true)
				|| target instanceof LivingEntity && target instanceof Enemy && Settings.flag("crosshair.mobs", false)) {
			icon(g, TARGET, x, y, 1f);
		}
		if (target instanceof Player other && other.isBlocking() && Settings.flag("crosshair.shield", false)) {
			icon(g, SHIELD, x, y + 9, 1f);
		}
		if (now - broken < 400 && Settings.flag("crosshair.break", false)) {
			icon(g, BREAK[(int) ((now - broken) / 80)], x, y + 9, 1f);
		}
		if (now - hit < 500 && Settings.flag("crosshair.hits", true)) {
			icon(g, HIT, x, y, 1f);
		}
	}

	static void preview(GuiGraphics g, int x, int y) {
		icon(g, TARGET, x, y, 1f);
		icon(g, HIT, x, y, 1f);
		icon(g, ELYTRA, x, y + 16, 1f);
		icon(g, ROCKET, x, y + 27, 0.7f);
	}

	private static void icon(GuiGraphics g, int[][] pixels, int x, int y, float share) {
		boolean blend = Settings.flag("crosshair.blend", true);
		if (white == null) {
			white = Picture.own("white");
		}
		int first = 15, last = 0;
		for (int[] p : pixels) {
			first = Math.min(first, p[0]);
			last = Math.max(last, p[0]);
		}
		int end = first + Math.max(1, (int) Math.ceil((last - first + 1) * share));
		for (int[] p : pixels) {
			if (p[0] < end) {
				if (blend && white != null) {
					Compat.inverted(g, white.id(), x + p[0], y + p[1]);
				} else {
					g.fill(x + p[0], y + p[1], x + p[0] + 1, y + p[1] + 1, 0xFFFFFFFF);
				}
			}
		}
	}
}
