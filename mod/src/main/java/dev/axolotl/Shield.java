package dev.axolotl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Where the shield sits on the screen, and whether it really blocks right now. */
public final class Shield {
	private Shield() {
	}

	/** Steps the shield is moved up (+) or down (-). */
	public static int height(boolean blocking) {
		return Settings.number(blocking ? "shield.blockHeight" : "shield.height", blocking ? 0 : -3);
	}

	public static void move(boolean blocking, int by) {
		Settings.set(blocking ? "shield.blockHeight" : "shield.height", Math.max(-12, Math.min(4, height(blocking) + by)));
	}

	/**
	 * Fix Shield: in the player's own world the shield blocks as soon as it is
	 * raised. A server decides that for itself, so nothing changes there or in a
	 * world opened to friends. Returns the shield, or null to leave the game alone.
	 */
	public static ItemStack noDelay(LivingEntity entity) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || !Module.SHIELD.on() || !Settings.flag("shield.fix", true) || !mc.hasSingleplayerServer()
				|| mc.getSingleplayerServer() == null || mc.getSingleplayerServer().isPublished()) {
			return null;
		}
		if (!entity.getUUID().equals(player.getUUID()) || !entity.isUsingItem() || !entity.getUseItem().is(Items.SHIELD)) {
			return null;
		}
		return entity.getUseItem();
	}

	/**
	 * The state of the player's shield, or null without one. The game only
	 * blocks a moment after the shield is raised: that moment reads RAISING.
	 */
	public static String state() {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return null;
		}
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack stack = player.getItemInHand(hand);
			if (!stack.is(Items.SHIELD)) {
				continue;
			}
			//#if MC >= 12102
			if (player.getCooldowns().isOnCooldown(stack)) {
			//#else
			if (player.getCooldowns().isOnCooldown(stack.getItem())) {
			//#endif
				return "DISABLED";
			}
			if (player.isBlocking()) {
				return "BLOCKING";
			}
			return player.isUsingItem() && player.getUsedItemHand() == hand ? "RAISING" : "READY";
		}
		return null;
	}
}
