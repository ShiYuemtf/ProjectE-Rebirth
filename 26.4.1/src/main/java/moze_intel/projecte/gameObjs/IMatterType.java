package moze_intel.projecte.gameObjs;

import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public interface IMatterType {

	/**
	 * Gets the modifier applied by the item's charge level.
	 */
	float getChargeModifier();

	/**
	 * Gets the tier of this matter type, used for tool level comparisons.
	 */
	int getMatterTier();

	/**
	 * Gets the mining efficiency of this matter type.
	 */
	float getSpeed();

	/**
	 * Gets the bonus attack damage of this matter type.
	 */
	float getAttackDamageBonus();

	/**
	 * Gets the blocks that tools made of this matter type are unable to correctly harvest.
	 */
	TagKey<Block> getIncorrectBlocksForDrops();
}
