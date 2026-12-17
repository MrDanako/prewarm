package dev.prewarm.client;

import java.io.IOException;
import java.io.InputStream;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import com.mojang.brigadier.CommandDispatcher;
import dev.prewarm.BoundedInputStreamReader;
import dev.prewarm.ClassWarmup;
import dev.prewarm.EntityAssetScanner;
import dev.prewarm.Prewarm;
import dev.prewarm.SessionLifecycle;
import dev.prewarm.WarmupBudget;
import dev.prewarm.WarmupLimits;
import dev.prewarm.WarmupQueue;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/** Client-side coordinator for bounded, generation-safe warmup sessions. */
public final class PrewarmController {
	private static final WarmupLimits LIMITS = WarmupLimits.defaults();
	private static final int QUEUE_CAPACITY = 512;

	private static final PrewarmController INSTANCE = new PrewarmController();

	private final SessionLifecycle lifecycle = new SessionLifecycle();
	private final EntityAssetScanner scanner = new EntityAssetScanner(LIMITS);
	private WarmupSession session;
	private boolean manuallyPaused;
	private boolean waitingForWorld;

	private PrewarmController() {
	}

	public static PrewarmController getInstance() {
		return INSTANCE;
	}

	public void initialize() {
		EntityTextureObserver.setListener(this::onTextureSeen);
		ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			waitingForWorld = true;
			stopSession("disconnect");
		});
		ClientCommandRegistrationCallback.EVENT.register(this::registerCommands);
	}

	private void onTick(Minecraft client) {
		if (waitingForWorld) {
			if (client.level == null) {
				if (session != null) {
					session.setPaused(true);
				}
				return;
			}
			waitingForWorld = false;
		}

		SessionLifecycle.Action action = lifecycle.update(client.getResourceManager(), client.level);
		if (action == SessionLifecycle.Action.START || action == SessionLifecycle.Action.RESTART) {
			start(client, action.name().toLowerCase(Locale.ROOT));
		} else if (action == SessionLifecycle.Action.CANCEL) {
			waitingForWorld = true;
			stopSession("level unloaded");
		}

		if (session == null && lifecycle.isActive() && !EntityWarmupRegistry.snapshot().isEmpty()) {
			start(client, "retry");
		}
		if (session != null) {
			session.setPaused(manuallyPaused || client.isPaused());
		}
	}

	private void onTextureSeen(Identifier identifier) {
		WarmupSession current = session;
		if (current != null) {
			current.offerTexture(identifier);
		}
	}

	private void start(Minecraft client, String reason) {
		stopSession("restart");
		List<EntityWarmupRegistry.Registration> registrations = EntityWarmupRegistry.registrations();
		if (registrations.isEmpty()) {
			Prewarm.LOGGER.debug("No entity renderer providers captured yet; warmup will retry on a later tick.");
			return;
		}
		session = new WarmupSession(client.getResourceManager(), registrations, EntityTextureObserver.snapshot());
		session.start();
		Prewarm.LOGGER.info("Starting {} warmup: {} renderer providers, {} known entity textures.", reason, registrations.size(), EntityTextureObserver.snapshot().size());
	}

	private void stopSession(String reason) {
		WarmupSession current = session;
		session = null;
		if (current != null) {
			current.cancel(reason);
		}
	}

	private void restart(Minecraft client) {
		waitingForWorld = false;
		start(client, "manual");
	}

	private void registerCommands(CommandDispatcher<FabricClientCommandSource> dispatcher, CommandBuildContext buildContext) {
		dispatcher.register(ClientCommands.literal("prewarm")
				.then(ClientCommands.literal("status").executes(context -> {
					context.getSource().sendFeedback(Component.literal(status()));
					return 1;
				}))
				.then(ClientCommands.literal("restart").executes(context -> {
					restart(context.getSource().getClient());
					context.getSource().sendFeedback(Component.literal("Prewarm session restarted."));
					return 1;
				}))
				.then(ClientCommands.literal("pause").executes(context -> {
					manuallyPaused = true;
					if (session != null) {
						session.setPaused(true);
					}
					context.getSource().sendFeedback(Component.literal("Prewarm paused."));
					return 1;
				}))
				.then(ClientCommands.literal("resume").executes(context -> {
					manuallyPaused = false;
					if (session != null) {
						session.setPaused(context.getSource().getClient().isPaused());
					}
					context.getSource().sendFeedback(Component.literal("Prewarm resumed."));
					return 1;
				})));
	}

	public String status() {
		WarmupSession current = session;
		if (current == null) {
			return "Prewarm: idle | captured providers=" + EntityWarmupRegistry.size();
		}
		return current.status();
	}

	private final class WarmupSession {
		private final ResourceManager resourceManager;
		private final List<EntityWarmupRegistry.Registration> registrations;
		private final List<String> namespaces;
		private final WarmupQueue<Runnable> queue = new WarmupQueue<>(QUEUE_CAPACITY);
		private final Set<String> handledTextures = ConcurrentHashMap.newKeySet();
		private final Set<String> scannedClassFiles = new HashSet<>();
		private final AtomicBoolean cancelled = new AtomicBoolean();
		private final AtomicBoolean finished = new AtomicBoolean();
		private final Object completionLock = new Object();
		private final AtomicInteger classesWarmed = new AtomicInteger();
		private final AtomicInteger classFailures = new AtomicInteger();
		private final AtomicInteger texturesWarmed = new AtomicInteger();
		private final AtomicInteger textureFailures = new AtomicInteger();
		private final AtomicInteger unresolvedTextures = new AtomicInteger();
		private final AtomicInteger truncatedTextures = new AtomicInteger();
		private final AtomicInteger scannedClasses = new AtomicInteger();
		private final AtomicInteger scanFailures = new AtomicInteger();
		private final AtomicLong bytesRead = new AtomicLong();
		private final long startedNanos = System.nanoTime();
		private volatile boolean paused;
		private volatile Thread worker;
		private volatile long finishedNanos;

		private WarmupSession(ResourceManager resourceManager, List<EntityWarmupRegistry.Registration> registrations, List<Identifier> observedTextures) {
			this.resourceManager = resourceManager;
			this.registrations = List.copyOf(registrations);
			this.namespaces = resourceManager.getNamespaces().stream()
					.sorted(Comparator.comparing((String namespace) -> !namespace.equals("minecraft")).thenComparing(Comparator.naturalOrder()))
					.toList();
			for (Identifier identifier : observedTextures) {
				offerTexture(identifier);
			}
		}

		private void start() {
			int offered = 0;
			for (EntityWarmupRegistry.Registration registration : registrations) {
				String key = "provider:" + registration.provider().getClass().getName();
				if (queue.offer(key, () -> warmProvider(registration))) {
					offered++;
				}
			}
			if (offered < registrations.size()) {
				Prewarm.LOGGER.warn("Warmup queue capacity {} accepted only {} of {} renderer providers.", QUEUE_CAPACITY, offered, registrations.size());
			}
			worker = Thread.ofPlatform()
					.daemon(true)
					.name("Prewarm Worker")
					.priority(Thread.MIN_PRIORITY + 1)
					.unstarted(this::run);
			worker.start();
		}

		private void run() {
			while (!cancelled.get()) {
				WarmupQueue.QueuedTask<Runnable> task;
				try {
					task = queue.poll(50_000_000L);
				} catch (InterruptedException interrupted) {
					if (cancelled.get()) {
						return;
					}
					continue;
				}
				if (task == null) {
					if (!queue.isPaused() && queue.isEmpty()) {
						finish();
					}
					continue;
				}
				if (cancelled.get()) {
					return;
				}
				try {
					task.value().run();
				} catch (Exception | LinkageError exception) {
					Prewarm.LOGGER.debug("Prewarm task {} failed safely.", task.key(), exception);
				}
				if (!queue.isPaused() && queue.isEmpty()) {
					finish();
				}
			}
		}

		private void warmProvider(EntityWarmupRegistry.Registration registration) {
			EntityRendererProvider<?> provider = registration.provider();
			ClassLoader loader = registration.sourceClass().getClassLoader();
			if (loader == null) {
				loader = provider.getClass().getClassLoader();
			}
			if (loader == null) {
				loader = ClassLoader.getSystemClassLoader();
			}
			WarmupBudget budget = new WarmupBudget(LIMITS);
			EntityAssetScanner.ScanResult result = scanner.scan(registration.sourceClass(), loader, scannedClassFiles);
			scannedClasses.addAndGet(result.scannedClasses());
			scanFailures.addAndGet(result.failures());

			for (String className : result.classes()) {
				if (cancelled.get()) {
					return;
				}
				if (!budget.tryClass()) {
					break;
				}
				try {
					ClassWarmup.warm(className, loader);
					classesWarmed.incrementAndGet();
				} catch (ClassNotFoundException | LinkageError exception) {
					classFailures.incrementAndGet();
					Prewarm.LOGGER.debug("Could not warm class {} without initializing it.", className, exception);
				}
			}

			for (EntityAssetScanner.TextureCandidate candidate : result.textures()) {
				if (cancelled.get()) {
					return;
				}
				if (!budget.tryTexture()) {
					break;
				}
				Identifier identifier = resolveTexture(candidate);
				if (identifier == null) {
					unresolvedTextures.incrementAndGet();
					continue;
				}
				warmTexture(identifier, budget);
			}
		}

		private Identifier resolveTexture(EntityAssetScanner.TextureCandidate candidate) {
			if (candidate.namespaceOrNull() != null) {
				return resolveTexture(candidate.namespaceOrNull(), candidate.path());
			}
			for (String namespace : namespaces) {
				Identifier identifier = resolveTexture(namespace, candidate.path());
				if (identifier != null) {
					return identifier;
				}
			}
			return null;
		}

		private Identifier resolveTexture(String namespace, String path) {
			try {
				Identifier identifier = Identifier.fromNamespaceAndPath(namespace, path);
				return resourceManager.getResource(identifier).isPresent() ? identifier : null;
			} catch (RuntimeException invalidIdentifier) {
				return null;
			}
		}

		private void offerTexture(Identifier identifier) {
			if (cancelled.get() || identifier == null) {
				return;
			}
			String key = "texture:" + identifier;
			if (!handledTextures.add(key)) {
				return;
			}
			synchronized (completionLock) {
				if (!queue.offer(key, () -> warmTexture(identifier, new WarmupBudget(LIMITS)))) {
					handledTextures.remove(key);
					return;
				}
				// The worker stays alive for the session so textures first observed after
				// the initial scan can still be warmed without restarting all providers.
				finished.set(false);
				finishedNanos = 0L;
			}
		}

		private void warmTexture(Identifier identifier, WarmupBudget budget) {
			String key = "texture:" + identifier;
			if (!handledTextures.add(key)) {
				return;
			}
			long remaining = LIMITS.maxTotalBytesPerRenderer() - budget.bytesUsed();
			long readLimit = Math.min(LIMITS.maxBytesPerTexture(), Math.max(0L, remaining));
			if (readLimit <= 0) {
				return;
			}
			try (InputStream input = resourceManager.open(identifier)) {
				BoundedInputStreamReader.Result result = BoundedInputStreamReader.read(input, readLimit);
				if (result.bytesRead() > 0 && budget.tryBytes(result.bytesRead())) {
					bytesRead.addAndGet(result.bytesRead());
					texturesWarmed.incrementAndGet();
				}
				if (result.truncated()) {
					truncatedTextures.incrementAndGet();
				}
			} catch (IOException | RuntimeException exception) {
				textureFailures.incrementAndGet();
				Prewarm.LOGGER.debug("Could not warm entity texture {}.", identifier, exception);
			}
		}

		private void finish() {
			synchronized (completionLock) {
				if (finished.compareAndSet(false, true) && !cancelled.get()) {
					finishedNanos = System.nanoTime();
					long elapsedMillis = (finishedNanos - startedNanos) / 1_000_000L;
					Prewarm.LOGGER.info(
							"Warmup complete in {} ms: {} classes, {} textures, {} bytes, {} scan/class/texture failures, {} unresolved, {} truncated.",
							elapsedMillis,
							classesWarmed.get(),
							texturesWarmed.get(),
							bytesRead.get(),
							scanFailures.get() + classFailures.get() + textureFailures.get(),
							unresolvedTextures.get(),
							truncatedTextures.get()
					);
				}
			}
		}

		private void setPaused(boolean paused) {
			this.paused = paused;
			queue.setPaused(paused);
		}

		private void cancel(String reason) {
			if (cancelled.compareAndSet(false, true)) {
				queue.advanceGeneration();
				queue.close();
				Thread currentWorker = worker;
				if (currentWorker != null) {
					currentWorker.interrupt();
				}
				Prewarm.LOGGER.debug("Warmup session cancelled: {}.", reason);
			}
		}

		private String status() {
			long end = finishedNanos == 0L ? System.nanoTime() : finishedNanos;
			long elapsedMillis = (end - startedNanos) / 1_000_000L;
			String state = cancelled.get() ? "cancelled" : finished.get() ? "complete" : paused ? "paused" : "running";
			return String.format(
					Locale.ROOT,
					"Prewarm: %s | providers=%d queued=%d classes=%d textures=%d bytes=%d elapsed=%dms",
					state,
					registrations.size(),
					queue.size(),
					classesWarmed.get(),
					texturesWarmed.get(),
					bytesRead.get(),
					elapsedMillis
			);
		}
	}
}
