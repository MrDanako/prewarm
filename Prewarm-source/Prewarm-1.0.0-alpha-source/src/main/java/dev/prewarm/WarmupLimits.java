package dev.prewarm;

/** Immutable limits that keep one renderer from monopolizing the warmer. */
public record WarmupLimits(
		int maxScanClasses,
		int maxClassesPerRenderer,
		int maxTexturesPerRenderer,
		long maxBytesPerTexture,
		long maxTotalBytesPerRenderer,
		int maxClassFileBytes
) {
	public static WarmupLimits defaults() {
		return new WarmupLimits(
				128,
				96,
				24,
				8L * 1024L * 1024L,
				32L * 1024L * 1024L,
				2 * 1024 * 1024
		);
	}

	public WarmupLimits {
		if (maxScanClasses <= 0 || maxClassesPerRenderer <= 0 || maxTexturesPerRenderer <= 0
				|| maxBytesPerTexture <= 0 || maxTotalBytesPerRenderer <= 0 || maxClassFileBytes <= 0) {
			throw new IllegalArgumentException("all warmup limits must be positive");
		}
	}
}
