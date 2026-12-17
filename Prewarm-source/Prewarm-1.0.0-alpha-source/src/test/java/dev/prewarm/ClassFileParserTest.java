package dev.prewarm;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.Test;

class ClassFileParserTest {
	@Test
	void rejectsInvalidMagic() {
		assertThrows(IOException.class, () -> ClassFileParser.parse(new byte[] { 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 }));
	}

	@Test
 void exposesMetadataFromARealClassFile() throws Exception {
		String resource = EntityAssetScannerTest.FakeRenderer.class.getName().replace('.', '/') + ".class";
		try (var input = getClass().getClassLoader().getResourceAsStream(resource)) {
			ClassFileParser.Result result = ClassFileParser.parse(input.readAllBytes());
			assertTrue(result.referencedClasses().contains(EntityAssetScannerTest.FakeAnimation.class.getName().replace('.', '/')));
			assertTrue(result.stringValues().contains("textures/entity/test/fake.png"));
		}
	}
}
