package dev.axolotl;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/** Which parts are on, kept in config/axolotl.properties. */
public final class Settings {
	public static final String[] NAMES = {"fps", "cps", "keys", "coords"};
	private static final Properties VALUES = new Properties();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("axolotl.properties");

	static {
		try (Reader in = Files.newBufferedReader(FILE)) {
			VALUES.load(in);
		} catch (IOException | IllegalArgumentException ignored) {
			// first start: everything is on
		}
	}

	private Settings() {
	}

	public static boolean on(String name) {
		return !"false".equals(VALUES.getProperty(name));
	}

	public static void toggle(String name) {
		VALUES.setProperty(name, Boolean.toString(!on(name)));
		try (Writer out = Files.newBufferedWriter(FILE)) {
			VALUES.store(out, "Axolotl Client");
		} catch (IOException ignored) {
			// the choice still holds until the game closes
		}
	}
}
