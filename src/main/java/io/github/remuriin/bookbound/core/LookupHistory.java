package io.github.remuriin.bookbound.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import io.github.remuriin.bookbound.Bookbound;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class LookupHistory<T> {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Type STRING_LIST = new TypeToken<List<String>>() {}.getType();

	private final LinkedHashMap<String, T> entries = new LinkedHashMap<>();
	private int maxSize;

	public LookupHistory(int maxSize) {
		this.maxSize = Math.max(1, maxSize);
	}

	public void setMaxSize(int maxSize) {
		this.maxSize = Math.max(1, maxSize);
		trimToMax();
	}

	public void record(String key, T value) {
		if (key == null || value == null) return;
		this.entries.remove(key);
		this.entries.putFirst(key, value);
		trimToMax();
	}

	public List<T> entries() {
		return Collections.unmodifiableList(new ArrayList<>(this.entries.values()));
	}

	public List<String> keys() {
		return new ArrayList<>(this.entries.keySet());
	}

	public int size() {
		return this.entries.size();
	}

	public void clear() {
		this.entries.clear();
	}

	public void saveKeys() {
		Path path = historyFile();
		try {
			Files.createDirectories(path.getParent());
			try (Writer w = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(this.keys(), w);
			}
		} catch (Exception e) {
			Bookbound.LOGGER.debug("Failed to save lookup history to {}", path, e);
		}
	}

	public static List<String> loadSavedKeys() {
		Path path = historyFile();
		if (!Files.isRegularFile(path)) return List.of();
		try (Reader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			List<String> keys = GSON.fromJson(r, STRING_LIST);
			return keys != null ? keys : List.of();
		} catch (Exception e) {
			Bookbound.LOGGER.debug("Failed to load lookup history from {}", path, e);
			return List.of();
		}
	}

	private void trimToMax() {
		while (this.entries.size() > this.maxSize) {
			Map.Entry<String, T> last = this.entries.lastEntry();
			if (last == null) break;
			this.entries.remove(last.getKey());
		}
	}

	private static Path historyFile() {
		String worldKey = currentWorldKey();
		return FabricLoader.getInstance().getConfigDir()
			.resolve("jei_bookbound")
			.resolve("history")
			.resolve(worldKey + ".json");
	}

	private static String currentWorldKey() {
		Minecraft mc = Minecraft.getInstance();
		if (mc != null) {
			if (mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null) {
				String name = mc.getSingleplayerServer().getWorldData().getLevelName();
				return "local_" + sanitize(name);
			}
			if (mc.getCurrentServer() != null) {
				return "server_" + sanitize(mc.getCurrentServer().ip);
			}
		}
		return "default";
	}

	private static String sanitize(String raw) {
		if (raw == null || raw.isBlank()) return "default";
		return raw.replaceAll("[^a-zA-Z0-9._-]", "_");
	}
}
