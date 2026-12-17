package dev.prewarm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;

import org.junit.jupiter.api.Test;

class BoundedInputStreamReaderTest {
	@Test
	void readsWholeStreamWithoutTruncation() throws Exception {
		byte[] data = new byte[100_000];
		BoundedInputStreamReader.Result result = BoundedInputStreamReader.read(new ByteArrayInputStream(data), 200_000);
		assertEquals(100_000, result.bytesRead());
		assertFalse(result.truncated());
	}

	@Test
	void stopsAtConfiguredLimit() throws Exception {
		byte[] data = new byte[100_000];
		BoundedInputStreamReader.Result result = BoundedInputStreamReader.read(new ByteArrayInputStream(data), 65_536);
		assertEquals(65_536, result.bytesRead());
		assertTrue(result.truncated());
	}
}
