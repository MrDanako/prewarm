# Prewarm — source release

**Author:** Danako456  
**Minecraft:** Java Edition 26.3  
**Loader:** Fabric  
**Release channel:** Alpha  
**License:** CC0-1.0

Prewarm is a client-side mod that inspects registered entity-renderer metadata, prepares discovered classes without static initialization, and reads related entity texture files on a bounded background worker before first use.

The goal is to reduce some of the one-time preparation work when an entity is first displayed. This effect has not been independently confirmed across different computers or modpacks. An FPS increase or elimination of stutter is not guaranteed. Texture decoding and GPU upload still happen during rendering.

## Build from source

Requirements: JDK 25 and an internet connection for Gradle/Minecraft dependencies.

```sh
./gradlew test build --no-daemon
```

The resulting mod JAR is created under `build/libs/`.

## Install

Use the included JAR from `release/` in the client's `mods` folder. Minecraft 26.3, Fabric Loader 0.20.1 or newer, and Fabric API are required. This is a client-only mod; it does not need to be installed on a server.

## Testing note

The project includes deterministic unit tests and a synthetic delayed-I/O benchmark. The synthetic benchmark is not an in-game FPS benchmark and does not prove a real-world reduction in stutter.
