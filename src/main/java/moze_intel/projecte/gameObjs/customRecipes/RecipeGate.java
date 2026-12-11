package moze_intel.projecte.gameObjs.customRecipes;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import moze_intel.projecte.PECore;
import moze_intel.projecte.config.ProjectEConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;

/**
 * Forge gave the original recipes a {@code projecte:tome_enabled} condition that read {@code CommonConfig#craftableTome} at datapack load time. Fabric has no
 * equivalent custom condition, so the same switch is enforced here against the live recipe table instead.
 */
public final class RecipeGate {

	private static final Set<ResourceLocation> TOME_RECIPES = Set.of(
			new ResourceLocation("projecte", "tome"),
			new ResourceLocation("projecte", "tome_alt"));

	private RecipeGate() {
	}

	/**
	 * Drops the recipe entries the common config disables. Safe to call on every datapack reload.
	 */
	//shortcut: flipping craftableTome back to true at runtime needs a /reload, the removed entries are not cached here
	public static void apply(MinecraftServer server) {
		if (ProjectEConfig.common.craftableTome.get()) {
			return;
		}
		RecipeManager manager = server.getRecipeManager();
		List<Recipe<?>> kept = new ArrayList<>(manager.getRecipes().size());
		int removedCount = 0;
		for (Recipe<?> recipe : manager.getRecipes()) {
			if (TOME_RECIPES.contains(recipe.getId())) {
				removedCount++;
			} else {
				kept.add(recipe);
			}
		}
		if (removedCount > 0) {
			PECore.LOGGER.info("Removed {} ProjectE recipes disabled by common config.craftableTome", removedCount);
			manager.replaceRecipes(kept);
		}
	}
}
