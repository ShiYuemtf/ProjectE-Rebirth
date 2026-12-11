package moze_intel.projecte.gameObjs.block_entities;

import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import moze_intel.projecte.api.item_handlers.IItemHandler;
import moze_intel.projecte.api.item_handlers.IItemHandlerModifiable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Interface for ProjectEF block entities that want to work with vanilla hoppers and modded pipes.
 * Implementations should delegate to their existing IItemHandler-based side inventory views.
 *
 * <p>Vanilla hoppers pass the indices returned by {@link #getSlotsForFace(Direction)} straight back into {@link #getItem(int)} /
 * {@link #setItem(int, ItemStack)}, and those operate on {@link #getFullHandler()}. The side views are slices of that same combined handler, so
 * {@link #getSideSlotOffset(Direction)} has to report where the slice starts; otherwise a hopper pointing at a side would read and write unrelated slots
 * (for example pulling from the input inventory of a collector instead of its upgrade slot).</p>
 */
public interface PEWorldlyContainer extends WorldlyContainer {

    /** Returns the full inventory handler (all slots combined). */
    IItemHandler getFullHandler();

    /** Returns the side-specific handler view for the given face. */
    IItemHandler getSideHandler(@Nullable Direction side);

    /**
     * @return the index inside {@link #getFullHandler()} of the first slot of {@link #getSideHandler(Direction)}.
     */
    default int getSideSlotOffset(@Nullable Direction side) {
        return 0;
    }

    @Override
    default int getContainerSize() {
        return getFullHandler().getSlots();
    }

    @Override
    default boolean isEmpty() {
        IItemHandler handler = getFullHandler();
        for (int i = 0, slots = handler.getSlots(); i < slots; i++) {
            if (!handler.getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    default ItemStack getItem(int slot) {
        return getFullHandler().getStackInSlot(slot);
    }

    @Override
    default ItemStack removeItem(int slot, int amount) {
        return getFullHandler().extractItem(slot, amount, false);
    }

    @Override
    default ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = getFullHandler().getStackInSlot(slot).copy();
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (getFullHandler() instanceof IItemHandlerModifiable modifiable) {
            modifiable.setStackInSlot(slot, ItemStack.EMPTY);
        }
        return stack;
    }

    @Override
    default void setItem(int slot, ItemStack stack) {
        if (getFullHandler() instanceof IItemHandlerModifiable modifiable) {
            modifiable.setStackInSlot(slot, stack);
        }
    }

    @Override
    default int getMaxStackSize() {
        return 64;
    }

    @Override
    default boolean stillValid(Player player) {
        return true;
    }

    @Override
    default int @NotNull [] getSlotsForFace(Direction side) {
        int offset = getSideSlotOffset(side);
        int count = getSideHandler(side).getSlots();
        int[] slots = new int[count];
        for (int i = 0; i < count; i++) {
            slots[i] = offset + i;
        }
        return slots;
    }

    @Override
    default void clearContent() {
        IItemHandler handler = getFullHandler();
        if (handler instanceof IItemHandlerModifiable modifiable) {
            for (int i = 0, slots = handler.getSlots(); i < slots; i++) {
                modifiable.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    @Override
    default boolean canPlaceItemThroughFace(int slot, @NotNull ItemStack stack, @Nullable Direction side) {
        IItemHandler handler = getSideHandler(side);
        int local = slot - getSideSlotOffset(side);
        return local >= 0 && local < handler.getSlots() && handler.insertItem(local, stack, true).getCount() < stack.getCount();
    }

    @Override
    default boolean canTakeItemThroughFace(int slot, @NotNull ItemStack stack, Direction side) {
        IItemHandler handler = getSideHandler(side);
        int local = slot - getSideSlotOffset(side);
        return local >= 0 && local < handler.getSlots() && !handler.extractItem(local, stack.getCount(), true).isEmpty();
    }
}
