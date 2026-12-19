package moze_intel.projecte.gameObjs.items;

import java.util.function.Consumer;
import moze_intel.projecte.gameObjs.blocks.IBlockTooltipProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

public class PEBlockItem extends BlockItem {

	public PEBlockItem(Block block, Item.Properties properties) {
		super(block, properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay tooltipDisplay, Consumer<Component> tooltip, TooltipFlag flags) {
		super.appendHoverText(stack, context, tooltipDisplay, tooltip, flags);
		if (getBlock() instanceof IBlockTooltipProvider provider) {
			provider.appendHoverText(stack, context, tooltipDisplay, tooltip, flags);
		}
	}
}
