package dev.axolotl;

//#if MC >= 12106
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;
//#endif

/** Lays a fading copy of the last frames over the world. The HUD stays sharp. */
public final class MotionBlur {
	public static final String[] STRENGTHS = {"Low", "Medium", "High"};

	private MotionBlur() {
	}

	public static int strength() {
		return Math.floorMod(Settings.number("blur.strength", 1), STRENGTHS.length);
	}

	//#if MC >= 12106
	/** False when the effect could not be loaded. */
	public static boolean apply(int strength, GraphicsResourceAllocator pool) {
		Minecraft mc = Minecraft.getInstance();
		PostChain chain = mc.getShaderManager().getPostChain(
				Identifier.fromNamespaceAndPath("axolotl", "motion_blur_" + (strength + 1)), LevelTargetBundle.MAIN_TARGETS);
		if (chain == null) {
			return false;
		}
		chain.process(mc.getMainRenderTarget(), pool);
		return true;
	}
	//#endif
}
