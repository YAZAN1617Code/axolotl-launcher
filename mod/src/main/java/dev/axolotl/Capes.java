package dev.axolotl;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
//#if MC >= 12109
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerSkin;
//#else
import net.minecraft.client.resources.PlayerSkin;
//#endif

/** Capes of our own design, drawn here. Only the player wearing one sees it. */
public final class Capes {
	public static final String[] NAMES = {"Axolotl", "Lush cave", "Night sky", "Sunset", "Royal"};
	private static final Identifier[] MADE = new Identifier[NAMES.length];
	// an axolotl face, 10 wide: g gill, p skin, e eye, m mouth
	private static final String[] FACE = {
			"g........g", "gg.pppp.gg", ".gppppppg.", "ggpeppepgg", ".gppmmppg.", "...pppp..."};

	private Capes() {
	}

	public static int style() {
		return Math.floorMod(Settings.number("cape.style", 0), NAMES.length);
	}

	private static int mix(int a, int b, float t) {
		int r = (int) ((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
		int g = (int) ((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
		int blue = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
		return 0xFF000000 | r << 16 | g << 8 | blue;
	}

	// the colour of one pixel of the 10 by 16 back of the cape
	private static int paint(int style, int x, int y) {
		float down = y / 15f;
		switch (style) {
			case 0: {
				char c = y >= 4 && y < 4 + FACE.length ? FACE[y - 4].charAt(x) : '.';
				return c == 'g' ? 0xFFE0559C : c == 'p' ? 0xFFF7B8D8 : c == 'e' ? 0xFF241428 : c == 'm' ? 0xFFB64C82 : mix(0xFF6D3A8C, 0xFF35204F, down);
			}
			case 1: {
				boolean vine = (x % 3 == 1) && y < 5 + (x * 7) % 9;
				return vine ? (y % 4 == 3 ? 0xFFF2B03C : 0xFF4E8A34) : mix(0xFF2E4A2A, 0xFF101F22, down);
			}
			case 2: {
				boolean moon = x >= 5 && x <= 8 && y >= 2 && y <= 5 && !(x >= 7 && y <= 3);
				return moon ? 0xFFF5F0C8 : (x * 13 + y * 7) % 29 == 0 ? 0xFFFFFFFF : mix(0xFF141B46, 0xFF3A2466, down);
			}
			case 3: {
				boolean sun = (x - 4.5f) * (x - 4.5f) + (y - 10f) * (y - 10f) < 10 && y <= 10;
				return y > 11 ? mix(0xFF4A2250, 0xFF1C1030, (y - 12) / 3f) : sun ? 0xFFFFE08A : mix(0xFF5B3A8E, 0xFFF28A6A, y / 11f);
			}
			default: {
				boolean rim = x == 0 || x == 9 || y == 0 || y == 15;
				boolean gem = Math.abs(x - 4.5f) + Math.abs(y - 7f) <= 3;
				return rim ? 0xFFF2C14E : gem ? 0xFFC084FC : 0xFF2B1240;
			}
		}
	}

	private static void fill(NativeImage image, int left, int top, int w, int h, int color) {
		for (int y = top; y < top + h; y++) {
			for (int x = left; x < left + w; x++) {
				Compat.setPixel(image, x, y, color);
			}
		}
	}

	/** The 64 by 32 picture of one cape, with wings to match. */
	public static Identifier texture(int style) {
		if (MADE[style] == null) {
			NativeImage image = new NativeImage(64, 32, true);
			int edge = mix(paint(style, 0, 0), 0xFF000000, 0.3f);
			fill(image, 0, 0, 22, 17, edge);
			for (int y = 0; y < 16; y++) {
				for (int x = 0; x < 10; x++) {
					Compat.setPixel(image, 1 + x, 1 + y, paint(style, x, y));
					Compat.setPixel(image, 12 + x, 1 + y, paint(style, x, y));
				}
			}
			for (int y = 0; y < 22; y++) {
				for (int x = 22; x < 46; x++) {
					Compat.setPixel(image, x, y, paint(style, (x - 22) % 10, Math.min(15, y * 16 / 22)));
				}
			}
			Identifier id = Identifier.fromNamespaceAndPath("axolotl", "cape_" + style);
			//#if MC >= 12105
			Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "axolotl cape", image));
			//#else
			Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
			//#endif
			MADE[style] = id;
		}
		return MADE[style];
	}

	/** The same skin with the chosen cape on it. */
	public static PlayerSkin wear(PlayerSkin skin) {
		Identifier id = texture(style());
		//#if MC >= 12109
		ClientAsset.Texture cape = new ClientAsset.ResourceTexture(id, id);
		return new PlayerSkin(skin.body(), cape, cape, skin.model(), skin.secure());
		//#else
		return new PlayerSkin(skin.texture(), skin.textureUrl(), id, id, skin.model(), skin.secure());
		//#endif
	}
}
