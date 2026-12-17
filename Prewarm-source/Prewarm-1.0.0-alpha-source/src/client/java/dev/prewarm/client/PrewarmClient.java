package dev.prewarm.client;

import dev.prewarm.Prewarm;
import net.fabricmc.api.ClientModInitializer;

public final class PrewarmClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		PrewarmController.getInstance().initialize();
		Prewarm.LOGGER.info("Prewarm initialized: bounded background entity class/texture warming is enabled.");
	}
}
