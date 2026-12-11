package moze_intel.projecte.mixin;

import moze_intel.projecte.gameObjs.blocks.ProjectETNT;
import moze_intel.projecte.utils.BurningTntTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TntBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fabric has no {@code TntBlock.onCaughtFire} hook, so vanilla ignition paths that are not virtual methods on the block call the static {@code TntBlock.prime}
 * directly and spawn a plain vanilla {@code PrimedTnt} instead of the custom ProjectEF entity. The most notable one is the vanilla flint and steel dispenser
 * behaviour, which primes <em>before</em> removing the block.
 *
 * <p>Every such caller still has the block present at that point, so this catches them generically (including third party callers) by checking the block at the
 * position. The fire spread path in {@code FireBlock#checkBurnOut} removes the block <em>before</em> calling prime, so the state is already gone by then; that path
 * is covered by {@link FireBlockMixin} recording the block in {@link BurningTntTracker} ahead of time.
 */
@Mixin(TntBlock.class)
public abstract class TntBlockMixin {

	@Inject(method = "prime(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true)
	private static void projecte$explodeCustomTnt(Level level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		ProjectETNT tnt = BurningTntTracker.take(level, pos);
		if (tnt == null) {
			if (level.getBlockState(pos).getBlock() instanceof ProjectETNT block) {
				tnt = block;
			} else {
				return;
			}
		}
		if (!level.isClientSide()) {
			tnt.createAndAddEntity(level, pos, null);
		}
		cir.setReturnValue(true);
	}
}
