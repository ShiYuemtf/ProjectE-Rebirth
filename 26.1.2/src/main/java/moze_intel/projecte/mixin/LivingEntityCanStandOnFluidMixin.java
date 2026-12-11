package moze_intel.projecte.mixin;

import moze_intel.projecte.handlers.InternalAbilities;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets the amulets and the gem armor opt a player out of fluid travel.
 * <p>
 * 26.3 routes all movement through {@code LivingEntity#shouldTravelInFluid}, which is
 * {@code isInLiquid() && isAffectedByFluids() && !canStandOnFluid(fluidState)}. While {@code canStandOnFluid} returns false the player is put through the swimming
 * physics - dragged to a crawl, pulled down, and unable to keep footing on the surface. The 1.20.1 original only zeroed the velocity from a tick handler and got away with
 * it because that version's fluid branch was far less punishing; here the branch has to be skipped outright, which is exactly what this override does.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityCanStandOnFluidMixin {

	@Inject(method = "canStandOnFluid", at = @At("HEAD"), cancellable = true)
	private void projecte$canStandOnFluid(FluidState fluid, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof Player player) {
			cir.setReturnValue(InternalAbilities.canStandOnFluid(player, fluid));
		}
	}
}
