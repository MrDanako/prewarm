package dev.prewarm;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Inspects renderer-provider class metadata without instantiating renderers or
 * running mod initializers. It finds renderer classes referenced by provider
 * lambdas and texture path constants referenced by those renderers.
 */
public final class EntityAssetScanner {
	private static final int MAX_SCAN_DEPTH = 3;

	public record TextureCandidate(String namespaceOrNull, String path, String sourceClass) {
	}

	public record ScanResult(
			List<String> classes,
			List<TextureCandidate> textures,
			int scannedClasses,
			int failures
	) {
	}

	private record ScanJob(String internalName, int depth, boolean provider) {
	}

	private final WarmupLimits limits;

	public EntityAssetScanner(WarmupLimits limits) {
		this.limits = limits;
	}

	public ScanResult scan(Class<?> providerClass, ClassLoader loader) {
		return scan(providerClass, loader, new HashSet<>());
	}

	public ScanResult scan(Class<?> providerClass, ClassLoader loader, Set<String> alreadyScanned) {
		Set<String> classes = new LinkedHashSet<>();
		LinkedHashSet<TextureCandidate> textures = new LinkedHashSet<>();
		Set<String> textureKeys = new HashSet<>();
		Set<String> scanned = new HashSet<>();
		Deque<ScanJob> pending = new ArrayDeque<>();
		pending.add(new ScanJob(providerClass.getName().replace('.', '/'), 0, true));
		String loaderKey = Integer.toHexString(System.identityHashCode(loader));
		int failures = 0;

		while (!pending.isEmpty() && scanned.size() < limits.maxScanClasses()) {
			ScanJob job = pending.removeFirst();
			if (job.depth() > MAX_SCAN_DEPTH || scanned.contains(job.internalName())) {
				continue;
			}
			if (!alreadyScanned.add(loaderKey + ":" + job.internalName())) {
				continue;
			}
			scanned.add(job.internalName());

			byte[] bytes = readClassBytes(loader, job.internalName(), limits.maxClassFileBytes());
			if (bytes == null) {
				failures++;
				continue;
			}

			ClassFileParser.Result references;
			try {
				references = ClassFileParser.parse(bytes);
			} catch (IOException | RuntimeException malformed) {
				failures++;
				continue;
			}

			String binaryName = job.internalName().replace('/', '.');
			classes.add(binaryName);

			for (String textureValue : references.stringValues()) {
				TextureCandidate candidate = parseTexture(textureValue, binaryName);
				if (candidate != null && textureKeys.add(candidate.namespaceOrNull() + ":" + candidate.path())) {
					textures.add(candidate);
				}
			}

			if (job.provider()) {
				for (String referenced : references.referencedClasses()) {
					if (isRendererName(referenced)) {
						pending.addLast(new ScanJob(referenced, job.depth() + 1, false));
					} else {
						String binaryReferenced = referenced.replace('/', '.');
						if (!ClassWarmup.isPlatformClass(binaryReferenced) && !binaryReferenced.equals("java.lang.Object")) {
							// Method-reference providers point at a synthetic implementation method
							// in their owning class. Scan that owner to find the real renderer.
							pending.addLast(new ScanJob(referenced, job.depth() + 1, false));
						}
					}
				}
			} else {
				for (String referenced : references.referencedClasses()) {
					if (isRendererName(referenced)) {
						pending.addLast(new ScanJob(referenced, job.depth() + 1, false));
					}
					String binaryReferenced = referenced.replace('/', '.');
					if (!ClassWarmup.isPlatformClass(binaryReferenced) && !binaryReferenced.equals("java.lang.Object")) {
						classes.add(binaryReferenced);
					}
				}
				if (references.superName() != null && !references.superName().equals("java/lang/Object")) {
					pending.addLast(new ScanJob(references.superName(), job.depth() + 1, false));
				}
			}
		}

		return new ScanResult(
				List.copyOf(classes),
				List.copyOf(textures),
				scanned.size(),
				failures
		);
	}

	private static byte[] readClassBytes(ClassLoader loader, String internalName, int maxBytes) {
		String resource = internalName + ".class";
		InputStream input = loader == null ? ClassLoader.getSystemResourceAsStream(resource) : loader.getResourceAsStream(resource);
		if (input == null) {
			return null;
		}
		try (input) {
			byte[] bytes = input.readNBytes(maxBytes + 1);
			return bytes.length <= maxBytes ? bytes : null;
		} catch (IOException exception) {
			return null;
		}
	}

	private static boolean isRendererName(String internalName) {
		String simpleName = internalName.substring(internalName.lastIndexOf('/') + 1);
		return simpleName.contains("Renderer")
				&& !simpleName.equals("EntityRenderer")
				&& !simpleName.equals("EntityRendererProvider")
				&& !simpleName.equals("EntityRenderers");
	}

	private static TextureCandidate parseTexture(String value, String sourceClass) {
		if (value == null || value.length() > 256) {
			return null;
		}
		int colon = value.indexOf(':');
		if (colon > 0) {
			String namespace = value.substring(0, colon);
			String path = value.substring(colon + 1);
			return validPath(path) ? new TextureCandidate(namespace, path, sourceClass) : null;
		}
		return validPath(value) ? new TextureCandidate(null, value, sourceClass) : null;
	}

	private static boolean validPath(String path) {
		return path != null
				&& path.startsWith("textures/")
				&& path.endsWith(".png")
				&& path.length() <= 256
				&& !path.contains("..")
				&& !path.contains("\\");
	}
}
