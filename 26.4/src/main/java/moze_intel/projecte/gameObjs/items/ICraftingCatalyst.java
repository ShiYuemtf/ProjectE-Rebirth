package moze_intel.projecte.gameObjs.items;

/**
 * Marker for items that act as a crafting catalyst: they stay in the crafting grid instead of being consumed.
 * <p>
 * 1.21.1 gave items {@code hasCraftingRemainingItem}/{@code getCraftingRemainingItem(ItemStack)}, so the remainder could be {@code stack.copy()} and keep
 * per-stack state (charge, mode, ...). 26.3 replaced both with a single {@code final} {@code Item#getCraftingRemainder()} that has no access to the stack, so
 * the remainder is a fixed {@code ItemStackTemplate} and such state is not preserved. {@code ItemMixin} supplies that template for every implementor.
 */
public interface ICraftingCatalyst {
}
