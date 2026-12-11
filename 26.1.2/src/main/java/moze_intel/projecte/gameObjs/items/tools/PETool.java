package moze_intel.projecte.gameObjs.items.tools;

import java.util.List;
import moze_intel.projecte.api.capabilities.item.IItemCharge;
import moze_intel.projecte.gameObjs.IMatterType;
import moze_intel.projecte.gameObjs.items.IBarHelper;
import moze_intel.projecte.gameObjs.registries.PEDataComponentTypes;
import moze_intel.projecte.utils.ToolHelper;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public abstract class PETool extends Item implements IItemCharge, IBarHelper {

	protected final IMatterType matterType;
	private final TagKey<Block> minesEfficiently;
	private final int numCharges;

	public PETool(IMatterType matterType, TagKey<Block> blocks, int numCharges, Properties props) {
		super(toolProperties(props, matterType, blocks));
		this.matterType = matterType;
		this.minesEfficiently = blocks;
		this.numCharges = numCharges;
	}

	/**
	 * Applies the shared components required by all of ProjectE's tools, including the tool rules that determine what the tool can mine and how fast.
	 */
	@NotNull
	public static Item.Properties toolProperties(@NotNull Item.Properties props, @NotNull IMatterType matterType, @NotNull TagKey<Block> minesEfficiently) {
		return props.component(PEDataComponentTypes.CHARGE.get(), 0)
				.component(PEDataComponentTypes.STORED_EMC.get(), 0L)
				.delayedComponent(DataComponents.TOOL, context -> new Tool(List.of(
						//26.3: deniesDrops has to come first, otherwise the mineable tag matches and the incorrect_for_* tag is ignored
						Tool.Rule.deniesDrops(context.getOrThrow(matterType.getIncorrectBlocksForDrops())),
						Tool.Rule.minesAndDrops(context.getOrThrow(minesEfficiently), matterType.getSpeed())
				), 1.0F, 1, true))
				.component(DataComponents.WEAPON, new Weapon(2));
	}

	/**
	 * Applies the shared components required by all of ProjectE's swords.
	 */
	@NotNull
	public static Item.Properties swordProperties(@NotNull Item.Properties props) {
		return props.component(PEDataComponentTypes.CHARGE.get(), 0)
				.component(PEDataComponentTypes.STORED_EMC.get(), 0L)
				.delayedComponent(DataComponents.TOOL, context -> new Tool(List.of(
						Tool.Rule.minesAndDrops(HolderSet.direct(Blocks.COBWEB.builtInRegistryHolder()), 15.0F),
						Tool.Rule.overrideSpeed(context.getOrThrow(BlockTags.SWORD_INSTANTLY_MINES), Float.MAX_VALUE),
						Tool.Rule.overrideSpeed(context.getOrThrow(BlockTags.SWORD_EFFICIENT), 1.5F)
				), 1.0F, 2, false))
				.component(DataComponents.WEAPON, new Weapon(1));
	}

	/**
	 * Creates the main hand attribute modifiers for a tool or sword made out of the given matter type.
	 */
	@NotNull
	public static ItemAttributeModifiers createAttributes(@NotNull IMatterType matterType, float attackDamage, float attackSpeed) {
		return ItemAttributeModifiers.builder()
				.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, attackDamage + matterType.getAttackDamageBonus(),
						AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
				.add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, attackSpeed, AttributeModifier.Operation.ADD_VALUE),
						EquipmentSlotGroup.MAINHAND)
				.build();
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
		return ToolHelper.getDestroySpeed(getShortCutDestroySpeed(stack, state), matterType, getCharge(stack));
	}

	/**
	 * Resolves the harvest check straight from the tags instead of only trusting the baked {@code DataComponents.TOOL}
	 * rule list, so a delayed component that never got baked cannot silently disable block drops.
	 */
	@Override
	public boolean isCorrectToolForDrops(@NotNull ItemStack stack, @NotNull BlockState state) {
		if (state.is(matterType.getIncorrectBlocksForDrops())) {
			return false;
		}
		if (state.is(minesEfficiently)) {
			return true;
		}
		return super.isCorrectToolForDrops(stack, state);
	}

	@Override
	public int getNumCharges(@NotNull ItemStack stack) {
		return numCharges;
	}

	/**
	 * Override this if we need to also include any "shortcuts" that specific vanilla tool types include for specific blocks/material types.
	 * <p>
	 * For example: Axes are "effective" on all types of wood, but do not automatically allow HARVESTING of all types of wood.
	 */
	protected float getShortCutDestroySpeed(@NotNull ItemStack stack, @NotNull BlockState state) {
		return super.getDestroySpeed(stack, state);
	}
}
