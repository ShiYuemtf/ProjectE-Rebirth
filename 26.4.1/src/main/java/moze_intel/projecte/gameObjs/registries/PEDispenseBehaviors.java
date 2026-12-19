package moze_intel.projecte.gameObjs.registries;

import java.util.List;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

/**
 * 26.4 dispenser behavior is data driven: an item points at a {@code dispense_behavior} list through
 * {@code Item.Properties#dispensed}, and the list itself comes from a datapack json
 * ({@code data/projecte/dispense_behavior/<name>.json}). See the four resources shipped in this mod.
 */
public final class PEDispenseBehaviors {

	public static final ResourceKey<List<DispenseBehavior>> SHEARS = key("shears");
	public static final ResourceKey<List<DispenseBehavior>> IGNITION = key("ignition");
	public static final ResourceKey<List<DispenseBehavior>> NOVA_TNT = key("nova_tnt");
	public static final ResourceKey<List<DispenseBehavior>> EVERTIDE = key("evertide");

	private static ResourceKey<List<DispenseBehavior>> key(String name) {
		return ResourceKey.create(Registries.DISPENSE_BEHAVIOR, Identifier.fromNamespaceAndPath("projecte", name));
	}

	private PEDispenseBehaviors() {
	}
}
