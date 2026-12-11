package moze_intel.projecte.gameObjs.items.tools;

import net.minecraft.world.item.component.BlockTransformers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import moze_intel.projecte.api.capabilities.item.IItemCharge;
import moze_intel.projecte.gameObjs.IMatterType;
import moze_intel.projecte.gameObjs.items.IBarHelper;
import moze_intel.projecte.gameObjs.registries.PEDataComponentTypes;
import moze_intel.projecte.utils.ToolHelper;
import net.minecraft.core.Holder;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class PEHoe extends PETool implements IItemCharge, IBarHelper {

	private final IMatterType matterType;
	private final int numCharges;

	public PEHoe(IMatterType matterType, int numCharges, Properties props) {
		super(matterType, BlockTags.MINEABLE_WITH_HOE, numCharges, props.attributes(createAttributes(matterType, -matterType.getAttackDamageBonus(), matterType.getMatterTier()))
				.delayedComponent(DataComponents.BLOCK_TRANSFORMER, context -> context.getOrThrow(BlockTransformers.HOE)));
		this.matterType = matterType;
		this.numCharges = numCharges;
	}

	@Override
	public boolean isBarVisible(@NotNull ItemStack stack) {
		return true;
	}

	@Override
	public float getWidthForBar(ItemStack stack) {
		return 1 - getChargePercent(stack);
	}

	@Override
	public int getBarWidth(@NotNull ItemStack stack) {
		return getScaledBarWidth(stack);
	}

	@Override
	public int getBarColor(@NotNull ItemStack stack) {
		return getColorForBar(stack);
	}

	@Override
	public float getDestroySpeed(@NotNull ItemStack stack, @NotNull BlockState state) {
		return super.getDestroySpeed(stack, state); //26.3: PETool already applies the charge modifier
	}

	@Override
	public int getNumCharges(@NotNull ItemStack stack) {
		return numCharges;
	}

	@NotNull
	@Override
	public InteractionResult useOn(@NotNull UseOnContext context) {
		BlockState clickedState = context.getLevel().getBlockState(context.getClickedPos());
		if (clickedState.is(Blocks.ROOTED_DIRT)) {
			//26.3: only the vanilla transformer knows to drop hanging roots for rooted dirt, so let it handle the clicked block
			InteractionResult vanillaResult = super.useOn(context);
			if (vanillaResult.consumesAction()) {
				return vanillaResult;
			}
		}
		InteractionResult result = ToolHelper.tillAOE(context, clickedState, 0);
		if (result.consumesAction()) {
			return result;
		}
		//26.3: fall back to the vanilla BLOCK_TRANSFORMER so modded turns_into_farmland blocks work too
		return super.useOn(context);
	}
}