package moze_intel.projecte.gameObjs.registries;

import java.util.EnumMap;
import java.util.Map;
import moze_intel.projecte.PECore;
import moze_intel.projecte.api.ProjectEAPI;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

/**
 * Armor materials for ProjectE's armor sets.
 *
 * <p>Since 1.21.2 vanilla's armor materials are no longer registry entries, they are plain records stored in the item's properties. As such these are simple constants
 * rather than deferred registry holders.</p>
 */
public class PEArmorMaterials {

	private PEArmorMaterials() {
	}

	private static final Map<ArmorType, Integer> DIAMOND_RESISTANCES = makeDefense(3, 6, 8, 3, 11);

	private static Map<ArmorType, Integer> makeDefense(int boots, int legs, int chest, int helm, int body) {
		Map<ArmorType, Integer> map = new EnumMap<>(ArmorType.class);
		map.put(ArmorType.BOOTS, boots);
		map.put(ArmorType.LEGGINGS, legs);
		map.put(ArmorType.CHESTPLATE, chest);
		map.put(ArmorType.HELMET, helm);
		map.put(ArmorType.BODY, body);
		return map;
	}

	private static ResourceKey<EquipmentAsset> equipmentAsset(String name) {
		return ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath(ProjectEAPI.PROJECTE_MODID, name));
	}

	public static final ArmorMaterial DARK_MATTER = new ArmorMaterial(
			//Zero durability so that the armor is unbreakable
			0, DIAMOND_RESISTANCES, 10, SoundEvents.ARMOR_EQUIP_NETHERITE, 2, 0.1F, ItemTags.REPAIRS_NETHERITE_ARMOR, equipmentAsset("dark_matter")
	);
	public static final ArmorMaterial RED_MATTER = new ArmorMaterial(
			0, DIAMOND_RESISTANCES, 10, SoundEvents.ARMOR_EQUIP_NETHERITE, 2, 0.2F, ItemTags.REPAIRS_NETHERITE_ARMOR, equipmentAsset("red_matter")
	);
	public static final ArmorMaterial GEM_ARMOR = new ArmorMaterial(
			0, DIAMOND_RESISTANCES, 10, SoundEvents.ARMOR_EQUIP_NETHERITE, 2, 0.25F, ItemTags.REPAIRS_NETHERITE_ARMOR, equipmentAsset("gem_armor")
	);
}
