package moze_intel.projecte.gameObjs.items.tools;

import java.util.List;
import moze_intel.projecte.api.capabilities.item.IItemCharge;
import moze_intel.projecte.gameObjs.IMatterType;
import moze_intel.projecte.gameObjs.PETags;
import moze_intel.projecte.gameObjs.items.IBarHelper;
import moze_intel.projecte.gameObjs.registries.PEDataComponentTypes;
import moze_intel.projecte.utils.ItemHelper;
import moze_intel.projecte.utils.ToolHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class PEShears extends ShearsItem implements IItemCharge, IBarHelper {

	private final IMatterType matterType;
	private final int numCharges;

	public PEShears(IMatterType matterType, int numCharges, Properties props) {
		super(props.component(PEDataComponentTypes.CHARGE.get(), 0)
						.component(PEDataComponentTypes.STORED_EMC.get(), 0L)
						.delayedComponent(DataComponents.TOOL, context -> new Tool(List.of(
								//26.3: deniesDrops has to come first so the incorrect_for_* tags are respected
								Tool.Rule.deniesDrops(context.getOrThrow(matterType.getIncorrectBlocksForDrops())),
								Tool.Rule.minesAndDrops(context.getOrThrow(PETags.Blocks.MINEABLE_WITH_PE_SHEARS), matterType.getSpeed()),
								Tool.Rule.overrideSpeed(context.getOrThrow(BlockTags.LEAVES), 15.0F),
								Tool.Rule.overrideSpeed(context.getOrThrow(BlockTags.WOOL), 5.0F),
								Tool.Rule.overrideSpeed(HolderSet.direct(Blocks.VINE.builtInRegistryHolder(), Blocks.GLOW_LICHEN.builtInRegistryHolder()), 2.0F)
						), 1.0F, 1, true))
		);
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
		return ToolHelper.getDestroySpeed(super.getDestroySpeed(stack, state), matterType, getCharge(stack));
	}

	/**
	 * Same tag based fallback as {@link PETool}, so shears keep dropping blocks even if the delayed
	 * {@code DataComponents.TOOL} component was never baked.
	 */
	@Override
	public boolean isCorrectToolForDrops(@NotNull ItemStack stack, @NotNull BlockState state) {
		if (state.is(matterType.getIncorrectBlocksForDrops())) {
			return false;
		}
		if (state.is(PETags.Blocks.MINEABLE_WITH_PE_SHEARS) || state.is(BlockTags.LEAVES) || state.is(BlockTags.WOOL)) {
			return true;
		}
		return super.isCorrectToolForDrops(stack, state);
	}

	@Override
	public int getNumCharges(@NotNull ItemStack stack) {
		return numCharges;
	}

	@NotNull
	@Override
	public InteractionResult use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
		return ItemHelper.actionResultFromType(ToolHelper.shearEntityAOE(player, hand, 0), player.getItemInHand(hand));
	}

	@NotNull
	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		if (player != null) {
			Level level = context.getLevel();
			BlockState state = level.getBlockState(context.getClickedPos());
			if (state.is(BlockTags.LEAVES)) {
				//Mass clear leaves
				InteractionResult result = ToolHelper.clearTagAOE(level, player, context.getHand(), context.getItemInHand(), 0, BlockTags.LEAVES);
				if (result.consumesAction()) {
					//26.3: report the result, otherwise the client falls through to use() and shears every nearby entity as well
					return result;
				}
			}
		}
		//26.3: keeps ShearsItem's growing plant (kelp/twisting vines) behaviour
		return super.useOn(context);
	}
}