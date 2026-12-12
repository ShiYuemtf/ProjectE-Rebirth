package moze_intel.projecte.integration;

import moze_intel.projecte.api.item_handlers.IItemHandler;
import moze_intel.projecte.integration.trinkets.TrinketsIntegration;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * Hook point for optional mod integrations.
 * <p>
 * The accessory-slot integration targets Trinkets Updated, whose mod id is {@code trinkets_updated} but which declares
 * {@code trinkets} in its provides block, so both ids are checked. The recipe-viewer (JEI/EMI/REI) integrations of the
 * 1.21.1 edition are not part of the 26.3 build yet; their accessor methods are not needed here.
 */
public class IntegrationHelper {

	public static final String TRINKETS_MODID = "trinkets";
	public static final String TRINKETS_UPDATED_MODID = "trinkets_updated";
	public static final String EMI_MODID = "emi";
	public static final String JEI_MODID = "jei";
	public static final String REI_MODID = "roughlyenoughitems";

	private static final boolean TRINKETS_LOADED = FabricLoader.getInstance().isModLoaded(TRINKETS_MODID)
			|| FabricLoader.getInstance().isModLoaded(TRINKETS_UPDATED_MODID);

	/**
	 * Called during common mod init to hook up any loaded optional integrations.
	 * <p>
	 * The trinkets accessories are registered per-item via {@link #registerCuriosCapability(Item)} during item
	 * registration.
	 */
	public static void init() {
	}

	/**
	 * Gets the accessory (trinkets) inventory of the given player, or null if the trinkets mod is not loaded.
	 */
	@Nullable
	public static IItemHandler getCuriosInventory(Player player) {
		if (TRINKETS_LOADED) {
			return TrinketsIntegration.getInventory(player);
		}
		return null;
	}

	/**
	 * Registers the accessory (trinkets) capability for the given item when the trinkets mod is loaded.
	 */
	public static void registerCuriosCapability(Item item) {
		if (TRINKETS_LOADED) {
			TrinketsIntegration.registerTrinket(item);
		}
	}
}
