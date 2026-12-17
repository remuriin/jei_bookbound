package io.github.remuriin.bookbound.core;

import io.github.remuriin.bookbound.config.BookboundConfig;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LayoutCalculatorTest {
	@Test
	void fullEightRowsAlignsHorizontalMidlineWithVanillaInventory() {
		// 1080p at GUI scale 3 -> 640 x 360 scaled GUI pixels
		int screenW = 640;
		int screenH = 360;
		int invW = 176;
		int invH = 166;
		BookboundConfig config = new BookboundConfig();

		int shiftedLeft = LayoutCalculator.computeShiftedLeftPos(screenW, invW, true, config);
		int invTop = (screenH - invH) / 2;
		Rect invRect = new Rect(shiftedLeft, invTop, invW, invH);

		PanelLayout layout = LayoutCalculator.calculate(screenW, screenH, invRect, List.of(), config);

		assertEquals(10, layout.rows());
		assertEquals(147, layout.body().width());
		assertEquals(267, layout.body().height());
		// Midline of Bookbound body matches midline of vanilla inventory, overshooting top & bottom equally
		assertEquals(invRect.centerY(), layout.body().centerY());
		assertTrue(layout.body().y() < invRect.y());
		assertTrue(layout.body().bottom() > invRect.bottom());
		assertEquals(50, invRect.y() - layout.body().y());
		assertEquals(51, layout.body().bottom() - invRect.bottom());
	}

	@Test
	void dropsRowsDownToFourOnShortScreensWithoutClipping() {
		// 1080p at GUI scale 4 -> 480 x 270 scaled GUI pixels
		int screenW = 480;
		int screenH = 270;
		BookboundConfig config = new BookboundConfig();
		int shiftedLeft = LayoutCalculator.computeShiftedLeftPos(screenW, 176, true, config);
		Rect invRect = new Rect(shiftedLeft, (screenH - 166) / 2, 176, 166);

		PanelLayout layout = LayoutCalculator.calculate(screenW, screenH, invRect, List.of(), config);

		assertTrue(layout.rows() >= 5 && layout.rows() < 10);
		assertEquals(147, layout.body().width());
		assertTrue(layout.body().y() >= LayoutCalculator.TOP_TAB_OVERHANG + LayoutCalculator.SCREEN_MARGIN);
		assertTrue(layout.body().bottom() + LayoutCalculator.BOTTOM_ROW_OVERHANG <= screenH - LayoutCalculator.SCREEN_MARGIN);
	}

	@Test
	void clampsMinimumRowsAtFour() {
		int screenW = 427;
		int screenH = 210;
		BookboundConfig config = new BookboundConfig();
		Rect invRect = new Rect(200, 22, 176, 166);

		PanelLayout layout = LayoutCalculator.calculate(screenW, screenH, invRect, List.of(), config);

		assertEquals(5, layout.rows());
		assertEquals(67 + 5 * 20, layout.body().height());
	}

	@Test
	void stepsLeftPastExclusionAreasLikeBackpackTabs() {
		int screenW = 640;
		int screenH = 360;
		BookboundConfig config = new BookboundConfig();
		Rect invRect = new Rect(320, 97, 176, 166);
		// Simulated upgrade tab strip sticking 26 px out of the left side of a backpack screen
		Rect upgradeTab = new Rect(294, 105, 26, 100);

		PanelLayout layout = LayoutCalculator.calculate(screenW, screenH, invRect, List.of(upgradeTab), config);

		assertTrue(layout.body().right() <= upgradeTab.x() - LayoutCalculator.PANEL_GAP);
	}

	@Test
	void skipsInventoryShiftWhenClosedOrDisabled() {
		BookboundConfig config = new BookboundConfig();
		assertEquals((640 - 176) / 2, LayoutCalculator.computeShiftedLeftPos(640, 176, false, config));

		config.shiftInventory = false;
		assertEquals((640 - 176) / 2, LayoutCalculator.computeShiftedLeftPos(640, 176, true, config));
	}
}
