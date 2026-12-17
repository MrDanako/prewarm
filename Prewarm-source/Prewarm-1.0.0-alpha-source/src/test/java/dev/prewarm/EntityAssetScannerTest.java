package dev.prewarm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EntityAssetScannerTest {
	@Test
	void findsRendererClassesAndTextureConstantsWithoutInitializingThem() {
		System.setProperty("prewarm.scanner.initialized", "no");
		EntityAssetScanner scanner = new EntityAssetScanner(WarmupLimits.defaults());
		EntityAssetScanner.ScanResult result = scanner.scan(FakeProvider.class, getClass().getClassLoader());

		assertTrue(result.classes().contains(FakeRenderer.class.getName()));
		assertTrue(result.classes().contains(FakeAnimation.class.getName()));
		assertTrue(result.classes().contains(FakeModel.class.getName()));
		assertTrue(result.textures().stream().anyMatch(texture -> texture.path().equals("textures/entity/test/fake.png")));
		assertTrue(result.textures().stream().anyMatch(texture -> texture.path().equals("textures/entity/test/exact.png") && "testmod".equals(texture.namespaceOrNull())));
		assertEquals("no", System.getProperty("prewarm.scanner.initialized"));
	}

	@Test
	void followsMethodReferenceOwnerToRealRenderer() {
		EntityAssetScanner scanner = new EntityAssetScanner(WarmupLimits.defaults());
		EntityAssetScanner.ScanResult result = scanner.scan(FakeMethodReferenceProvider.class, getClass().getClassLoader());
		assertTrue(result.classes().contains(FakeRenderer.class.getName()));
		assertTrue(result.textures().stream().anyMatch(texture -> texture.path().equals("textures/entity/test/fake.png")));
	}

	@Test
	void scansRegistrationSourceInsteadOfRuntimeLambdaClass() {
		FakeFactory runtimeProvider = FakeRegistrationSource.create();
		assertTrue(runtimeProvider.getClass().isHidden());
		assertTrue(getClass().getClassLoader().getResource(runtimeProvider.getClass().getName().replace('.', '/') + ".class") == null);

		EntityAssetScanner scanner = new EntityAssetScanner(WarmupLimits.defaults());
		EntityAssetScanner.ScanResult result = scanner.scan(FakeRegistrationSource.class, getClass().getClassLoader());
		assertTrue(result.classes().contains(FakeRenderer.class.getName()));
		assertTrue(result.textures().stream().anyMatch(texture -> texture.path().equals("textures/entity/test/fake.png")));
		assertEquals(0, result.failures());
	}

	public static final class FakeRegistrationSource {
		public static FakeFactory create() {
			return FakeProviderOwner::create;
		}
	}

	public static final class FakeMethodReferenceProvider {
		public FakeFactory create() {
			return FakeProviderOwner::create;
		}
	}

	@FunctionalInterface
	public interface FakeFactory {
		FakeRenderer create();
	}

	public static final class FakeProviderOwner {
		public static FakeRenderer create() {
			return new FakeRenderer();
		}
	}

	public static final class FakeProvider {
		public FakeRenderer create() {
			return new FakeRenderer();
		}
	}

	public static final class FakeRenderer {
		static {
			System.setProperty("prewarm.scanner.initialized", "yes");
		}

		public static final String TEXTURE = "textures/entity/test/fake.png";
		public static final String EXACT_TEXTURE = "testmod:textures/entity/test/exact.png";
		public FakeAnimation animation = new FakeAnimation();
		public FakeModel model = new FakeModel();
	}

	public static final class FakeAnimation {
	}

	public static final class FakeModel {
	}
}
