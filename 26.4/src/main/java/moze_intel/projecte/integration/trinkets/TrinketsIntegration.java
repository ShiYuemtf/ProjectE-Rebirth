package moze_intel.projecte.integration.trinkets;

import eu.pb4.trinkets.api.TrinketAttachment;
import eu.pb4.trinkets.api.TrinketInventory;
import eu.pb4.trinkets.api.TrinketsApi;
import eu.pb4.trinkets.api.callback.TrinketCallback;
import java.util.ArrayList;
import java.util.List;
import moze_intel.projecte.api.item_handlers.IItemHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * Trinkets (Trinkets Updated) specific bridge. This class is only classloaded once the trinkets mod is confirmed present
 * (the calls are guarded in {@link moze_intel.projecte.integration.IntegrationHelper}), so ProjectE keeps loading fine
 * without trinkets.
 */
public final class TrinketsIntegration {

	private static final ProjectETrinket PROJECTE_TRINKET = new ProjectETrinket();

	private TrinketsIntegration() {
	}

	public static void registerTrinket(Item item) {
		TrinketCallback.setCallback(item, PROJECTE_TRINKET);
	}

	@Nullable
	public static IItemHandler getInventory(LivingEntity entity) {
		TrinketAttachment attachment = TrinketsApi.getAttachment(entity);
		if (attachment == null) {
			return null;
		}
		List<TrinketInventory> inventories = new ArrayList<>(attachment.getInventories().values());
		return inventories.isEmpty() ? null : new TrinketItemHandler(inventories);
	}
}
