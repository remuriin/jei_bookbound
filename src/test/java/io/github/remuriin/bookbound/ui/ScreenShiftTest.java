package io.github.remuriin.bookbound.ui;

import io.github.remuriin.bookbound.config.BookboundConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScreenShiftTest {
	@Test
	void derivesWiderModdedGuiWidthFromCenteredLeftPos() {
		// Sophisticated Backpack: imageWidth stays 176, guiWidth is 230, so leftPos = (640 - 230) / 2 = 205
		assertEquals(230, ScreenShift.computeEffectiveWidth(640, 205, 176));
		// Standard vanilla screen: leftPos = (640 - 176) / 2 = 232
		assertEquals(176, ScreenShift.computeEffectiveWidth(640, 232, 176));
	}

	@Test
	void computesPositiveShiftOnlyWhenPanelOpenOnLeft() {
		BookboundConfig config = new BookboundConfig();
		int dx = ScreenShift.computeShiftX(640, 205, 176, true, config);
		assertTrue(dx > 0);
		assertEquals(0, ScreenShift.computeShiftX(640, 205, 176, false, config));

		config.shiftInventory = false;
		assertEquals(0, ScreenShift.computeShiftX(640, 205, 176, true, config));

		config.shiftInventory = true;
		config.panelSide = BookboundConfig.PanelSide.RIGHT;
		assertEquals(0, ScreenShift.computeShiftX(640, 205, 176, true, config));
	}
}
