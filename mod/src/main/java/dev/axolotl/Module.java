package dev.axolotl;

import net.minecraft.client.Minecraft;

/** One thing in the menu that can be turned on and off. */
public enum Module {
	FPS("fps", "FPS", "Frames per second", true, 4, 4),
	CPS("cps", "CPS", "Clicks per second", true, 4, 20),
	COORDS("coords", "Coordinates", "Where you are", true, 4, 36),
	KEYS("keys", "Keystrokes", "Keys and mouse on screen", true, 4, 56),
	SHIELD("shield", "Shield", "Fix Shield, height, state", true, 4, 146),
	ZOOM("zoom", "Zoom", "Hold C to zoom", true, -1, -1),
	HITBOX("hitbox", "Hitbox", "Boxes around players and mobs", false, -1, -1),
	SPRINT("sprint", "Toggle", "Toggle sprint and sneak, shown on screen", true, 4, 192),
	EFFECTS("effects", "Effect Bars", "Time left on your potion effects", true, -1, -1),
	BOOST("boost", "FPS Booster", "Turns off heavy effects", false, -1, -1),
	HURTCAM("hurtcam", "No Hurtcam", "No camera shake when hit", true, -1, -1),
	LOWFIRE("lowfire", "Low Fire", "Smaller flames on screen", true, -1, -1),
	APPLE("apple", "AppleSkin", "Saturation and food value", true, -1, -1),
	CLEAN("clean", "Clean View", "Fewer particles in your face", true, -1, -1),
	VIEW("view", "View Model", "Size and place of held items", true, -1, -1),
	TOTEM("totem", "Totem", "Totem count and smaller pop", true, 4, 162),
	ARMOR("armor", "Armor HUD", "Your armor beside the hotbar", true, -2, -2),
	NODEATH("nodeath", "No Death Animation", "Dead mobs and players vanish", false, -1, -1),
	HOTBAR("hotbar", "Hotbar Repeat Fix", "A held number key counts once", true, -1, -1),
	BACTRO("bactro", "Bactro", "Clear water and lava, fullbright, fog", true, -1, -1),
	CROSSHAIR("crosshair", "Crosshair Addons", "Elytra, rocket, target, hitmarker", true, -1, -1),
	NAMETAG("nametag", "NameTag", "See your own name (F5)", true, -1, -1),
	BLUR("blur", "Motion Blur", "Smooth trail when you turn", false, -1, -1),
	PING("ping", "Ping", "Your delay to the server", true, 4, 176);

	public final String id, title, about;
	private final boolean start;
	private final int startX, startY;

	Module(String id, String title, String about, boolean start, int x, int y) {
		this.id = id;
		this.title = title;
		this.about = about;
		this.start = start;
		this.startX = x;
		this.startY = y;
	}

	private static final boolean REAL_APPLESKIN = present("squeek.appleskin.AppleSkin");

	private static boolean present(String name) {
		try {
			Class.forName(name, false, Module.class.getClassLoader());
			return true;
		} catch (ClassNotFoundException | LinkageError e) {
			return false;
		}
	}

	/** Whether this game version has what the module needs. */
	public boolean here() {
		// the real AppleSkin mod does this job when it is in
		if (this == APPLE && REAL_APPLESKIN) {
			return false;
		}
		//#if MC < 12106
		return this != BLUR;
		//#else
		return true;
		//#endif
	}

	public boolean on() {
		return here() && Settings.flag(id + ".on", start);
	}

	public void toggle() {
		Settings.set(id + ".on", !on());
		if (this == BOOST) {
			Booster.apply();
		}
		Settings.save();
	}

	public boolean onScreen() {
		return startX != -1;
	}

	public int x() {
		// -2: beside the hotbar, wherever that is on this screen
		return Settings.number(id + ".x", startX != -2 ? startX : Minecraft.getInstance().getWindow().getGuiScaledWidth() / 2 + 98);
	}

	public int y() {
		return Settings.number(id + ".y", startY != -2 ? startY : Minecraft.getInstance().getWindow().getGuiScaledHeight() - 22);
	}

	public void move(int x, int y) {
		Settings.set(id + ".x", x);
		Settings.set(id + ".y", y);
	}

	public void reset() {
		Settings.clear(id + ".x");
		Settings.clear(id + ".y");
	}
}
