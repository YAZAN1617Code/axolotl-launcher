package dev.axolotl;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Every choice, kept in config/axolotl.properties. */
public final class Settings {
	private static final Properties VALUES = new Properties();
	private static final Path FILE = Path.of("config", "axolotl.properties").toAbsolutePath();

	static {
		try (Reader in = Files.newBufferedReader(FILE)) {
			VALUES.load(in);
		} catch (IOException | IllegalArgumentException ignored) {
			// first start: the defaults are used
		}
	}

	private Settings() {
	}

	public static String get(String key, String fallback) {
		return VALUES.getProperty(key, fallback);
	}

	public static int number(String key, int fallback) {
		try {
			return Integer.parseInt(VALUES.getProperty(key, ""));
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	public static boolean flag(String key, boolean fallback) {
		return Boolean.parseBoolean(get(key, Boolean.toString(fallback)));
	}

	public static void set(String key, Object value) {
		VALUES.setProperty(key, String.valueOf(value));
	}

	public static void clear(String key) {
		VALUES.remove(key);
	}

	public static void save() {
		try (Writer out = Files.newBufferedWriter(Files.createDirectories(FILE.getParent()).resolve(FILE.getFileName()))) {
			VALUES.store(out, "Axolotl Client");
		} catch (IOException ignored) {
			// the choices still hold until the game closes
		}
	}
}
