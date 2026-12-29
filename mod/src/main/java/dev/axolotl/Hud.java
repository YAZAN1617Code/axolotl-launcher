package dev.axolotl;

import java.util.ArrayDeque;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

/** Draws the on-screen parts once every frame. */
public final class Hud {
	private static final ArrayDeque<Long> LEFT = new ArrayDeque<>();
	private static final ArrayDeque<Long> RIGHT = new ArrayDeque<>();
	private static boolean leftWas, rightWas, shiftWas;

	private Hud() {
	}

	public static void render(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		long window = mc.getWindow().handle();

		boolean shift = GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
		if (shift && !shiftWas && mc.screen == null) {
			mc.setScreen(new MenuScreen());
		}
		shiftWas = shift;

		long now = System.currentTimeMillis();
		boolean left = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
		boolean right = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
		int leftCps = count(LEFT, left && !leftWas && mc.screen == null, now);
		int rightCps = count(RIGHT, right && !rightWas && mc.screen == null, now);
		leftWas = left;
		rightWas = right;

		if (mc.options.hideGui || mc.player == null || mc.getDebugOverlay().showDebugScreen()) {
			return;
		}
		int y = 4;
		if (Settings.on("fps")) {
			y = line(g, mc, "FPS " + mc.getFps(), y);
		}
		if (Settings.on("cps")) {
			y = line(g, mc, "CPS " + leftCps + " | " + rightCps, y);
		}
		if (Settings.on("coords")) {
			y = line(g, mc, String.format(Locale.ROOT, "XYZ %.0f %.0f %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ()), y);
		}
		if (Settings.on("keys")) {
			y += 4;
			key(g, mc, mc.options.keyUp, "W", 26, y, 20);
			key(g, mc, mc.options.keyLeft, "A", 4, y + 22, 20);
			key(g, mc, mc.options.keyDown, "S", 26, y + 22, 20);
			key(g, mc, mc.options.keyRight, "D", 48, y + 22, 20);
			key(g, mc, mc.options.keyAttack, "LMB", 4, y + 44, 31);
			key(g, mc, mc.options.keyUse, "RMB", 37, y + 44, 31);
			key(g, mc, mc.options.keyJump, "---", 4, y + 66, 64);
		}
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

	private static int line(GuiGraphics g, Minecraft mc, String text, int y) {
		g.fill(4, y, 10 + mc.font.width(text), y + 13, 0x80000000);
		g.drawString(mc.font, text, 7, y + 3, 0xFFFFFFFF, true);
		return y + 15;
	}

	private static void key(GuiGraphics g, Minecraft mc, KeyMapping key, String label, int x, int y, int width) {
		boolean down = key.isDown();
		g.fill(x, y, x + width, y + 20, down ? 0xC0F0B4DC : 0x80000000);
		g.drawString(mc.font, label, x + (width - mc.font.width(label)) / 2, y + 6, down ? 0xFF3A1840 : 0xFFFFFFFF, false);
	}
}
