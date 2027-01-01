package dev.axolotl;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * A lush cave in three dimensions for the main menu. It is built of blocks with
 * the game's own pictures, looked at once all the way round by following one
 * line of sight for every pixel, softened, and then slowly turned.
 */
final class CavePanorama {
	// all the way round, and TALL above and below the eye for each unit ahead
	private static final int WIDE = 1280, HIGH = 306;
	private static final float TALL = 0.75f;
	private static final int SIZE = 48, UP = 28, WATER_LINE = 4;
	private static final int AIR = 0, STONE = 1, MOSS = 2, LEAVES = 3, FLOWERS = 4, VINE = 5, BERRIES = 6, WATER = 7,
			CLAY = 8, DIRT = 9, ANDESITE = 10, SKY = 11;
	private static final String[] NAMES = {null, "stone", "moss_block", "azalea_leaves", "flowering_azalea_leaves",
			"cave_vines_plant", "cave_vines_plant_lit", null, "clay", "rooted_dirt", "andesite", null};

	private static final int[][] textures = new int[NAMES.length][];
	private static final byte[] world = new byte[SIZE * UP * SIZE];
	private static final byte[] light = new byte[SIZE * UP * SIZE];
	private static volatile int[] painted;
	private static boolean started;
	private static Identifier shown;

	private CavePanorama() {
	}

	static void draw(GuiGraphics g, int left, int top, int right, int bottom) {
		if (!started) {
			started = true;
			loadTextures();
			Thread painter = new Thread(() -> painted = paint(), "axolotl-cave");
			painter.setDaemon(true);
			painter.start();
		}
		if (shown == null && painted != null) {
			shown = register(painted);
		}
		if (shown == null) {
			g.fillGradient(left, top, right, bottom, 0xFF17301C, 0xFF0A1620);
			return;
		}
		// a real turning view: each narrow column of the screen has its own angle
		int width = right - left, height = bottom - top;
		double focal = width / 2.0 / Math.tan(Math.toRadians(45));
		focal = Math.max(focal, height / 2.0 / TALL);
		double yaw = System.currentTimeMillis() % 120_000 / 120_000.0 * Math.PI * 2;
		for (int x = 0; x < width; x += 2) {
			double angle = Math.atan((x + 1 - width / 2.0) / focal);
			double u = (yaw + angle) / (Math.PI * 2);
			u -= Math.floor(u);
			double half = height / 2.0 / focal * Math.cos(angle) / TALL / 2;
			int across = WIDE, down = (int) Math.round(height / (half * 2));
			Compat.region(g, shown, left + x, top, (float) (Math.min(u, 1 - 2.0 / across) * across),
					(float) ((0.5 - half) * down), 2, height, across, down);
		}
	}

