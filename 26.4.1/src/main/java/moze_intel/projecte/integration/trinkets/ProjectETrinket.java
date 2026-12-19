package moze_intel.projecte.integration.trinkets;

import eu.pb4.trinkets.api.TrinketSlotAccess;
import eu.pb4.trinkets.api.callback.TrinketCallback;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Shared {@link TrinketCallback} behavior registered for every ProjectE accessory. Its whole job is forwarding the
 * trinket tick to {@link net.minecraft.world.item.Item#inventoryTick}, which is what drives the accessories' passive
 * abilities. Everything else keeps the default trinket behavior.
 */
public class ProjectETrinket implements TrinketCallback {

	/**
	 * Trinkets keeps worn stacks in an attachment backed {@link eu.pb4.trinkets.api.TrinketInventory} rather than the
	 * player's {@link net.minecraft.world.entity.player.Inventory}, so vanilla never calls
	 * {@link net.minecraft.world.item.Item#inventoryTick} for them. Forward the trinket tick to it so the accessories'
	 * passive abilities keep working while worn, matching the behavior they have in the hotbar.
	 * <p>
	 * {@link EquipmentSlot#MAINHAND} is passed as the slot because it satisfies
	 * {@link moze_intel.projecte.gameObjs.items.ItemPE#hotBarOrOffHand(EquipmentSlot)}. No ProjectE accessory uses the
	 * slot argument for anything besides that check.
	 * <p>
	 * 26.x only calls {@code inventoryTick} for server levels, and Trinkets ticks worn stacks on both sides, so the
	 * client side pass is skipped instead of calling the method with a client level it does not accept.
	 */
	@Override
	public void tick(ItemStack stack, TrinketSlotAccess slot, LivingEntity entity) {
		Level level = entity.level();
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		//Worn stacks are live references, and mutating one (draining EMC, toggling active, repairing) does not by
		//itself sync to the client the way a vanilla inventory slot would. Flag the inventory when the tick changed
		//something so trinkets pushes the update.
		ItemStack before = stack.copy();
		stack.getItem().inventoryTick(stack, serverLevel, entity, EquipmentSlot.MAINHAND);
		if (!ItemStack.matches(before, stack)) {
			slot.set(stack);
		}
	}
}
