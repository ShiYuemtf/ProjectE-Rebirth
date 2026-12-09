package moze_intel.projecte.emc.mappers;

import moze_intel.projecte.platform.config.TomlFile;
import moze_intel.projecte.PECore;
import moze_intel.projecte.api.mapper.EMCMapper;
import moze_intel.projecte.api.mapper.IEMCMapper;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.nss.NSSTag;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import moze_intel.projecte.config.CustomEMCParser;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.server.packs.resources.ResourceManager;

//priority is a NEGATIVE number on purpose: AnnotationHelper sorts mappers in reverse priority order, so a low priority runs last.
//setValueBefore is a plain map.put, meaning the last mapper to touch an entry wins. The datapack defaults (CustomConversionMapper) set #forge:gems/diamond
//to 8192 and expand that tag onto every member item, which silently clobbered anything the player wrote in custom_emc.json. Running last makes the
//player's explicit values win, which is what /projecte setemc promises.
@EMCMapper(priority = -1000)
public class CustomEMCMapper implements IEMCMapper<NormalizedSimpleStack, Long> {

	@Override
	public void addMappings(IMappingCollector<NormalizedSimpleStack, Long> mapper, TomlFile config, RecipeManager recipeManager,
			RegistryAccess registryAccess, ResourceManager resourceManager) {
		for (CustomEMCParser.CustomEMCEntry entry : CustomEMCParser.currentEntries.entries) {
			PECore.debugLog("Adding custom EMC value for {}: {}", entry.item, entry.emc);
			mapper.setValueBefore(entry.item, entry.emc);
			if (entry.item instanceof NSSTag nssTag) {
				//Note: We set it for each of the values in the tag to make sure it is properly taken into account when calculating the individual EMC values
				nssTag.forEachElement(normalizedSimpleStack -> mapper.setValueBefore(normalizedSimpleStack, entry.emc));
			}
		}
	}

	@Override
	public String getName() {
		return "CustomEMCMapper";
	}

	@Override
	public String getDescription() {
		return "Uses the `custom_emc.json` File to add EMC values.";
	}
}