package moze_intel.projecte.utils;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import moze_intel.projecte.gameObjs.blocks.ProjectETNT;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Shared state between {@link moze_intel.projecte.mixin.FireBlockMixin} and {@link moze_intel.projecte.mixin.TntBlockMixin}.
 *
 * <p>Vanilla fire spread ({@code FireBlock#checkBurnOut}) removes the block <em>before</em> it calls the static {@code TntBlock.prime}, so by the time {@code prime}
 * runs the position already holds air and the block can no longer be inspected. {@link moze_intel.projecte.mixin.FireBlockMixin} records the ProjectEF TNT it is about to burn here, and
 * {@link moze_intel.projecte.mixin.TntBlockMixin} picks that record up when {@code prime} is called for the same position.
 *
 * <p>Both mixins are plain {@code @Inject}s on purpose: an {@code @Redirect} on {@code FireBlock#checkBurnOut} (or on the {@code TntBlock.prime} call inside it)
 * would fail to apply, or silently win over, whenever another mod redirects the same instruction.
 */
public final class BurningTntTracker {

	/**
	 * Weak keys on the level so a world is never kept alive by this map. The inner map only ever holds the single position whose {@code checkBurnOut} call is on
	 * the stack, so it is emptied immediately by {@link #end(Level, BlockPos)}.
	 */
	private static final Map<Level, Map<BlockPos, ProjectETNT>> BURNING = new WeakHashMap<>();

	private BurningTntTracker() {
	}

	public static void begin(Level level, BlockPos pos, ProjectETNT tnt) {
		synchronized (BURNING) {
			BURNING.computeIfAbsent(level, ignored -> new HashMap<>()).put(pos, tnt);
		}
	}

	@Nullable
	public static ProjectETNT take(Level level, BlockPos pos) {
		synchronized (BURNING) {
			Map<BlockPos, ProjectETNT> burning = BURNING.get(level);
			return burning == null ? null : burning.remove(pos);
		}
	}

	public static void end(Level level, BlockPos pos) {
		synchronized (BURNING) {
			Map<BlockPos, ProjectETNT> burning = BURNING.get(level);
			if (burning != null) {
				burning.remove(pos);
				if (burning.isEmpty()) {
					BURNING.remove(level);
				}
			}
		}
	}
}
