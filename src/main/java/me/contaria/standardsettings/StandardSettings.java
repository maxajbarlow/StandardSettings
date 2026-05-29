package me.contaria.standardsettings;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * StandardSettings — Minecraft 26.1.2 port.
 *
 * <p>The original (contariaa/StandardSettings, MC 1.16.1) re-applied a configured set of
 * options at the start of every run so reset-heavy speedrunning always begins from a known
 * baseline. That mod was built on 1.16's removed {@code Option}/{@code GameOptions} API and
 * a hard SpeedrunAPI dependency that has no 26.1.2 build.
 *
 * <p>This is a clean reimplementation of that core purpose for 26.1.2: on every world join
 * it reads {@code standardsettings.txt} from the game directory and applies the listed
 * options via {@link OptionInstance}. On first run (no file) it writes the current option
 * values as an editable template. No mixins — it hooks Fabric's JOIN event.
 *
 * <p>Scope note vs. the original: the in-game config GUI, live language/mipmap reload, and
 * key-binding serialization are intentionally not ported. This covers the gameplay-relevant
 * numeric/boolean options. Add more entries in {@link #buildSettings} as needed.
 */
public class StandardSettings implements ClientModInitializer {

	public static final String MOD_ID = "standardsettings";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static final String FILE_NAME = "standardsettings.txt";

	private final List<Setting> settings = new ArrayList<>();

	@Override
	public void onInitializeClient() {
		LOGGER.info("StandardSettings (26.1.2 port) initializing");
		// Apply on every world join — for a reset mod that means every fresh run.
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> client.execute(this::apply));
	}

	private Path file() {
		return FabricLoader.getInstance().getGameDir().resolve(FILE_NAME);
	}

	private void buildSettings(Options o) {
		settings.clear();
		settings.add(Setting.ofInt("renderDistance", o.renderDistance()));
		settings.add(Setting.ofInt("simulationDistance", o.simulationDistance()));
		settings.add(Setting.ofInt("fov", o.fov()));
		settings.add(Setting.ofInt("maxFps", o.framerateLimit()));
		settings.add(Setting.ofInt("guiScale", o.guiScale()));
		settings.add(Setting.ofInt("biomeBlendRadius", o.biomeBlendRadius()));
		settings.add(Setting.ofDouble("gamma", o.gamma()));
		settings.add(Setting.ofDouble("mouseSensitivity", o.sensitivity()));
		settings.add(Setting.ofDouble("fovEffectScale", o.fovEffectScale()));
		settings.add(Setting.ofDouble("entityDistanceScaling", o.entityDistanceScaling()));
		settings.add(Setting.ofBool("entityShadows", o.entityShadows()));
		settings.add(Setting.ofBool("bobView", o.bobView()));
		settings.add(Setting.ofBool("enableVsync", o.enableVsync()));
		settings.add(Setting.ofBool("autoJump", o.autoJump()));
	}

	private void apply() {
		Minecraft client = Minecraft.getInstance();
		if (client == null || client.options == null) {
			return;
		}
		Options o = client.options;
		buildSettings(o);

		Path path = file();
		try {
			if (!Files.exists(path)) {
				writeTemplate(path);
				LOGGER.info("{} not found — wrote current options as an editable template", FILE_NAME);
				return; // nothing to override on the first run
			}

			Map<String, Setting> byId = new HashMap<>();
			for (Setting s : settings) {
				byId.put(s.id, s);
			}

			int applied = 0;
			for (String raw : Files.readAllLines(path, StandardCharsets.UTF_8)) {
				String line = raw.trim();
				if (line.isEmpty() || line.startsWith("#")) {
					continue;
				}
				int idx = line.indexOf(':');
				if (idx < 0) {
					continue;
				}
				String id = line.substring(0, idx).trim();
				String value = line.substring(idx + 1).trim();
				Setting s = byId.get(id);
				if (s == null) {
					continue; // unknown / unsupported key — ignore
				}
				try {
					s.apply(value);
					applied++;
				} catch (RuntimeException e) {
					LOGGER.warn("StandardSettings: bad value for '{}': '{}'", id, value);
				}
			}

			o.save();
			LOGGER.info("StandardSettings applied {} option(s) on world join", applied);
		} catch (IOException e) {
			LOGGER.warn("StandardSettings: failed to read/apply {}", FILE_NAME, e);
		}
	}

	private void writeTemplate(Path path) throws IOException {
		List<String> lines = new ArrayList<>();
		lines.add("# StandardSettings (26.1.2) — applied to your options on every world join.");
		lines.add("# Format: <id>:<value>. Remove a line to leave that option untouched.");
		for (Setting s : settings) {
			lines.add(s.id + ":" + s.read());
		}
		Files.write(path, lines, StandardCharsets.UTF_8);
	}

	/** A single configurable option: how to read its current value and how to apply a string. */
	private static final class Setting {
		final String id;
		private final Supplier<String> reader;
		private final Consumer<String> applier;

		private Setting(String id, Supplier<String> reader, Consumer<String> applier) {
			this.id = id;
			this.reader = reader;
			this.applier = applier;
		}

		String read() {
			return reader.get();
		}

		void apply(String value) {
			applier.accept(value);
		}

		static Setting ofInt(String id, OptionInstance<Integer> opt) {
			return new Setting(id, () -> String.valueOf(opt.get()), v -> opt.set(Integer.parseInt(v)));
		}

		static Setting ofDouble(String id, OptionInstance<Double> opt) {
			return new Setting(id, () -> String.valueOf(opt.get()), v -> opt.set(Double.parseDouble(v)));
		}

		static Setting ofBool(String id, OptionInstance<Boolean> opt) {
			return new Setting(id, () -> String.valueOf(opt.get()), v -> opt.set(Boolean.parseBoolean(v)));
		}
	}
}
