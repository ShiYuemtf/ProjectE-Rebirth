package moze_intel.projecte.gameObjs.customRecipes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import moze_intel.projecte.PECore;
import moze_intel.projecte.gameObjs.registries.PEItems;
import moze_intel.projecte.gameObjs.registries.PERecipeSerializers;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PhiloStoneSmeltingRecipe extends CustomRecipe {

	@Override
	public boolean matches(@NotNull CraftingInput inv, @NotNull Level level) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return false;
		}
		//If we have at least one matching recipe, return that we found a match
		return getMatchingRecipe(inv, serverLevel) != null;
	}

	@NotNull
	@Override
	public ItemStack assemble(@NotNull CraftingInput inv) {
		MinecraftServer server = PECore.getServer();
		if (server == null) {
			return ItemStack.EMPTY;
		}
		ServerLevel level = server.overworld();
		RecipeHolder<SmeltingRecipe> recipe = getMatchingRecipe(inv, level);
		if (recipe == null) {
			return ItemStack.EMPTY;
		}
		ItemStack target = getTargetStack(inv);
		if (target.isEmpty()) {
			return ItemStack.EMPTY;
		}
		//Note: It is multiplied by seven as we have seven inputs
		ItemStack output = recipe.value().assemble(new SingleRecipeInput(target));
		return output.copyWithCount(output.getCount() * 7);
	}

	/**
	 * Gets the single stack in the grid that is neither a philosopher's stone nor a piece of coal, or an empty stack if there is not exactly one.
	 */
	private static ItemStack getTargetStack(CraftingInput inv) {
		ItemStack target = ItemStack.EMPTY;
		for (ItemStack stack : inv.items()) {
			if (stack.isEmpty() || stack.is(PEItems.PHILOSOPHERS_STONE.get()) || stack.is(ItemTags.COALS)) {
				continue;
			}
			if (!target.isEmpty()) {
				//More than one potential input, so this is not a valid philosopher's stone smelting recipe
				return ItemStack.EMPTY;
			}
			target = stack;
		}
		return target;
	}

	@Nullable
	private static RecipeHolder<SmeltingRecipe> getMatchingRecipe(CraftingInput inv, ServerLevel level) {
		List<ItemStack> philoStones = new ArrayList<>();
		List<ItemStack> coals = new ArrayList<>();
		List<ItemStack> allItems = new ArrayList<>();
		for (ItemStack stack : inv.items()) {
			if (!stack.isEmpty()) {
				allItems.add(stack);
				if (allItems.size() > 9) {
					//Exit if we have more than 9 items total (for mods that may add larger crafting tables)
					return null;
				}
				if (stack.is(PEItems.PHILOSOPHERS_STONE.get())) {
					philoStones.add(stack);
				}
				if (stack.is(ItemTags.COALS)) {
					coals.add(stack);
				}
			}
		}
		if (allItems.size() != 9 || philoStones.isEmpty() || coals.isEmpty()) {
			return null;
		}
		//The philosopher's stone and the coal must be different stacks
		boolean hasDistinctPair = false;
		for (ItemStack philoStone : philoStones) {
			for (ItemStack coal : coals) {
				if (philoStone != coal) {
					hasDistinctPair = true;
					break;
				}
			}
		}
		if (!hasDistinctPair) {
			return null;
		}
		ItemStack target = getTargetStack(inv);
		if (target.isEmpty()) {
			return null;
		}
		return level.recipeAccess().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(target), level).orElse(null);
	}

	@NotNull
	@Override
	public RecipeSerializer<? extends CustomRecipe> getSerializer() {
		return PERecipeSerializers.PHILO_STONE_SMELTING.get();
	}
}
