package moze_intel.projecte.emc.components.processor;

import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.components.DataComponentProcessor;
import moze_intel.projecte.api.proxy.IEMCProxy;
import moze_intel.projecte.config.PEConfigTranslations;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Range;

@DataComponentProcessor
public class ArmorTrimProcessor extends PersistentComponentProcessor<ArmorTrim> {

	@Override
	public String getName() {
		return PEConfigTranslations.DCP_ARMOR_TRIM.title();
	}

	@Override
	public String getTranslationKey() {
		return PEConfigTranslations.DCP_ARMOR_TRIM.getTranslationKey();
	}

	@Override
	public String getDescription() {
		return PEConfigTranslations.DCP_ARMOR_TRIM.tooltip();
	}

	@Override
	@Range(from = 0, to = Long.MAX_VALUE)
	public long recalculateEMC(@NotNull ItemInfo info, @Range(from = 1, to = Long.MAX_VALUE) long currentEMC, @NotNull ArmorTrim trim) throws ArithmeticException {
		//26.3: TrimMaterial has no ingredient(); find the item that provides this material
		Holder<Item> material = findMaterialItem(trim.material());
		long materialEmc = material == null ? 0 : IEMCProxy.INSTANCE.getValue(material);
		if (materialEmc == 0) {
			//The material for the trim doesn't have an EMC value, so there is no valid EMC value for the applied trim as a whole
			return 0;
		}
		//26.3: TrimPattern has no templateItem(); vanilla templates are named <pattern>_smithing_template
		Identifier patternId = trim.pattern().value().assetId();
		Item templateItem = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(patternId.getNamespace(), patternId.getPath() + "_smithing_template"));
		long templateEmc = templateItem == null ? 0 : IEMCProxy.INSTANCE.getValue(BuiltInRegistries.ITEM.wrapAsHolder(templateItem));
		if (templateEmc == 0) {
			//The template for the trim doesn't have an EMC value, and given the template is consumed: there is no valid EMC value for the applied trim as a whole
			return 0;
		}
		return Math.addExact(
				Math.addExact(currentEMC, materialEmc),
				templateEmc
		);
	}

	private static Holder<Item> findMaterialItem(Holder<net.minecraft.world.item.equipment.trim.TrimMaterial> material) {
		for (Item item : BuiltInRegistries.ITEM) {
			Holder<net.minecraft.world.item.equipment.trim.TrimMaterial> provided = item.getDefaultInstance().get(DataComponents.PROVIDES_TRIM_MATERIAL);
			if (provided != null && provided.value().equals(material.value())) {
				return BuiltInRegistries.ITEM.wrapAsHolder(item);
			}
		}
		return null;
	}

	@Override
	protected boolean validItem(@NotNull ItemInfo info) {
		return info.getItem().is(ItemTags.TRIMMABLE_ARMOR);
	}

	@Override
	protected boolean shouldPersist(@NotNull ItemInfo info, @NotNull ArmorTrim component) {
		return true;
	}

	@Override
	protected DataComponentType<ArmorTrim> getComponentType(@NotNull ItemInfo info) {
		return DataComponents.TRIM;
	}
}
