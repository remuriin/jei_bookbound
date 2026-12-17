package io.github.remuriin.bookbound.core;

import io.github.remuriin.bookbound.config.BookboundConfig;

import java.util.List;

public final class LayoutCalculator {
	public static final int BODY_WIDTH = 147;
	public static final int SLOT_SIZE = 20;
	public static final int GRID_COLUMNS = 6;
	public static final int MIN_ROWS = 5;
	public static final int MAX_ROWS = 10;
	public static final int BODY_BASE_HEIGHT = 67;
	public static final int SIDE_TAB_OVERHANG = 32;
	public static final int TOP_TAB_OVERHANG = 21;
	public static final int BOTTOM_ROW_OVERHANG = 21;
	public static final int PANEL_GAP = 2;
	public static final int SCREEN_MARGIN = 4;

	private LayoutCalculator() {
	}

	public static int computeShiftedLeftPos(int screenW, int invWidth, boolean panelOpen, BookboundConfig config) {
		int centeredLeft = (screenW - invWidth) / 2;
		if (!panelOpen || !config.shiftInventory || config.panelSide == BookboundConfig.PanelSide.RIGHT) {
			return centeredLeft;
		}

		int panelFootprint = SIDE_TAB_OVERHANG + BODY_WIDTH + PANEL_GAP;
		int groupWidth = panelFootprint + invWidth;
		if (groupWidth + SCREEN_MARGIN * 2 <= screenW) {
			return (screenW - groupWidth) / 2 + panelFootprint;
		}

		int maxLeft = Math.max(centeredLeft, screenW - invWidth - SCREEN_MARGIN);
		int neededLeft = panelFootprint + SCREEN_MARGIN;
		if (neededLeft <= maxLeft) {
			return neededLeft;
		}
		return maxLeft;
	}

	public static PanelLayout calculate(
		int screenW,
		int screenH,
		Rect inventoryRect,
		List<Rect> exclusionAreas,
		BookboundConfig config
	) {
		int maxConfiguredRows = Math.max(MIN_ROWS, Math.min(MAX_ROWS, config.maxRows));
		int usableBodyHeight = screenH - (SCREEN_MARGIN * 2) - TOP_TAB_OVERHANG - BOTTOM_ROW_OVERHANG;
		int fittingRows = (usableBodyHeight - BODY_BASE_HEIGHT) / SLOT_SIZE;
		int rows = Math.max(MIN_ROWS, Math.min(maxConfiguredRows, fittingRows));
		int bodyHeight = BODY_BASE_HEIGHT + rows * SLOT_SIZE;

		int centeredLeft = (screenW - inventoryRect.width()) / 2;
		int inventoryShift = Math.max(0, inventoryRect.x() - centeredLeft);

		int idealBodyY = inventoryRect.centerY() - (bodyHeight / 2);
		int minBodyY = TOP_TAB_OVERHANG + SCREEN_MARGIN;
		int maxBodyY = screenH - BOTTOM_ROW_OVERHANG - SCREEN_MARGIN - bodyHeight;
		int bodyY;
		if (maxBodyY >= minBodyY) {
			bodyY = Math.max(minBodyY, Math.min(maxBodyY, idealBodyY));
		} else {
			bodyY = Math.max(2, Math.min(Math.max(2, screenH - bodyHeight - 2), idealBodyY));
		}

		int bodyX;
		if (config.panelSide == BookboundConfig.PanelSide.RIGHT) {
			bodyX = inventoryRect.right() + PANEL_GAP;
			for (Rect ex : exclusionAreas) {
				if (ex.x() >= inventoryRect.centerX() && ex.overlapsVertically(bodyY, bodyY + bodyHeight)) {
					if (ex.x() < bodyX + BODY_WIDTH && ex.right() > bodyX) {
						bodyX = ex.right() + PANEL_GAP;
					}
				}
			}
			bodyX = Math.min(Math.max(SCREEN_MARGIN, screenW - BODY_WIDTH - SCREEN_MARGIN), bodyX);
		} else {
			bodyX = inventoryRect.x() - BODY_WIDTH - PANEL_GAP;
			for (Rect ex : exclusionAreas) {
				if (ex.right() <= inventoryRect.x() + 8 && ex.overlapsVertically(bodyY, bodyY + bodyHeight)) {
					if (ex.right() > bodyX && ex.x() < bodyX + BODY_WIDTH) {
						bodyX = Math.min(bodyX, ex.x() - BODY_WIDTH - PANEL_GAP);
					}
				}
			}
			int minLeftBodyX = SIDE_TAB_OVERHANG + 2;
			bodyX = Math.max(minLeftBodyX, bodyX);
		}

		Rect body = new Rect(bodyX, bodyY, BODY_WIDTH, bodyHeight);
		Rect innerBox = new Rect(bodyX + 8, bodyY + 8, 131, bodyHeight - 16);
		Rect topTabsArea = new Rect(bodyX + 3, bodyY - TOP_TAB_OVERHANG, BODY_WIDTH - 6, TOP_TAB_OVERHANG + 3);
		Rect sideTabsArea = new Rect(bodyX - SIDE_TAB_OVERHANG, bodyY + 3, SIDE_TAB_OVERHANG + 3, bodyHeight - 6);

		Rect searchRow = new Rect(bodyX + 11, bodyY + 11, 125, 18);
		Rect searchIcon = new Rect(bodyX + 10, bodyY + 14, 12, 12);
		Rect searchField = new Rect(bodyX + 24, bodyY + 11, 88, 18);
		Rect craftablesToggle = new Rect(bodyX + 114, bodyY + 14, 22, 13);

		Rect methodHeader = new Rect(bodyX + 11, bodyY + 32, 125, 13);
		Rect gridArea = new Rect(bodyX + 13, bodyY + 31, GRID_COLUMNS * SLOT_SIZE, rows * SLOT_SIZE);
		Rect recipeCardsArea = new Rect(bodyX + 11, bodyY + 46, 125, bodyHeight - 72);
		Rect pagerArea = new Rect(bodyX + 11, bodyY + bodyHeight - 29, 125, 18);

		int bottomY = bodyY + bodyHeight;
		Rect bottomRow = new Rect(bodyX + 5, bottomY, 139, BOTTOM_ROW_OVERHANG);
		Rect wrenchButton = new Rect(bodyX + 5, bottomY + 2, 16, 16);
		Rect bookmarkToggle = new Rect(bodyX + 26, bottomY + 2, 14, 16);
		Rect workstationBox = new Rect(bodyX + 42, bottomY - 4, 76, 25);
		Rect historyTab = new Rect(bodyX + 120, bottomY, 24, 21);

		Rect sortToggleTab = new Rect(bodyX - 27, bodyY + bodyHeight - 45, 30, 45);

		return new PanelLayout(
			rows,
			inventoryShift,
			body,
			innerBox,
			topTabsArea,
			sideTabsArea,
			searchRow,
			searchIcon,
			searchField,
			craftablesToggle,
			methodHeader,
			gridArea,
			recipeCardsArea,
			pagerArea,
			bottomRow,
			wrenchButton,
			bookmarkToggle,
			workstationBox,
			historyTab,
			sortToggleTab
		);
	}
}
