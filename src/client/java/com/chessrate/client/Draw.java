package com.chessrate.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;

/** Kleine Helfer zum Zeichnen von Bildern (Quads) in der Welt. */
final class Draw {
	static final int FULL_BRIGHT = 15728880;
	static final int WHITE = 0xFFFFFFFF;

	private Draw() {
	}

	@FunctionalInterface
	interface Geo {
		void write(PoseStack.Pose pose, VertexConsumer buffer);
	}

	static Identifier tex(String name) {
		return Identifier.fromNamespaceAndPath("chessrate", "textures/fx/" + name + ".png");
	}

	/**
	 * Zeichnet Geometrie, deren Koordinaten relativ zu "origin" sind.
	 */
	static void submit(LevelRenderContext ctx, Identifier texture, Vec3 origin, Vec3 cam, Geo geo) {
		PoseStack poseStack = ctx.poseStack();
		poseStack.pushPose();
		poseStack.translate(origin.x - cam.x, origin.y - cam.y, origin.z - cam.z);
		ctx.submitNodeCollector().submitCustomGeometry(
				poseStack,
				RenderTypes.armorCutoutNoCull(texture),
				(pose, buffer) -> geo.write(pose, buffer));
		poseStack.popPose();
	}

	static void vertex(VertexConsumer b, PoseStack.Pose pose, float x, float y, float z, float u, float v, int color, float nx, float ny, float nz) {
		b.addVertex(pose, x, y, z)
				.setColor(color)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(FULL_BRIGHT)
				.setNormal(pose, nx, ny, nz);
	}

	/**
	 * Horizontale Richtung von "from" zur Kamera als Einheitsvektor [x, z].
	 */
	static double[] faceCam(Vec3 from, Vec3 cam) {
		double dx = cam.x - from.x;
		double dz = cam.z - from.z;
		double len = Math.sqrt(dx * dx + dz * dz);

		if (len < 1.0E-4) {
			return new double[] {0.0, 1.0};
		}

		return new double[] {dx / len, dz / len};
	}

	/**
	 * Ein Bild, das sich zur Kamera dreht. (ox, oy, oz) = Mittelpunkt relativ zum Ursprung.
	 * face = Ergebnis von faceCam. rot = Drehung des Bildes in Bogenmass.
	 */
	static void billboard(VertexConsumer b, PoseStack.Pose pose, double[] face, float ox, float oy, float oz, float halfW, float halfH, float rot, int color) {
		float rx = (float) face[1];
		float rz = (float) -face[0];
		float nx = (float) face[0];
		float nz = (float) face[1];
		float cos = (float) Math.cos(rot);
		float sin = (float) Math.sin(rot);
		float[][] c = {
				{-halfW, -halfH, 0f, 1f},
				{halfW, -halfH, 1f, 1f},
				{halfW, halfH, 1f, 0f},
				{-halfW, halfH, 0f, 0f}
		};

		for (float[] p : c) {
			float x = p[0] * cos - p[1] * sin;
			float y = p[0] * sin + p[1] * cos;
			vertex(b, pose, ox + rx * x, oy + y, oz + rz * x, p[2], p[3], color, nx, 0f, nz);
		}
	}

	/**
	 * Ein Streifen (zum Beispiel ein Laserstrahl) von start nach end, breit "width", der zur Kamera zeigt.
	 * Alle Punkte relativ zum Ursprung. view = Richtung vom Streifen zur Kamera.
	 */
	static void strip(VertexConsumer b, PoseStack.Pose pose, Vec3 start, Vec3 end, Vec3 view, float width, int color) {
		Vec3 d = end.subtract(start);
		Vec3 perp = d.cross(view);
		double l = perp.length();

		if (l < 1.0E-6) {
			return;
		}

		perp = perp.scale(width / l);
		Vec3 n = view.normalize();
		float nx = (float) n.x;
		float ny = (float) n.y;
		float nz = (float) n.z;

		vertex(b, pose, (float) (start.x - perp.x), (float) (start.y - perp.y), (float) (start.z - perp.z), 0f, 0f, color, nx, ny, nz);
		vertex(b, pose, (float) (start.x + perp.x), (float) (start.y + perp.y), (float) (start.z + perp.z), 1f, 0f, color, nx, ny, nz);
		vertex(b, pose, (float) (end.x + perp.x), (float) (end.y + perp.y), (float) (end.z + perp.z), 1f, 1f, color, nx, ny, nz);
		vertex(b, pose, (float) (end.x - perp.x), (float) (end.y - perp.y), (float) (end.z - perp.z), 0f, 1f, color, nx, ny, nz);
	}

