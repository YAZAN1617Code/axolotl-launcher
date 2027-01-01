package dev.axolotl;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Sprint and sneak as switches: press once to keep it, press again to stop. */
public final class Toggle {
	public static final String[] SHOW = {"Text", "Icon", "By the crosshair"};
	private static boolean sprint, sneak, sprintWas, sneakWas, holding;

	private Toggle() {
	}

	public static int show() {
		return Math.floorMod(Settings.number("sprint.show", 0), SHOW.length);
	}

	// the key itself, whatever the game has been told about it
	private static boolean pressed(KeyMapping mapping) {
		InputConstants.Key key = InputConstants.getKey(mapping.saveString());
		if (key.getType() == InputConstants.Type.MOUSE) {
			return Hud.mouse(key.getValue());
		}
		return key.getValue() >= 32 && Hud.held(key.getValue());
	}

	static void update(Minecraft mc) {
		boolean playing = mc.screen == null && mc.player != null;
		boolean sprintKey = playing && pressed(mc.options.keySprint);
		boolean sneakKey = playing && pressed(mc.options.keyShift);
		// the game's own switches, when they are on, are left to do the work
		if (Module.SPRINT.on() && Settings.flag("sprint.sprint", true) && !mc.options.toggleSprint().get()) {
			if (sprintKey && !sprintWas) {
				sprint = !sprint;
				if (!sprint) {
					mc.options.keySprint.setDown(false);
				}
			}
			if (sprint && playing && mc.options.keyUp.isDown()) {
				mc.options.keySprint.setDown(true);
			}
		} else if (sprint) {
			mc.options.keySprint.setDown(false);
			sprint = false;
		}
		boolean flying = mc.player != null && mc.player.getAbilities().flying;
		if (Module.SPRINT.on() && Settings.flag("sprint.sneak", false) && !mc.options.toggleCrouch().get()) {
			if (sneakKey && !sneakWas) {
				sneak = !sneak;
			}
		} else {
			sneak = false;
		}
		// never while flying: there the same key takes you down
		if (sneak && playing && !flying) {
			mc.options.keyShift.setDown(true);
			holding = true;
		} else if (holding && playing) {
			if (!sneakKey) {
				mc.options.keyShift.setDown(false);
			}
			holding = false;
		}
		sprintWas = sprintKey;
		sneakWas = sneakKey;
	}

	/** What the player is doing, or null when there is nothing to say. */
	static String state(Minecraft mc) {
		if (mc.screen instanceof MoveScreen || mc.player == null) {
			return "[Sprinting (Toggled)]";
		}
		if (mc.player.getAbilities().flying) {
			return "[Flying]";
		}
		if (mc.options.keyShift.isDown()) {
			return sneak || mc.options.toggleCrouch().get() ? "[Sneaking (Toggled)]" : "[Sneaking (Key Held)]";
		}
		if (sprint || mc.options.toggleSprint().get() && mc.options.keySprint.isDown()) {
			return "[Sprinting (Toggled)]";
		}
		if (pressed(mc.options.keySprint)) {
			return "[Sprinting (Key Held)]";
		}
		return mc.player.isSprinting() ? "[Sprinting (Vanilla)]" : null;
	}
}
