package moze_intel.projecte.integration.trinkets;

import eu.pb4.trinkets.api.TrinketInventory;
import java.util.List;
import moze_intel.projecte.api.item_handlers.IItemHandlerModifiable;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Exposes a player's Trinkets inventories as a ProjectE {@link IItemHandlerModifiable} so the loader-neutral
 * curio-polling helpers (fuel consumption, the Repair Talisman, hotbar-or-accessory ability checks) can see worn
 * accessories. Slots map one-to-one onto the underlying {@link TrinketInventory} containers, so the stacks returned by
 * {@link #getStackInSlot(int)} are the live worn stacks. Callers that mutate one in place must call
 * {@link #markSlotChanged(int)} afterwards, otherwise the change never reaches the client.
 */
public class TrinketItemHandler implements IItemHandlerModifiable {

	//TrinketInventory extends Container, whose setChanged() is a no-op for trinkets; writing through Container#setItem
	//goes to TrinketInventoryImpl#setItem, which flags the attachment for a sync packet. Re-setting the current stack is
	//the public way to reach that flag, since the interface exposes no markUpdate().
	private final TrinketInventory[] slotInventory;
	private final int[] slotLocalIndex;

	public TrinketItemHandler(List<TrinketInventory> inventories) {
		int size = 0;
		for (TrinketInventory inventory : inventories) {
			size += inventory.getContainerSize();
		}
		this.slotInventory = new TrinketInventory[size];
		this.slotLocalIndex = new int[size];
		int slot = 0;
		for (TrinketInventory inventory : inventories) {
			for (int local = 0, count = inventory.getContainerSize(); local < count; local++) {
				slotInventory[slot] = inventory;
				slotLocalIndex[slot] = local;
				slot++;
			}
		}
	}

	@Override
	public int getSlots() {
		return slotInventory.length;
	}

	@NotNull
	@Override
	public ItemStack getStackInSlot(int slot) {
		validateSlotIndex(slot);
		return slotInventory[slot].getItem(slotLocalIndex[slot]);
	}

	@Override
	public void setStackInSlot(int slot, @NotNull ItemStack stack) {
		validateSlotIndex(slot);
		TrinketInventory inventory = slotInventory[slot];
		inventory.setItem(slotLocalIndex[slot], stack);
	}

	@NotNull
	@Override
	public ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
		if (stack.isEmpty()) {
			return ItemStack.EMPTY;
		} else if (!isItemValid(slot, stack)) {
			return stack;
		}
		validateSlotIndex(slot);
		TrinketInventory inventory = slotInventory[slot];
		int local = slotLocalIndex[slot];
		ItemStack existing = inventory.getItem(local);
		int limit = Math.min(getSlotLimit(slot), stack.getMaxStackSize());
		if (!existing.isEmpty()) {
			if (!ItemStack.isSameItemSameComponents(stack, existing)) {
				return stack;
			}
			limit -= existing.getCount();
		}
		if (limit <= 0) {
			return stack;
		}
		boolean reachedLimit = stack.getCount() > limit;
		if (!simulate) {
			if (existing.isEmpty()) {
				inventory.setItem(local, reachedLimit ? stack.copyWithCount(limit) : stack.copy());
			} else {
				existing.grow(reachedLimit ? limit : stack.getCount());
			}
			sync(inventory, local);
		}
		return reachedLimit ? stack.copyWithCount(stack.getCount() - limit) : ItemStack.EMPTY;
	}

	@NotNull
	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		if (amount == 0) {
			return ItemStack.EMPTY;
		}
		validateSlotIndex(slot);
		TrinketInventory inventory = slotInventory[slot];
		int local = slotLocalIndex[slot];
		ItemStack existing = inventory.getItem(local);
		if (existing.isEmpty()) {
			return ItemStack.EMPTY;
		}
		int toExtract = Math.min(amount, existing.getMaxStackSize());
		if (existing.getCount() <= toExtract) {
			if (!simulate) {
				inventory.setItem(local, ItemStack.EMPTY);
			}
			return existing.copy();
		}
		if (!simulate) {
			inventory.setItem(local, existing.copyWithCount(existing.getCount() - toExtract));
		}
		return existing.copyWithCount(toExtract);
	}

	@Override
	public int getSlotLimit(int slot) {
		//1.21.1 used Item.ABSOLUTE_MAX_STACK_SIZE; the constant moved in 26.x and 99 is its value.
		return 99;
	}

	@Override
	public boolean isItemValid(int slot, @NotNull ItemStack stack) {
		return true;
	}

	@Override
	public void markSlotChanged(int slot) {
		validateSlotIndex(slot);
		sync(slotInventory[slot], slotLocalIndex[slot]);
	}

	private static void sync(TrinketInventory inventory, int local) {
		//Container#setChanged is a no-op on TrinketInventory and will not sync; re-setting the current stack reaches
		//TrinketInventoryImpl#setItem, which marks the attachment for an update instead.
		inventory.setItem(local, inventory.getItem(local));
	}

	private void validateSlotIndex(int slot) {
		if (slot < 0 || slot >= slotInventory.length) {
			throw new IndexOutOfBoundsException("Slot " + slot + " not in valid range - [0," + slotInventory.length + ")");
		}
	}
}
