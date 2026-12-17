<div align="center">

<img src="icon.png" width="150" alt="Prewarm logo">

# Prewarm

**Background pre-warming of entity renderer classes and textures — before the first mob ever appears on your screen.**

[![Minecraft](https://img.shields.io/badge/Minecraft-26.3-2EE6C8?style=flat-square)](https://www.minecraft.net/)
[![Loader](https://img.shields.io/badge/Loader-Fabric-4DA3FF?style=flat-square)](https://fabricmc.net/)
[![Java](https://img.shields.io/badge/Java-25-E76F00?style=flat-square)](https://openjdk.org/)
[![License](https://img.shields.io/badge/License-CC0_1.0-A06BFF?style=flat-square)](LICENSE)
[![Version](https://img.shields.io/badge/Version-1.0.0--alpha-4DA3FF?style=flat-square)](https://github.com/MrDanako/prewarm/releases/tag/v1.0.0-alpha)
[![Status](https://img.shields.io/badge/Status-Alpha-F2C94C?style=flat-square)](Prewarm-source/Prewarm-1.0.0-alpha-source)
[![Environment](https://img.shields.io/badge/Environment--client--only-2EE6C8?style=flat-square)](#install)

[English](#readme) · [Русский](README.ru.md)

</div>

---

## 📖 About

**Prewarm** is a client-side Fabric mod that moves one-time preparation work *off* the moment an entity is first displayed:

1. **Scan** — inspects registered entity-renderer metadata when the game starts.
2. **Prepare** — parses and links the discovered classes **without running static initializers**.
3. **Prefetch** — reads the related entity texture files on a **bounded background worker**, with a budget so it never fights the game for resources.

The goal: reduce the one-time hitch when a new entity type first appears.

> ⚠️ **Honest disclaimer**
> This effect has **not been independently confirmed** across different computers and modpacks.
> An FPS increase or elimination of stutter is **not guaranteed**.
> Texture decoding and GPU upload still happen during rendering.

## ✨ Features

- 🔍 Scans entity-renderer metadata on startup
- 🧠 Prepares classes without triggering static initialization
- 🎞 Reads entity textures ahead of time on a bounded background worker
- ⏱ Budgeted and throttled — yields to the game instead of competing with it
- 🧪 Ships with deterministic unit tests and a synthetic delayed-I/O benchmark
- 🖥️ Client-side only — nothing to install on servers

## 📋 Requirements

| Component | Version |
| --- | --- |
| Minecraft | Java Edition **26.3** |
| Fabric Loader | **0.20.1** or newer |
| Fabric API | required |
| Java | **25** or newer |
| Side | **Client only** |

## ⬇️ Install

1. Download [`Prewarm-1.0.0-alpha-Danako456.jar`](https://github.com/MrDanako/prewarm/releases/download/v1.0.0-alpha/Prewarm-1.0.0-alpha-Danako456.jar)
   from the [**Releases** page](https://github.com/MrDanako/prewarm/releases)
   (or take it from [`release/`](Prewarm-source/Prewarm-1.0.0-alpha-source/release) in the repo)
2. Drop it into your client's `mods` folder.
3. Launch the game — that's it.

The mod does **not** need to be installed on a server.

## 🔨 Build from source

Requirements: **JDK 25** and an internet connection (Gradle downloads Minecraft dependencies).

```bash
./gradlew test build --no-daemon
```

The resulting mod JAR is created under `build/libs/`.

## 🧪 Testing

The project includes deterministic unit tests and a synthetic delayed-I/O benchmark:

```bash
./gradlew test
```

> The synthetic benchmark is **not** an in-game FPS benchmark and does not prove a real-world reduction in stutter.

## 🗂 Project structure

```text
dds/
├── README.md · LICENSE · icon.png
└── Prewarm-source/
    └── Prewarm-1.0.0-alpha-source/
        ├── src/
        │   ├── main/java/dev/prewarm/      # core: class parser, warmup queue,
        │   │                               # asset scanner, budget & limits
        │   ├── client/java/dev/prewarm/    # client entrypoint, controller,
        │   │                               # mixins (renderers, texture manager)
        │   └── test/java/dev/prewarm/      # unit tests + synthetic benchmark
        ├── release/                        # ready-to-use mod JAR
        ├── build.gradle · settings.gradle · gradle.properties
        └── README.md · LICENSE
```

<details>
<summary><b>Key source files</b></summary>

| File | Role |
| --- | --- |
| `ClassFileParser` | Parses class files for preparation without static init |
| `ClassWarmup` | Links/prepares discovered classes |
| `EntityAssetScanner` | Finds entity textures related to renderer metadata |
| `WarmupQueue` / `WarmupBudget` / `WarmupLimits` | Bounded background work with a budget |
| `PrewarmController` | Orchestrates the whole warm-up flow |
| `EntityRenderersMixin` / `TextureManagerMixin` | Hooks into Minecraft |

</details>

## 📄 License

This project is released under the **[CC0 1.0 Universal](LICENSE)** dedication (public domain).

**Author:** [Danako456](https://github.com/MrDanako)
