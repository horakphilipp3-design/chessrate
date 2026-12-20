package com.chessrate.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;

/**
 * Die 6 Kill-Effekte. Alles passiert nur bei dir auf dem Client.
 */
final class KillFx {
	static final int COUNT = 6;
	static final String[] NAMES = {
			"Laser-Augen", "Schwarzes Loch", "Sarg", "Blitzschlag", "Meteor", "Konfetti + GG"
	};
	/** Wie lange jeder Effekt laeuft (Millisekunden). */
	private static final long[] DURATION = {3400, 3600, 4800, 1800, 2600, 3200};

	// Kopf-Bild: Seitenverhaeltnis und Position der Augen (u, v) im Bild
	private static final float HEAD_ASPECT = 0.667f;
	private static final float[][] EYES = {{0.298f, 0.532f}, {0.695f, 0.532f}};

	private static final int[] CONFETTI_COLORS = {
			0xFFFF3B3B, 0xFF3BA7FF, 0xFFFFD23B, 0xFF4BE36B, 0xFFE24BFF, 0xFFFF8A2B
	};

	private static final class Active {
		final int type;
		final Vec3 pos;
		final float height;
		final long start;
		final long seed;
		final Random rnd;
		long lastAge = -1;

		Active(int type, Vec3 pos, float height, long start) {
			this.type = type;
			this.pos = pos;
			this.height = height;
			this.start = start;
			this.seed = start ^ 0x5DEECE66DL;
			this.rnd = new Random(this.seed);
		}
	}

	private static final List<Active> ACTIVE = new ArrayList<>();
	/** Spieler, die du in den letzten Sekunden geschlagen hast. */
	private static final Map<Entity, Long> RECENT = new HashMap<>();

	private KillFx() {
	}

	// ------------------------------------------------------------------ Steuerung

	static void onHit(Entity target) {
		RECENT.put(target, System.currentTimeMillis());
	}

	static void start(int type, Vec3 pos, float height) {
		ACTIVE.add(new Active(type, pos, height, System.currentTimeMillis()));
	}

	/** Zeigt den gewaehlten Effekt 4 Bloecke vor dir (fuer die Vorschau im Menue). */
	static void preview() {
		Minecraft mc = Minecraft.getInstance();

		if (mc.player == null) {
			return;
		}

		Vec3 look = mc.player.getLookAngle();
		double len = Math.sqrt(look.x * look.x + look.z * look.z);
		double dx = len < 1.0E-3 ? 0.0 : look.x / len;
		double dz = len < 1.0E-3 ? 1.0 : look.z / len;
		Vec3 target = new Vec3(mc.player.getX() + dx * 4.0, mc.player.getY(), mc.player.getZ() + dz * 4.0);
		start(Config.effect, target, 1.8f);
	}

	static void tick(Minecraft mc) {
		if (mc.level == null) {
			ACTIVE.clear();
			RECENT.clear();
			return;
		}

		long now = System.currentTimeMillis();

		// 1) Hast du jemanden getoetet?
		Iterator<Map.Entry<Entity, Long>> it = RECENT.entrySet().iterator();

		while (it.hasNext()) {
			Map.Entry<Entity, Long> e = it.next();
			Entity entity = e.getKey();

			if (entity instanceof LivingEntity living && (living.isDeadOrDying() || living.getHealth() <= 0.0f)) {
				if (Config.killEffects) {
					start(Config.effect, entity.getPosition(1.0f), entity.getBbHeight());
				}

				it.remove();
			} else if (now - e.getValue() > 8000 || entity.isRemoved()) {
				it.remove();
			}
		}

		// 2) Laufende Effekte aktualisieren
		ACTIVE.removeIf(a -> now - a.start > DURATION[a.type]);

		for (Active a : ACTIVE) {
			long age = now - a.start;
			tickEffect(mc, a, age);
			a.lastAge = age;
		}
	}

	// ------------------------------------------------------------------ Partikel + Sound

	private static boolean crossed(Active a, long age, long at) {
		return a.lastAge < at && age >= at;
	}

