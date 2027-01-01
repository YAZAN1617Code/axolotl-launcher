package dev.axolotl;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * The mark beside the names of players who use the launcher: the player, and the
 * friends named in the NameTag settings. Finding others by itself would need a
 * server of our own.
 */
public final class Badge {
	private static String saved;
	private static final Set<String> FRIENDS = new LinkedHashSet<>();

	private Badge() {
	}

	private static Set<String> friends() {
		String now = Settings.get("friends", "");
		if (!now.equals(saved)) {
			saved = now;
			FRIENDS.clear();
			for (String name : now.split(",")) {
				if (!name.isBlank()) {
					FRIENDS.add(name.trim().toLowerCase(Locale.ROOT));
				}
			}
		}
		return FRIENDS;
	}

	public static String list() {
		return friends().isEmpty() ? "none yet" : String.join(", ", friends());
	}

	/** Adds the name, or takes it away when it is there already. */
	public static void flip(String typed) {
		String name = typed.trim().toLowerCase(Locale.ROOT);
		if (!name.matches("[a-z0-9_]{1,16}")) {
			return;
		}
		Set<String> names = new LinkedHashSet<>(friends());
		if (!names.remove(name)) {
			names.add(name);
		}
		Settings.set("friends", String.join(",", names));
		Settings.save();
	}

	public static Component mark(String name, Component shown) {
		Minecraft mc = Minecraft.getInstance();
		if (!Settings.flag("badge.on", true)
				|| !(name.equalsIgnoreCase(mc.getUser().getName()) || friends().contains(name.toLowerCase(Locale.ROOT)))) {
			return shown;
		}
		return Component.empty().append(Component.literal("\u2756 ").withStyle(ChatFormatting.LIGHT_PURPLE)).append(shown);
	}
}
