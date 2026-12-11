package moze_intel.projecte.config;

import moze_intel.projecte.api.config.ConfigSpec;

import java.util.List;
import moze_intel.projecte.config.value.CachedBooleanValue;
import moze_intel.projecte.api.config.ConfigSpec.ConfigValue;

/**
 * For config options that either the server or the client may care about but do not have to agree upon.
 */
public class CommonConfig extends BasePEConfig {

	private final ConfigSpec configSpec;

	public final CachedBooleanValue debugLogging;
	public final CachedBooleanValue craftableTome;
	public final CachedBooleanValue fullKleinStars;
	public final ConfigValue<List<String>> highAlchemistUUIDs;

	CommonConfig() {
		ConfigSpec.Builder builder = new ConfigSpec.Builder();
		debugLogging = CachedBooleanValue.wrap(this, PEConfigTranslations.COMMON_DEBUG_LOGGING.applyToBuilder(builder).define("debugLogging", false));

		highAlchemistUUIDs = PEConfigTranslations.COMMON_HIGH_ALCHEMISTS.applyToBuilder(builder)
				.define("highAlchemistUUIDs", List.<String>of(), o -> o instanceof String);

		PEConfigTranslations.COMMON_CRAFTING.applyToBuilder(builder).push("crafting");
		craftableTome = CachedBooleanValue.wrap(this, PEConfigTranslations.COMMON_CRAFTING_TOME.applyToBuilder(builder).define("craftableTome", false));
		fullKleinStars = CachedBooleanValue.wrap(this, PEConfigTranslations.COMMON_CRAFTING_FULL_KLEIN.applyToBuilder(builder).define("fullKleinStars", false));
		builder.pop();
		configSpec = builder.build();
	}

	@Override
	public String getFileName() {
		return "common";
	}

	@Override
	public String getTranslation() {
		return "Common Config";
	}

	@Override
	public ConfigSpec getConfigSpec() {
		return configSpec;
	}

	@Override
	public ConfigSpec.Type getConfigType() {
		return ConfigSpec.Type.COMMON;
	}
}
