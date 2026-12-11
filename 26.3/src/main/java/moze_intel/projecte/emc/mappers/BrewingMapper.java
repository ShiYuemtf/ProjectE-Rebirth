package moze_intel.projecte.emc.mappers;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import moze_intel.projecte.PECore;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.mapper.EMCMapper;
import moze_intel.projecte.api.mapper.IEMCMapper;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.nss.NSSFluid;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import moze_intel.projecte.config.PEConfigTranslations;
import moze_intel.projecte.utils.EMCHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.BrewingInput;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.RecipeManager;
import org.jetbrains.annotations.Nullable;

@EMCMapper
public class BrewingMapper implements IEMCMapper<NormalizedSimpleStack, Long> {

	@Override
	public void addMappings(IMappingCollector<NormalizedSimpleStack, Long> mapper, RecipeManager recipeManager,
			RegistryAccess registryAccess, ResourceManager resourceManager) {
		MinecraftServer server = PECore.getServer();
		if (server == null) {
			PECore.LOGGER.error("Failed to get server and potion data when trying to map potions");
			return;
		}
		//Brewing recipes are data driven now, so gather them from the recipe manager instead of the removed PotionBrewing class
		List<RecipeHolder<BrewingRecipe>> brewingRecipes = recipeManager.getRecipes().stream()
				.filter(holder -> holder.value().getType() == RecipeType.BREWING)
				.map(holder -> new RecipeHolder<BrewingRecipe>(holder.id(), (BrewingRecipe) holder.value()))
				.toList();
		Set<ItemInfo> allReagents = mapAllReagents(brewingRecipes);
		Set<ItemInfo> allInputs = mapAllInputs();

		//Add conversion for empty bottle + water to water bottle
		//Note: NSS fluid amounts are in millibuckets (1 bucket = 1000 mB), so a water bottle holds 1000 / 3 mB of water
		mapper.addConversion(1, NSSItem.createItem(PotionContents.createItemStack(Items.POTION, Potions.WATER)), EMCHelper.intMapOf(
				NSSItem.createItem(Items.GLASS_BOTTLE), 1,
				NSSFluid.createTag(FluidTags.WATER), 1_000 / 3
		));

		int recipeCount = 0;


		//Check all known valid inputs and reagents to see which ones create valid inputs
		// Note: Getting the list of outputs while getting reagents will cause things to be missed
		// As the PotionBrewing class does not contain all valid mappings (For example: Potion of luck + gunpowder -> splash potion of luck)
		for (ItemInfo inputInfo : allInputs) {
			ItemStack validInput = inputInfo.createStack();
			NormalizedSimpleStack nssInput = inputInfo.toNSS();
			for (ItemInfo reagentInfo : allReagents) {
				ItemStack output = getBrewingResult(brewingRecipes, validInput, reagentInfo.createStack());
				if (!output.isEmpty()) {
					//Add the conversion, 3 input + reagent = 3 y output as the output technically could be stacked
					mapper.addConversion(3 * output.getCount(), NSSItem.createItem(output), EMCHelper.intMapOf(
							nssInput, 3,
							reagentInfo.toNSS(), 1
					));
					recipeCount++;
				}
			}
		}

		PECore.debugLog("{} Statistics:", getName());
		PECore.debugLog("Found {} Brewing Recipes", recipeCount);
	}

	@Override
	public String getName() {
		return PEConfigTranslations.MAPPING_BREWING_MAPPER.title();
	}

	@Override
	public String getTranslationKey() {
		return PEConfigTranslations.MAPPING_BREWING_MAPPER.getTranslationKey();
	}

	@Override
	public String getDescription() {
		return PEConfigTranslations.MAPPING_BREWING_MAPPER.tooltip();
	}

	@Nullable
	private static ItemStack getBrewingResult(List<RecipeHolder<BrewingRecipe>> brewingRecipes, ItemStack input, ItemStack reagent) {
		BrewingInput brewingInput = new BrewingInput(input, reagent);
		for (RecipeHolder<BrewingRecipe> holder : brewingRecipes) {
			BrewingRecipe recipe = holder.value();
			if (recipe.matches(brewingInput)) {
				ItemStack result = recipe.assemble(brewingInput);
				if (!result.isEmpty()) {
					return result;
				}
			}
		}
		return ItemStack.EMPTY;
	}

	private Set<ItemInfo> mapAllReagents(List<RecipeHolder<BrewingRecipe>> brewingRecipes) {
		Set<ItemInfo> allReagents = new HashSet<>();
		for (RecipeHolder<BrewingRecipe> holder : brewingRecipes) {
			holder.value().getReagent().ingredient().items().forEach(item -> allReagents.add(ItemInfo.fromStack(new ItemStack(item.value()))));
		}
		return allReagents;
	}

	private Set<ItemInfo> mapAllInputs() {
		Set<ItemInfo> allInputs = new HashSet<>();

		Set<ItemInfo> inputs = new HashSet<>();
		//The vanilla potion containers are the only items that can hold a potion in a brewing stand
		for (ItemStack input : new ItemStack[]{new ItemStack(Items.POTION), new ItemStack(Items.SPLASH_POTION), new ItemStack(Items.LINGERING_POTION)}) {
			inputs.add(ItemInfo.fromStack(input));
		}
		for (Holder<Potion> potion : BuiltInRegistries.POTION.listElements().toList()) {
			PotionContents contents = new PotionContents(potion);
			for (ItemInfo input : inputs) {
				ItemStack stack = input.createStack();
				stack.set(DataComponents.POTION_CONTENTS, contents);
				allInputs.add(ItemInfo.fromStack(stack));
			}
		}
		return allInputs;
	}
}