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
			p.store(out, "Chess Move Ratings + Kill Effects");
		} catch (IOException e) {
			// egal, dann wird es halt nicht gespeichert
		}
	}
}
