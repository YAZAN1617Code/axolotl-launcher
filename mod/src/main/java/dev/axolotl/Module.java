package dev.axolotl;

/** One thing in the menu that can be turned on and off. */
public enum Module {
	FPS("fps", "FPS", "Frames per second", true, 4, 4),
	CPS("cps", "CPS", "Clicks per second", true, 4, 20),
	COORDS("coords", "Coordinates", "Where you are", true, 4, 36),
	KEYS("keys", "Keystrokes", "Keys and mouse on screen", true, 4, 56),
	SHIELD("shield", "Shield", "Lower it and see its state", true, 4, 146),
	ZOOM("zoom", "Zoom", "Hold C to zoom", true, -1, -1),
	SPRINT("sprint", "Toggle Sprint", "Sprint without holding", false, -1, -1),
	BOOST("boost", "FPS Booster", "Turns off heavy effects", false, -1, -1),
	HURTCAM("hurtcam", "No Hurtcam", "No camera shake when hit", true, -1, -1),
	LOWFIRE("lowfire", "Low Fire", "Smaller flames on screen", true, -1, -1);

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

	public boolean on() {
		return Settings.flag(id + ".on", start);
	}

	public void toggle() {
		Settings.set(id + ".on", !on());
		if (this == BOOST) {
			Booster.apply();
		}
		Settings.save();
	}

	public boolean onScreen() {
		return startX >= 0;
	}

	public int x() {
		return Settings.number(id + ".x", startX);
	}

	public int y() {
		return Settings.number(id + ".y", startY);
	}

	public void move(int x, int y) {
		Settings.set(id + ".x", x);
		Settings.set(id + ".y", y);
	}

	public void reset() {
		move(startX, startY);
	}
}
