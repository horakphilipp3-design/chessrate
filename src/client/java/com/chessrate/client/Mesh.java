package com.chessrate.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * Mini-3D-Baukasten: Quader, die man drehen und ineinander verschachteln kann.
 * (Alles selbst gerechnet, damit wir keine komplizierten Minecraft-Modelle brauchen.)
 */
final class Mesh {
	private Mesh() {
	}

	/** Eine Position + Drehung im Raum. Jede Drehung/Verschiebung gibt eine neue zurueck. */
	static final class Xf {
		final double[] m; // 3x3 Matrix, Zeile fuer Zeile
		final double x;
		final double y;
		final double z;

		Xf(double[] m, double x, double y, double z) {
			this.m = m;
			this.x = x;
			this.y = y;
			this.z = z;
		}

		static Xf at(double x, double y, double z) {
			return new Xf(new double[] {1, 0, 0, 0, 1, 0, 0, 0, 1}, x, y, z);
		}

		/** Verschiebt in Richtung der eigenen (gedrehten) Achsen. */
		Xf move(double dx, double dy, double dz) {
			return new Xf(m,
					x + m[0] * dx + m[1] * dy + m[2] * dz,
					y + m[3] * dx + m[4] * dy + m[5] * dz,
					z + m[6] * dx + m[7] * dy + m[8] * dz);
		}

		Xf rotX(double a) {
			double c = Math.cos(a);
			double s = Math.sin(a);
			return new Xf(mul(m, new double[] {1, 0, 0, 0, c, -s, 0, s, c}), x, y, z);
		}

		Xf rotY(double a) {
			double c = Math.cos(a);
			double s = Math.sin(a);
			return new Xf(mul(m, new double[] {c, 0, s, 0, 1, 0, -s, 0, c}), x, y, z);
		}

		Xf rotZ(double a) {
			double c = Math.cos(a);
			double s = Math.sin(a);
			return new Xf(mul(m, new double[] {c, -s, 0, s, c, 0, 0, 0, 1}), x, y, z);
		}

		/** Vergroessert/verkleinert alles, was ab jetzt an dieser Position haengt. */
		Xf scale(double k) {
			double[] n = new double[9];

			for (int i = 0; i < 9; i++) {
				n[i] = m[i] * k;
			}

			return new Xf(n, x, y, z);
		}

		double[] apply(double px, double py, double pz) {
			return new double[] {
					m[0] * px + m[1] * py + m[2] * pz + x,
					m[3] * px + m[4] * py + m[5] * pz + y,
					m[6] * px + m[7] * py + m[8] * pz + z
			};
		}

		double[] dir(double dx, double dy, double dz) {
			double rx = m[0] * dx + m[1] * dy + m[2] * dz;
			double ry = m[3] * dx + m[4] * dy + m[5] * dz;
			double rz = m[6] * dx + m[7] * dy + m[8] * dz;
			double l = Math.sqrt(rx * rx + ry * ry + rz * rz);

			if (l < 1.0E-9) {
				return new double[] {0, 1, 0};
			}

			return new double[] {rx / l, ry / l, rz / l};
		}
	}

	static double[] mul(double[] a, double[] b) {
		double[] r = new double[9];

		for (int i = 0; i < 3; i++) {
			for (int j = 0; j < 3; j++) {
				r[i * 3 + j] = a[i * 3] * b[j] + a[i * 3 + 1] * b[3 + j] + a[i * 3 + 2] * b[6 + j];
			}
		}

		return r;
	}

	/** uv = {u0, v0, u1, v1}. uvFront = Bild fuer die +z-Seite, uvBack fuer die -z-Seite (null = uv). */
	static void box(VertexConsumer b, PoseStack.Pose pose, Xf xf,
			float x0, float y0, float z0, float x1, float y1, float z1,
			float[] uv, float[] uvFront, float[] uvBack) {
		float[] f = uvFront != null ? uvFront : uv;
		float[] k = uvBack != null ? uvBack : uv;

		// Reihenfolge der Ecken: unten links, unten rechts, oben rechts, oben links (von aussen gesehen)
		face(b, pose, xf, new float[] {x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1}, 0, 0, 1, f);
		face(b, pose, xf, new float[] {x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0}, 0, 0, -1, k);
		face(b, pose, xf, new float[] {x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1}, 1, 0, 0, uv);
		face(b, pose, xf, new float[] {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0}, -1, 0, 0, uv);
		face(b, pose, xf, new float[] {x1, y1, z0, x0, y1, z0, x0, y1, z1, x1, y1, z1}, 0, 1, 0, uv);
		face(b, pose, xf, new float[] {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1}, 0, -1, 0, uv);
	}

	static void box(VertexConsumer b, PoseStack.Pose pose, Xf xf,
			float x0, float y0, float z0, float x1, float y1, float z1, float[] uv) {
		box(b, pose, xf, x0, y0, z0, x1, y1, z1, uv, null, null);
	}

	private static void face(VertexConsumer b, PoseStack.Pose pose, Xf xf, float[] p, float nx, float ny, float nz, float[] uv) {
		double[] n = xf.dir(nx, ny, nz);
		float[][] corner = {{uv[0], uv[3]}, {uv[2], uv[3]}, {uv[2], uv[1]}, {uv[0], uv[1]}};

		for (int i = 0; i < 4; i++) {
			double[] w = xf.apply(p[i * 3], p[i * 3 + 1], p[i * 3 + 2]);
			Draw.vertex(b, pose, (float) w[0], (float) w[1], (float) w[2], corner[i][0], corner[i][1], Draw.WHITE,
					(float) n[0], (float) n[1], (float) n[2]);
		}
	}
}
