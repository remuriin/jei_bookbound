package io.github.remuriin.bookbound.core;

public final class PanelState {
	public static final String TAB_ALL = "vanilla:all";
	public static final String TAB_EQUIPMENT = "vanilla:equipment";
	public static final String TAB_BUILDING = "vanilla:building";
	public static final String TAB_FOOD = "vanilla:food";
	public static final String TAB_MISC = "vanilla:misc";
	public static final String TAB_REDSTONE = "vanilla:redstone";

	public static final int SIDE_TAB_WINDOW = 5;
	public static final int TOP_TAB_WINDOW = 5;

	public enum Context {
		ITEM_GRID,
		RECIPE_VIEW,
		USES_VIEW,
		HISTORY
	}

	private Context context = Context.ITEM_GRID;
	private String sideTabId = TAB_ALL;
	private int sideTabPage = 0;
	private int methodTabIndex = 0;
	private int methodTabPage = 0;
	private int workstationIndex = 0;
	private int workstationPage = 0;
	private int gridPage = 0;
	private int recipePage = 0;
	private String searchQuery = "";
	private Object focusedIngredient = null;

	private boolean bookmarksOnly = false;
	private boolean craftablesOnly = false;
	private boolean sortCraftableFirst = true;
	private boolean sortBookmarkedFirst = false;
	private boolean quickMenuOpen = false;

	public Context context() {
		return this.context;
	}

	public String sideTabId() {
		return this.sideTabId;
	}

	public int sideTabPage() {
		return this.sideTabPage;
	}

	public int methodTabIndex() {
		return this.methodTabIndex;
	}

	public int methodTabPage() {
		return this.methodTabPage;
	}

	public int workstationIndex() {
		return this.workstationIndex;
	}

	public int workstationPage() {
		return this.workstationPage;
	}

	public int gridPage() {
		return this.gridPage;
	}

	public int recipePage() {
		return this.recipePage;
	}

	public String searchQuery() {
		return this.searchQuery;
	}

	public Object focusedIngredient() {
		return this.focusedIngredient;
	}

	public boolean bookmarksOnly() {
		return this.bookmarksOnly;
	}

	public boolean craftablesOnly() {
		return this.craftablesOnly;
	}

	public boolean sortCraftableFirst() {
		return this.sortCraftableFirst;
	}

	public boolean sortBookmarkedFirst() {
		return this.sortBookmarkedFirst;
	}

	public boolean quickMenuOpen() {
		return this.quickMenuOpen;
	}

	public boolean hasSearchBar() {
		return this.context != Context.HISTORY;
	}

	public boolean isRecipeContext() {
		return this.context == Context.RECIPE_VIEW || this.context == Context.USES_VIEW;
	}

	public void selectSideTab(String newTabId) {
		if (newTabId == null || newTabId.isEmpty()) {
			newTabId = TAB_ALL;
		}
		boolean sameTab = newTabId.equals(this.sideTabId);

		if (this.context == Context.HISTORY) {
			this.sideTabId = newTabId;
			this.context = Context.ITEM_GRID;
			this.gridPage = 0;
			resetMethodAxis();
			return;
		}

		if (this.isRecipeContext()) {
			if (sameTab) {
				// Clicking active side tab returns directly to current grid page
				this.context = Context.ITEM_GRID;
				this.focusedIngredient = null;
				resetMethodAxis();
			} else {
				this.sideTabId = newTabId;
				this.context = Context.ITEM_GRID;
				this.focusedIngredient = null;
				this.gridPage = 0;
				resetMethodAxis();
			}
			return;
		}

		if (!sameTab) {
			this.sideTabId = newTabId;
			this.gridPage = 0;
			resetMethodAxis();
		}
	}

	public boolean onBackspace(boolean searchBarFocused) {
		if (searchBarFocused) {
			return false;
		}
		if (this.isRecipeContext()) {
			this.context = Context.ITEM_GRID;
			this.focusedIngredient = null;
			resetMethodAxis();
			return true;
		}
		return false;
	}

	public void selectMethodTab(int index, int totalMethods) {
		if (totalMethods <= 0) {
			return;
		}
		int clamped = Math.max(0, Math.min(totalMethods - 1, index));
		this.methodTabIndex = clamped;
		this.methodTabPage = clamped / TOP_TAB_WINDOW;
		this.workstationIndex = 0;
		this.workstationPage = 0;
		this.recipePage = 0;
		// Switching method axis resets category axis back to All
		this.sideTabId = TAB_ALL;
		this.sideTabPage = 0;
		if (this.context == Context.HISTORY) {
			this.context = this.focusedIngredient != null ? Context.RECIPE_VIEW : Context.ITEM_GRID;
		}
	}

