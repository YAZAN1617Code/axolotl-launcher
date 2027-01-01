package dev.axolotl;

import com.google.common.collect.Ordering;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.effect.MobEffectInstance;

/** How much of each effect is left, on its icon: a bar or a countdown. */
public final class Effects {
	// the longest and the latest time seen for each effect, in ticks
	private static final Map<Object, int[]> SEEN = new HashMap<>();

	private Effects() {
	}

	static void draw(GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		if (!Module.EFFECTS.on() || mc.player == null) {
			return;
		}
		var active = mc.player.getActiveEffects();
		SEEN.keySet().removeIf(kind -> active.stream().noneMatch(e -> e.getEffect().equals(kind)));
		for (MobEffectInstance effect : active) {
			int now = effect.getDuration();
			int[] seen = SEEN.computeIfAbsent(effect.getEffect(), kind -> new int[] {now, now});
			if (now > seen[1] + 20) {
				seen[0] = now;
			}
			seen[1] = now;
		}
		if (mc.screen instanceof AbstractContainerScreen) {
			return;
		}
		boolean countdown = Settings.number("effects.mode", 0) == 1;
		int good = 0, bad = 0;
		// the same order and places the game gives its icons
		for (MobEffectInstance effect : Ordering.natural().reverse().sortedCopy(active)) {
			if (!effect.showIcon()) {
				continue;
			}
			int x = g.guiWidth(), y = mc.isDemo() ? 16 : 1;
			if (effect.getEffect().value().isBeneficial()) {
				x -= 25 * ++good;
			} else {
				x -= 25 * ++bad;
				y += 26;
			}
			int[] seen = SEEN.get(effect.getEffect());
			float left = effect.isInfiniteDuration() || seen == null || seen[0] <= 0 ? 1 : Math.min(1f, effect.getDuration() / (float) seen[0]);
			int color = left > 0.5f ? 0xFF86EFAC : left > 0.2f ? 0xFFFDE047 : 0xFFFB7185;
			if (countdown) {
				g.drawCenteredString(mc.font, time(effect), x + 12, y + 15, color);
			} else {
				g.fill(x + 3, y + 20, x + 21, y + 23, 0xC0000000);
				g.fill(x + 3, y + 20, x + 3 + Math.max(1, Math.round(18 * left)), y + 22, color);
			}
		}
	}

	private static String time(MobEffectInstance effect) {
		if (effect.isInfiniteDuration()) {
			return "\u221e";
		}
		int seconds = effect.getDuration() / 20;
		return seconds >= 3600 ? "1h+" : seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
	}
}