	private static double r(Active a, double range) {
		return (a.rnd.nextDouble() * 2.0 - 1.0) * range;
	}

	private static void particle(Minecraft mc, ParticleOptions o, double x, double y, double z, double vx, double vy, double vz) {
		mc.level.addParticle(o, x, y, z, vx, vy, vz);
	}

	private static void sound(Minecraft mc, SoundEvent s, Vec3 at, float volume, float pitch) {
		mc.level.playLocalSound(at.x, at.y, at.z, s, SoundSource.PLAYERS, volume, pitch, false);
	}

	private static void tickEffect(Minecraft mc, Active a, long age) {
		Vec3 p = a.pos;
		long d = DURATION[a.type];

		switch (a.type) {
			case 0 -> { // Laser-Augen
				if (crossed(a, age, 500)) {
					sound(mc, SoundEvents.GHAST_SHOOT, p, 1.5f, 0.5f);
				}

				if (age >= 500 && age <= d - 600) {
					for (int i = 0; i < 3; i++) {
						particle(mc, ParticleTypes.FLAME, p.x + r(a, 0.3), p.y + 0.8 + a.rnd.nextDouble() * 0.6, p.z + r(a, 0.3), r(a, 0.05), 0.03, r(a, 0.05));
					}

					particle(mc, ParticleTypes.LARGE_SMOKE, p.x + r(a, 0.3), p.y + 1.0, p.z + r(a, 0.3), 0.0, 0.05, 0.0);
				}
			}
			case 1 -> { // Schwarzes Loch
				Vec3 c = new Vec3(p.x, p.y + a.height + 1.1, p.z);

				if (crossed(a, age, 0)) {
					sound(mc, SoundEvents.ENDERMAN_TELEPORT, p, 1.5f, 0.4f);
				}

				if (age > 300 && age < d - 500) {
					for (int i = 0; i < 5; i++) {
						double ang = a.rnd.nextDouble() * Math.PI * 2.0;
						double rad = 1.5 + a.rnd.nextDouble() * 1.5;
						double px = p.x + Math.cos(ang) * rad;
						double py = p.y + a.rnd.nextDouble() * 3.0;
						double pz = p.z + Math.sin(ang) * rad;
						ParticleOptions o = (i % 2 == 0) ? ParticleTypes.PORTAL : ParticleTypes.SMOKE;
						particle(mc, o, px, py, pz, (c.x - px) * 0.12, (c.y - py) * 0.12, (c.z - pz) * 0.12);
					}
				}
			}
			case 2 -> { // Sarg
				long[] land = {750, 1200, 1650, 2100, 2550, 3250};

				for (int i = 0; i < land.length; i++) {
					if (crossed(a, age, land[i])) {
						for (int k = 0; k < 8; k++) {
							particle(mc, ParticleTypes.CLOUD, p.x + r(a, 1.0), p.y + 0.1, p.z + r(a, 0.45), r(a, 0.05), 0.04, r(a, 0.05));
						}

						if (i == land.length - 1) {
							sound(mc, SoundEvents.ANVIL_LAND, p, 1.0f, 0.6f);
						} else {
							sound(mc, SoundEvents.ANVIL_LAND, p, 0.4f, 1.6f);
						}
					}
				}
			}
			case 3 -> { // Blitzschlag
				if (crossed(a, age, 0)) {
					sound(mc, SoundEvents.LIGHTNING_BOLT_THUNDER, p, 3.0f, 1.0f);
				}

				if (age < 900) {
					for (int i = 0; i < 5; i++) {
						double ang = a.rnd.nextDouble() * Math.PI * 2.0;
						particle(mc, ParticleTypes.ELECTRIC_SPARK, p.x, p.y + 0.2, p.z, Math.cos(ang) * 0.3, 0.1 + a.rnd.nextDouble() * 0.2, Math.sin(ang) * 0.3);
					}

					particle(mc, ParticleTypes.FLAME, p.x + r(a, 0.4), p.y + 0.1, p.z + r(a, 0.4), 0.0, 0.08, 0.0);

					if (age > 300) {
						particle(mc, ParticleTypes.LARGE_SMOKE, p.x + r(a, 0.4), p.y + 0.5, p.z + r(a, 0.4), 0.0, 0.05, 0.0);
					}
				}
			}
			case 4 -> { // Meteor
				long impact = 1500;

				if (age < impact) {
					float prog = age / (float) impact;
					double y = p.y + 0.9 + 30.0 * (1.0 - prog * prog);
					particle(mc, ParticleTypes.FLAME, p.x + r(a, 0.3), y + 0.8, p.z + r(a, 0.3), 0.0, 0.1, 0.0);
					particle(mc, ParticleTypes.LARGE_SMOKE, p.x + r(a, 0.3), y + 1.4, p.z + r(a, 0.3), 0.0, 0.05, 0.0);
				}

				if (crossed(a, age, impact)) {
					sound(mc, SoundEvents.DRAGON_FIREBALL_EXPLODE, p, 3.0f, 0.8f);
					particle(mc, ParticleTypes.EXPLOSION_EMITTER, p.x, p.y + 0.5, p.z, 0.0, 0.0, 0.0);

					for (int i = 0; i < 30; i++) {
						double ang = a.rnd.nextDouble() * Math.PI * 2.0;
						particle(mc, ParticleTypes.FLAME, p.x, p.y + 0.3, p.z, Math.cos(ang) * 0.35, 0.2 + a.rnd.nextDouble() * 0.4, Math.sin(ang) * 0.35);
					}

					for (int i = 0; i < 10; i++) {
						particle(mc, ParticleTypes.LAVA, p.x + r(a, 0.5), p.y + 0.3, p.z + r(a, 0.5), 0.0, 0.0, 0.0);
					}

					for (int i = 0; i < 15; i++) {
						particle(mc, ParticleTypes.LARGE_SMOKE, p.x + r(a, 1.0), p.y + 0.5, p.z + r(a, 1.0), r(a, 0.1), 0.1, r(a, 0.1));
					}
				}
			}
			case 5 -> { // Konfetti + GG
				if (crossed(a, age, 0)) {
					sound(mc, SoundEvents.FIREWORK_ROCKET_BLAST, p, 1.5f, 1.0f);

					for (int i = 0; i < 40; i++) {
						double ang = a.rnd.nextDouble() * Math.PI * 2.0;
						double sp = 0.15 + a.rnd.nextDouble() * 0.25;
						particle(mc, ParticleTypes.FIREWORK, p.x, p.y + 1.0, p.z, Math.cos(ang) * sp, 0.15 + a.rnd.nextDouble() * 0.3, Math.sin(ang) * sp);
					}
				}

				if (crossed(a, age, 500)) {
					for (int i = 0; i < 30; i++) {
						double ang = a.rnd.nextDouble() * Math.PI * 2.0;
						double sp = 0.1 + a.rnd.nextDouble() * 0.2;
						particle(mc, ParticleTypes.END_ROD, p.x, p.y + 1.5, p.z, Math.cos(ang) * sp, 0.1 + a.rnd.nextDouble() * 0.2, Math.sin(ang) * sp);
					}
				}
			}
			default -> {
			}
		}
	}