	private static void loadTextures() {
		for (int i = 0; i < NAMES.length; i++) {
			if (NAMES[i] == null) {
				continue;
			}
			Identifier id = Identifier.fromNamespaceAndPath("minecraft", "textures/block/" + NAMES[i] + ".png");
			int[] pixels = new int[256];
			try {
				var resource = Minecraft.getInstance().getResourceManager().getResource(id);
				if (resource.isPresent()) {
					try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
						for (int y = 0; y < 16; y++) {
							for (int x = 0; x < 16; x++) {
								pixels[y * 16 + x] = Compat.pixel(image, x * image.getWidth() / 16, y * image.getWidth() / 16);
							}
						}
					}
				}
			} catch (IOException ignored) {
				java.util.Arrays.fill(pixels, 0xFF406040);
			}
			textures[i] = pixels;
		}
	}

	private static Identifier register(int[] pixels) {
		NativeImage image = new NativeImage(WIDE, HIGH, false);
		for (int y = 0; y < HIGH; y++) {
			for (int x = 0; x < WIDE; x++) {
				Compat.setPixel(image, x, y, pixels[y * WIDE + x]);
			}
		}
		Identifier id = Identifier.fromNamespaceAndPath("axolotl", "cave");
		//#if MC >= 12105
		Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "axolotl cave", image));
		//#else
		Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
		//#endif
		return id;
	}

	private static int at(int x, int y, int z) {
		return (x * UP + y) * SIZE + z;
	}

	private static boolean inside(int x, int y, int z) {
		return x >= 0 && y >= 0 && z >= 0 && x < SIZE && y < UP && z < SIZE;
	}

	// smooth bumps between 0 and 1, the same on every computer
	private static float noise(float x, float y, float z) {
		int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
		float fx = x - ix, fy = y - iy, fz = z - iz, sum = 0;
		for (int i = 0; i < 8; i++) {
			int dx = i & 1, dy = i >> 1 & 1, dz = i >> 2;
			int n = (ix + dx) * 374761393 + (iy + dy) * 668265263 + (iz + dz) * 1440662683;
			n = (n ^ (n >>> 13)) * 1274126177;
			float value = ((n ^ (n >>> 16)) & 1023) / 1023f;
			sum += value * (dx == 1 ? fx : 1 - fx) * (dy == 1 ? fy : 1 - fy) * (dz == 1 ? fz : 1 - fz);
		}
		return sum;
	}

	private static void build() {
		Random random = new Random(7);
		int middle = SIZE / 2;
		int[][] floor = new int[SIZE][SIZE], roof = new int[SIZE][SIZE];
		for (int x = 0; x < SIZE; x++) {
			for (int z = 0; z < SIZE; z++) {
				float dx = x - middle + 0.5f, dz = z - middle + 0.5f;
				float far = (float) Math.sqrt(dx * dx + dz * dz);
				floor[x][z] = 1 + (int) (noise(x / 6f, 0, z / 6f) * 7) + (int) Math.max(0, (far - 13) * 0.8f);
				roof[x][z] = 17 + (int) (noise(x / 5f, 9, z / 5f) * 8) - (int) Math.max(0, (far - 12) * 0.9f);
				for (int y = 0; y < UP; y++) {
					float wall = 14 + noise(x / 5f, y / 4f, z / 5f) * 9;
					if (y >= floor[x][z] && y < roof[x][z] && far < wall) {
						if (y <= WATER_LINE) {
							world[at(x, y, z)] = WATER;
						}
						continue;
					}
					float kind = noise(x / 3f, y / 3f, z / 3f);
					int block = kind < 0.38f ? STONE : kind < 0.44f ? ANDESITE : kind < 0.62f ? MOSS
							: kind < 0.72f ? LEAVES : MOSS;
					if (y == floor[x][z] - 1) {
						block = y < WATER_LINE ? kind < 0.5f ? CLAY : DIRT : MOSS;
					} else if (y == roof[x][z]) {
						block = kind < 0.5f ? MOSS : random.nextInt(4) == 0 ? FLOWERS : LEAVES;
					}
					world[at(x, y, z)] = (byte) block;
				}
				// a hole in the roof lets the day in
				float hx = dx - 5, hz = dz + 7;
				if (hx * hx + hz * hz < 10) {
					for (int y = Math.max(0, roof[x][z]); y < UP; y++) {
						world[at(x, y, z)] = (byte) (y == UP - 1 ? SKY : AIR);
					}
				}
			}
		}
		for (int x = 1; x < SIZE - 1; x++) {
			for (int z = 1; z < SIZE - 1; z++) {
				float dx = x - middle + 0.5f, dz = z - middle + 0.5f;
				if (dx * dx + dz * dz < 20) {
					continue;
				}
				int top = Math.min(UP - 1, roof[x][z]), bottom = Math.max(1, floor[x][z]);
				if (random.nextInt(9) == 0) {
					int length = 2 + random.nextInt(9);
					for (int y = top - 1; y > Math.max(bottom, top - 1 - length); y--) {
						if (world[at(x, y, z)] == AIR) {
							world[at(x, y, z)] = (byte) (random.nextInt(4) == 0 ? BERRIES : VINE);
						}
					}
				}
				// bushes on the ground
				if (bottom > WATER_LINE && bottom < UP - 2 && random.nextInt(14) == 0 && world[at(x, bottom, z)] == AIR) {
					world[at(x, bottom, z)] = (byte) (random.nextInt(3) == 0 ? FLOWERS : LEAVES);
				}
			}
		}
		// three waterfalls
		for (double angle : new double[] {0.4, 2.5, 4.6}) {
			int x = middle + (int) (Math.cos(angle) * 12), z = middle + (int) (Math.sin(angle) * 12);
			for (int w = 0; w < 2; w++) {
				for (int y = 1; y < UP; y++) {
					if (inside(x + w, y, z) && world[at(x + w, y, z)] != SKY && y < roof[x + w][z]) {
						world[at(x + w, y, z)] = WATER;
					}
				}
			}
		}
	}

	// light spreads through the air from the berries and from the day above
	private static void shine() {
		ArrayDeque<int[]> queue = new ArrayDeque<>();
		for (int x = 0; x < SIZE; x++) {
			for (int y = 0; y < UP; y++) {
				for (int z = 0; z < SIZE; z++) {
					int block = world[at(x, y, z)];
					int level = block == SKY ? 24 : block == BERRIES ? 11 : 0;
					if (level > 0) {
						light[at(x, y, z)] = (byte) level;
						queue.add(new int[] {x, y, z});
					}
				}
			}
		}
		int[][] sides = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
		while (!queue.isEmpty()) {
			int[] p = queue.poll();
			int level = light[at(p[0], p[1], p[2])] - 1;
			for (int[] s : sides) {
				int x = p[0] + s[0], y = p[1] + s[1], z = p[2] + s[2];
				if (!inside(x, y, z) || light[at(x, y, z)] >= level) {
					continue;
				}
				int block = world[at(x, y, z)];
				if (block == AIR || block == WATER || block == VINE || block == BERRIES) {
					light[at(x, y, z)] = (byte) level;
					queue.add(new int[] {x, y, z});
				}
			}
		}
	}

	private static int[] paint() {
		build();
		shine();
		int[] out = new int[WIDE * HIGH];
		for (int px = 0; px < WIDE; px++) {
			double angle = px * Math.PI * 2 / WIDE;
			float dx = (float) Math.sin(angle), dz = (float) -Math.cos(angle);
			for (int py = 0; py < HIGH; py++) {
				float dy = (0.5f - (py + 0.5f) / HIGH) * 2 * TALL;
				out[py * WIDE + px] = look(SIZE / 2f + 0.01f, 9.3f, SIZE / 2f + 0.02f, dx, dy, dz);
			}
		}
		soften(out, 2);
		soften(out, 1);
		return out;
	}

	// follows one line of sight from block to block until something solid stops it
	private static int look(float ox, float oy, float oz, float dx, float dy, float dz) {
		int x = (int) ox, y = (int) oy, z = (int) oz;
		int sx = dx < 0 ? -1 : 1, sy = dy < 0 ? -1 : 1, sz = dz < 0 ? -1 : 1;
		float ax = Math.abs(1 / dx), ay = Math.abs(1 / dy), az = Math.abs(1 / dz);
		float nx = (dx < 0 ? ox - x : x + 1 - ox) * ax, ny = (dy < 0 ? oy - y : y + 1 - oy) * ay,
				nz = (dz < 0 ? oz - z : z + 1 - oz) * az;
		float wet = 0;
		while (true) {
			int face;
			float t;
			if (nx < ny && nx < nz) {
				t = nx;
				nx += ax;
				x += sx;
				face = 0;
			} else if (ny < nz) {
				t = ny;
				ny += ay;
				y += sy;
				face = 1;
			} else {
				t = nz;
				nz += az;
				z += sz;
				face = 2;
			}
			if (!inside(x, y, z)) {
				return 0xFF0A1410;
			}
			int block = world[at(x, y, z)];
			if (block == AIR) {
				continue;
			}
			if (block == SKY) {
				return 0xFFD8F0FF;
			}
			if (block == WATER) {
				wet = wet == 0 ? 0.42f : Math.min(0.75f, wet + 0.03f);
				continue;
			}
			float hx = ox + dx * t, hy = oy + dy * t, hz = oz + dz * t;
			float u = face == 0 ? hz : hx, v = face == 1 ? hz : -hy;
			int texel = textures[block][((int) Math.floor(v * 16) & 15) * 16 + ((int) Math.floor(u * 16) & 15)];
			if (texel >>> 24 < 128) {
				// through a gap in leaves or vines
				continue;
			}
			// the light of the block in front of this face
			int bx = face == 0 ? x - sx : x, by = face == 1 ? y - sy : y, bz = face == 2 ? z - sz : z;
			float bright = 0.22f + (inside(bx, by, bz) ? light[at(bx, by, bz)] : 0) / 11f;
			bright *= face == 1 ? dy < 0 ? 1.1f : 0.7f : face == 0 ? 0.85f : 0.95f;
			if (block == BERRIES && (texel >> 16 & 255) > 180) {
				bright = 1.6f;
			}
			float r = (texel >> 16 & 255) * bright, g = (texel >> 8 & 255) * bright, b = (texel & 255) * bright;
			// far things fade into the green dusk
			float fog = Math.min(0.75f, t / 38f);
			r += (14 - r) * fog;
			g += (34 - g) * fog;
			b += (30 - b) * fog;
			r += (52 - r) * wet;
			g += (112 - g) * wet;
			b += (205 - b) * wet;
			return 0xFF000000 | channel(r) << 16 | channel(g) << 8 | channel(b);
		}
	}

	private static int channel(float value) {
		return Math.max(0, Math.min(255, (int) value));
	}

	// an even blur, going round at the sides
	private static void soften(int[] pixels, int by) {
		int[] from = pixels.clone();
		for (int pass = 0; pass < 2; pass++) {
			for (int y = 0; y < HIGH; y++) {
				for (int x = 0; x < WIDE; x++) {
					int r = 0, g = 0, b = 0;
					for (int d = -by; d <= by; d++) {
						int c = pass == 0 ? from[y * WIDE + Math.floorMod(x + d, WIDE)]
								: from[Math.max(0, Math.min(HIGH - 1, y + d)) * WIDE + x];
						r += c >> 16 & 255;
						g += c >> 8 & 255;
						b += c & 255;
					}
					int n = by * 2 + 1;
					pixels[y * WIDE + x] = 0xFF000000 | r / n << 16 | g / n << 8 | b / n;
				}
			}
			System.arraycopy(pixels, 0, from, 0, pixels.length);
		}
	}
}
