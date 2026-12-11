package moze_intel.projecte.gameObjs.customRecipes;

import com.google.gson.JsonObject;
import moze_intel.projecte.config.ProjectEConfig;
import moze_intel.projecte.gameObjs.items.KleinStar;
import moze_intel.projecte.gameObjs.registries.PERecipeSerializers;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * Wraps a vanilla crafting recipe and, when {@link moze_intel.projecte.config.CommonConfig#fullKleinStars} is enabled, additionally requires that the omega klein
 * star in the grid is completely filled. Forge expressed this with a {@code PartialNBTIngredient}; vanilla has no NBT aware {@link Ingredient}, so the check has to
 * happen in {@link #matches} instead.
 */
public class RecipeFullKleinStar implements CraftingRecipe {

	private final CraftingRecipe compose;

	public RecipeFullKleinStar(CraftingRecipe compose) {
		this.compose = compose;
	}

	public static boolean isFilledOmegaStar(ItemStack stack) {
		if (!(stack.getItem() instanceof KleinStar star) || star.tier != KleinStar.EnumKleinTier.OMEGA) {
			return false;
		}
		return star.getStoredEmc(stack) >= star.getMaximumEmc(stack);
	}

	@NotNull
	@Override
	public ResourceLocation getId() {
		return compose.getId();
	}

	@NotNull
	@Override
	public RecipeSerializer<?> getSerializer() {
		return PERecipeSerializers.FULL_KLEIN_STAR.get();
	}

	@Override
	public boolean matches(@NotNull CraftingContainer inv, @NotNull Level level) {
		if (!compose.matches(inv, level)) {
			return false;
		}
		if (!ProjectEConfig.common.fullKleinStars.get()) {
			return true;
		}
		for (int i = 0; i < inv.getContainerSize(); i++) {
			if (isFilledOmegaStar(inv.getItem(i))) {
				return true;
			}
		}
		return false;
	}

	@NotNull
	@Override
	public ItemStack assemble(@NotNull CraftingContainer inv, @NotNull RegistryAccess registryAccess) {
		return compose.assemble(inv, registryAccess);
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return compose.canCraftInDimensions(width, height);
	}

	@NotNull
	@Override
	public ItemStack getResultItem(@NotNull RegistryAccess registryAccess) {
		return compose.getResultItem(registryAccess);
	}

	@NotNull
	@Override
	public NonNullList<ItemStack> getRemainingItems(@NotNull CraftingContainer inv) {
		return compose.getRemainingItems(inv);
	}

	@NotNull
	@Override
	public NonNullList<Ingredient> getIngredients() {
		return compose.getIngredients();
	}

	@Override
	public boolean isSpecial() {
		//Keep it visible in the recipe book and JEI the same way the plain recipe was
		return false;
	}

	@NotNull
	@Override
	public String getGroup() {
		return compose.getGroup();
	}

	@NotNull
	@Override
	public ItemStack getToastSymbol() {
		return compose.getToastSymbol();
	}

	@Override
	public boolean isIncomplete() {
		return compose.isIncomplete();
	}

	@NotNull
	@Override
	public CraftingBookCategory category() {
		return compose.category();
	}

	public static class Serializer implements RecipeSerializer<RecipeFullKleinStar> {

		@NotNull
		@Override
		public RecipeFullKleinStar fromJson(@NotNull ResourceLocation recipeId, @NotNull JsonObject json) {
			JsonObject base = GsonHelper.getAsJsonObject(json, "base");
			return new RecipeFullKleinStar(readRecipe(recipeId, base, GsonHelper.getAsString(base, "type", "minecraft:crafting_shapeless")));
		}

		@NotNull
		@Override
		public RecipeFullKleinStar fromNetwork(@NotNull ResourceLocation recipeId, @NotNull FriendlyByteBuf buffer) {
			return new RecipeFullKleinStar(buffer.readBoolean()
					? RecipeSerializer.SHAPED_RECIPE.fromNetwork(recipeId, buffer)
					: RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(recipeId, buffer));
		}

		@Override
		public void toNetwork(@NotNull FriendlyByteBuf buffer, RecipeFullKleinStar recipe) {
			boolean shaped = recipe.compose instanceof ShapedRecipe;
			buffer.writeBoolean(shaped);
			if (shaped) {
				RecipeSerializer.SHAPED_RECIPE.toNetwork(buffer, (ShapedRecipe) recipe.compose);
			} else {
				RecipeSerializer.SHAPELESS_RECIPE.toNetwork(buffer, (ShapelessRecipe) recipe.compose);
			}
		}

		private static CraftingRecipe readRecipe(ResourceLocation recipeId, JsonObject base, String type) {
			return switch (type) {
				case "minecraft:crafting_shaped" -> RecipeSerializer.SHAPED_RECIPE.fromJson(recipeId, base);
				case "minecraft:crafting_shapeless" -> RecipeSerializer.SHAPELESS_RECIPE.fromJson(recipeId, base);
				default -> throw new IllegalArgumentException("Unsupported base recipe type for full_klein_star: " + type);
			};
		}
	}
}
