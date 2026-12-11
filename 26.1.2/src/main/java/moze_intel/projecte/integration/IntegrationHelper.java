package moze_intel.projecte.integration;

import moze_intel.projecte.api.item_handlers.IItemHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * Hook point for optional mod integrations.
 * <p>
 * Note: the accessory-slot (Trinkets/Curios) and recipe-viewer (JEI/EMI/REI) integrations of the 1.21.1 edition are not part of the 26.3 build yet; the accessor
 * methods stay so that gameplay code keeps compiling and simply degrades to "no accessory inventory".
 */
public class IntegrationHelper {

	public static final String TRINKETS_MODID = "trinkets";
	public static final String EMI_MODID = "emi";
	public static final String JEI_MODID = "jei";
	public static final String REI_MODID = "roughlyenoughitems";

	/**
	 * Called during common mod init to hook up any loaded optional integrations.
	 */
	public static void init() {
	}

	/**
	 * Gets the accessory (trinkets) inventory of the given player, or null if the trinkets mod is not loaded.
	 */
	@Nullable
	public static IItemHandler getCuriosInventory(Player player) {
		return null;
	}

	/**
	 * Registers the accessory (trinkets) capability for the given item when the trinkets mod is loaded.
	 */
	public static void registerCuriosCapability(Item item) {
	}
}
