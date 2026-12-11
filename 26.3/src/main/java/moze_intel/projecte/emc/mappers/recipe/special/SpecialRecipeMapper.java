package moze_intel.projecte.emc.mappers.recipe.special;

import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager;
import moze_intel.projecte.api.mapper.recipe.IRecipeTypeMapper;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * Base class for the "special" crafting recipes that cannot be turned into a generic mapping and are instead handled by a hardcoded conversion table.
 *
 * <p>These conversions do not actually depend on the recipe that triggered them, so each mapper applies its table exactly once, the first time a matching
 * recipe is seen.</p>
 */
public abstract class SpecialRecipeMapper implements IRecipeTypeMapper {

	private boolean applied;

	/**
	 * Clears the "already applied" flag. Mappers are created once and reused across mapping runs (a datapack reload or a second player joining maps
	 * again), so without this reset the hardcoded table would only ever be applied by the very first run.
	 */
	public final void resetApplied() {
		applied = false;
	}

	/**
	 * @return {@code true} if the given recipe means our hardcoded conversion table should be applied.
	 */
	protected abstract boolean matches(Recipe<?> recipe);

	protected abstract boolean handleRecipe(IMappingCollector<NormalizedSimpleStack, Long> mapper, RegistryAccess registryAccess, INSSFakeGroupManager fakeGroupManager);

	@Override
	public final boolean handleRecipe(IMappingCollector<NormalizedSimpleStack, Long> mapper, RecipeHolder<?> recipeHolder, RegistryAccess registryAccess,
			INSSFakeGroupManager fakeGroupManager) {
		if (applied || !matches(recipeHolder.value())) {
			return false;
		}
		applied = true;
		return handleRecipe(mapper, registryAccess, fakeGroupManager);
	}

	@Override
	public final boolean canHandle(RecipeType<?> recipeType) {
		return recipeType == RecipeType.CRAFTING;
	}
}
