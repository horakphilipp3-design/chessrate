package com.chessrate.client;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;

import com.chessrate.client.Mesh.Xf;

/**
 * Pets, Fluegel, Boots, Bandanas (3D) und Auren (Partikel). Nur bei dir sichtbar.
 */
final class Cosmetics {
	// ---- Bild-Bereiche (u0, v0, u1, v1) in den Texturen
	private static final float[] E_SCALE = {0f, 0f, .25f, .25f};
	private static final float[] E_BELLY = {.25f, 0f, .5f, .25f};
	private static final float[] E_FACE = {.5f, 0f, .75f, .25f};
	private static final float[] E_HORN = {.75f, 0f, .875f, .125f};
	private static final float[] E_SPIKE = {.875f, 0f, 1f, .125f};
	private static final float[] E_TIP = {.75f, .125f, .875f, .25f};
	private static final float[] E_DARK = {.875f, .125f, 1f, .25f};
	private static final float[] E_WING = {0f, .25f, .5f, .75f};
	private static final float[] E_WING_FLIP = {.5f, .25f, 0f, .75f};

	private static final float[] BODY = {0f, 0f, .5f, .5f};
	private static final float[] FACE = {.5f, 0f, 1f, .5f};

	private static final float[] UPPER = {0f, 0f, .5f, .5f};
	private static final float[] CUFF = {.5f, 0f, 1f, .5f};
	private static final float[] SOLE = {0f, .5f, .5f, 1f};
	private static final float[] TOE = {.5f, .5f, 1f, 1f};

	private static final float[] CLOTH = {0f, 0f, .5f, .5f};
	private static final float[] EMBLEM = {.5f, 0f, 1f, .5f};
	private static final float[] TAIL = {0f, .5f, .5f, 1f};

	private static final float[] FULL = {0f, 0f, 1f, 1f};
	private static final float[] FULL_FLIP = {1f, 0f, 0f, 1f};

	private static final String[] WING_TEX = {"wings_angel", "wings_demon", "wings_crystal"};
	private static final String[] BOOT_TEX = {"boots_ember", "boots_frost", "boots_royal"};
	private static final String[] BAND_TEX = {"bandana_ninja", "bandana_skull", "bandana_neon"};

	// ---- Animationszustand
	private static long lastNanos;
	private static boolean bodyInit;
	private static double bodyYaw;
	private static double phase;
	private static final Random RND = new Random();

	private Cosmetics() {
	}

	private static Identifier tex(String name) {
		return Identifier.fromNamespaceAndPath("chessrate", "textures/cos/" + name + ".png");
	}

	private static double wrap(double deg) {
		return ((deg + 180.0) % 360.0 + 360.0) % 360.0 - 180.0;
	}

	// ------------------------------------------------------------------ Zeichnen

	static void render(LevelRenderContext ctx) {
		int[] eq = Config.equipped;

		if (eq[0] < 0 && eq[1] < 0 && eq[2] < 0 && eq[3] < 0) {
			return;
		}

		Minecraft mc = Minecraft.getInstance();
		var player = mc.player;

		if (player == null) {
			return;
		}

		long nowN = System.nanoTime();
		double dt = lastNanos == 0 ? 0.016 : (nowN - lastNanos) / 1.0E9;
		lastNanos = nowN;
		dt = Math.max(0.0, Math.min(0.1, dt));

		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 pos = player.getPosition(partial);
		Vec3 cam = ctx.levelState().cameraRenderState.pos;

		Vec3 dm = player.getDeltaMovement();
		double hs = Math.sqrt(dm.x * dm.x + dm.z * dm.z);
		double headYaw = player.getYRot();
		double pitch = player.getXRot();

		// Koerper-Drehung wie im Spiel: folgt dem Kopf, wenn du dich bewegst, max. 50 Grad Unterschied
		if (!bodyInit) {
			bodyYaw = headYaw;
			bodyInit = true;
		}

		if (hs > 0.02) {
			bodyYaw += wrap(headYaw - bodyYaw) * Math.min(1.0, dt * 10.0);
		}

		double diff = wrap(headYaw - bodyYaw);

		if (diff > 50.0) {
			bodyYaw = headYaw - 50.0;
		} else if (diff < -50.0) {
			bodyYaw = headYaw + 50.0;
		}

		double amp = Math.min(1.0, hs * 4.0);
		phase += 0.6662 * 20.0 * amp * dt;

		// In der Ich-Perspektive sieht man seinen eigenen Koerper nicht -> nichts zeichnen
		double ex = cam.x - pos.x;
		double ey = cam.y - (pos.y + 1.62);
		double ez = cam.z - pos.z;

		if (ex * ex + ey * ey + ez * ez < 0.8 * 0.8) {
			return;
		}

		double t = System.currentTimeMillis() / 1000.0;
		double up = player.isShiftKeyDown() ? -0.15 : 0.0;
		boolean air = !player.onGround();
		Xf body = Xf.at(0, 0, 0).rotY(-Math.toRadians(bodyYaw));

		if (eq[0] >= 0) {
			drawPet(ctx, pos, cam, body, eq[0], t, up, wrap(headYaw - bodyYaw));
		}

		if (eq[1] >= 0) {
			drawWings(ctx, pos, cam, body, eq[1], t, up, air, dm.y, hs);
		}

		if (eq[2] >= 0) {
			drawBoots(ctx, pos, cam, body, eq[2], amp);
		}

		if (eq[3] >= 0) {
			Xf head = Xf.at(0, 1.64 + up, 0).rotY(-Math.toRadians(headYaw)).rotX(Math.toRadians(pitch));
			drawBandana(ctx, pos, cam, head, eq[3], t, amp);
		}
	}

