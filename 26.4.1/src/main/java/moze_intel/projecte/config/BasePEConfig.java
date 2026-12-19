package moze_intel.projecte.config;

import moze_intel.projecte.api.config.ConfigSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import moze_intel.projecte.PECore;
import moze_intel.projecte.config.value.CachedValue;

public abstract class BasePEConfig implements IPEConfig {

	//26.3: this executor must not keep the JVM alive. On Linux a non-daemon pool with no shutdown hook
	//makes "/stop" hang forever, because the worker thread is still parked waiting for the next task.
	private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(task -> {
		Thread thread = new Thread(task, "ProjectE-Config");
		thread.setDaemon(true);
		return thread;
	});

	private final List<CachedValue<?>> cachedConfigValues = new ArrayList<>();

	@Override
	public void clearCache(boolean unloading) {
		for (CachedValue<?> cachedConfigValue : cachedConfigValues) {
			cachedConfigValue.clearCache(unloading);
		}
	}

	@Override
	public <T> void addCachedValue(CachedValue<T> configValue) {
		cachedConfigValues.add(configValue);
	}

	@Override
	public void save() {
		EXECUTOR.submit(new ConfigSaver(getConfigSpec()));
	}

	private static class ConfigSaver implements Runnable {

		private final ConfigSpec configSpec;
		private int retries = 0;

		private ConfigSaver(ConfigSpec configSpec) {
			this.configSpec = configSpec;
		}

		@Override
		public void run() {
			try {
				configSpec.save();
			} catch (Exception e) {
				PECore.LOGGER.error("Failed to save config", e);
				if (retries++ < 3) {
					EXECUTOR.submit(this);
				} else {
					PECore.LOGGER.error("Giving up");
				}
			}
		}
	}
}