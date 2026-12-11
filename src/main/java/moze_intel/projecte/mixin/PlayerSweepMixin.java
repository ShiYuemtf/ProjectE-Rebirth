package moze_intel.projecte.mixin;

import moze_intel.projecte.api.capabilities.item.IItemCharge;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Player.class)
public class PlayerSweepMixin {

	//上游走 IForgeItem#getSweepHitBox，Fabric 没有这个钩子；vanilla 把横扫框写死成目标框 inflate(1.0, 0.25, 1.0)
	//charge 为 n 时上游是 inflate(n, n/4, n)，这里补上差值即可
	@ModifyArg(method = "attack(Lnet/minecraft/world/entity/Entity;)V", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"), index = 1)
	private AABB projecte$widenSweepBox(AABB box) {
		ItemStack stack = ((Player) (Object) this).getItemInHand(InteractionHand.MAIN_HAND);
		if (stack.getItem() instanceof IItemCharge chargeItem) {
			int charge = chargeItem.getCharge(stack);
			if (charge > 1) {
				double extra = charge - 1.0D;
				return box.inflate(extra, extra / 4.0D, extra);
			}
		}
		return box;
	}
}