	// ------------------------------------------------------------------ Pets

	private static void drawPet(LevelRenderContext ctx, Vec3 origin, Vec3 cam, Xf body, int type, double t, double up, double headRel) {
		switch (type) {
			case 0 -> {
				boolean blink = (t % 3.7) < 0.13;
				double bob = Math.sin(t * 3.0) * 0.01;
				Xf root = body.move(-0.30, 1.42 + up + bob, 0.0).scale(1.3);
				double turn = Math.toRadians(Math.max(-50.0, Math.min(50.0, headRel * 0.5))) + Math.sin(t * 0.8) * 0.25;
				double nod = Math.sin(t * 1.7) * 0.06;

				Draw.submit(ctx, tex(blink ? "ember_blink" : "ember"), origin, cam, (pose, b) -> {
					// Koerper
					Mesh.box(b, pose, root, -0.075f, 0f, -0.10f, 0.075f, 0.17f, 0.10f, E_SCALE, E_BELLY, null);
					// Stacheln auf dem Ruecken
					for (int i = 0; i < 3; i++) {
						float z = -0.085f + i * 0.045f;
						Mesh.box(b, pose, root, -0.014f, 0.17f, z, 0.014f, 0.21f, z + 0.03f, E_SPIKE);
					}
					// Kopf (gross = suess)
					Xf head = root.move(0, 0.14, 0.075).rotY(turn).rotX(nod);
					Mesh.box(b, pose, head, -0.095f, 0f, -0.03f, 0.095f, 0.17f, 0.15f, E_SCALE, E_FACE, null);

					for (int s = -1; s <= 1; s += 2) {
						Xf horn = head.move(s * 0.055, 0.17, 0.02).rotX(-0.35);
						Mesh.box(b, pose, horn, -0.014f, 0f, -0.014f, 0.014f, 0.07f, 0.014f, E_HORN);
						// Fuesschen vorne
						Mesh.box(b, pose, root, s * 0.055f - 0.025f, -0.015f, 0.05f, s * 0.055f + 0.025f, 0.03f, 0.11f, E_DARK);
					}

					// Fluegel (flattern)
					double flap = 0.25 + Math.sin(t * 9.0) * 0.35;

					for (int s = -1; s <= 1; s += 2) {
						Xf w = root.move(s * 0.07, 0.12, -0.03).rotY(s * 0.6).rotZ(s * flap);
						float x0 = s > 0 ? 0f : -0.21f;
						float x1 = s > 0 ? 0.21f : 0f;
						float[] front = s > 0 ? E_WING : E_WING_FLIP;
						float[] back = s > 0 ? E_WING_FLIP : E_WING;
						Mesh.box(b, pose, w, x0, -0.075f, -0.004f, x1, 0.075f, 0.004f, E_WING, front, back);
					}

					// Schwanz
					Xf t1 = root.move(0, 0.03, -0.09).rotY(Math.sin(t * 2.4) * 0.35);
					Mesh.box(b, pose, t1, -0.035f, 0f, -0.10f, 0.035f, 0.07f, 0f, E_SCALE);
					Xf t2 = t1.move(0, 0.005, -0.10).rotY(Math.sin(t * 2.4 - 0.8) * 0.4);
					Mesh.box(b, pose, t2, -0.028f, 0f, -0.09f, 0.028f, 0.055f, 0f, E_SCALE);
					Xf t3 = t2.move(0, 0.005, -0.09).rotY(Math.sin(t * 2.4 - 1.6) * 0.45);
					Mesh.box(b, pose, t3, -0.045f, 0f, -0.075f, 0.045f, 0.04f, 0f, E_TIP);
				});
			}
			case 1 -> {
				Xf root = body.move(-0.62, 1.55 + up + Math.sin(t * 2.0) * 0.1, 0.05).rotZ(Math.sin(t * 1.5) * 0.05).scale(1.4);

				Draw.submit(ctx, tex("ghost"), origin, cam, (pose, b) -> {
					Mesh.box(b, pose, root, -0.11f, 0f, -0.08f, 0.11f, 0.26f, 0.08f, BODY, FACE, null);
					Mesh.box(b, pose, root, -0.11f, -0.05f, -0.08f, -0.04f, 0f, 0.08f, BODY);
					Mesh.box(b, pose, root, -0.035f, -0.065f, -0.08f, 0.035f, 0f, 0.08f, BODY);
					Mesh.box(b, pose, root, 0.04f, -0.05f, -0.08f, 0.11f, 0f, 0.08f, BODY);

					for (int s = -1; s <= 1; s += 2) {
						Xf arm = root.move(s * 0.11, 0.16, 0).rotZ(s * (0.5 + Math.sin(t * 4.0 + s) * 0.3));
						float x0 = s > 0 ? 0f : -0.09f;
						float x1 = s > 0 ? 0.09f : 0f;
						Mesh.box(b, pose, arm, x0, -0.02f, -0.03f, x1, 0.02f, 0.03f, BODY);
					}
				});
			}
			default -> {
				double hop = Math.max(0.0, Math.sin(t * 3.0)) * 0.04;
				float sy = (float) (1.0 + 0.12 * Math.sin(t * 6.0));
				float sxz = (float) (1.0 - 0.06 * Math.sin(t * 6.0));
				Xf root = body.move(0.31, 1.42 + up + hop, 0.0).scale(1.2);

				Draw.submit(ctx, tex("slime"), origin, cam, (pose, b) ->
						Mesh.box(b, pose, root, -0.1f * sxz, 0f, -0.1f * sxz, 0.1f * sxz, 0.2f * sy, 0.1f * sxz, BODY, FACE, null));
			}
		}
	}

