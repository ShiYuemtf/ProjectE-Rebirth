package moze_intel.projecte.mixin;

import moze_intel.projecte.handlers.InternalAbilities;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gives the water/lava walking players a real collision shape on top of a fluid, the same way {@code Strider} does.
 * <p>
 * {@code LiquidBlock#getCollisionShape} only ever consults {@code LivingEntity#getLiquidCollisionShape}, which returns {@code Shapes.empty()} for everything but a
 * strider. Zeroing the downward velocity from a tick handler (the 1.20.1 approach) is not enough here: without a shape the player is moved through the fluid by
 * gravity every frame and the surface has to be re-applied by hand, which is exactly the "sometimes it holds, sometimes it does not" behaviour.
 * <p>
 * The shape stops at the fluid's render height, so the feet rest on the visible surface instead of inside it. The vanilla {@code isAbove} check still guards it:
 * while the player is properly under the surface the shape is not applied, so swimming and diving are untouched.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityLiquidCollisionMixin {

	/**
	 * Source-block fluid height. Flowing fluids only reach this shape when their level is 0 (see {@code LiquidBlock#getCollisionShape}), which is the source case.
	 */
	private static final double FLUID_SURFACE = 0.875D;

	@Inject(method = "getLiquidCollisionShape", at = @At("HEAD"), cancellable = true)
	private void projecte$liquidCollisionShape(CallbackInfoReturnable<VoxelShape> cir) {
		if ((Object) this instanceof Player player && InternalAbilities.standsOnFluid(player)) {
			cir.setReturnValue(Block.column(16.0D, 0.0D, FLUID_SURFACE));
		}
	}
}
