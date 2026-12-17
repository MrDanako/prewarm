package dev.prewarm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WarmupQueueTest {
	@Test
	void capacityAndDuplicateKeysAreBounded() {
		WarmupQueue<String> queue = new WarmupQueue<>(2);
		assertTrue(queue.offer("a", "first"));
		assertFalse(queue.offer("a", "duplicate"));
		assertTrue(queue.offer("b", "second"));
		assertFalse(queue.offer("c", "overflow"));
		assertEquals(2, queue.size());
		assertEquals("a", queue.poll().key());
		assertTrue(queue.offer("c", "third"));
		assertEquals(2, queue.size());
	}

	@Test
	void pauseStopsPollingAndResumeReleasesTasks() {
		WarmupQueue<String> queue = new WarmupQueue<>(4);
		assertTrue(queue.offer("a", "value"));
		queue.setPaused(true);
		assertNull(queue.poll());
		assertTrue(queue.isPaused());
		queue.setPaused(false);
		assertEquals("value", queue.poll().value());
	}

	@Test
	void advancingGenerationCancelsPendingWork() {
		WarmupQueue<String> queue = new WarmupQueue<>(4);
		assertTrue(queue.offer("old", "stale"));
		long oldGeneration = queue.generation();
		queue.advanceGeneration();
		assertEquals(oldGeneration + 1, queue.generation());
		assertTrue(queue.isEmpty());
		assertNull(queue.poll());
		assertTrue(queue.offer("new", "fresh"));
		assertEquals("fresh", queue.poll().value());
	}

	@Test
	void closeRejectsNewWorkAndClearsQueue() {
		WarmupQueue<String> queue = new WarmupQueue<>(2);
		assertTrue(queue.offer("a", "value"));
		queue.close();
		assertTrue(queue.isClosed());
		assertTrue(queue.isEmpty());
		assertFalse(queue.offer("b", "later"));
		assertNull(queue.poll());
	}
}
