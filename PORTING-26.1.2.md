# StandardSettings → Minecraft 26.1.2 porting assessment

**Honest status: not a version bump — a substantial rewrite. Not yet runtime-tested
(requires launching MC, which the porting environment could not do).**

Upstream target: MC **1.16.1**, Yarn mappings, SpeedrunAPI-based config.

## Why it's a rewrite, not a remap

1. **Options API was replaced.** The whole `options/` package is built on
   `net.minecraft.client.options.Option` / `BooleanOption` / `DoubleOption` /
   `CyclingOption`. These classes were deleted in 1.18 and replaced by a single
   generic `OptionInstance<T>` with a `ValueSet`. All 49 handled settings
   (`StandardGameOptions`) must be re-expressed against `OptionInstance` get/set.
2. **Yarn → Mojang mappings.** 26.1.2 builds use official Mojang mappings
   (`MinecraftClient`→`Minecraft`, `GameOptions`→`Options`, `KeyBinding`→`KeyMapping`,
   package `client.options`→`client`/`client.option` then Mojmap). Every import changes.
3. **SpeedrunAPI hard dependency.** `StandardSettingsConfig` (468 LOC) and the in-game
   config screen depend on `com.github.contariaa:SpeedrunAPI`, which has **no 26.1.2
   build**. Options: (a) drop the SpeedrunAPI config + GUI entirely and keep the core
   `standardsettings.txt` apply-on-reset logic, or (b) port SpeedrunAPI first.
4. **1.16-specific "fix" mixins** (`LanguageOptionsScreenMixin`,
   `LanguageSelectionListWidgetMixin`, `OptionMixin`, `KeyboardMixin`) target screens/
   classes that no longer exist in this form — most are unnecessary on 26.1.2.

## Recommended port path (minimal, testable core first)

1. Replace build files with a 26.1.2 Loom setup (Mojmap, Java 25 toolchain, foojay
   auto-provision) — see the speedrun-timer mod's build for a known-good template.
2. Drop SpeedrunAPI: remove `StandardSettingsConfig`, the `gui/` widget, the
   `custom.speedrunapi` block in `fabric.mod.json`, and the `fix/` language mixins.
3. Rewrite `StandardGameOptions` + the `options/` strategies against `OptionInstance`:
   read current value via `options.X().get()`, write via `options.X().set(...)`
   (and the direct-field accessor trick for clamped options like gamma).
4. Re-target `MinecraftClientMixin` (apply settings on `Minecraft` init / title screen)
   to current mappings.
5. Keep `standardsettings.txt` format compatible so existing configs still load.

## Effort + verification

Estimated multi-day rewrite of ~1,200–1,500 LOC. **Compilation can be verified locally;
correctness cannot** — applying 49 live options must be tested in-game (open a world,
confirm each setting takes effect, confirm reset reapplies them).