	/** Eine flache Scheibe auf dem Boden (zum Beispiel die Druckwelle). */
	static void floorQuad(VertexConsumer b, PoseStack.Pose pose, float y, float half, int color) {
		vertex(b, pose, -half, y, -half, 0f, 0f, color, 0f, 1f, 0f);
		vertex(b, pose, half, y, -half, 1f, 0f, color, 0f, 1f, 0f);
		vertex(b, pose, half, y, half, 1f, 1f, color, 0f, 1f, 0f);
		vertex(b, pose, -half, y, half, 0f, 1f, color, 0f, 1f, 0f);
	}

	/** Ein Quader (fuer den Sarg). Koordinaten relativ zum Ursprung. */
	static void box(VertexConsumer b, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1) {
		int c = WHITE;
		// vorne (z0)
		vertex(b, pose, x0, y0, z0, 0f, 1f, c, 0f, 0f, -1f);
		vertex(b, pose, x1, y0, z0, 1f, 1f, c, 0f, 0f, -1f);
		vertex(b, pose, x1, y1, z0, 1f, 0f, c, 0f, 0f, -1f);
		vertex(b, pose, x0, y1, z0, 0f, 0f, c, 0f, 0f, -1f);
		// hinten (z1)
		vertex(b, pose, x1, y0, z1, 0f, 1f, c, 0f, 0f, 1f);
		vertex(b, pose, x0, y0, z1, 1f, 1f, c, 0f, 0f, 1f);
		vertex(b, pose, x0, y1, z1, 1f, 0f, c, 0f, 0f, 1f);
		vertex(b, pose, x1, y1, z1, 0f, 0f, c, 0f, 0f, 1f);
		// links (x0)
		vertex(b, pose, x0, y0, z1, 0f, 1f, c, -1f, 0f, 0f);
		vertex(b, pose, x0, y0, z0, 1f, 1f, c, -1f, 0f, 0f);
		vertex(b, pose, x0, y1, z0, 1f, 0f, c, -1f, 0f, 0f);
		vertex(b, pose, x0, y1, z1, 0f, 0f, c, -1f, 0f, 0f);
		// rechts (x1)
		vertex(b, pose, x1, y0, z0, 0f, 1f, c, 1f, 0f, 0f);
		vertex(b, pose, x1, y0, z1, 1f, 1f, c, 1f, 0f, 0f);
		vertex(b, pose, x1, y1, z1, 1f, 0f, c, 1f, 0f, 0f);
		vertex(b, pose, x1, y1, z0, 0f, 0f, c, 1f, 0f, 0f);
		// oben (y1)
		vertex(b, pose, x0, y1, z0, 0f, 0f, c, 0f, 1f, 0f);
		vertex(b, pose, x1, y1, z0, 1f, 0f, c, 0f, 1f, 0f);
		vertex(b, pose, x1, y1, z1, 1f, 1f, c, 0f, 1f, 0f);
		vertex(b, pose, x0, y1, z1, 0f, 1f, c, 0f, 1f, 0f);
		// unten (y0)
		vertex(b, pose, x0, y0, z1, 0f, 0f, c, 0f, -1f, 0f);
		vertex(b, pose, x1, y0, z1, 1f, 0f, c, 0f, -1f, 0f);
		vertex(b, pose, x1, y0, z0, 1f, 1f, c, 0f, -1f, 0f);
		vertex(b, pose, x0, y0, z0, 0f, 1f, c, 0f, -1f, 0f);
	}
}
