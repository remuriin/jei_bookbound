package io.github.remuriin.bookbound.core;

public record PanelLayout(
	int rows,
	int inventoryShift,
	Rect body,
	Rect innerBox,
	Rect topTabsArea,
	Rect sideTabsArea,
	Rect searchRow,
	Rect searchIcon,
	Rect searchField,
	Rect craftablesToggle,
	Rect methodHeader,
	Rect gridArea,
	Rect recipeCardsArea,
	Rect pagerArea,
	Rect bottomRow,
	Rect wrenchButton,
	Rect bookmarkToggle,
	Rect workstationBox,
	Rect historyTab,
	Rect sortToggleTab
) {
	public boolean containsInteractivePoint(double px, double py, boolean showTopTabs, boolean showSortToggles, boolean showWorkstations) {
		if (this.body.contains(px, py) || this.sideTabsArea.contains(px, py)) {
			return true;
		}
		if (showTopTabs && this.topTabsArea.contains(px, py)) {
			return true;
		}
		if (showSortToggles && this.sortToggleTab.contains(px, py)) {
			return true;
		}
		if (this.wrenchButton.contains(px, py) || this.bookmarkToggle.contains(px, py) || this.historyTab.contains(px, py)) {
			return true;
		}
		return showWorkstations && this.workstationBox.contains(px, py);
	}
}
