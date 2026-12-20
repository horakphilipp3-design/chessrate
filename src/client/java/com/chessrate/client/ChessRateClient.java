package com.chessrate.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;

/**
 * Wenn du einen anderen Spieler schlaegst, poppt eine zufaellige
 * Schach-Zugbewertung als Icon ueber seinem Kopf auf.
 */
public class ChessRateClient implements ClientModInitializer {
	private static final String MOD_ID = "chessrate";
	private static final long DURATION_MS = 1800;
	private static final int FULL_BRIGHT = 15728880;
	private static final Random RANDOM = new Random();

	/** Alle Bewertungen. Die Dateinamen liegen in assets/chessrate/textures/rating/ */
	private static final String[] RATINGS = {
			"brilliant", "great", "best", "excellent", "good",
			"book", "inaccuracy", "mistake", "miss", "blunder"
	};

	private static final Identifier[] TEXTURES = new Identifier[RATINGS.length];

	static {
		for (int i = 0; i < RATINGS.length; i++) {
			TEXTURES[i] = Identifier.fromNamespaceAndPath(MOD_ID, "textures/rating/" + RATINGS[i] + ".png");
		}
	}

	private static final class Popup {
		final Entity target;
		final int rating;
		final long startMs;

		Popup(Entity target, int rating, long startMs) {
			this.target = target;
			this.rating = rating;
			this.startMs = startMs;
		}
	}

	private static final List<Popup> POPUPS = new ArrayList<>();
	private static int lastRating = -1;

	private static KeyMapping menuKey;
	private static KeyMapping cosmeticsKey;

	@Override
	public void onInitializeClient() {
		Config.load();

		// Taste J oeffnet das Kill-Effekte-Menue
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
		menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.chessrate.menu", InputConstants.KEY_J, category));
		// Auf einer deutschen Tastatur ist das die #-Taste
		cosmeticsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.chessrate.cosmetics", InputConstants.KEY_BACKSLASH, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (menuKey.consumeClick()) {
				client.gui.setScreen(new FxScreen());
			}

			while (cosmeticsKey.consumeClick()) {
				client.gui.setScreen(new CosScreen());
			}

			KillFx.tick(client);
			Cosmetics.tick(client);
		});

		AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
			Minecraft mc = Minecraft.getInstance();

			// Nur auf dem Client reagieren (nicht auf dem internen Singleplayer-Server)
			if (player == mc.player && entity instanceof Player && entity != mc.player) {
				if (Config.chessIcons) {
					addPopup(entity);
				}

				KillFx.onHit(entity);
			}

			return InteractionResult.PASS;
		});

		LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
			if (Config.chessIcons) {
				render(context);
			}

			KillFx.render(context);
			Cosmetics.render(context);
		});
	}

	private static void addPopup(Entity target) {
		// Zufaellig, aber nie zweimal hintereinander dieselbe Bewertung
		int rating;
		do {
			rating = RANDOM.nextInt(RATINGS.length);
		} while (rating == lastRating);
		lastRating = rating;

		// Alte Popups auf demselben Spieler ersetzen
		POPUPS.removeIf(p -> p.target == target);
		POPUPS.add(new Popup(target, rating, System.currentTimeMillis()));
	}

	private static void render(LevelRenderContext context) {
		if (POPUPS.isEmpty()) {
			return;
		}

		long now = System.currentTimeMillis();
		float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 cam = context.levelState().cameraRenderState.pos;

		POPUPS.removeIf(p -> now - p.startMs > DURATION_MS || p.target.isRemoved());

		for (Popup popup : POPUPS) {
			drawIcon(context, popup, cam, now, partialTick);
		}
	}

	private static void drawIcon(LevelRenderContext context, Popup popup, Vec3 cam, long now, float partialTick) {
		float t = (now - popup.startMs) / (float) DURATION_MS; // 0..1

		// Pop-in (erste 12%) mit leichtem Ueberschwingen, Pop-out (letzte 15%)
		float scale;
		if (t < 0.12f) {
			float k = t / 0.12f;
			scale = k * 1.25f;
		} else if (t < 0.2f) {
			float k = (t - 0.12f) / 0.08f;
			scale = 1.25f - 0.25f * k;
		} else if (t > 0.85f) {
			scale = Math.max(0f, (1f - t) / 0.15f);
		} else {
			scale = 1f;
		}

		Vec3 pos = popup.target.getPosition(partialTick);
		float bob = (float) Math.sin(now / 180.0) * 0.04f;
		double cx = pos.x;
		double cy = pos.y + popup.target.getBbHeight() + 0.95 + bob;
		double cz = pos.z;

		// Richtung zur Kamera (nur horizontal), damit das Icon dich anschaut
		double dx = cam.x - cx;
		double dz = cam.z - cz;
		double len = Math.sqrt(dx * dx + dz * dz);
		if (len < 1.0E-4) {
			return;
		}
		dx /= len;
		dz /= len;

		float half = 0.4f * scale;
		float rx = (float) dz * half;
		float rz = (float) -dx * half;
		float nx = (float) dx;
		float nz = (float) dz;

		PoseStack poseStack = context.poseStack();
		poseStack.pushPose();
		poseStack.translate(cx - cam.x, cy - cam.y, cz - cam.z);

		context.submitNodeCollector().submitCustomGeometry(
				poseStack,
				RenderTypes.armorCutoutNoCull(TEXTURES[popup.rating]),
				(pose, buffer) -> {
					// unten links, unten rechts, oben rechts, oben links
					vertex(buffer, pose, -rx, -half, -rz, 0f, 1f, nx, nz);
					vertex(buffer, pose, rx, -half, rz, 1f, 1f, nx, nz);
					vertex(buffer, pose, rx, half, rz, 1f, 0f, nx, nz);
					vertex(buffer, pose, -rx, half, -rz, 0f, 0f, nx, nz);
				});

		poseStack.popPose();
	}

	private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float u, float v, float nx, float nz) {
		buffer.addVertex(pose, x, y, z)
				.setColor(0xFFFFFFFF)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(FULL_BRIGHT)
				.setNormal(pose, nx, 0f, nz);
	}
}
