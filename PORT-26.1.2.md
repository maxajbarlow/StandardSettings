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

**Compiles and builds cleanly against 26.1.2, and verified to load + initialize in a live
client** via Loom `runClient` (offline dev auth). Confirmed from the client log:

```
Loading ... mods: ... standardsettings 3.0.0-26.1.2
[Render thread/INFO] (Minecraft) Backend library: LWJGL version 3.4.1-snapshot
[Render thread/INFO] (standardsettings) StandardSettings (26.1.2 port) initializing
```

i.e. a real OpenGL/LWJGL context was created, Fabric loaded the mod, and its
`onInitializeClient` ran without crashing; the client reached the title screen + resource
reload cleanly.

**Remaining manual check (apply-on-join):** the apply logic fires on Fabric's `JOIN` event
and uses verified `OptionInstance` APIs, but actually entering a world can't be automated
headlessly. To confirm end to end: launch with the jar in `mods/`, create/join a world,
confirm `standardsettings.txt` is created, edit a value (e.g. `fov:90`), rejoin, confirm it
applies.
