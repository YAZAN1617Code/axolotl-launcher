package dev.axolotl;

import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The settings of one module. */
public class OptionsScreen extends Screen {
	private final Module module;
	private int row;

	public OptionsScreen(Module module) {
		super(Component.literal(module.title));
		this.module = module;
	}

	private int friendsAt;

	@Override
	protected void init() {
		row = 0;
		if (module.onScreen()) {
			String color = module.id + ".color";
			option(() -> "Color: " + Hud.COLOR_NAMES[Math.floorMod(Settings.number(color, 0), Hud.COLORS.length)],
					() -> Settings.set(color, (Settings.number(color, 0) + 1) % Hud.COLORS.length));
			if (module != Module.ARMOR) {
				toggle("Background", module.id + ".background", true);
			}
			option(() -> "Reset position", module::reset);
		}
		switch (module) {
			case SHIELD -> shield();
			case ARMOR -> {
				toggle("Durability numbers", "armor.numbers", false);
				toggle("Break warning", "armor.warn", true);
			}
			case NAMETAG -> friends();
			case HITBOX -> {
				option(() -> "Color: " + Hud.COLOR_NAMES[Math.floorMod(Settings.number("hitbox.color", 0), Hud.COLORS.length)],
						() -> Settings.set("hitbox.color", (Settings.number("hitbox.color", 0) + 1) % Hud.COLORS.length));
				toggle("Change color on aim", "hitbox.aim", true);
				option(() -> "Aim color: " + Hud.COLOR_NAMES[Math.floorMod(Settings.number("hitbox.aimcolor", 6), Hud.COLORS.length)],
						() -> Settings.set("hitbox.aimcolor", (Settings.number("hitbox.aimcolor", 6) + 1) % Hud.COLORS.length));
				toggle("Items and arrows too", "hitbox.all", false);
			}
			case SPRINT -> {
				option(() -> "Show as: " + Toggle.SHOW[Toggle.show()],
						() -> Settings.set("sprint.show", (Toggle.show() + 1) % Toggle.SHOW.length));
				toggle("Toggle sprint", "sprint.sprint", true);
				toggle("Toggle sneak", "sprint.sneak", false);
			}
			case EFFECTS -> option(() -> "Show as: " + (Settings.number("effects.mode", 0) == 1 ? "Countdown" : "Bars"),
					() -> Settings.set("effects.mode", 1 - Settings.number("effects.mode", 0) % 2));
			case ZOOM -> option(() -> "Zoom: " + Settings.number("zoom.power", 4) + "x",
					() -> Settings.set("zoom.power", Settings.number("zoom.power", 4) >= 8 ? 2 : Settings.number("zoom.power", 4) * 2));
			case LOWFIRE -> option(() -> "Lower by: " + Settings.number("lowfire.height", 2),
					() -> Settings.set("lowfire.height", Settings.number("lowfire.height", 2) % 3 + 1));
			case BOOST -> {
				for (int i = 0; i < Booster.PARTS.length; i++) {
					String part = Booster.PARTS[i], name = Booster.NAMES[i];
					option(() -> name + ": " + onOff(Booster.wants(part)), () -> {
						Settings.set("boost." + part, !Booster.wants(part));
						Booster.apply();
					});
				}
			}
			case CLEAN -> {
				toggle("Hide my potion swirls", "clean.swirls", true);
				percent("Totem sparks", "clean.totem", 50);
				percent("Food crumbs", "clean.crumbs", 50);
			}
			case VIEW -> {
				step("Size %", "view.size", 100, 10, 40, 160);
				step("Side", "view.side", 0, 1, -10, 10);
				step("Height", "view.up", 0, 1, -10, 10);
				step("Distance", "view.away", 0, 1, -10, 10);
				step("Tilt", "view.rx", 0, 15, -180, 180);
				step("Turn", "view.ry", 0, 15, -180, 180);
				step("Roll", "view.rz", 0, 15, -180, 180);
				option(() -> "Reset", () -> {
					for (String key : new String[] {"size", "side", "up", "away", "rx", "ry", "rz"}) {
						Settings.clear("view." + key);
					}
					rebuildWidgets();
				});
			}
			case TOTEM -> {
				toggle("Counter", "totem.counter", true);
				percent("Pop animation", "totem.pop", 50);
			}
			case BACTRO -> {
				toggle("Fullbright", "bactro.bright", false);
				toggle("Steady night vision", "bactro.night", true);
				toggle("No pumpkin blur", "bactro.pumpkin", true);
				toggle("No fog", "bactro.nofog", false);
				toggle("Clear water", "bactro.water", true);
				toggle("Clear lava", "bactro.lava", true);
			}
			case CROSSHAIR -> {
				toggle("Environment blend", "crosshair.blend", true);
				toggle("Elytra icon", "crosshair.elytra", true);
				toggle("Rocket duration", "crosshair.rockets", true);
				toggle("Rocket needs elytra", "crosshair.rocketwings", true);
				toggle("Player indicator", "crosshair.target", true);
				toggle("Mob indicator", "crosshair.mobs", false);
				toggle("Arrow hitmarker", "crosshair.hits", true);
				toggle("Hitmarker on attack", "crosshair.melee", false);
				toggle("Shield indicator", "crosshair.shield", false);
				toggle("Shield break", "crosshair.break", false);
			}
			case BLUR -> option(() -> "Strength: " + MotionBlur.STRENGTHS[MotionBlur.strength()],
					() -> Settings.set("blur.strength", (MotionBlur.strength() + 1) % MotionBlur.STRENGTHS.length));
			case PING -> toggle("Colour by speed", "ping.shade", true);
			default -> {
			}
		}
		addRenderableWidget(Button.builder(Component.literal("Back"), button -> onClose())
				.bounds(width / 2 - 100, height - 28, 200, 20).build());
	}

