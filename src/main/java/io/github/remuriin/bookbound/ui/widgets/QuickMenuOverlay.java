package io.github.remuriin.bookbound.ui.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.config.BookboundConfig;
import io.github.remuriin.bookbound.core.PanelState;
import io.github.remuriin.bookbound.core.Rect;
import io.github.remuriin.bookbound.jei.JeiInternals;
import io.github.remuriin.bookbound.ui.BookboundSounds;
import io.github.remuriin.bookbound.ui.BookboundSprites;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Full-screen dimmed overlay matching JEI's config-screen pattern for actions and Bookbound settings.
 */
public final class QuickMenuOverlay {
	private record MenuRow(String label, Runnable action) {}

	private static final int CARD_W = 228;
	private static final int ROW_H = 18;
	private static final int ROW_GAP = 4;

	public void extract(Screen screen, GuiGraphicsExtractor g, PanelState state, int mx, int my) {
		if (!state.quickMenuOpen()) return;
		List<MenuRow> rows = buildRows(screen, state);
		Rect card = cardRect(screen, rows.size());

		// Full dimmed backdrop
		g.fill(0, 0, screen.width, screen.height, 0xB0101010);
		BookboundSprites.draw(g, BookboundSprites.PANEL_BACKGROUND, card);

		Font font = Minecraft.getInstance().font;
		g.centeredText(font, Component.translatable("jei_bookbound.quick_menu.title"), card.centerX(), card.y() + 12, 0xFFFFFFFF);

		int y = card.y() + 28;
		for (MenuRow row : rows) {
			Rect r = new Rect(card.x() + 14, y, card.width() - 28, ROW_H);
			boolean hover = r.contains(mx, my);
			g.fill(r.x(), r.y(), r.right(), r.bottom(), hover ? 0xFF5A5A5A : 0xFF424242);
			g.outline(r.x(), r.y(), r.width(), r.height(), hover ? 0xFFFFFFFF : 0xFF1E1E1E);
			g.centeredText(font, row.label(), r.centerX(), r.y() + 5, 0xFFFFFFFF);
			y += ROW_H + ROW_GAP;
		}
	}

	public boolean onMouseClicked(Screen screen, MouseButtonEvent event, PanelState state) {
		if (!state.quickMenuOpen()) return false;
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return true;

		List<MenuRow> rows = buildRows(screen, state);
		Rect card = cardRect(screen, rows.size());
		if (!card.contains(event.x(), event.y())) {
			state.setQuickMenuOpen(false);
			return true;
		}
		int y = card.y() + 28;
		for (MenuRow row : rows) {
			Rect r = new Rect(card.x() + 14, y, card.width() - 28, ROW_H);
			if (r.contains(event.x(), event.y())) {
				BookboundSounds.playClick();
				row.action().run();
				return true;
			}
			y += ROW_H + ROW_GAP;
		}
		return true;
	}

	public boolean onKeyPressed(KeyEvent event, PanelState state) {
		if (!state.quickMenuOpen()) return false;
		if (event.key() == InputConstants.KEY_ESCAPE) {
			state.setQuickMenuOpen(false);
		}
		return true;
	}

	private static List<MenuRow> buildRows(Screen screen, PanelState state) {
		Bookbound bb = Bookbound.get();
		BookboundConfig cfg = bb.config();
		return List.of(
			new MenuRow("Cheat Mode: " + onOff(JeiInternals.isCheatModeEnabled()), JeiInternals::toggleCheatMode),
			new MenuRow("Hide Ingredients Mode: " + onOff(JeiInternals.isEditModeEnabled()), () -> {
				JeiInternals.toggleEditMode();
				bb.refreshSearch();
			}),
			new MenuRow("Shift Inventory: " + onOff(cfg.shiftInventory), () -> {
				cfg.shiftInventory = !cfg.shiftInventory;
				cfg.save();
				screen.init(screen.width, screen.height);
			}),
			new MenuRow("Replace Vanilla Recipe Button: " + onOff(cfg.replaceVanillaRecipeButton), () -> {
				cfg.replaceVanillaRecipeButton = !cfg.replaceVanillaRecipeButton;
				cfg.save();
				screen.init(screen.width, screen.height);
			}),
			new MenuRow("Item Visibility: " + (cfg.unlockMode == BookboundConfig.UnlockMode.SHOW_ALL ? "Show All" : "Vanilla Unlocks"), () -> {
				cfg.unlockMode = cfg.unlockMode == BookboundConfig.UnlockMode.SHOW_ALL
					? BookboundConfig.UnlockMode.VANILLA_UNLOCKS
					: BookboundConfig.UnlockMode.SHOW_ALL;
				cfg.save();
			}),
			new MenuRow("Modded Side Tabs: " + (cfg.modTabs == BookboundConfig.ModTabsMode.PER_CREATIVE_TAB ? "Per Tab" : "Fold Vanilla"), () -> {
				cfg.modTabs = cfg.modTabs == BookboundConfig.ModTabsMode.PER_CREATIVE_TAB
					? BookboundConfig.ModTabsMode.FOLD_INTO_VANILLA
					: BookboundConfig.ModTabsMode.PER_CREATIVE_TAB;
				cfg.save();
				bb.onRuntimeRefreshed();
			}),
			new MenuRow("Done", () -> state.setQuickMenuOpen(false))
		);
	}

	private static Rect cardRect(Screen screen, int rowCount) {
		int h = 42 + rowCount * (ROW_H + ROW_GAP);
		return new Rect((screen.width - CARD_W) / 2, (screen.height - h) / 2, CARD_W, h);
	}

	private static String onOff(boolean v) {
		return v ? "ON" : "OFF";
	}
}