	// ------------------------------------------------------------------ Zeichnen

	static void render(LevelRenderContext ctx) {
		if (ACTIVE.isEmpty()) {
			return;
		}

		long now = System.currentTimeMillis();
		Vec3 cam = ctx.levelState().cameraRenderState.pos;

		for (Active a : ACTIVE) {
			long age = now - a.start;

			if (age < 0 || age > DURATION[a.type]) {
				continue;
			}

			switch (a.type) {
				case 0 -> renderLaser(ctx, a, age, cam);
				case 1 -> renderBlackHole(ctx, a, age, cam);
				case 2 -> renderCoffin(ctx, a, age, cam);
				case 3 -> renderBolt(ctx, a, age, cam);
				case 4 -> renderMeteor(ctx, a, age, cam);
				case 5 -> renderConfetti(ctx, a, age, cam);
				default -> {
				}
			}
		}
	}

	/** Pop-in mit kleinem Ueberschwingen, am Ende klein werden. */
	private static float popScale(long age, long total, long in, long out) {
		if (age < in) {
			return (age / (float) in) * 1.2f;
		}

		if (age < in + 120) {
			return 1.2f - 0.2f * ((age - in) / 120f);
		}

		if (age > total - out) {
			return Math.max(0f, (total - age) / (float) out);
		}

		return 1f;
	}

