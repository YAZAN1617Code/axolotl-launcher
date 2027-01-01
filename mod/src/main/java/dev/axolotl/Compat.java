package dev.axolotl;

//#if MC < 12102
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
//#endif
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
//#if MC >= 12106
import net.minecraft.client.renderer.RenderPipelines;
//#else
//#if MC >= 12102
import net.minecraft.client.renderer.RenderType;
//#endif
//#endif

/** The few calls that differ from one game version to the next. */
public final class Compat {
	private Compat() {
	}

	public static long window() {
		//#if MC >= 12109
		return Minecraft.getInstance().getWindow().handle();
		//#else
		return Minecraft.getInstance().getWindow().getWindow();
		//#endif
	}

	/** Draws what follows at (x, y), magnified; end it with pop. */
	public static void push(GuiGraphics g, float x, float y, float scale) {
		//#if MC >= 12106
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		//#else
		g.pose().pushPose();
		g.pose().translate(x, y, 0);
		g.pose().scale(scale, scale, 1);
		//#endif
	}

	public static void pop(GuiGraphics g) {
		//#if MC >= 12106
		g.pose().popMatrix();
		//#else
		g.pose().popPose();
		//#endif
	}

	/** A straight line of any slant. */
	public static void line(GuiGraphics g, float x1, float y1, float x2, float y2, float thick, int color) {
		float length = (float) Math.hypot(x2 - x1, y2 - y1), angle = (float) Math.atan2(y2 - y1, x2 - x1);
		//#if MC >= 12106
		g.pose().pushMatrix();
		g.pose().translate(x1, y1);
		g.pose().rotate(angle);
		g.pose().scale(length, thick);
		g.fill(0, 0, 1, 1, color);
		g.pose().popMatrix();
		//#else
		g.pose().pushPose();
		g.pose().translate(x1, y1, 0);
		g.pose().mulPose(com.mojang.math.Axis.ZP.rotation(angle));
		g.pose().scale(length, thick, 1);
		g.fill(0, 0, 1, 1, color);
		g.pose().popPose();
		//#endif
	}

	public static void item(GuiGraphics g, ItemStack stack, float x, float y, float scale) {
		push(g, x, y, scale);
		g.renderItem(stack, 0, 0);
		pop(g);
	}

	/** A pixel of a white picture that turns what is behind it around, like the crosshair. */
	public static void inverted(GuiGraphics g, Identifier white, int x, int y) {
		//#if MC >= 12106
		g.blit(RenderPipelines.CROSSHAIR, white, x, y, 0, 0, 1, 1, 1, 1);
		//#else
		//#if MC >= 12102
		g.blit(RenderType::crosshair, white, x, y, 0, 0, 1, 1, 1, 1);
		//#else
		RenderSystem.enableBlend();
		RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR,
				GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
		g.blit(white, x, y, 0, 0, 1, 1, 1, 1);
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableBlend();
		//#endif
		//#endif
	}

	/** The part of a picture at (u, v) that is w wide and h high, at its own size. */
	public static void region(GuiGraphics g, Identifier id, int x, int y, float u, float v, int w, int h, int fullWidth, int fullHeight) {
		//#if MC >= 12106
		g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, fullWidth, fullHeight);
		//#else
		//#if MC >= 12102
		g.blit(RenderType::guiTextured, id, x, y, u, v, w, h, fullWidth, fullHeight);
		//#else
		RenderSystem.enableBlend();
		g.blit(id, x, y, u, v, w, h, fullWidth, fullHeight);
		//#endif
		//#endif
	}

	/** A pixel of a picture in memory, as alpha, red, green, blue. */
	public static int pixel(NativeImage image, int x, int y) {
		//#if MC >= 12102
		return image.getPixel(x, y);
		//#else
		return swapped(image.getPixelRGBA(x, y));
		//#endif
	}

	public static void setPixel(NativeImage image, int x, int y, int argb) {
		//#if MC >= 12102
		image.setPixel(x, y, argb);
		//#else
		image.setPixelRGBA(x, y, swapped(argb));
		//#endif
	}

	//#if MC < 12102
	private static int swapped(int color) {
		return color & 0xFF00FF00 | (color & 0xFF) << 16 | color >> 16 & 0xFF;
	}
	//#endif

	public static void picture(GuiGraphics g, Identifier id, int x, int y, int w, int h) {
		//#if MC >= 12106
		g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0, 0, w, h, w, h);
		//#else
		//#if MC >= 12102
		g.blit(RenderType::guiTextured, id, x, y, 0, 0, w, h, w, h);
		//#else
		// see-through parts stay see-through on these versions only when asked
		RenderSystem.enableBlend();
		g.blit(id, x, y, 0, 0, w, h, w, h);
		//#endif
		//#endif
	}
}
