package moze_intel.projecte.mixin;

import moze_intel.projecte.gameObjs.blocks.ProjectETNT;
import moze_intel.projecte.utils.BurningTntTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric has no {@code TntBlock.onCaughtFire} hook (NeoForge routes every ignition path through it, which the NeoForge version of {@link ProjectETNT} relies on).
 * In vanilla, fire spread that reaches a TNT block is hard-coded in {@link FireBlock#checkBurnOut} to call the static {@code TntBlock.prime}, which spawns a plain
 * vanilla {@code PrimedTnt} instead of the custom ProjectEF entity.
 *
 * <p>{@code checkBurnOut} removes the block <em>before</em> it calls {@code prime}, so {@link TntBlockMixin} cannot inspect the position anymore when {@code prime}
 * runs. This records the ProjectEF TNT before the removal so {@link TntBlockMixin} can pick it up.
 *
 * <p>Deliberately a plain {@code @Inject} pair rather than a {@code @Redirect} on the {@code prime} call: a redirect on an instruction that another mod also
 * redirects either fails to apply or silently replaces that mod's behaviour.
 */
@Mixin(FireBlock.class)
public abstract class FireBlockMixin {

	@Inject(method = "checkBurnOut", at = @At("HEAD"))
	private void projecte$captureBurningTnt(Level level, BlockPos pos, int chance, RandomSource random, int age, CallbackInfo ci) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof ProjectETNT tnt) {
			BurningTntTracker.begin(level, pos, tnt);
		}
	}

	@Inject(method = "checkBurnOut", at = @At("RETURN"))
	private void projecte$clearBurningTnt(Level level, BlockPos pos, int chance, RandomSource random, int age, CallbackInfo ci) {
		//Nothing consumed the record, meaning this position did not actually burn away this time
		BurningTntTracker.end(level, pos);
	}
}
