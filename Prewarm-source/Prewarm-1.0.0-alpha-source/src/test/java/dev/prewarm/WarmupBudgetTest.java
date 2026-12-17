package dev.prewarm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WarmupBudgetTest {
	private WarmupLimits limits() {
		return new WarmupLimits(16, 2, 2, 100, 150, 1024);
	}

	@Test
	void classAndTextureCountsAreCapped() {
		WarmupBudget budget = new WarmupBudget(limits());
		assertTrue(budget.tryClass());
		assertTrue(budget.tryClass());
		assertFalse(budget.tryClass());
		assertTrue(budget.tryTexture());
		assertTrue(budget.tryTexture());
		assertFalse(budget.tryTexture());
	}

	@Test
	void perTextureAndTotalByteLimitsAreEnforced() {
		WarmupBudget budget = new WarmupBudget(limits());
		assertTrue(budget.tryBytes(100));
		assertFalse(budget.tryBytes(101));
		assertTrue(budget.tryBytes(50));
		assertFalse(budget.tryBytes(1));
		assertEquals(150, budget.bytesUsed());
	}
}
