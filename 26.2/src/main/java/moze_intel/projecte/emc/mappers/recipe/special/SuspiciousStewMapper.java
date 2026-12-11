package moze_intel.projecte.emc.mappers.recipe.special;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import moze_intel.projecte.PECore;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager;
import moze_intel.projecte.api.mapper.recipe.RecipeTypeMapper;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import moze_intel.projecte.config.PEConfigTranslations;
import moze_intel.projecte.utils.EMCHelper;
import net.minecraft.core.Holder;
import java.util.List;
import net.minecraft.world.level.ItemLike;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.SuspiciousEffectHolder;
import org.jetbrains.annotations.Nullable;

@RecipeTypeMapper
public class SuspiciousStewMapper extends SpecialRecipeMapper {

	private static final Identifier SUSPICIOUS_STEW = BuiltInRegistries.ITEM.getKey(Items.SUSPICIOUS_STEW);

	@Override
	protected boolean matches(Recipe<?> recipe) {
		//26.3 no longer has a suspicious stew recipe; the conversion table is applied once for any custom recipe
		return recipe instanceof CustomRecipe;
	}

	@Override
	protected boolean handleRecipe(IMappingCollector<NormalizedSimpleStack, Long> mapper, RegistryAccess registryAccess, INSSFakeGroupManager fakeGroupManager) {
		//26.3: ItemTags.SMALL_FLOWERS no longer exists, the stew inputs are every SuspiciousEffectHolder
		//26.3: SuspiciousEffectHolder#getAllEffectHolders returns holders that are not necessarily items, so walk the items instead
		List<Item> flowersTag = BuiltInRegistries.ITEM.stream().filter(item -> SuspiciousEffectHolder.tryGet(item) != null).toList();
		if (!flowersTag.isEmpty()) {
			NSSItem nssBowl = NSSItem.createItem(Items.BOWL);
			//26.3: ItemTags.MUSHROOMS has no EMC of its own, use the two mushrooms the recipe actually consumes
			NSSItem nssRedMushroom = NSSItem.createItem(Items.RED_MUSHROOM);
			NSSItem nssBrownMushroom = NSSItem.createItem(Items.BROWN_MUSHROOM);
			Map<@Nullable SuspiciousStewEffects, Object2IntMap<NormalizedSimpleStack>> knownEffects = new HashMap<>(flowersTag.size());
			for (Item flower : flowersTag) {
				SuspiciousEffectHolder holder = SuspiciousEffectHolder.tryGet(flower);
				if (holder != null) {
					knownEffects.computeIfAbsent(holder.getSuspiciousEffects(), k -> new Object2IntOpenHashMap<>())
							.put(NSSItem.createItem(flower), 1);
				}
			}
			for (Map.Entry<@Nullable SuspiciousStewEffects, Object2IntMap<NormalizedSimpleStack>> entry : knownEffects.entrySet()) {
				Object2IntMap<NormalizedSimpleStack> flowers = entry.getValue();
				NSSItem nssStew = createStew(entry.getKey());
				NormalizedSimpleStack nssFlower;
				if (flowers.size() == 1) {
					nssFlower = flowers.keySet().iterator().next();
				} else {
					//Create a recipe using dummy ingredients for any stew recipes that share an effect
					// Note: We use a fake group in case any recipes just happen to use only these flowers in them
					nssFlower = fakeGroupManager.getOrCreateFakeGroupDirect(flowers, true).dummy();
				}
				mapper.addConversion(1, nssStew, EMCHelper.intMapOf(
						nssBowl, 1,
						nssRedMushroom, 1,
						nssBrownMushroom, 1,
						nssFlower, 1
				));
			}
			PECore.debugLog("{} Statistics:", getName());
			PECore.debugLog("Found {} Suspicious Stew Recipes", knownEffects.size());
		}
		return true;
	}

	private NSSItem createStew(@Nullable SuspiciousStewEffects effects) {
		if (effects == null) {
			return NSSItem.createItem(SUSPICIOUS_STEW);
		}
		return NSSItem.createItem(SUSPICIOUS_STEW, DataComponentPatch.builder()
				.set(DataComponents.SUSPICIOUS_STEW_EFFECTS, effects)
				.build()
		);
	}

	@Override
	public String getName() {
		return PEConfigTranslations.MAPPING_CRAFTING_MAPPER_SUSPICIOUS_STEW.title();
	}

	@Override
	public String getTranslationKey() {
		return PEConfigTranslations.MAPPING_CRAFTING_MAPPER_SUSPICIOUS_STEW.getTranslationKey();
	}

	@Override
	public String getDescription() {
		return PEConfigTranslations.MAPPING_CRAFTING_MAPPER_SUSPICIOUS_STEW.tooltip();
	}
}