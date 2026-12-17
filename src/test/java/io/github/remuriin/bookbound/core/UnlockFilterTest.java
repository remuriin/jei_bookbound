package io.github.remuriin.bookbound.core;

import io.github.remuriin.bookbound.config.BookboundConfig;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnlockFilterTest {
	@Test
	void configDefaultsAndClampsSafely() {
		BookboundConfig cfg = new BookboundConfig();
		assertEquals(BookboundConfig.UnlockMode.SHOW_ALL, cfg.unlockMode);
		assertEquals(BookboundConfig.ModTabsMode.PER_CREATIVE_TAB, cfg.modTabs);
		assertTrue(cfg.shiftInventory);
		assertTrue(cfg.replaceVanillaRecipeButton);

		cfg.maxRows = 99;
		cfg.historySize = 2;
		cfg.panelSide = null;
		cfg.clamp();

		assertEquals(10, cfg.maxRows);
		assertEquals(10, cfg.historySize);
		assertEquals(BookboundConfig.PanelSide.LEFT, cfg.panelSide);
	}

	@Test
	void nullItemIsNeverUnlocked() {
		assertFalse(UnlockFilter.isItemUnlocked(null, Set.of()));
	}
}
