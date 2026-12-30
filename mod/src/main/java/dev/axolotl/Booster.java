package dev.axolotl;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
//#if MC >= 12102
import net.minecraft.server.level.ParticleStatus;
//#else
import net.minecraft.client.ParticleStatus;
//#endif
import java.util.function.Function;

/**
 * Lowers the settings that cost the most frames, and puts the player's own
 * values back when it is turned off.
 */
public final class Booster {
	public static final String[] PARTS = {"clouds", "particles", "shadows", "lighting", "entities", "biomes", "vsync", "distance"};
	public static final String[] NAMES = {"No clouds", "Few particles", "No entity shadows", "Flat lighting",
			"Hide far entities", "No biome blending", "No VSync, no FPS limit", "Short view distance (8)"};

	private Booster() {
	}

	public static boolean wants(String part) {
		return Settings.flag("boost." + part, true);
	}

	public static void apply() {
		Options o = Minecraft.getInstance().options;
		boolean on = Module.BOOST.on();
		change("clouds", on && wants("clouds"), o.cloudStatus(), CloudStatus.OFF, CloudStatus::valueOf);
		change("particles", on && wants("particles"), o.particles(), ParticleStatus.MINIMAL, ParticleStatus::valueOf);
		change("shadows", on && wants("shadows"), o.entityShadows(), false, Boolean::valueOf);
		change("lighting", on && wants("lighting"), o.ambientOcclusion(), false, Boolean::valueOf);
		change("entities", on && wants("entities"), o.entityDistanceScaling(), 0.5, Double::valueOf);
		change("biomes", on && wants("biomes"), o.biomeBlendRadius(), 0, Integer::valueOf);
		change("vsync", on && wants("vsync"), o.enableVsync(), false, Boolean::valueOf);
		change("limit", on && wants("vsync"), o.framerateLimit(), 260, Integer::valueOf);
		change("distance", on && wants("distance"), o.renderDistance(), 8, Integer::valueOf);
		o.save();
		Settings.save();
	}

	private static <T> void change(String name, boolean boost, OptionInstance<T> option, T fast, Function<String, T> read) {
		String key = "boost.before." + name;
		String before = Settings.get(key, "");
		if (boost) {
			if (before.isEmpty()) {
				T now = option.get();
				Settings.set(key, now instanceof Enum<?> e ? e.name() : now);
			}
			option.set(fast);
		} else if (!before.isEmpty()) {
			try {
				option.set(read.apply(before));
			} catch (IllegalArgumentException ignored) {
				// an unreadable old value is left alone
			}
			Settings.set(key, "");
		}
	}
}
