package io.github.remuriin.bookbound;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookboundSmokeTest {
	@Test
	void togglePanelFlipsVisibilityState() {
		Bookbound bookbound = Bookbound.get();
		bookbound.setPanelOpen(false);
		assertFalse(bookbound.isPanelOpen());

		bookbound.togglePanel();
		assertTrue(bookbound.isPanelOpen());
	}

	@Test
	void modIdMatchesAssetsNamespace() {
		assertEquals("jei_bookbound", Bookbound.MOD_ID);
	}
}