	// ------------------------------------------------------------------ Fluegel

	private static void drawWings(LevelRenderContext ctx, Vec3 origin, Vec3 cam, Xf body, int type, double t, double up, boolean air, double vy, double hs) {
		double flap;
		double sweep = 0.40;

		if (air && vy < -0.25) {
			flap = 0.55 + 0.10 * Math.sin(t * 14.0);
			sweep = 0.25;
		} else if (air) {
			flap = 0.15 + 0.30 * Math.sin(t * 9.0);
		} else {
			flap = 0.08 * Math.sin(t * 2.0) + Math.min(1.0, hs * 4.0) * 0.18 * Math.sin(t * 6.5);
		}

		final double f = flap;
		final double sw = sweep;

		Draw.submit(ctx, tex(WING_TEX[type]), origin, cam, (pose, b) -> {
			for (int s = -1; s <= 1; s += 2) {
				Xf h = body.move(s * 0.09, 1.38 + up, -0.15).rotY(s * sw).rotZ(s * (0.22 + f));
				float x0 = s > 0 ? 0f : -1.1f;
				float x1 = s > 0 ? 1.1f : 0f;
				float[] front = s > 0 ? FULL : FULL_FLIP;
				float[] back = s > 0 ? FULL_FLIP : FULL;
				Mesh.box(b, pose, h, x0, -0.44f, -0.008f, x1, 0.66f, 0.008f, FULL, front, back);
			}
		});
	}

	// ------------------------------------------------------------------ Boots

	private static void drawBoots(LevelRenderContext ctx, Vec3 origin, Vec3 cam, Xf body, int type, double amp) {
		final double swing = Math.cos(phase) * 1.4 * amp;

		Draw.submit(ctx, tex(BOOT_TEX[type]), origin, cam, (pose, b) -> {
			for (int s = -1; s <= 1; s += 2) {
				Xf foot = body.move(s * 0.125, 0.70, 0).rotX(s * swing);
				Mesh.box(b, pose, foot, -0.135f, -0.70f, -0.135f, 0.135f, -0.40f, 0.135f, UPPER);
				Mesh.box(b, pose, foot, -0.15f, -0.43f, -0.15f, 0.15f, -0.37f, 0.15f, CUFF);
				Mesh.box(b, pose, foot, -0.125f, -0.70f, 0.135f, 0.125f, -0.60f, 0.24f, TOE);
				Mesh.box(b, pose, foot, -0.14f, -0.705f, -0.14f, 0.14f, -0.675f, 0.245f, SOLE);
			}
		});
	}

	// ------------------------------------------------------------------ Bandana

