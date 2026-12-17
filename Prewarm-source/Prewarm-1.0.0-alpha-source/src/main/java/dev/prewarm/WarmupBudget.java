package dev.prewarm;

/** Mutable per-renderer budget. Instances are confined to one worker task. */
public final class WarmupBudget {
	private final WarmupLimits limits;
	private int classes;
	private int textures;
	private long bytes;

	public WarmupBudget(WarmupLimits limits) {
		this.limits = limits;
	}

	public boolean tryClass() {
		if (classes >= limits.maxClassesPerRenderer()) {
			return false;
		}
		classes++;
		return true;
	}

	public boolean tryTexture() {
		if (textures >= limits.maxTexturesPerRenderer()) {
			return false;
		}
		textures++;
		return true;
	}

	public boolean tryBytes(long count) {
		if (count < 0 || count > limits.maxBytesPerTexture() || bytes > limits.maxTotalBytesPerRenderer() - count) {
			return false;
		}
		bytes += count;
		return true;
	}

	public int classesUsed() {
		return classes;
	}

	public int texturesUsed() {
		return textures;
	}

	public long bytesUsed() {
		return bytes;
	}
}
