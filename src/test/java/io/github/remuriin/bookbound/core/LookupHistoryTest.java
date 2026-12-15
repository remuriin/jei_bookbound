package io.github.remuriin.bookbound.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LookupHistoryTest {
	@Test
	void ordersMostRecentlyUsedWithoutDuplicatesAndRespectsCap() {
		LookupHistory<String> history = new LookupHistory<>(3);
		history.record("minecraft:oak_planks", "Planks");
		history.record("minecraft:stick", "Stick");
		history.record("minecraft:torch", "Torch");
		assertEquals(List.of("Torch", "Stick", "Planks"), history.entries());

		// Re-viewing moves existing entry to front instead of duplicating
		history.record("minecraft:oak_planks", "Planks");
		assertEquals(List.of("Planks", "Torch", "Stick"), history.entries());

		// Exceeding cap drops oldest entry
		history.record("minecraft:iron_pickaxe", "Pickaxe");
		assertEquals(List.of("Pickaxe", "Planks", "Torch"), history.entries());
	}
}
