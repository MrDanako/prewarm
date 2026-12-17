package dev.prewarm.benchmark;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.concurrent.locks.LockSupport;

import dev.prewarm.WarmupQueue;

/**
 * Synthetic mechanism benchmark. This is not a Minecraft FPS benchmark: it
 * measures the queue/background-read design against simulated delayed I/O.
 */
public final class SyntheticBenchmark {
	private SyntheticBenchmark() {
	}

	public static void main(String[] args) throws Exception {
		int resources = args.length > 0 ? Integer.parseInt(args[0]) : 512;
		int bytesPerResource = args.length > 1 ? Integer.parseInt(args[1]) : 16 * 1024;
		long delayNanos = args.length > 2 ? Long.parseLong(args[2]) : 250_000L;
		int runs = args.length > 3 ? Integer.parseInt(args[3]) : 5;
		if (resources <= 0 || bytesPerResource <= 0 || delayNanos < 0 || runs <= 0) {
			throw new IllegalArgumentException("resources/bytes/runs must be positive and delay must be non-negative");
		}

		long[] coldFirstReadNanos = new long[runs];
		long[] coldTotalNanos = new long[runs];
		for (int run = 0; run < runs; run++) {
			long runStart = System.nanoTime();
			for (int index = 0; index < resources; index++) {
				long start = System.nanoTime();
				readWithDelay(index, bytesPerResource, delayNanos);
				coldFirstReadNanos[run] += System.nanoTime() - start;
			}
			coldTotalNanos[run] = System.nanoTime() - runStart;
		}

		long prewarmStart = System.nanoTime();
		AtomicReferenceArray<byte[]> warmed = new AtomicReferenceArray<>(resources);
		AtomicInteger remaining = new AtomicInteger(resources);
		WarmupQueue<Runnable> queue = new WarmupQueue<>(resources + 1);
		for (int index = 0; index < resources; index++) {
			int resourceIndex = index;
			queue.offer("asset:" + index, () -> {
				warmed.set(resourceIndex, readWithDelay(resourceIndex, bytesPerResource, delayNanos));
				remaining.decrementAndGet();
			});
		}
		Thread worker = Thread.ofPlatform()
				.daemon(true)
				.name("Prewarm Benchmark Worker")
				.priority(Thread.MIN_PRIORITY + 1)
				.start(() -> {
					while (!queue.isClosed()) {
						try {
							WarmupQueue.QueuedTask<Runnable> task = queue.poll(10_000_000L);
							if (task != null) {
								task.value().run();
							}
						} catch (InterruptedException interrupted) {
							return;
						}
					}
				});
		while (remaining.get() > 0) {
			Thread.onSpinWait();
		}
		queue.close();
		worker.join(5_000);
		long prewarmTotalNanos = System.nanoTime() - prewarmStart;

		long hotFirstReadNanos = 0;
		for (int index = 0; index < resources; index++) {
			long start = System.nanoTime();
			if (warmed.get(index) == null) {
				throw new IllegalStateException("missing warmed resource " + index);
			}
			hotFirstReadNanos += System.nanoTime() - start;
		}

		double coldMedianMicrosPerResource = medianMicros(coldFirstReadNanos) / resources;
		double hotMedianMicrosPerResource = medianMicros(new long[] { hotFirstReadNanos }) / resources;
		System.out.printf("""
				{
				  "kind": "synthetic-delayed-io",
				  "resources": %d,
				  "bytes_per_resource": %d,
				  "simulated_delay_us": %.1f,
				  "runs": %d,
				  "cold_sequential_total_median_ms": %.3f,
				  "prewarm_total_ms": %.3f,
				  "cold_first_access_median_us_per_resource": %.3f,
				  "prewarmed_first_access_median_us_per_resource": %.3f,
				  "mechanism_speedup": %.2f
				}
				""", resources, bytesPerResource, delayNanos / 1000.0, runs,
				medianMicros(coldTotalNanos) / 1000.0, prewarmTotalNanos / 1_000_000.0,
				coldMedianMicrosPerResource, hotMedianMicrosPerResource,
				coldMedianMicrosPerResource / Math.max(0.001, hotMedianMicrosPerResource));
	}

	private static byte[] readWithDelay(int resourceIndex, int size, long delayNanos) {
		if (delayNanos > 0) {
			LockSupport.parkNanos(delayNanos);
		}
		byte[] bytes = new byte[size];
		for (int index = 0; index < size; index++) {
			bytes[index] = (byte) (resourceIndex + index);
		}
		return bytes;
	}

	private static double medianMicros(long[] values) {
		if (values.length == 0) {
			return 0;
		}
		long[] sorted = values.clone();
		Arrays.sort(sorted);
		double nanos = sorted[sorted.length / 2];
		return nanos / 1000.0;
	}
}
