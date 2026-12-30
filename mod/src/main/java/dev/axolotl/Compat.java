package dev.axolotl;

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

	public static void item(GuiGraphics g, ItemStack stack, float x, float y, float scale) {
		push(g, x, y, scale);
		g.renderItem(stack, 0, 0);
		pop(g);
	}

	public static void picture(GuiGraphics g, Identifier id, int x, int y, int w, int h) {
		//#if MC >= 12106
		g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0, 0, w, h, w, h);
		//#else
		//#if MC >= 12102
		g.blit(RenderType::guiTextured, id, x, y, 0, 0, w, h, w, h);
		//#else
		g.blit(id, x, y, 0, 0, w, h, w, h);
		//#endif
		//#endif
	}
}
