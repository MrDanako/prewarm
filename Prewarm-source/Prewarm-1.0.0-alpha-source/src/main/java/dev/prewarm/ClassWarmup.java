package dev.prewarm;

import java.util.Locale;

/** Loads class metadata without executing static initializers. */
public final class ClassWarmup {
	private ClassWarmup() {
	}

	public static Class<?> warm(String binaryName, ClassLoader loader) throws ClassNotFoundException {
		if (binaryName == null || binaryName.isBlank()) {
			throw new ClassNotFoundException("blank class name");
		}
		return Class.forName(binaryName, false, loader);
	}

	public static boolean isPlatformClass(String binaryName) {
		String name = binaryName.toLowerCase(Locale.ROOT);
		return name.startsWith("java.")
				|| name.startsWith("javax.")
				|| name.startsWith("sun.")
				|| name.startsWith("jdk.")
				|| name.startsWith("org.")
				|| name.startsWith("com.google.")
				|| name.startsWith("com.mojang.")
				|| name.startsWith("net.fabricmc.");
	}
}
