package dev.prewarm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ClassWarmupTest {
	private static final String PROPERTY = "prewarm.test.initialized";

	@Test
	void warmingLoadsMetadataWithoutRunningStaticInitializer() throws Exception {
		System.clearProperty(PROPERTY);
		ClassLoader loader = getClass().getClassLoader();
		String className = InitializationProbe.class.getName();
		ClassWarmup.warm(className, loader);
		assertNull(System.getProperty(PROPERTY));
		Class.forName(className, true, loader);
		assertEquals("yes", System.getProperty(PROPERTY));
		System.clearProperty(PROPERTY);
	}

	public static final class InitializationProbe {
		static {
			System.setProperty(PROPERTY, "yes");
		}
	}
}