	public void cycleMethodTab(int delta, int totalMethods) {
		if (totalMethods <= 1) {
			return;
		}
		int next = Math.floorMod(this.methodTabIndex + delta, totalMethods);
		this.selectMethodTab(next, totalMethods);
	}

	public void openRecipe(Object ingredient) {
		if (ingredient == null) {
			return;
		}
		this.focusedIngredient = ingredient;
		this.context = Context.RECIPE_VIEW;
		resetMethodAxis();
	}

	public void openUses(Object ingredient) {
		if (ingredient == null) {
			return;
		}
		this.focusedIngredient = ingredient;
		this.context = Context.USES_VIEW;
		resetMethodAxis();
	}

	public void activateHistoryTab() {
		if (this.context == Context.HISTORY) {
			this.context = Context.ITEM_GRID;
		} else {
			this.context = Context.HISTORY;
			this.gridPage = 0;
		}
	}

	public void setSearchQuery(String query) {
		String normalized = query == null ? "" : query;
		if (!normalized.equals(this.searchQuery)) {
			this.searchQuery = normalized;
			this.gridPage = 0;
			if (this.isRecipeContext()) {
				this.context = Context.ITEM_GRID;
				this.focusedIngredient = null;
				resetMethodAxis();
			}
		}
	}

	public void toggleBookmarksOnly() {
		this.bookmarksOnly = !this.bookmarksOnly;
		this.gridPage = 0;
		this.recipePage = 0;
	}

	public void toggleCraftablesOnly() {
		this.craftablesOnly = !this.craftablesOnly;
		this.gridPage = 0;
	}

	public void toggleSortCraftableFirst() {
		this.sortCraftableFirst = !this.sortCraftableFirst;
		this.recipePage = 0;
	}

	public void toggleSortBookmarkedFirst() {
		this.sortBookmarkedFirst = !this.sortBookmarkedFirst;
		this.recipePage = 0;
	}

	public void setQuickMenuOpen(boolean open) {
		this.quickMenuOpen = open;
	}

	public void toggleQuickMenu() {
		this.quickMenuOpen = !this.quickMenuOpen;
	}

	public void setSideTabPage(int page, int totalTabs) {
		setSideTabPage(page, totalTabs, SIDE_TAB_WINDOW);
	}

	public void setSideTabPage(int page, int totalTabs, int window) {
		int safeWindow = Math.max(1, window);
		int maxPage = Math.max(0, (Math.max(1, totalTabs) - 1) / safeWindow);
		this.sideTabPage = Math.max(0, Math.min(maxPage, page));
	}

	public void setMethodTabPage(int page, int totalMethods) {
		int maxPage = Math.max(0, (Math.max(1, totalMethods) - 1) / TOP_TAB_WINDOW);
		this.methodTabPage = Math.max(0, Math.min(maxPage, page));
	}

	public void selectWorkstation(int index, int totalWorkstations) {
		if (totalWorkstations <= 0) {
			this.workstationIndex = 0;
			this.workstationPage = 0;
			return;
		}
		this.workstationIndex = Math.max(0, Math.min(totalWorkstations - 1, index));
		this.workstationPage = this.workstationIndex / 3;
		this.recipePage = 0;
	}

	public void setWorkstationPage(int page, int totalWorkstations) {
		int maxPage = Math.max(0, (Math.max(1, totalWorkstations) - 1) / 3);
		this.workstationPage = Math.max(0, Math.min(maxPage, page));
	}

	public void setGridPage(int page, int totalPages) {
		int maxPage = Math.max(0, totalPages - 1);
		this.gridPage = Math.max(0, Math.min(maxPage, page));
	}

	public void setRecipePage(int page, int totalPages) {
		int maxPage = Math.max(0, totalPages - 1);
		this.recipePage = Math.max(0, Math.min(maxPage, page));
	}

	private void resetMethodAxis() {
		this.methodTabIndex = 0;
		this.methodTabPage = 0;
		this.workstationIndex = 0;
		this.workstationPage = 0;
		this.recipePage = 0;
	}
}
