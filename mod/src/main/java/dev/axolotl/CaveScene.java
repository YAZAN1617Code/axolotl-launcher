package dev.axolotl;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/** A lush cave put together from the game's own block pictures. */
final class CaveScene {
	private static final Identifier STONE = block("stone"), DARK = block("andesite"), MOSS = block("moss_block"),
			DIRT = block("rooted_dirt"), CLAY = block("clay"), LEAVES = block("azalea_leaves"),
			FLOWERS = block("flowering_azalea_leaves"), VINE = block("cave_vines_plant"),
			BERRIES = block("cave_vines_plant_lit"), TIP = block("cave_vines_lit"), BLOSSOM = block("spore_blossom");

	private CaveScene() {
	}

	private static Identifier block(String name) {
		return Identifier.fromNamespaceAndPath("minecraft", "textures/block/" + name + ".png");
	}

	// the same place always gets the same number
	private static int luck(int x, int y, int of) {
		int n = x * 374761393 + y * 668265263;
		n = (n ^ (n >>> 13)) * 1274126177;
		return Math.floorMod(n ^ (n >>> 16), of);
	}

	static void draw(GuiGraphics g, int left, int top, int right, int bottom) {
		int t = Math.max(8, (bottom - top) / 12);
		int columns = (right - left) / t + 1, rows = (bottom - top) / t + 1;
		long now = System.currentTimeMillis();
		g.enableScissor(left, top, right, bottom);
		// the far wall, in the shade
		for (int c = 0; c < columns; c++) {
			for (int r = 0; r < rows; r++) {
				int n = luck(c / 2 + luck(c, r, 2), r / 2, 10);
				Compat.picture(g, n < 4 ? STONE : n < 6 ? DARK : n < 9 ? MOSS : LEAVES, left + c * t, top + r * t, t, t);
			}
		}
		g.fill(left, top, right, bottom, 0xA0050A08);
		// leaves growing on it
		for (int c = 0; c < columns; c++) {
			for (int r = 1; r < rows - 3; r++) {
				if (luck(c / 2, r / 2 + 40, 5) == 0 && luck(c, r, 3) > 0) {
					Compat.picture(g, luck(c, r + 7, 4) == 0 ? FLOWERS : LEAVES, left + c * t, top + r * t, t, t);
				}
			}
		}
		g.fill(left, top, right, bottom, 0x40050A08);
		waterfall(g, left + columns / 6 * t, top, bottom, t, now);
		waterfall(g, left + columns * 3 / 5 * t, top + t * 4, bottom, t, now + 700);
		waterfall(g, left + columns * 4 / 5 * t, top, bottom, t * 3 / 2, now + 1300);
		// ceiling, vines and floor
		for (int c = 0; c < columns; c++) {
			int x = left + c * t;
			int roof = 1 + luck(c / 2, 3, 2);
			for (int r = 0; r < roof; r++) {
				Compat.picture(g, r == roof - 1 ? luck(c, 5, 3) == 0 ? FLOWERS : LEAVES : MOSS, x, top + r * t, t, t);
			}
			if (luck(c, 11, 3) == 0) {
				int length = 2 + luck(c, 13, 5);
				for (int r = 0; r < length; r++) {
					boolean lit = luck(c, r + 17, 3) == 0;
					int y = top + (roof + r) * t;
					if (lit) {
						g.fill(x - t / 4, y - t / 4, x + t * 5 / 4, y + t * 5 / 4, 0x18FFB040);
					}
					Compat.picture(g, r == length - 1 ? TIP : lit ? BERRIES : VINE, x, y, t, t);
				}
			} else if (luck(c, 19, 7) == 0) {
				Compat.picture(g, BLOSSOM, x, top + roof * t, t, t);
			}
			// low in the middle, so that the pool is seen
			int edge = Math.min(c, columns - 1 - c);
			int floor = 1 + luck(c / 2, 23, 2) + (edge < 3 ? 3 - edge : 0);
			for (int r = 0; r < floor; r++) {
				int y = bottom - (r + 1) * t;
				int n = luck(c, r + 29, 6);
				Compat.picture(g, r == floor - 1 ? n == 0 ? CLAY : MOSS : n < 3 ? DIRT : STONE, x, y, t, t);
				if (r < floor - 1) {
					g.fill(x, y, x + t, y + t, 0x50000000);
				}
			}
		}
		// the pool, with light moving on it
		int water = bottom - t * 3 / 2;
		g.fill(left, water, right, bottom, 0x8C24488C);
		for (int i = 0; i < columns; i++) {
			int x = left + (int) ((i * 3L * t + now / (60 + i % 4 * 15)) % Math.max(1, right - left));
			int y = water + 2 + luck(i, 31, Math.max(1, t * 3 / 2 - 4));
			g.fill(x, y, x + t / 2, y + 1, 0x60BFE0FF);
		}
		// glow berry dust in the air
		for (int i = 0; i < 30; i++) {
			int x = left + (int) ((i * 97L + 13 + now / 120) % Math.max(1, right - left));
			int y = top + (int) ((i * 61L + now / (90 + i % 5 * 30)) % Math.max(1, bottom - top));
			g.fill(x, y, x + 1, y + 1, 0x90D8FFB0);
		}
		g.disableScissor();
	}

	private static void waterfall(GuiGraphics g, int x, int top, int bottom, int w, long now) {
		g.fill(x, top, x + w, bottom, 0xB02A4E96);
		int length = Math.max(1, bottom - top);
		for (int i = 0; i < 14; i++) {
			int y = top + (int) ((now / 6 + i * 71L) % length);
			int dx = luck(i, x, Math.max(1, w - 1));
			g.fill(x + dx, y, x + dx + 1, y + w / 2, 0x709CC8FF);
		}
	}
}
