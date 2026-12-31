package dev.axolotl;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** A picture of our own, handed to the game once. */
public record Picture(Identifier id, int width, int height) {
	/** Null when the stream is missing or is not a PNG. */
	public static Picture load(String name, InputStream stream) {
		if (stream == null) {
			return null;
		}
		try (InputStream in = stream) {
			NativeImage image = NativeImage.read(in);
			Identifier id = Identifier.fromNamespaceAndPath("axolotl", name);
			//#if MC >= 12105
			Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "axolotl " + name, image));
			//#else
			Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
			//#endif
			return new Picture(id, image.getWidth(), image.getHeight());
		} catch (IOException ignored) {
			return null;
		}
	}

	/** One of the pictures packed with the client. */
	public static Picture own(String name) {
		return load(name, Picture.class.getResourceAsStream("/axolotl/" + name + ".png"));
	}
}
