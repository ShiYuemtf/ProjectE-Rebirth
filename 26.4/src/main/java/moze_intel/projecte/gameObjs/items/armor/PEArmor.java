package moze_intel.projecte.gameObjs.items.armor;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;

public abstract class PEArmor extends Item {

	protected final ArmorType armorType;
	private final ArmorMaterial material;

	protected PEArmor(ArmorMaterial material, ArmorType armorType, Properties props) {
		this(material, armorType, props, material.createAttributes(armorType));
	}

	protected PEArmor(ArmorMaterial material, ArmorType armorType, Properties props, ItemAttributeModifiers attributes) {
		//26.3: humanoidArmor() always sets MAX_DAMAGE, and our materials use durability 0 so the armor never breaks.
		//That makes ItemStack#isBroken() return true (damage 0 >= max damage 0), which makes LivingEntity#collectEquipmentChanges
		//skip the whole attribute modifier pass -> no armor points, no toughness, no speed bonus. UNBREAKABLE flips isDamageableItem()
		//to false and restores the modifiers while still keeping the armor indestructible.
		//The attributes are passed in explicitly because humanoidArmor() overwrites ATTRIBUTE_MODIFIERS with the bare material
		//attributes, and anything added later through ItemStack#set only lands after an equipment-change re-scan.
		super(props.humanoidArmor(material, armorType).component(DataComponents.UNBREAKABLE, Unit.INSTANCE).attributes(attributes));
		this.armorType = armorType;
		this.material = material;
	}

	/**
	 * The armor material this piece was built from, used to tell whether two pieces belong to the same set (see {@link #isWearingFullSet(Player)}).
	 */
	public ArmorMaterial getArmorMaterial() {
		return material;
	}

	/**
	 * Checks whether the player wears a complete set of this exact armor material. 26.3 dropped the vanilla knockback immunity armor used to get, so the full set grants it
	 * through {@link moze_intel.projecte.mixin.LivingEntityMixin} instead.
	 */
	public boolean isWearingFullSet(Player player) {
		int pieces = 0;
		for (EquipmentSlot slot : ARMOR_SLOTS) {
			ItemStack stack = player.getItemBySlot(slot);
			if (stack.getItem() instanceof PEArmor armor && armor.material == material) {
				pieces++;
			}
		}
		return pieces == ARMOR_SLOTS.size();
	}

	private static final List<EquipmentSlot> ARMOR_SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

	/**
	 * Minimum percent damage will be reduced to if the full set is worn
	 */
	public abstract float getFullSetBaseReduction();

	/**
	 * Gets the max damage that a piece of this armor in a given slot can absorb of a specific type.
	 *
	 * @apiNote A value of zero means that there is no special bonus blocking powers for that damage type, and the piece's base reduction will be get used instead by the
	 * damage calculation event.
	 */
	public abstract float getMaxDamageAbsorb(ArmorType type, DamageSource source);

	public ReductionInfo getReductionInfo(DamageSource source) {
		float maxDamageAbsorb = getMaxDamageAbsorb(armorType, source);
		float fullSetReduction = getFullSetBaseReduction();
		if (maxDamageAbsorb > 0 && fullSetReduction > 0) {
			float pieceEffectiveness = getPieceEffectiveness(armorType);
			return new ReductionInfo(fullSetReduction * pieceEffectiveness, maxDamageAbsorb * pieceEffectiveness);
		}
		return ReductionInfo.ZERO;
	}

	/**
	 * Gets the overall effectiveness of a given slots piece.
	 */
	public float getPieceEffectiveness(ArmorType type) {
		if (type == ArmorType.BOOTS || type == ArmorType.HELMET) {
			return 0.2F;
		} else if (type == ArmorType.CHESTPLATE || type == ArmorType.LEGGINGS) {
			return 0.3F;
		}
		return 0;
	}

	protected boolean isEquipped(ItemStack stack, Player player) {
		return player.getItemBySlot(armorType.getSlot()) == stack;
	}

	public record ReductionInfo(float percentReduced, float maxDamagedAbsorbed) {

		public static final ReductionInfo ZERO = new ReductionInfo(0, 0);

		public ReductionInfo add(ReductionInfo other) {
			if (this == ZERO) {
				return other;
			} else if (other == ZERO) {
				return this;
			}
			return new ReductionInfo(percentReduced + other.percentReduced, maxDamagedAbsorbed + other.maxDamagedAbsorbed);
		}
	}
}
