package dev.axolotl;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Drag the on-screen parts to where you want them. */
public class MoveScreen extends Screen {
	private Module dragged;
	private boolean was = true;
	private int offsetX, offsetY;

	public MoveScreen() {
		super(Component.literal("Move HUD"));
	}

	@Override
	protected void init() {
		addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
				.bounds(width / 2 - 50, height / 2, 100, 20).build());
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		boolean down = Hud.mouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		if (down && !was) {
			for (Module m : Module.values()) {
				if (m.onScreen() && m.on() && mouseX >= m.x() && mouseX < m.x() + Hud.width(m)
						&& mouseY >= m.y() && mouseY < m.y() + Hud.height(m)) {
					dragged = m;
					offsetX = mouseX - m.x();
					offsetY = mouseY - m.y();
				}
			}
		}
		if (!down) {
			dragged = null;
		}
		was = down;
		if (dragged != null) {
			dragged.move(Math.max(0, Math.min(width - Hud.width(dragged), mouseX - offsetX)),
					Math.max(0, Math.min(height - Hud.height(dragged), mouseY - offsetY)));
		}
		super.render(g, mouseX, mouseY, delta);
		Hud.draw(g);
		g.drawCenteredString(font, "Drag the boxes with the mouse", width / 2, height / 2 - 16, 0xFFFFFFFF);
	}

	@Override
	public void onClose() {
		Settings.save();
		minecraft.setScreen(new MenuScreen());
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
