package dev.axolotl;

import java.util.ArrayDeque;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** Draws the on-screen parts once every frame. */
public final class Hud {
	public static final int[] COLORS = {0xFFFFFFFF, 0xFFF0B4DC, 0xFFC084FC, 0xFF5EEAD4, 0xFF86EFAC, 0xFFFDE047, 0xFFFB7185};
	public static final String[] COLOR_NAMES = {"White", "Pink", "Purple", "Aqua", "Green", "Yellow", "Red"};
	private static final ArrayDeque<Long> LEFT = new ArrayDeque<>();
	private static final ArrayDeque<Long> RIGHT = new ArrayDeque<>();
	private static boolean leftWas, rightWas, shiftWas;
	private static int leftCps, rightCps;

	private Hud() {
	}

	public static boolean held(int key) {
		return GLFW.glfwGetKey(Compat.window(), key) == GLFW.GLFW_PRESS;
	}

	public static boolean mouse(int button) {
		return GLFW.glfwGetMouseButton(Compat.window(), button) == GLFW.GLFW_PRESS;
	}

	private static float zoom = 1;
	private static long zoomTime;

	/** How much the view is magnified right now. */
	public static float zoom() {
		boolean held = Minecraft.getInstance().screen == null && Module.ZOOM.on() && held(GLFW.GLFW_KEY_C);
		float wanted = held ? Settings.number("zoom.power", 4) : 1;
		long now = System.nanoTime();
		// glides there in about a fifth of a second, at any frame rate
		float step = (float) (1 - Math.exp(-(now - zoomTime) / 60_000_000.0));
		zoomTime = now;
		zoom *= (float) Math.pow(wanted / zoom, step);
		if (Math.abs(zoom - wanted) < 0.005f) {
			zoom = wanted;
		}
		return zoom;
	}

	public static void render(GuiGraphics g, float partial) {
		Minecraft mc = Minecraft.getInstance();

		boolean shift = held(GLFW.GLFW_KEY_RIGHT_SHIFT);
		if (shift && !shiftWas && mc.screen == null) {
			mc.setScreen(new MenuScreen());
		}
		shiftWas = shift;

		Toggle.update(mc);

		long now = System.currentTimeMillis();
		boolean left = mouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		boolean right = mouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
		leftCps = count(LEFT, left && !leftWas && mc.screen == null, now);
		rightCps = count(RIGHT, right && !rightWas && mc.screen == null, now);
		leftWas = left;
		rightWas = right;

		Extras.syncFog();

		if (mc.options.hideGui || mc.player == null || mc.getDebugOverlay().showDebugScreen() || mc.screen instanceof MoveScreen) {
			return;
		}
		Hitbox.draw(g, partial);
		draw(g);
		Effects.draw(g);
		Extras.food(g);
		CrosshairAddons.draw(g);
		Extras.shieldBar(g);
	}

