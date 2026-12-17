package dev.prewarm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * A small bounded, generation-aware queue used by the background warmer.
 *
 * <p>The queue is deliberately independent of Minecraft so its cancellation,
 * pause and capacity behavior can be tested deterministically.</p>
 */
public final class WarmupQueue<T> {
	public record QueuedTask<T>(String key, long generation, T value) {
	}

	private final int capacity;
	private final Deque<QueuedTask<T>> tasks = new ArrayDeque<>();
	private final Set<String> keys = new HashSet<>();
	private long generation;
	private boolean paused;
	private boolean closed;

	public WarmupQueue(int capacity) {
		if (capacity <= 0) {
			throw new IllegalArgumentException("capacity must be positive");
		}
		this.capacity = capacity;
	}

	/** Offers a task for the current generation. Duplicate keys are ignored. */
	public synchronized boolean offer(String key, T value) {
		if (closed || !keys.add(key)) {
			return false;
		}
		if (tasks.size() >= capacity) {
			keys.remove(key);
			return false;
		}
		tasks.addLast(new QueuedTask<>(key, generation, value));
		notifyAll();
		return true;
	}

	/** Polls immediately, returning {@code null} when paused, closed or empty. */
	public synchronized QueuedTask<T> poll() {
		return pollCurrent();
	}

	/** Polls for at most {@code timeoutNanos}, waiting while paused or empty. */
	public synchronized QueuedTask<T> poll(long timeoutNanos) throws InterruptedException {
		long start = System.nanoTime();
		while (true) {
			QueuedTask<T> task = pollCurrent();
			if (task != null || timeoutNanos <= 0) {
				return task;
			}
			long elapsed = System.nanoTime() - start;
			long remaining = timeoutNanos - elapsed;
			if (remaining <= 0) {
				return null;
			}
			TimeUnit.NANOSECONDS.timedWait(this, remaining);
		}
	}

	private QueuedTask<T> pollCurrent() {
		if (paused || closed) {
			return null;
		}
		while (!tasks.isEmpty()) {
			QueuedTask<T> task = tasks.removeFirst();
			keys.remove(task.key());
			if (task.generation() == generation) {
				return task;
			}
		}
		return null;
	}

	/** Invalidates every pending task and starts a new generation. */
	public synchronized void advanceGeneration() {
		generation++;
		tasks.clear();
		keys.clear();
		notifyAll();
	}

	public synchronized void setPaused(boolean paused) {
		if (this.paused != paused) {
			this.paused = paused;
			notifyAll();
		}
	}

	public synchronized void close() {
		closed = true;
		tasks.clear();
		keys.clear();
		notifyAll();
	}

	public synchronized boolean isPaused() {
		return paused;
	}

	public synchronized boolean isClosed() {
		return closed;
	}

	public synchronized long generation() {
		return generation;
	}

	public synchronized int size() {
		int current = 0;
		for (QueuedTask<T> task : tasks) {
			if (task.generation() == generation) {
				current++;
			}
		}
		return current;
	}

	public synchronized boolean isEmpty() {
		return size() == 0;
	}

	/** Snapshot helper used by diagnostics and tests. */
	public synchronized ArrayList<QueuedTask<T>> snapshot() {
		ArrayList<QueuedTask<T>> copy = new ArrayList<>(tasks.size());
		for (QueuedTask<T> task : tasks) {
			if (task.generation() == generation) {
				copy.add(task);
			}
		}
		return copy;
	}
}
