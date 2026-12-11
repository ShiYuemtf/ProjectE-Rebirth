package moze_intel.projecte.mixin;

import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RecipeManager.class)
public class RecipeManagerMixin {

	//上游 Forge patch 过配方的剩余物逻辑，让返还物基于原始的 ItemStack 副本；
	//vanilla 只会 new ItemStack(item)，护符里的 EMC 和贤者之石的当前模式会丢
	@Inject(method = "getRemainingItemsFor", at = @At("RETURN"))
	private void projecte$keepRemainingItemData(RecipeType<?> type, Container inv, Level level, CallbackInfoReturnable<NonNullList<ItemStack>> cir) {
		NonNullList<ItemStack> remaining = cir.getReturnValue();
		int size = Math.min(remaining.size(), inv.getContainerSize());
		for (int i = 0; i < size; i++) {
			ItemStack input = inv.getItem(i);
			if (!input.isEmpty() && input.getItem().hasCraftingRemainingItem()) {
				remaining.set(i, input.copy());
			}
		}
	}
}
