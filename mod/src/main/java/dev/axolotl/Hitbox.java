package dev.axolotl;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The box around players and mobs, drawn over the picture. Only those the player
 * can see get one, so it never shows anybody behind a wall.
 */
public final class Hitbox {
	private static final Matrix4f BOB = new Matrix4f();
	private static float fov = 70;
	private static boolean world;

	private Hitbox() {
	}

	/** The game has just worked out how wide it looks, for the world or for the hand. */
	public static void view(float degrees, boolean ofWorld) {
		world = ofWorld;
		if (ofWorld) {
			fov = degrees;
			BOB.identity();
		}
	}

	/** How the walking and hurt sway move the picture of the world. */
	public static void sway(Matrix4f pose) {
		if (world) {
			BOB.set(pose);
		}
	}

	static void draw(GuiGraphics g, float partial) {
		Minecraft mc = Minecraft.getInstance();
		if (!Module.HITBOX.on() || mc.level == null || mc.player == null) {
			return;
		}
		Camera camera = mc.gameRenderer.getMainCamera();
		//#if MC >= 12111
		Vec3 eye = camera.position();
		//#else
		Vec3 eye = camera.getPosition();
		//#endif
		Matrix4f view = new Matrix4f(BOB).rotate(camera.rotation().conjugate(new Quaternionf()));
		float focal = (float) (g.guiHeight() / 2.0 / Math.tan(Math.toRadians(fov) / 2));
		float thick = 1.5f / ((Number) mc.getWindow().getGuiScale()).floatValue();
		int normal = color("hitbox.color", 0), aimed = color("hitbox.aimcolor", 6);
		Vector3f[] corner = new Vector3f[8];
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (entity == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson()) {
				continue;
			}
			boolean living = entity instanceof LivingEntity && !(entity instanceof ArmorStand);
			if (!living && !Settings.flag("hitbox.all", false) || entity.isInvisible() || entity.isSpectator()
					|| entity.distanceToSqr(mc.player) > 48 * 48 || !mc.player.hasLineOfSight(entity)) {
				continue;
			}
			AABB box = entity.getBoundingBox().move(entity.getPosition(partial).subtract(entity.position()));
			for (int i = 0; i < 8; i++) {
				corner[i] = view.transformPosition(new Vector3f(
						(float) (((i & 1) == 0 ? box.minX : box.maxX) - eye.x),
						(float) (((i & 2) == 0 ? box.minY : box.maxY) - eye.y),
						(float) (((i & 4) == 0 ? box.minZ : box.maxZ) - eye.z)));
			}
			int color = entity == mc.crosshairPickEntity && Settings.flag("hitbox.aim", true) ? aimed : normal;
			// two corners are joined when they differ along one side only
			for (int i = 0; i < 8; i++) {
				for (int side = 1; side < 8; side *= 2) {
					if ((i & side) == 0) {
						edge(g, corner[i], corner[i | side], focal, thick, color);
					}
				}
			}
		}
	}

	private static int color(String key, int start) {
		return Hud.COLORS[Math.floorMod(Settings.number(key, start), Hud.COLORS.length)];
	}

	// forward is towards minus z; what is behind the eye is cut off
	private static void edge(GuiGraphics g, Vector3f from, Vector3f to, float focal, float thick, int color) {
		float near = -0.05f;
		if (from.z > near && to.z > near) {
			return;
		}
		Vector3f a = new Vector3f(from), b = new Vector3f(to);
		if (a.z > near) {
			a.lerp(b, (a.z - near) / (a.z - b.z));
		} else if (b.z > near) {
			b.lerp(a, (b.z - near) / (b.z - a.z));
		}
		float midX = g.guiWidth() / 2f, midY = g.guiHeight() / 2f;
		Compat.line(g, midX + a.x / -a.z * focal, midY - a.y / -a.z * focal,
				midX + b.x / -b.z * focal, midY - b.y / -b.z * focal, thick, color);
	}
}
