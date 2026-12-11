package moze_intel.projecte.gameObjs.items;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import moze_intel.projecte.capability.ItemCapability;
import moze_intel.projecte.capability.ItemCapabilityWrapper;
import moze_intel.projecte.utils.Constants;
import moze_intel.projecte.utils.EMCHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import moze_intel.projecte.platform.capability.ICapabilityProvider;
import moze_intel.projecte.platform.misc.ModList;
import org.jetbrains.annotations.Range;
import moze_intel.projecte.platform.capability.ICapabilityProviderItem;

public class ItemPE extends Item implements ICapabilityProviderItem {

	/**
	 * Pseudo inventory slot handed to {@link Item#inventoryTick} for stacks that tick from a Trinkets slot. Trinkets calls the tick with
	 * {@link net.minecraft.world.entity.player.Inventory#SLOT_OFFHAND} (40), which every ProjectE accessory rejects because it only ticks from the hotbar.
	 */
	public static final int TRINKET_SLOT = -1;

	/**
	 * The slot vanilla hands to {@link Item#inventoryTick} for the offhand stack: {@code items.size() (36) + armor.size() (4)}. Upstream only accepted the
	 * hotbar, so a ring held in the offhand sat inert; accepting it costs nothing and removes a silent "the ring is equipped but nothing happens" case.
	 */
	public static final int OFFHAND_SLOT = 40;

	/**
	 * True when {@code invSlot} is a slot an accessory should run its passive tick from. Vanilla only ticks hotbar items; the trinkets bridge passes
	 * {@link #TRINKET_SLOT} instead.
	 */
	public static boolean isActiveSlot(int invSlot) {
		return invSlot == TRINKET_SLOT || invSlot == OFFHAND_SLOT || invSlot < Inventory.getSelectionSize();
	}

	private final List<Supplier<ItemCapability<?>>> supportedCapabilities = new ArrayList<>();

	public ItemPE(Properties props) {
		super(props);
	}

	protected void addItemCapability(Supplier<ItemCapability<?>> capabilitySupplier) {
		supportedCapabilities.add(capabilitySupplier);
	}

	protected void addItemCapability(String modid, Supplier<Supplier<ItemCapability<?>>> capabilitySupplier) {
		if (ModList.get().isLoaded(modid)) {
			supportedCapabilities.add(capabilitySupplier.get());
		}
	}

	public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
		if (oldStack.getItem() != newStack.getItem()) {
			return true;
		}
		if (oldStack.hasTag() && newStack.hasTag()) {
			CompoundTag newTag = newStack.getOrCreateTag();
			CompoundTag oldTag = oldStack.getOrCreateTag();
			boolean diffActive = oldTag.contains(Constants.NBT_KEY_ACTIVE) && newTag.contains(Constants.NBT_KEY_ACTIVE)
								 && !oldTag.get(Constants.NBT_KEY_ACTIVE).equals(newTag.get(Constants.NBT_KEY_ACTIVE));
			boolean diffMode = oldTag.contains(Constants.NBT_KEY_MODE) && newTag.contains(Constants.NBT_KEY_MODE)
							   && !oldTag.get(Constants.NBT_KEY_MODE).equals(newTag.get(Constants.NBT_KEY_MODE));
			return diffActive || diffMode;
		}
		return false;
	}

	@Override
	public ICapabilityProvider initCapabilities(ItemStack stack, CompoundTag nbt) {
		if (supportedCapabilities.isEmpty()) {
			return null;
		}
		return new ItemCapabilityWrapper(stack, supportedCapabilities);
	}

	@Range(from = 0, to = Long.MAX_VALUE)
	public static long getEmc(ItemStack stack) {
		return stack.hasTag() ? stack.getTag().getLong(Constants.NBT_KEY_STORED_EMC) : 0;
	}

	public static void setEmc(ItemStack stack, @Range(from = 0, to = Long.MAX_VALUE) long amount) {
		setEmc(stack.getOrCreateTag(), amount);
	}

	public static void setEmc(CompoundTag nbt, @Range(from = 0, to = Long.MAX_VALUE) long amount) {
		nbt.putLong(Constants.NBT_KEY_STORED_EMC, amount);
	}

	public static void addEmcToStack(ItemStack stack, @Range(from = 0, to = Long.MAX_VALUE) long amount) {
		if (amount > 0) {
			setEmc(stack, getEmc(stack) + amount);
		}
	}

	public static void removeEmc(ItemStack stack, @Range(from = 0, to = Long.MAX_VALUE) long amount) {
		if (amount > 0) {
			setEmc(stack, Math.max(getEmc(stack) - amount, 0));
		}
	}

	public static boolean consumeFuel(Player player, ItemStack stack, long amount, boolean shouldRemove) {
		if (amount <= 0) {
			return true;
		}
		long current = getEmc(stack);
		if (current < amount) {
			long consume = EMCHelper.consumePlayerFuel(player, amount - current);
			if (consume == -1) {
				return false;
			}
			addEmcToStack(stack, consume);
		}
		if (shouldRemove) {
			removeEmc(stack, amount);
		}
		return true;
	}
}