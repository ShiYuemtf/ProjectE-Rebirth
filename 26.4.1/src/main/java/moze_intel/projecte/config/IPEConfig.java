package moze_intel.projecte.config;

import moze_intel.projecte.api.config.ConfigSpec;

import moze_intel.projecte.config.value.CachedValue;

public interface IPEConfig {

	String getFileName();

	String getTranslation();

	ConfigSpec getConfigSpec();

	default boolean isLoaded() {
		return getConfigSpec().isLoaded();
	}

	ConfigSpec.Type getConfigType();

	void save();

	void clearCache(boolean unloading);

	<T> void addCachedValue(CachedValue<T> configValue);
}