	private static void drawBandana(LevelRenderContext ctx, Vec3 origin, Vec3 cam, Xf head, int type, double t, double amp) {
		Draw.submit(ctx, tex(BAND_TEX[type]), origin, cam, (pose, b) -> {
			// Band um den Kopf
			Mesh.box(b, pose, head, -0.26f, 0.03f, 0.235f, 0.26f, 0.15f, 0.255f, CLOTH, EMBLEM, null);
			Mesh.box(b, pose, head, -0.26f, 0.03f, -0.255f, 0.26f, 0.15f, -0.235f, CLOTH);
			Mesh.box(b, pose, head, 0.235f, 0.03f, -0.235f, 0.255f, 0.15f, 0.235f, CLOTH);
			Mesh.box(b, pose, head, -0.255f, 0.03f, -0.235f, -0.235f, 0.15f, 0.235f, CLOTH);

			// Zwei Enden hinten, die im Wind flattern
			for (int s = -1; s <= 1; s += 2) {
				double lift = 0.25 + amp * 0.9 + Math.sin(t * 6.0 + s) * 0.1;
				Xf tail = head.move(s * 0.05, 0.12, -0.25).rotX(lift).rotZ(s * 0.1 * Math.sin(t * 5.0));
				Mesh.box(b, pose, tail, -0.035f, -0.30f, -0.01f, 0.035f, 0f, 0.01f, TAIL);
				Xf tail2 = tail.move(0, -0.30, 0).rotX(0.2 * Math.sin(t * 7.0));
				Mesh.box(b, pose, tail2, -0.028f, -0.14f, -0.01f, 0.028f, 0f, 0.01f, TAIL);
			}
		});
	}

	// ------------------------------------------------------------------ Auren (Partikel)

	private static double r(double range) {
		return (RND.nextDouble() * 2.0 - 1.0) * range;
	}

	private static void particle(Minecraft mc, ParticleOptions o, double x, double y, double z, double vx, double vy, double vz) {
		mc.level.addParticle(o, x, y, z, vx, vy, vz);
	}

	static void tick(Minecraft mc) {
		int aura = Config.equipped[4];

		if (aura < 0 || mc.player == null || mc.level == null) {
			return;
		}

		double x = mc.player.getX();
		double y = mc.player.getY();
		double z = mc.player.getZ();
		double t = System.currentTimeMillis() / 1000.0;

		switch (aura) {
			case 0 -> { // Inferno: Flammen im Kreis + Funken
				for (int i = 0; i < 2; i++) {
					double a = t * 3.0 + i * Math.PI;
					particle(mc, ParticleTypes.FLAME, x + Math.cos(a) * 0.7, y + 0.1 + RND.nextDouble() * 1.6, z + Math.sin(a) * 0.7, 0.0, 0.03, 0.0);
				}

				if (RND.nextInt(4) == 0) {
					particle(mc, ParticleTypes.LAVA, x + r(0.6), y + 0.8 + RND.nextDouble(), z + r(0.6), 0.0, 0.0, 0.0);
				}

				if (RND.nextInt(5) == 0) {
					particle(mc, ParticleTypes.SMOKE, x + r(0.5), y + 1.8, z + r(0.5), 0.0, 0.04, 0.0);
				}
			}
			case 1 -> { // Frost: Schneeflocken und kalte Funken
				for (int i = 0; i < 2; i++) {
					particle(mc, ParticleTypes.SNOWFLAKE, x + r(0.9), y + 0.2 + RND.nextDouble() * 1.8, z + r(0.9), 0.0, -0.02, 0.0);
				}

				double a = t * 2.0;
				particle(mc, ParticleTypes.SOUL_FIRE_FLAME, x + Math.cos(a) * 0.65, y + 0.05, z + Math.sin(a) * 0.65, 0.0, 0.02, 0.0);

				if (RND.nextInt(3) == 0) {
					particle(mc, ParticleTypes.END_ROD, x + r(0.7), y + 0.5 + RND.nextDouble() * 1.4, z + r(0.7), 0.0, 0.01, 0.0);
				}
			}
			default -> { // Void: dunkle Magie in Lila
				for (int i = 0; i < 2; i++) {
					double a = RND.nextDouble() * Math.PI * 2.0;
					particle(mc, ParticleTypes.PORTAL, x + Math.cos(a) * 0.6, y + 0.2 + RND.nextDouble() * 1.6, z + Math.sin(a) * 0.6, 0.0, 0.0, 0.0);
				}

				if (RND.nextInt(2) == 0) {
					particle(mc, ParticleTypes.WITCH, x + r(0.6), y + 0.1 + RND.nextDouble() * 0.4, z + r(0.6), 0.0, 0.05, 0.0);
				}
			}
		}
	}
}
