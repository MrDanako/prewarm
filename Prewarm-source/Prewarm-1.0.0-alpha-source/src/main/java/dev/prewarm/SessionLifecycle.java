package dev.prewarm;

/**
 * Tracks resource-manager and level identity changes without depending on
 * Minecraft classes, making reload/world-change behavior deterministic.
 */
public final class SessionLifecycle {
	public enum Action {
		NONE,
		START,
		RESTART,
		CANCEL
	}

	private Object resourceManager;
	private Object level;
	private boolean observed;
	private boolean active;

	public Action update(Object newResourceManager, Object newLevel) {
		if (!observed) {
			observed = true;
			resourceManager = newResourceManager;
			level = newLevel;
			active = true;
			return Action.START;
		}

		if (newResourceManager != resourceManager) {
			resourceManager = newResourceManager;
			level = newLevel;
			boolean hadSession = active;
			active = true;
			return hadSession ? Action.RESTART : Action.START;
		}

		if (newLevel != level) {
			level = newLevel;
			if (newLevel == null) {
				boolean hadSession = active;
				active = false;
				return hadSession ? Action.CANCEL : Action.NONE;
			}
			boolean hadSession = active;
			active = true;
			return hadSession ? Action.RESTART : Action.START;
		}

		return Action.NONE;
	}

	public boolean isActive() {
		return active;
	}
}
