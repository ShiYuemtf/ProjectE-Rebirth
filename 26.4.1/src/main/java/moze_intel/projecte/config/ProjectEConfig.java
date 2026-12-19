package moze_intel.projecte.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import moze_intel.projecte.PECore;
import moze_intel.projecte.api.config.ConfigSpec;
import net.fabricmc.loader.api.FabricLoader;

public class ProjectEConfig {

	public static final Path CONFIG_DIR = createConfigDir();
	private static final Map<ConfigSpec, IPEConfig> KNOWN_CONFIGS = new LinkedHashMap<>();

	public static final ServerConfig server = new ServerConfig();
	public static final CommonConfig common = new CommonConfig();
	public static final ClientConfig client = new ClientConfig();

	private static Path createConfigDir() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve(PECore.CONFIG_DIR_NAME);
		try {
			Files.createDirectories(path);
		} catch (IOException e) {
			throw new UncheckedIOException("Failed to create " + PECore.CONFIG_DIR_NAME + " config directory", e);
		}
		return path;
	}

	public static void register() {
		registerConfig(server);
		registerConfig(common);
		registerConfig(client);
		//Configs get loaded as soon as they are registered, but values that were queried before that (by class loading) may have been cached,
		// so clear all caches once everything has been read from disk.
		for (IPEConfig config : getConfigs()) {
			config.clearCache(false);
		}
	}

	public static Collection<IPEConfig> getConfigs() {
		return Collections.unmodifiableCollection(KNOWN_CONFIGS.values());
	}

	/**
	 * Prepares a mod config, reads it from disk and tracks it so that we can properly clear cached values.
	 */
	public static void registerConfig(IPEConfig config) {
		ConfigSpec spec = config.getConfigSpec();
		spec.setFile(CONFIG_DIR.resolve(config.getFileName() + ".toml"));
		spec.load();
		KNOWN_CONFIGS.put(spec, config);
	}
}
