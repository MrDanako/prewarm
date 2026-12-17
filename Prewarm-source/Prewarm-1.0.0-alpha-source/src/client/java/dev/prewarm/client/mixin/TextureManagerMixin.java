package dev.prewarm.client.mixin;

import dev.prewarm.client.EntityTextureObserver;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TextureManager.class, remap = false)
public abstract class TextureManagerMixin {
	@Inject(method = "getTexture", at = @At("RETURN"))
	private void prewarm$observeEntityTexture(Identifier identifier, CallbackInfoReturnable<AbstractTexture> callbackInfo) {
		EntityTextureObserver.record(identifier);
	}
}
