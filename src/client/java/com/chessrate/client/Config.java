package com.chessrate.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;

/** Speichert deine Einstellungen (welcher Effekt, Schach-Icons an/aus ...). */
final class Config {
	static int effect = 0;
	static boolean chessIcons = true;
	static boolean killEffects = true;
	/** Angelegt: 0 Pet, 1 Wings, 2 Boots, 3 Bandana, 4 Aura. -1 = nichts. */
	static final int[] equipped = {-1, -1, -1, -1, -1};

	private Config() {
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("chessrate.properties");
	}

	static void load() {
		Path path = file();

		if (!Files.exists(path)) {
			return;
		}

		try (InputStream in = Files.newInputStream(path)) {
			Properties p = new Properties();
			p.load(in);
			effect = Integer.parseInt(p.getProperty("effect", "0"));
			chessIcons = Boolean.parseBoolean(p.getProperty("chessIcons", "true"));
			killEffects = Boolean.parseBoolean(p.getProperty("killEffects", "true"));

			if (effect < 0 || effect >= KillFx.COUNT) {
				effect = 0;
			}

			for (int i = 0; i < equipped.length; i++) {
				int v = Integer.parseInt(p.getProperty("equip" + i, "-1"));
				equipped[i] = (v >= 0 && v < 3) ? v : -1;
			}
		} catch (IOException | RuntimeException e) {
			// kaputte Datei? Dann nehmen wir einfach die Standardwerte.
		}
	}

	static void save() {
		try (OutputStream out = Files.newOutputStream(file())) {
			Properties p = new Properties();
			p.setProperty("effect", Integer.toString(effect));
			p.setProperty("chessIcons", Boolean.toString(chessIcons));
			p.setProperty("killEffects", Boolean.toString(killEffects));

			for (int i = 0; i < equipped.length; i++) {
				p.setProperty("equip" + i, Integer.toString(equipped[i]));
			}
			p.store(out, "Chess Ratings + Kill Effects + Cosmetics");
		} catch (IOException e) {
			// egal, dann wird es halt nicht gespeichert
		}
	}
}