	private static void renderLaser(LevelRenderContext ctx, Active a, long age, Vec3 cam) {
		long d = DURATION[0];
		float pop = popScale(age, d, 350, 450);

		if (pop <= 0.01f) {
			return;
		}

		Vec3 base = new Vec3(a.pos.x, a.pos.y + a.height + 1.5, a.pos.z);
		double[] face = Draw.faceCam(base, cam);
		Vec3 center = new Vec3(base.x + face[0] * 0.4, base.y + Math.sin(age / 300.0) * 0.05, base.z + face[1] * 0.4);
		float halfH = 0.95f * pop;
		float halfW = halfH * HEAD_ASPECT;
		float shake = age > 500 ? (float) Math.sin(age / 40.0) * 0.015f : 0f;

		Draw.submit(ctx, Draw.tex("head"), center, cam,
				(pose, b) -> Draw.billboard(b, pose, face, shake, 0f, 0f, halfW, halfH, 0f, Draw.WHITE));

		if (age < 500 || age > d - 500) {
			return;
		}

		Vec3 target = new Vec3(a.pos.x, a.pos.y + 1.0, a.pos.z);
		float rx = (float) face[1];
		float rz = (float) -face[0];

		for (float[] e : EYES) {
			double lx = (e[0] - 0.5) * 2.0 * halfW;
			double ly = (0.5 - e[1]) * 2.0 * halfH;
			Vec3 eye = new Vec3(center.x + rx * lx + face[0] * 0.03, center.y + ly, center.z + rz * lx + face[1] * 0.03);
			Vec3 rel = target.subtract(eye);
			Vec3 view = cam.subtract(eye);
			float w = 0.07f + 0.025f * (float) Math.sin(age / 35.0);

			Draw.submit(ctx, Draw.tex("beam"), eye, cam,
					(pose, b) -> Draw.strip(b, pose, Vec3.ZERO, rel, view, w, Draw.WHITE));
		}
	}

	private static void renderBlackHole(LevelRenderContext ctx, Active a, long age, Vec3 cam) {
		long d = DURATION[1];
		float s = (float) Math.min(1.0, age / 700.0);

		if (age > d - 500) {
			s = Math.max(0f, (d - age) / 500f);
		}

		if (s <= 0.01f) {
			return;
		}

		Vec3 center = new Vec3(a.pos.x, a.pos.y + a.height + 1.1 + Math.sin(age / 250.0) * 0.05, a.pos.z);
		double[] face = Draw.faceCam(center, cam);
		float half = 1.25f * s;
		float rot = age / 1000f * 5.5f;

		Draw.submit(ctx, Draw.tex("blackhole"), center, cam,
				(pose, b) -> Draw.billboard(b, pose, face, 0f, 0f, 0f, half, half, rot, Draw.WHITE));
	}

	private static void renderCoffin(LevelRenderContext ctx, Active a, long age, Vec3 cam) {
		final float length = 2.1f;
		final float width = 0.85f;
		final float height = 0.55f;
		final float t = 0.1f;
		final float[][] pieces = {
				{-length / 2, 0f, -width / 2, length / 2, t, width / 2},                       // Boden
				{-length / 2, t, -width / 2, length / 2, height, -width / 2 + t},               // Seite
				{-length / 2, t, width / 2 - t, length / 2, height, width / 2},                 // Seite
				{-length / 2, t, -width / 2 + t, -length / 2 + t, height, width / 2 - t},       // Kopfende
				{length / 2 - t, t, -width / 2 + t, length / 2, height, width / 2 - t},         // Fussende
				{-length / 2, height, -width / 2, length / 2, height + t, width / 2}            // Deckel
		};
		final long[] startT = {300, 750, 1200, 1650, 2100, 2800};
		final float sink = age > 3700 ? (float) Math.pow((age - 3700) / 1100.0, 2.0) * 1.1f : 0f;

		Draw.submit(ctx, Draw.tex("wood"), a.pos, cam, (pose, b) -> {
			for (int i = 0; i < pieces.length; i++) {
				float p = Math.min(1f, (age - startT[i]) / 450f);

				if (p <= 0f) {
					continue;
				}

				float yOff = 4f * (1f - p * p) - sink;
				float[] q = pieces[i];
				Draw.box(b, pose, q[0], q[1] + yOff, q[2], q[3], q[4] + yOff, q[5]);
			}
		});
	}