	private void friends() {
		toggle("Launcher mark by names", "badge.on", true);
		int x = width / 2 - 154, y = 32 + (row + 1) / 2 * 22 + 16;
		EditBox name = new EditBox(font, x, y, 152, 20, Component.literal("Friend's name"));
		name.setMaxLength(16);
		addRenderableWidget(name);
		addRenderableWidget(Button.builder(Component.literal("Add / remove friend"), button -> {
			Badge.flip(name.getValue());
			rebuildWidgets();
		}).bounds(x + 156, y, 152, 20).build());
		friendsAt = y + 26;
	}

	private void shield() {
		toggle("Fix Shield", "shield.fix", true);
		toggle("Raise bar", "shield.bar", true);
		option(() -> "State text: " + onOff(Settings.flag("shield.status", true)),
				() -> Settings.set("shield.status", !Settings.flag("shield.status", true)));
		for (boolean blocking : new boolean[] {false, true}) {
			String when = blocking ? "Blocking" : "Holding";
			for (int by : new int[] {-1, 1}) {
				option(() -> when + (by < 0 ? ": lower (" : ": higher (") + Shield.height(blocking) + ")", () -> {
					Shield.move(blocking, by);
					rebuildWidgets();
				});
			}
		}
		option(() -> "Smaller: " + Settings.number("shield.far", 0),
				() -> Settings.set("shield.far", (Settings.number("shield.far", 0) + 1) % 5));
		option(() -> "To the side: " + Settings.number("shield.side", 0),
				() -> Settings.set("shield.side", (Settings.number("shield.side", 0) + 1) % 5));
	}

	private void toggle(String label, String key, boolean start) {
		option(() -> label + ": " + onOff(Settings.flag(key, start)), () -> Settings.set(key, !Settings.flag(key, start)));
	}

	// 100 -> 75 -> 50 -> 25 -> 100
	private void percent(String label, String key, int start) {
		option(() -> label + ": " + Settings.number(key, start) + "%", () -> {
			int now = Settings.number(key, start);
			Settings.set(key, now <= 25 ? 100 : now - 25);
		});
	}

	private void step(String label, String key, int start, int by, int min, int max) {
		for (int way : new int[] {-by, by}) {
			option(() -> label + (way < 0 ? " - (" : " + (") + Settings.number(key, start) + ")", () -> {
				Settings.set(key, Math.max(min, Math.min(max, Settings.number(key, start) + way)));
				rebuildWidgets();
			});
		}
	}

	private static String onOff(boolean on) {
		return on ? "ON" : "OFF";
	}

	// two columns, so that long lists fit a small window
	private void option(Supplier<String> label, Runnable change) {
		int x = width / 2 - 154 + row % 2 * 156;
		int y = 32 + row / 2 * 22;
		row++;
		addRenderableWidget(Button.builder(Component.literal(label.get()), button -> {
			change.run();
			Settings.save();
			button.setMessage(Component.literal(label.get()));
		}).bounds(x, y, 152, 20).build());
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		if (module == Module.NAMETAG) {
			g.drawCenteredString(font, "Type a friend's name. Marked friends: " + Badge.list(), width / 2, friendsAt, 0xFFD1C9D3);
		}
		g.drawCenteredString(font, module.title + (row == 0 ? " has no settings" : " settings"), width / 2, 16, 0xFFF0B4DC);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(new MenuScreen());
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
