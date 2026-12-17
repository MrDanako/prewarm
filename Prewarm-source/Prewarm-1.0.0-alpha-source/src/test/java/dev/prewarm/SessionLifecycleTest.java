package dev.prewarm;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.prewarm.SessionLifecycle.Action;
import org.junit.jupiter.api.Test;

class SessionLifecycleTest {
	@Test
	void initialStartAndUnchangedState() {
		SessionLifecycle lifecycle = new SessionLifecycle();
		Object resources = new Object();
		assertEquals(Action.START, lifecycle.update(resources, null));
		assertEquals(Action.NONE, lifecycle.update(resources, null));
	}

	@Test
	void resourceReloadRestartsSession() {
		SessionLifecycle lifecycle = new SessionLifecycle();
		Object firstResources = new Object();
		Object secondResources = new Object();
		assertEquals(Action.START, lifecycle.update(firstResources, null));
		assertEquals(Action.RESTART, lifecycle.update(secondResources, null));
	}

	@Test
	void worldChangeRestartsAndDisconnectCancels() {
		SessionLifecycle lifecycle = new SessionLifecycle();
		Object resources = new Object();
		Object firstWorld = new Object();
		Object secondWorld = new Object();
		assertEquals(Action.START, lifecycle.update(resources, firstWorld));
		assertEquals(Action.RESTART, lifecycle.update(resources, secondWorld));
		assertEquals(Action.CANCEL, lifecycle.update(resources, null));
		assertEquals(Action.NONE, lifecycle.update(resources, null));
		assertEquals(Action.START, lifecycle.update(resources, firstWorld));
	}
}
