package io.github.remuriin.bookbound.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PanelStateTest {
	@Test
	void activeSideTabClickAndBackspaceReturnFromRecipeToGrid() {
		PanelState state = new PanelState();
		state.selectSideTab(PanelState.TAB_EQUIPMENT);
		state.setGridPage(2, 5);

		state.openRecipe("iron_pickaxe");
		assertEquals(PanelState.Context.RECIPE_VIEW, state.context());

		// Clicking the active side tab again returns to grid on the same page
		state.selectSideTab(PanelState.TAB_EQUIPMENT);
		assertEquals(PanelState.Context.ITEM_GRID, state.context());
		assertEquals(PanelState.TAB_EQUIPMENT, state.sideTabId());
		assertEquals(2, state.gridPage());

		// Backspace returns from Uses view when search bar is not focused
		state.openUses("iron_ingot");
		assertEquals(PanelState.Context.USES_VIEW, state.context());
		assertFalse(state.onBackspace(true));
		assertEquals(PanelState.Context.USES_VIEW, state.context());

		assertTrue(state.onBackspace(false));
		assertEquals(PanelState.Context.ITEM_GRID, state.context());
	}

	@Test
	void switchingAxesResetsOppositeAxisAndPreservesFilterToggles() {
		PanelState state = new PanelState();
		state.toggleBookmarksOnly();
		state.toggleCraftablesOnly();

		state.selectSideTab(PanelState.TAB_FOOD);
		state.openRecipe("bread");
		state.selectMethodTab(2, 4);

		// Selecting a method tab resets side tab to All, while keeping toggles on
		assertEquals(PanelState.TAB_ALL, state.sideTabId());
		assertEquals(2, state.methodTabIndex());
		assertTrue(state.bookmarksOnly());
		assertTrue(state.craftablesOnly());

		// Selecting a side tab resets method tab back to 0, while keeping toggles on
		state.selectSideTab(PanelState.TAB_REDSTONE);
		assertEquals(PanelState.Context.ITEM_GRID, state.context());
		assertEquals(0, state.methodTabIndex());
		assertTrue(state.bookmarksOnly());
		assertTrue(state.craftablesOnly());
	}

	@Test
	void historyRemovesSearchBarAndLeavesImmediatelyOnTabClick() {
		PanelState state = new PanelState();
		assertTrue(state.hasSearchBar());

		state.activateHistoryTab();
		assertEquals(PanelState.Context.HISTORY, state.context());
		assertFalse(state.hasSearchBar());

		state.selectSideTab(PanelState.TAB_BUILDING);
		assertEquals(PanelState.Context.ITEM_GRID, state.context());
		assertEquals(PanelState.TAB_BUILDING, state.sideTabId());
		assertTrue(state.hasSearchBar());
	}

	@Test
	void changingSearchQueryExitsRecipeContextToItemGrid() {
		PanelState state = new PanelState();
		state.setSearchQuery("iron");
		state.openRecipe("iron_ingot");
		assertEquals(PanelState.Context.RECIPE_VIEW, state.context());

		state.setSearchQuery("iron");
		assertEquals(PanelState.Context.RECIPE_VIEW, state.context());

		state.setSearchQuery("shears");
		assertEquals(PanelState.Context.ITEM_GRID, state.context());
		assertEquals("shears", state.searchQuery());

		state.openUses("iron_ingot");
		assertEquals(PanelState.Context.USES_VIEW, state.context());
		state.setSearchQuery("flint");
		assertEquals(PanelState.Context.ITEM_GRID, state.context());
		assertEquals("flint", state.searchQuery());
	}
}