	public static void draw(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		for (Module m : Module.values()) {
			if (!m.onScreen() || !m.on()) {
				continue;
			}
			int x = m.x(), y = m.y();
			if (m == Module.KEYS) {
				key(g, mc, mc.options.keyUp, "W", x + 22, y, 20);
				key(g, mc, mc.options.keyLeft, "A", x, y + 22, 20);
				key(g, mc, mc.options.keyDown, "S", x + 22, y + 22, 20);
				key(g, mc, mc.options.keyRight, "D", x + 44, y + 22, 20);
				key(g, mc, mc.options.keyAttack, "LMB", x, y + 44, 31);
				key(g, mc, mc.options.keyUse, "RMB", x + 33, y + 44, 31);
				key(g, mc, mc.options.keyJump, "---", x, y + 66, 64);
				continue;
			}
			if (m == Module.ARMOR) {
				Extras.armor(g, x, y, color(m));
				continue;
			}
			if (m == Module.TOTEM && (!Settings.flag("totem.counter", true)
					|| !(mc.screen instanceof MoveScreen) && Extras.count(Items.TOTEM_OF_UNDYING) == 0)) {
				continue;
			}
			String text = text(mc, m);
			if (m == Module.SPRINT) {
				if (text == null) {
					continue;
				}
				if (!(mc.screen instanceof MoveScreen) && Toggle.show() == 2) {
					// small, just under the crosshair
					Compat.push(g, g.guiWidth() / 2f, g.guiHeight() / 2f + 10, 0.75f);
					g.drawCenteredString(mc.font, text, 0, 0, color(m));
					Compat.pop(g);
					continue;
				}
				if (Toggle.show() == 1) {
					Item icon = text.startsWith("[Sneak") ? Items.LEATHER_BOOTS : text.startsWith("[Flying") ? Items.ELYTRA : Items.FEATHER;
					if (Settings.flag(m.id + ".background", true)) {
						g.fill(x, y, x + 18, y + 18, 0x80000000);
					}
					Compat.item(g, new ItemStack(icon), x + 1, y + 1, 1);
					continue;
				}
			}
			if (m == Module.SHIELD && !(mc.screen instanceof MoveScreen)
					&& (Shield.state() == null || !Settings.flag("shield.status", true))) {
				continue;
			}
			if (Settings.flag(m.id + ".background", true)) {
				g.fill(x, y, x + mc.font.width(text) + 6, y + 13, 0x80000000);
			}
			int color = color(m);
			if (m == Module.PING && Settings.flag("ping.shade", true) && ping() >= 0) {
				color = ping() < 60 ? 0xFF86EFAC : ping() < 130 ? 0xFFFDE047 : 0xFFFB7185;
			}
			if (m == Module.SHIELD && "BLOCKING".equals(Shield.state())) {
				color = 0xFF86EFAC;
			} else if (m == Module.SHIELD && "DISABLED".equals(Shield.state())) {
				color = 0xFFFB7185;
			}
			g.drawString(mc.font, text, x + 3, y + 3, color, true);
		}
	}

	public static int width(Module m) {
		if (m == Module.SPRINT && Toggle.show() == 1) {
			return 18;
		}
		return m == Module.KEYS ? 64 : m == Module.ARMOR ? Extras.armorWidth() : Minecraft.getInstance().font.width(String.valueOf(text(Minecraft.getInstance(), m))) + 6;
	}

	public static int height(Module m) {
		return m == Module.KEYS ? 86 : m == Module.ARMOR ? 22 : m == Module.SPRINT && Toggle.show() == 1 ? 18 : 13;
	}

	// what the server measured for this player, or -1 when not connected
	private static int ping() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.getConnection() == null || mc.player == null) {
			return -1;
		}
		var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
		return info == null ? -1 : info.getLatency();
	}

	private static String text(Minecraft mc, Module m) {
		if (m == Module.FPS) {
			return "FPS " + mc.getFps();
		}
		if (m == Module.CPS) {
			return "CPS " + leftCps + " | " + rightCps;
		}
		if (m == Module.SPRINT) {
			return Toggle.state(mc);
		}
		if (m == Module.TOTEM) {
			return "Totems " + Extras.count(Items.TOTEM_OF_UNDYING);
		}
		if (m == Module.PING) {
			int ping = ping();
			return "Ping " + (ping < 0 ? "-" : Integer.toString(ping)) + " ms";
		}
		if (m == Module.SHIELD) {
			String state = Shield.state();
			return "Shield " + (state == null ? "READY" : state);
		}
		return mc.player == null ? "XYZ 0 64 0"
				: String.format(Locale.ROOT, "XYZ %.0f %.0f %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
	}

	private static int color(Module m) {
		return COLORS[Math.floorMod(Settings.number(m.id + ".color", 0), COLORS.length)];
	}

	private static int count(ArrayDeque<Long> clicks, boolean clicked, long now) {
		if (clicked) {
			clicks.add(now);
		}
		while (!clicks.isEmpty() && now - clicks.peek() > 1000) {
			clicks.poll();
		}
		return clicks.size();
	}

	private static void key(GuiGraphics g, Minecraft mc, KeyMapping key, String label, int x, int y, int width) {
		boolean down = key.isDown();
		if (down || Settings.flag("keys.background", true)) {
			g.fill(x, y, x + width, y + 20, down ? 0xC0F0B4DC : 0x80000000);
		}
		g.drawString(mc.font, label, x + (width - mc.font.width(label)) / 2, y + 6, down ? 0xFF3A1840 : color(Module.KEYS), false);
	}
}
