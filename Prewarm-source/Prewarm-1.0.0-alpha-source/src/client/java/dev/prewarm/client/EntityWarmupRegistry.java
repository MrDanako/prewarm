package dev.prewarm.client;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** Collects renderer providers while vanilla and mods register them. */
public final class EntityWarmupRegistry {
	public record Registration(EntityRendererProvider<?> provider, Class<?> sourceClass) {
	}

	private static final Map<String, Registration> PROVIDERS = new ConcurrentHashMap<>();

	private EntityWarmupRegistry() {
	}

	public static void register(EntityRendererProvider<?> provider, Class<?> sourceClass) {
		if (provider != null) {
			Class<?> source = sourceClass == null ? provider.getClass() : sourceClass;
			PROVIDERS.putIfAbsent(provider.getClass().getName(), new Registration(provider, source));
		}
	}

	public static List<Registration> registrations() {
		return List.copyOf(PROVIDERS.values());
	}

	public static List<EntityRendererProvider<?>> snapshot() {
		return registrations().stream().map(Registration::provider).toList();
	}

	public static int size() {
		return PROVIDERS.size();
	}

	public static void clearForTests() {
		if (!FabricLoader.getInstance().isDevelopmentEnvironment()) {
			throw new IllegalStateException("test-only registry reset");
		}
		PROVIDERS.clear();
	}
}
