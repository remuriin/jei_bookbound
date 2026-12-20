package io.github.remuriin.bookbound.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class CraftabilityServiceTest {
	@Test
	void fingerprintChangesWhenItemOrCountChangesWithoutTimesChangedIncrement() {
		Object iron = new Object();
		Object stick = new Object();
		long base = 1469598103934665603L ^ 7;

		long oneIron = CraftabilityService.foldStack(base, 0, iron, 1);
		long twoIron = CraftabilityService.foldStack(base, 0, iron, 2);
		long oneStick = CraftabilityService.foldStack(base, 0, stick, 1);
		long differentSlot = CraftabilityService.foldStack(base, 1, iron, 1);

		assertNotEquals(oneIron, twoIron);
		assertNotEquals(oneIron, oneStick);
		assertNotEquals(oneIron, differentSlot);
		assertEquals(oneIron, CraftabilityService.foldStack(base, 0, iron, 1));
	}
}
