package moze_intel.projecte.mixin;

import moze_intel.projecte.gameObjs.items.ICraftingCatalyst;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public abstract class ItemMixin {

	/**
	 * ProjectE's catalysts (philosopher's stone, evertide/volcanite amulets, arcana/zero rings) must stay in the crafting grid. 1.21.1 overrode
	 * hasCraftingRemainingItem/getCraftingRemainingItem per item and returned stack.copy(), but 26.3 collapsed both into this final method that has no stack
	 * parameter. The self-referencing template also cannot be built in the item constructor because the intrusive registry holder is unbound until registration,
	 * so it is built lazily here instead. This injects at RETURN instead of overwriting the method so that other mods mixing into the same method keep working.
	 */
	@Inject(method = "getCraftingRemainder", at = @At("RETURN"), cancellable = true)
	private void projecte$catalystRemainder(CallbackInfoReturnable<ItemStackTemplate> cir) {
		if ((Object) this instanceof ICraftingCatalyst catalyst) {
			cir.setReturnValue(new ItemStackTemplate(((Item) catalyst).builtInRegistryHolder(), 1, DataComponentPatch.EMPTY));
		}
	}
}
