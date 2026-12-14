package moze_intel.projecte.gameObjs.items.armor;

import java.util.List;
import java.util.function.Consumer;
import moze_intel.projecte.utils.WorldHelper;
import moze_intel.projecte.utils.text.PELang;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class GemLegs extends GemArmorBase {

	public GemLegs(Properties props) {
		super(ArmorType.LEGGINGS, props);
	}

	@Override
	public void appendHoverText(@NotNull ItemStack stack, @NotNull Item.TooltipContext context, @NotNull TooltipDisplay tooltipDisplay, @NotNull Consumer<Component> tooltip, @NotNull TooltipFlag flags) {
		super.appendHoverText(stack, context, tooltipDisplay, tooltip, flags);
		tooltip.accept(PELang.GEM_LORE_LEGS.translate());
	}

	@Override
	public void inventoryTick(@NotNull ItemStack stack, @NotNull ServerLevel level, @NotNull Entity entity, @NotNull EquipmentSlot slot) {
		super.inventoryTick(stack, level, entity, slot);
		//26.3: Item#inventoryTick is server side only, the client movement code lives in GemArmorClientTick
		if (entity instanceof Player player && isEquipped(stack, player)) {
			if (player.isSecondaryUseActive()) {
				WorldHelper.repelEntitiesSWRG(level, player.getBoundingBox().inflate(3.5), player);
				if (!level.isClientSide() && player.getDeltaMovement().y() < -0.08) {
					for (Entity e : player.level().getEntities(player,
							player.getBoundingBox().move(player.getDeltaMovement()).inflate(2.0D),
							ent -> ent.isAlive() && ent.isPickable() && ent instanceof LivingEntity
					)) {
						e.hurt(level.damageSources().playerAttack(player), (float) -player.getDeltaMovement().y() * 6F);
					}
				}
			}
		}
	}
}
