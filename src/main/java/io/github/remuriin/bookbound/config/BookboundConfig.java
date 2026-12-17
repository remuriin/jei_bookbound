package io.github.remuriin.bookbound.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.github.remuriin.bookbound.Bookbound;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class BookboundConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String FILE_NAME = "jei_bookbound.json";

	public enum PanelSide {
		LEFT,
		RIGHT
	}

	public enum UnlockMode {
		SHOW_ALL,
		VANILLA_UNLOCKS
	}

	public enum ModTabsMode {
		PER_CREATIVE_TAB,
		FOLD_INTO_VANILLA
	}

	public int configVersion = 2;
	public PanelSide panelSide = PanelSide.LEFT;
	public UnlockMode unlockMode = UnlockMode.SHOW_ALL;
	public ModTabsMode modTabs = ModTabsMode.PER_CREATIVE_TAB;
	public boolean shiftInventory = true;
	public boolean replaceVanillaRecipeButton = true;
	public int maxRows = 10;
	public int historySize = 100;
	public boolean rememberOpenState = true;
	public boolean lastPanelOpen = false;

	public void clamp() {
		if (this.configVersion < 2) {
			if (this.maxRows == 8) {
				this.maxRows = 10;
			}
			this.configVersion = 2;
		}
		if (this.panelSide == null) {
			this.panelSide = PanelSide.LEFT;
		}
		if (this.unlockMode == null) {
			this.unlockMode = UnlockMode.SHOW_ALL;
		}
		if (this.modTabs == null) {
			this.modTabs = ModTabsMode.PER_CREATIVE_TAB;
		}
		this.maxRows = Math.max(5, Math.min(10, this.maxRows));
		this.historySize = Math.max(10, Math.min(500, this.historySize));
	}

	public static BookboundConfig load() {
		Path path = configPath();
		if (Files.isRegularFile(path)) {
			try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				BookboundConfig loaded = GSON.fromJson(reader, BookboundConfig.class);
				if (loaded != null) {
					boolean migrated = loaded.configVersion < 2;
					loaded.clamp();
					if (migrated) loaded.save();
					return loaded;
				}
			} catch (Exception e) {
				Bookbound.LOGGER.warn("Failed to read {}, using defaults", path, e);
			}
		}
		BookboundConfig fresh = new BookboundConfig();
		fresh.save();
		return fresh;
	}

	public void save() {
		this.clamp();
		Path path = configPath();
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException e) {
			Bookbound.LOGGER.warn("Failed to save {}", path, e);
		}
	}

	private static Path configPath() {
		return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
	}
}
