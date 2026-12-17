package dev.prewarm.client;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import net.minecraft.resources.Identifier;

/** Records real entity texture requests for later/background warming. */
public final class EntityTextureObserver {
	private static final Set<Identifier> OBSERVED = ConcurrentHashMap.newKeySet();
	private static volatile Consumer<Identifier> listener;

	private EntityTextureObserver() {
	}

	public static void setListener(Consumer<Identifier> newListener) {
		listener = newListener;
	}

	public static void record(Identifier identifier) {
		if (identifier == null || !identifier.getPath().startsWith("textures/entity/")) {
			return;
		}
		if (OBSERVED.add(identifier)) {
			Consumer<Identifier> current = listener;
			if (current != null) {
				current.accept(identifier);
			}
		}
	}

	public static List<Identifier> snapshot() {
		return List.copyOf(OBSERVED);
	}

	public static void clearForTests() {
		OBSERVED.clear();
	}
}
