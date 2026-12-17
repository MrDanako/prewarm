package dev.prewarm;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Prewarm {
	public static final String MOD_ID = "prewarm";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private Prewarm() {
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
