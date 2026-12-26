package sers.util;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Reads the private settings (database and email logins) from config.properties, which git ignores. */
public final class AppConfig {

	private static final Properties SETTINGS = load();

	private AppConfig() {
	}

	/** Where the settings have to be. */
	public static Path file() {
		return Path.of(System.getProperty("sers.config", "config.properties")).toAbsolutePath().normalize();
	}

	private static Properties load() {
		Properties settings = new Properties();
		Path file = file();
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file)) {
				settings.load(reader);
			} catch (IOException e) {
				System.err.println("Could not read " + file + ": " + e.getMessage());
			}
		} else {
			System.err.println("No " + file + ". Copy config.example.properties to config.properties.");
		}
		return settings;
	}

	public static String get(String key, String fallback) {
		String value = SETTINGS.getProperty(key);
		return value == null || value.isBlank() ? fallback : value.trim();
	}
}
