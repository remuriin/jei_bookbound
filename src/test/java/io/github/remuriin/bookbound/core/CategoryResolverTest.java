package io.github.remuriin.bookbound.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CategoryResolverTest {
	@Test
	void splitsFoodFromMiscRegardlessOfCraftingBookCategory() {
		// Bread / Cake / Cookies have MISC in CraftingBookCategory, but Food is split into its own tab
		assertEquals(
			PanelState.TAB_FOOD,
			CategoryResolver.classifyVanillaTab(true, "MISC", false, false, false)
		);
		assertEquals(
			PanelState.TAB_FOOD,
			CategoryResolver.classifyVanillaTab(true, null, false, false, false)
		);
	}

	@Test
	void mapsCraftingBookCategoriesAndCreativeFallbacks() {
		assertEquals(
			PanelState.TAB_EQUIPMENT,
			CategoryResolver.classifyVanillaTab(false, "EQUIPMENT", false, false, false)
		);
		assertEquals(
			PanelState.TAB_BUILDING,
			CategoryResolver.classifyVanillaTab(false, "BUILDING", false, false, false)
		);
		assertEquals(
			PanelState.TAB_REDSTONE,
			CategoryResolver.classifyVanillaTab(false, "REDSTONE", false, false, false)
		);
		// Uncrafted natural block falls back to Building Blocks
		assertEquals(
			PanelState.TAB_BUILDING,
			CategoryResolver.classifyVanillaTab(false, null, false, false, true)
		);
		// Non-food miscellaneous item lands in Misc
		assertEquals(
			PanelState.TAB_MISC,
			CategoryResolver.classifyVanillaTab(false, "MISC", false, false, false)
		);
	}

	@Test
	void mapsVanillaCreativeTabPaths() {
		assertEquals(PanelState.TAB_BUILDING, CategoryResolver.mapVanillaCreativeTabPath("building_blocks"));
		assertEquals(PanelState.TAB_BUILDING, CategoryResolver.mapVanillaCreativeTabPath("natural_blocks"));
		assertEquals(PanelState.TAB_EQUIPMENT, CategoryResolver.mapVanillaCreativeTabPath("combat"));
		assertEquals(PanelState.TAB_REDSTONE, CategoryResolver.mapVanillaCreativeTabPath("redstone_blocks"));
		assertEquals(PanelState.TAB_FOOD, CategoryResolver.mapVanillaCreativeTabPath("food_and_drinks"));
		assertEquals(PanelState.TAB_MISC, CategoryResolver.mapVanillaCreativeTabPath("ingredients"));
	}
}
