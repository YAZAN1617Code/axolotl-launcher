package dev.axolotl.mixin;

import dev.axolotl.Module;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
//#if MC >= 12109
import net.minecraft.client.input.KeyEvent;
//#endif
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A held number key counts once, and the last one pressed wins. */
@Mixin(KeyboardHandler.class)
public class KeyboardMixin {
	@Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
	//#if MC >= 12109
	private void axolotl$once(long window, int action, KeyEvent event, CallbackInfo info) {
	//#else
	private void axolotl$once(long window, int code, int scancode, int action, int mods, CallbackInfo info) {
	//#endif
		Minecraft mc = Minecraft.getInstance();
		if (!Module.HOTBAR.on() || mc.screen != null || mc.player == null || action == GLFW.GLFW_RELEASE) {
			return;
		}
		for (KeyMapping slot : mc.options.keyHotbarSlots) {
			//#if MC >= 12109
			if (!slot.matches(event)) {
			//#else
			if (!slot.matches(code, scancode)) {
			//#endif
				continue;
			}
			if (action == GLFW.GLFW_REPEAT) {
				info.cancel();
			} else {
				for (KeyMapping other : mc.options.keyHotbarSlots) {
					while (other != slot && other.consumeClick()) {
						// an older press that has not run yet is dropped
					}
				}
			}
			return;
		}
	}
}
