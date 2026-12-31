package dev.axolotl;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Shield sounds that go missing. Adapted from Shield Fixes by Walksy
 * (MIT licence, see LICENSE-ShieldFixes.txt).
 */
public final class ShieldFix {
	private ShieldFix() {
	}

	public static boolean on() {
		return Module.SHIELD.on() && Settings.flag("shield.fix", true);
	}

	/** The player hits someone: a shield that stops the hit is heard at once. */
	public static void attack(Player attacker, Player target) {
		if (!on() || !target.isBlocking() || attacker.getMainHandItem().is(ItemTags.AXES)) {
			return;
		}
		Vec3 to = attacker.position().vectorTo(target.position()).normalize();
		if (new Vec3(to.x, 0, to.z).dot(target.getViewVector(1)) < 0) {
			//#if MC >= 12105
			play(target, SoundEvents.SHIELD_BLOCK.value());
			//#else
			play(target, SoundEvents.SHIELD_BLOCK);
			//#endif
		}
	}

	/** The server says a shield was knocked down; older games play that themselves. */
	public static void disabled(LivingEntity entity) {
		//#if MC >= 12105
		if (on() && entity.getUseItem().is(Items.SHIELD)) {
			play(entity, SoundEvents.SHIELD_BREAK.value());
		}
		//#endif
	}

	private static void play(LivingEntity at, SoundEvent sound) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null) {
			mc.level.playLocalSound(at.getX(), at.getY(), at.getZ(), sound, at.getSoundSource(), 1f,
					0.8f + mc.level.random.nextFloat() * 0.4f, false);
		}
	}
}
