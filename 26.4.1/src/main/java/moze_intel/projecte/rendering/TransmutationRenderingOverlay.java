package moze_intel.projecte.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.objects.Object2ReferenceMap;
import it.unimi.dsi.fastutil.objects.Object2ReferenceMaps;
import moze_intel.projecte.config.ProjectEConfig;
import moze_intel.projecte.gameObjs.items.PhilosophersStone;
import moze_intel.projecte.gameObjs.items.PhilosophersStone.PhilosophersStoneMode;
import moze_intel.projecte.gameObjs.registries.PEItems;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;

public class TransmutationRenderingOverlay implements HudElement {

	private final Minecraft mc = Minecraft.getInstance();
	@Nullable
	private Block transmutationResult;
	private long lastGameTime;
	//perf: the outline hook runs once per frame; cache the computed change map so we only rebuild it once per tick
	private Object2ReferenceMap<BlockPos, BlockState> cachedChanges = Object2ReferenceMaps.emptyMap();
	private long cachedChangesTime = Long.MIN_VALUE;
	@Nullable
	private BlockPos cachedHitPos;
	@Nullable
	private Direction cachedHitSide;
	@Nullable
	private Direction cachedFacing;
	private boolean cachedSneaking;
	@Nullable
	private PhilosophersStoneMode cachedMode;
	private int cachedCharge = -1;
	//perf: the HUD preview stack is rebuilt every frame otherwise
	@Nullable
	private Block previewBlock;
	private ItemStack previewStack = ItemStack.EMPTY;

	@Override
	public void extractRenderState(@NotNull GuiGraphicsExtractor graphics) {
		if (transmutationResult != null) { //26.3: Options#hideGui removed
			//perf: rebuild the preview stack only when the highlighted block changes instead of every frame
			if (previewBlock != transmutationResult) {
				previewBlock = transmutationResult;
				if (transmutationResult instanceof LiquidBlock liquidBlock) {
					Item bucket = BuiltInRegistries.ITEM.getValue(liquidBlock.fluid.getBucket());
					previewStack = bucket == Items.AIR ? ItemStack.EMPTY : new ItemStack(bucket);
				} else {
					//Just render it normally instead of with the given model as some block's don't render properly then as an item
					// for example glass panes
					previewStack = new ItemStack(transmutationResult);
				}
			}
			if (!previewStack.isEmpty()) {
				graphics.item(previewStack, 1, 1);
			}
			long gameTime = mc.level == null ? 0 : mc.level.getGameTime();
			if (lastGameTime != gameTime) {
				//If the game time changed, so we aren't actually still hovering a block set our
				// result to null. We do this after rendering it just in case there is a single
				// frame where this may actually be valid based on the order the events are fired
				transmutationResult = null;
				lastGameTime = gameTime;
			}
		}
	}

	/**
	 * Highlights the blocks the philosopher's stone would change and remembers the result for the hud preview.
	 *
	 * @return always true so the vanilla outline still renders.
	 */
	public boolean beforeBlockOutline(LevelSubmitContext context, BlockOutlineRenderState outlineState) {
		Player player = mc.player;
		if (player == null) {
			return true;
		}
		Level level = player.level();
		lastGameTime = level.getGameTime();
		ItemStack stack = player.getMainHandItem();
		if (stack.isEmpty()) {
			stack = player.getOffhandItem();
		}
		if (stack.isEmpty() || !stack.is(PEItems.PHILOSOPHERS_STONE.get())) {
			transmutationResult = null;
			return true;
		}
		boolean isSneaking = player.isSecondaryUseActive();
		PhilosophersStone philoStone = (PhilosophersStone) stack.getItem();
		//Note: We use the philo stone's ray trace instead of the outline's position as we want to make sure that we
		// can properly take fluid into account/ignore it when needed
		BlockHitResult rtr = philoStone.getHitBlock(level, player, isSneaking);
		if (rtr.getType() == HitResult.Type.BLOCK) {
			int charge = philoStone.getCharge(stack);
			PhilosophersStoneMode mode = philoStone.getMode(stack);
			BlockPos hitPos = rtr.getBlockPos();
			Direction hitSide = rtr.getDirection();
			Direction facing = player.getDirection();
			long gameTime = level.getGameTime();
			Object2ReferenceMap<BlockPos, BlockState> changes;
			//perf: while the player hovers the same block the inputs do not change, so recompute at most once per tick
			// instead of once per frame. A block changing in the same tick shows a result that is at most one tick stale.
			if (gameTime == cachedChangesTime && hitPos.equals(cachedHitPos) && hitSide == cachedHitSide && facing == cachedFacing
					&& isSneaking == cachedSneaking && mode == cachedMode && charge == cachedCharge) {
				changes = cachedChanges;
			} else {
				changes = PhilosophersStone.getChanges(level, hitPos, hitSide, facing, isSneaking, mode, charge);
				cachedChanges = changes;
				cachedChangesTime = gameTime;
				cachedHitPos = hitPos;
				cachedHitSide = hitSide;
				cachedFacing = facing;
				cachedSneaking = isSneaking;
				cachedMode = mode;
				cachedCharge = charge;
			}
			if (changes.isEmpty()) {
				transmutationResult = null;
			} else {
				transmutationResult = changes.values().iterator().next().getBlock();
				float alpha = ProjectEConfig.client.pulsatingOverlay.get() ? getPulseProportion() * 0.60F : 0.35F;
				int color = ARGB.colorFromFloat(alpha, 1.0F, 1.0F, 1.0F);
				PoseStack matrix = context.poseStack();
				CollisionContext selectionContext = CollisionContext.of(player);
				context.submitNodeCollector().submitCustomGeometry(matrix, PERenderType.TRANSMUTATION_OVERLAY, (pose, builder) -> {
					for (BlockPos pos : changes.keySet()) {
						BlockState state = level.getBlockState(pos);
						if (!state.isAir()) {
							VoxelShape shape = state.getShape(level, pos, selectionContext);
							if (!shape.isEmpty()) {
								matrix.pushPose();
								matrix.translate(pos.getX(), pos.getY(), pos.getZ());
								shape.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) ->
										renderBox(pose, builder, (float) minX, (float) minY, (float) minZ, (float) maxX, (float) maxY, (float) maxZ, color));
								matrix.popPose();
							}
						}
					}
				});
			}
		} else {
			transmutationResult = null;
		}
		return true;
	}

	private static void renderBox(PoseStack.Pose pose, VertexConsumer builder, float minX, float minY, float minZ, float maxX, float maxY, float maxZ, int color) {
		//Bottom
		quad(pose, builder, color, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ);
		//Top
		quad(pose, builder, color, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, minX, maxY, minZ);
		//North
		quad(pose, builder, color, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, maxX, minY, minZ);
		//South
		quad(pose, builder, color, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, minX, minY, maxZ);
		//West
		quad(pose, builder, color, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, minX, minY, minZ);
		//East
		quad(pose, builder, color, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, maxX, minY, maxZ);
	}

	private static void quad(PoseStack.Pose pose, VertexConsumer builder, int color,
			float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4) {
		builder.addVertex(pose, x1, y1, z1).setColor(color);
		builder.addVertex(pose, x2, y2, z2).setColor(color);
		builder.addVertex(pose, x3, y3, z3).setColor(color);
		builder.addVertex(pose, x4, y4, z4).setColor(color);
	}

	private float getPulseProportion() {
		return (float) (0.5F * Math.sin(System.currentTimeMillis() / 350.0) + 0.5F);
	}
}
