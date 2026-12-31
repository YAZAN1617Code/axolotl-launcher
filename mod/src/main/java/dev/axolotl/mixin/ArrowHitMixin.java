package dev.axolotl.mixin;

import dev.axolotl.CrosshairAddons;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server says when an arrow of yours has hit a player. */
@Mixin(ClientPacketListener.class)
public class ArrowHitMixin {
	@Inject(method = "handleGameEvent", at = @At("HEAD"))
	private void axolotl$hit(ClientboundGameEventPacket packet, CallbackInfo info) {
		//#if MC >= 12105
		if (packet.getEvent() == ClientboundGameEventPacket.PLAY_ARROW_HIT_SOUND) {
		//#else
		if (packet.getEvent() == ClientboundGameEventPacket.ARROW_HIT_PLAYER) {
		//#endif
			CrosshairAddons.hit();
		}
	}
}
