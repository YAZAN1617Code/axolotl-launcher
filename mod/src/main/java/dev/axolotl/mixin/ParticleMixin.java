package dev.axolotl.mixin;

import dev.axolotl.Module;
import dev.axolotl.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public class ParticleMixin {
	@Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
	private void axolotl$hide(ParticleOptions options, double x, double y, double z, double dx, double dy, double dz,
			CallbackInfoReturnable<Particle> info) {
		Minecraft mc = Minecraft.getInstance();
		if (Module.CLEAN.on() && Settings.flag("clean.swirls", true) && options.getType() == ParticleTypes.ENTITY_EFFECT
				&& mc.player != null && mc.options.getCameraType().isFirstPerson()
				&& mc.player.getBoundingBox().inflate(0.5).contains(x, y, z)) {
			info.setReturnValue(null);
		}
	}

	@Inject(method = "createParticle", at = @At("RETURN"))
	private void axolotl$shrink(ParticleOptions options, double x, double y, double z, double dx, double dy, double dz,
			CallbackInfoReturnable<Particle> info) {
		Particle particle = info.getReturnValue();
		if (particle == null || !Module.CLEAN.on()) {
			return;
		}
		if (options.getType() == ParticleTypes.TOTEM_OF_UNDYING) {
			particle.scale(Settings.number("clean.totem", 50) / 100f);
		} else if (options.getType() == ParticleTypes.ITEM) {
			particle.scale(Settings.number("clean.crumbs", 50) / 100f);
		}
	}
}
