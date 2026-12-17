package dev.prewarm;

import java.io.IOException;
import java.io.InputStream;

/** Reads an asset into the OS cache without retaining its contents. */
public final class BoundedInputStreamReader {
	public record Result(long bytesRead, boolean truncated) {
	}

	private BoundedInputStreamReader() {
	}

	public static Result read(InputStream input, long maxBytes) throws IOException {
		if (maxBytes <= 0) {
			throw new IllegalArgumentException("maxBytes must be positive");
		}
		byte[] buffer = new byte[64 * 1024];
		long total = 0;
		while (true) {
			int read = input.read(buffer);
			if (read < 0) {
				return new Result(total, false);
			}
			if (read == 0) {
				continue;
			}
			if (total + read > maxBytes) {
				int allowed = (int) Math.max(0, maxBytes - total);
				if (allowed > 0) {
					total += allowed;
				}
				return new Result(total, true);
			}
			total += read;
		}
	}
}
