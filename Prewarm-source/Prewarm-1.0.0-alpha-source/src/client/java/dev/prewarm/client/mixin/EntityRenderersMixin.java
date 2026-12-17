package dev.prewarm.client.mixin;

import dev.prewarm.client.EntityWarmupRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EntityRenderers.class, remap = false)
public abstract class EntityRenderersMixin {
	@Inject(method = "register", at = @At("HEAD"))
	private static <T extends Entity> void prewarm$collectProvider(EntityType<? extends T> type, EntityRendererProvider<T> provider, CallbackInfo callbackInfo) {
		EntityWarmupRegistry.register(provider, findRegistrationSource());
	}

	private static Class<?> findRegistrationSource() {
		StackTraceElement[] stack = Thread.currentThread().getStackTrace();
		for (int index = 0; index < stack.length - 1; index++) {
			if (stack[index].getClassName().equals(EntityRenderers.class.getName())) {
				String sourceName = stack[index + 1].getClassName();
				try {
					return Class.forName(sourceName, false, EntityRenderers.class.getClassLoader());
				} catch (ClassNotFoundException exception) {
					return null;
				}
			}
		}
		return null;
	}
}
