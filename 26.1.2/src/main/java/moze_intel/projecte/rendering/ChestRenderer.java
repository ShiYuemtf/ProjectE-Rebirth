package moze_intel.projecte.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import moze_intel.projecte.gameObjs.block_entities.EmcChestBlockEntity;
import moze_intel.projecte.gameObjs.registration.impl.BlockRegistryObject;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

//Only used on the client
// [VanillaCopy] Adapted from ChestRenderer
public class ChestRenderer implements BlockEntityRenderer<EmcChestBlockEntity, ChestRenderer.PEChestRenderState> {

	private final ModelPart lid;
	private final ModelPart bottom;
	private final ModelPart lock;

	private final BlockRegistryObject<?, ?> type;
	private final Identifier texture;

	public ChestRenderer(BlockEntityRendererProvider.Context context, Identifier texture, BlockRegistryObject<?, ?> type) {
		this.texture = texture;
		this.type = type;
		ModelPart modelpart = context.bakeLayer(ModelLayers.CHEST);
		this.bottom = modelpart.getChild("bottom");
		this.lid = modelpart.getChild("lid");
		this.lock = modelpart.getChild("lock");
	}

	@NotNull
	@Override
	public PEChestRenderState createRenderState() {
		return new PEChestRenderState();
	}

	@Override
	public void extractRenderState(@NotNull EmcChestBlockEntity chest, @NotNull PEChestRenderState state, float partialTick, @NotNull Vec3 cameraPosition,
			ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(chest, state, partialTick, cameraPosition, breakProgress);
		float lidAngle = 1.0F - chest.getOpenNess(partialTick);
		state.lidAngle = 1.0F - lidAngle * lidAngle * lidAngle;
		BlockState blockState = chest.getBlockState(); //26.3: BlockEntityRenderState#blockState is private
		if (blockState.is(type.getBlock()) && blockState.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
			state.rotation = -blockState.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
		} else {
			state.rotation = 0;
		}
	}

	@Override
	public void submit(@NotNull PEChestRenderState state, @NotNull PoseStack matrix, @NotNull SubmitNodeCollector collector, @NotNull CameraRenderState camera) {
		matrix.pushPose();
		matrix.translate(0.5D, 0.5D, 0.5D);
		matrix.mulPose(Axis.YP.rotationDegrees(state.rotation));
		matrix.translate(-0.5D, -0.5D, -0.5D);
		lid.xRot = -(state.lidAngle * Mth.HALF_PI);
		lock.xRot = lid.xRot;
		RenderType renderType = RenderTypes.entityCutout(texture);
		collector.submitModelPart(lid, matrix, renderType, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
		collector.submitModelPart(lock, matrix, renderType, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
		collector.submitModelPart(bottom, matrix, renderType, state.lightCoords, OverlayTexture.NO_OVERLAY, null);
		matrix.popPose();
	}

	public static class PEChestRenderState extends BlockEntityRenderState {

		public float lidAngle;
		public float rotation;
	}
}
