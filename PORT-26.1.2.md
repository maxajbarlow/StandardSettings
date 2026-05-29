# StandardSettings — Minecraft 26.1.2 port (implemented)

This branch is a working 26.1.2 reimplementation of StandardSettings. It **compiles and
builds** (`./gradlew build` → `build/libs/standardsettings-3.0.0-26.1.2.jar`).

## What it does

On every **world join**, it reads `standardsettings.txt` from your `.minecraft` directory
and applies the listed options via the 26.1.2 `OptionInstance` API, then saves options.txt.
On first run (file absent) it writes the current values as an editable template.

Supported keys: `renderDistance, simulationDistance, fov, maxFps, guiScale,
biomeBlendRadius, gamma, mouseSensitivity, fovEffectScale, entityDistanceScaling,
entityShadows, bobView, enableVsync, autoJump`. Remove a line to leave that option untouched.

## Why a reimplementation, not a 1:1 port

The original (1.16.1) is built on the removed `Option`/`GameOptions` API and a hard
SpeedrunAPI dependency with no 26.1.2 build. The in-game config GUI, live language/mipmap
reload, and key-binding serialization were intentionally dropped; this covers the
gameplay-relevant numeric/boolean options and uses Fabric's JOIN event instead of mixins.

## Build

```
./gradlew build    # auto-provisions JDK 25 via the foojay toolchain resolver
```

## Status / testing

**Compiles and builds cleanly against 26.1.2. Not yet runtime-tested in-game** — the port
was developed in a headless environment with no way to launch Minecraft. Please verify
in-game: drop the jar in `mods/` alongside Fabric API, join a world, confirm
`standardsettings.txt` is created, edit a value, rejoin, and confirm it applies.
