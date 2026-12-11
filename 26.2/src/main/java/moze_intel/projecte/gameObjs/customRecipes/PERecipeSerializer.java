package moze_intel.projecte.gameObjs.customRecipes;

import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

public final class PERecipeSerializer {

	private PERecipeSerializer() {
	}

	public static <RECIPE extends Recipe<?>> RecipeSerializer<RECIPE> of(MapCodec<RECIPE> codec, StreamCodec<RegistryFriendlyByteBuf, RECIPE> streamCodec) {
		return new RecipeSerializer<>(codec, streamCodec);
	}

	public static <RECIPE extends CustomRecipe> RecipeSerializer<RECIPE> simple(Supplier<RECIPE> factory) {
		RECIPE instance = factory.get();
		return new RecipeSerializer<>(MapCodec.unit(instance), StreamCodec.unit(instance));
	}

	public static <RECIPE extends WrappedShapelessRecipe> RecipeSerializer<RECIPE> wrapped(Function<ShapelessRecipe, RECIPE> wrapper) {
		return new RecipeSerializer<>(
				ShapelessRecipe.MAP_CODEC.xmap(wrapper, WrappedShapelessRecipe::getInternal),
				ShapelessRecipe.STREAM_CODEC.map(wrapper, WrappedShapelessRecipe::getInternal)
		);
	}
}
