package moze_intel.projecte.gameObjs.blocks;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Implemented by blocks whose item form should append extra tooltip lines.
 *
 * <p>26.3 removed {@code Block#appendHoverText}, so the tooltip now has to be provided by the block item; see
 * {@link moze_intel.projecte.gameObjs.items.PEBlockItem}.</p>
 */
public interface IBlockTooltipProvider {

	void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay tooltipDisplay, Consumer<Component> tooltip, TooltipFlag flags);
}