	private static void renderBolt(LevelRenderContext ctx, Active a, long age, Vec3 cam) {
		boolean visible = age < 250 || (age < 900 && (age / 70) % 2 == 0);

		if (!visible) {
			return;
		}

		double[] face = Draw.faceCam(a.pos, cam);
		float halfH = 14f;

		Draw.submit(ctx, Draw.tex("bolt"), a.pos, cam,
				(pose, b) -> Draw.billboard(b, pose, face, 0f, halfH, 0f, 1.1f, halfH, 0f, Draw.WHITE));
	}

	private static void renderMeteor(LevelRenderContext ctx, Active a, long age, Vec3 cam) {
		long impact = 1500;

		if (age < impact) {
			float prog = age / (float) impact;
			float y = 0.9f + 30f * (1f - prog * prog);
			double[] face = Draw.faceCam(a.pos, cam);

			Draw.submit(ctx, Draw.tex("meteor"), a.pos, cam,
					(pose, b) -> Draw.billboard(b, pose, face, 0f, y + 0.49f, 0f, 0.9f, 1.35f, 0f, Draw.WHITE));
		} else {
			long ringAge = age - impact;

			if (ringAge < 700) {
				float half = 0.5f + 4.5f * (ringAge / 700f);

				Draw.submit(ctx, Draw.tex("ring"), a.pos, cam,
						(pose, b) -> Draw.floorQuad(b, pose, 0.06f, half, Draw.WHITE));
			}
		}
	}

	private static void renderConfetti(LevelRenderContext ctx, Active a, long age, Vec3 cam) {
		long d = DURATION[5];
		double[] face = Draw.faceCam(a.pos, cam);
		float pop = popScale(age, d, 300, 500);

		if (pop > 0.01f) {
			float bounce = (float) Math.abs(Math.sin(age / 260.0)) * 0.15f;
			Vec3 center = new Vec3(a.pos.x, a.pos.y + a.height + 0.9 + bounce, a.pos.z);
			float half = 0.7f * pop;

			Draw.submit(ctx, Draw.tex("gg"), center, cam,
					(pose, b) -> Draw.billboard(b, pose, face, 0f, 0f, 0f, half, half, 0f, Draw.WHITE));
		}

		final long seed = a.seed;
		final double t = age / 1000.0;

		Draw.submit(ctx, Draw.tex("white"), a.pos, cam, (pose, b) -> {
			Random rnd = new Random(seed);

			for (int i = 0; i < 70; i++) {
				double ang = rnd.nextDouble() * Math.PI * 2.0;
				double speed = 1.5 + rnd.nextDouble() * 3.5;
				double vy = 3.5 + rnd.nextDouble() * 4.0;
				double spin = (rnd.nextDouble() - 0.5) * 14.0;
				int color = CONFETTI_COLORS[rnd.nextInt(CONFETTI_COLORS.length)];
				double x = Math.cos(ang) * speed * t * 0.55;
				double z = Math.sin(ang) * speed * t * 0.55;
				double y = 0.8 + vy * t - 4.0 * t * t;

				if (y < 0.03) {
					y = 0.03;
				}

				Draw.billboard(b, pose, face, (float) x, (float) y, (float) z, 0.07f, 0.07f, (float) (spin * Math.min(t, 1.2)), color);
			}
		});
	}
}
