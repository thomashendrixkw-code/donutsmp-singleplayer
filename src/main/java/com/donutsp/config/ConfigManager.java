package com.donutsp.config;

import com.donutsp.DonutSP;
import com.donutsp.leaderboard.FakePlayerGenerator;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Loads / saves {@link DonutConfig} as JSON. The integrated server and the client run in the
 * same JVM in singleplayer, so both sides share this single instance.
 */
public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static volatile DonutConfig config = new DonutConfig();

	private ConfigManager() {
	}

	public static DonutConfig get() {
		return config;
	}

	public static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("donutsp.json");
	}

	public static synchronized void load() {
		Path file = path();
		DonutConfig loaded = null;
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				loaded = GSON.fromJson(reader, DonutConfig.class);
			} catch (IOException | JsonParseException e) {
				DonutSP.LOGGER.error("Could not read {}, using defaults (old file kept as .broken)", file, e);
				try {
					Files.copy(file, file.resolveSibling("donutsp.json.broken"), StandardCopyOption.REPLACE_EXISTING);
				} catch (IOException ignored) {
				}
			}
		}
		if (loaded == null) {
			loaded = new DonutConfig();
		}
		loaded.sanitize();
		if (loaded.leaderboard.fakePlayers.isEmpty() && loaded.leaderboard.fakePlayerCount > 0) {
			FakePlayerGenerator.regenerate(loaded, loaded.leaderboard.seed);
		}
		config = loaded;
		save();
	}

	/** Writes atomically (temp file + move) so a crash never leaves a half-written config. */
	public static synchronized void save() {
		Path file = path();
		Path tmp = file.resolveSibling("donutsp.json.tmp");
		try {
			Files.createDirectories(file.getParent());
			try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
				GSON.toJson(config, writer);
			}
			try {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			DonutSP.LOGGER.error("Could not save {}", file, e);
		}
	}

	/** Deep copy (used by the settings screen as a draft). */
	public static DonutConfig copy(DonutConfig source) {
		DonutConfig c = GSON.fromJson(GSON.toJson(source), DonutConfig.class);
		c.sanitize();
		return c;
	}

	/** Replaces the live config (settings screen "Save"). */
	public static synchronized void replace(DonutConfig newConfig) {
		newConfig.sanitize();
		config = newConfig;
		save();
	}
}
