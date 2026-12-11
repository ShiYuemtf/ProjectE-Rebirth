package moze_intel.projecte.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.UUID;
import moze_intel.projecte.PECore;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class LayerYue extends RenderLayer<AvatarRenderState, PlayerModel> {

	private static final UUID SIN_UUID = UUID.fromString("5f86012c-ca4b-451a-989c-8fab167af647");
	private static final UUID CLAR_UUID = UUID.fromString("e5c59746-9cf7-4940-a849-d09e1f1efc13");
	private static final Identifier HEART_LOC = PECore.rl("textures/models/heartcircle.png");
	private static final Identifier YUE_LOC = PECore.rl("textures/models/yuecircle.png");

	public LayerYue(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
		super(renderer);
	}

	@Override
	public void submit(@NotNull PoseStack poseStack, @NotNull SubmitNodeCollector collector, int lightCoords, @NotNull AvatarRenderState state, float yRot, float xRot) {
		if (state.isInvisibleToPlayer) {
			return;
		}
		UUID playerUUID = getPlayerUUID(state);
		if (!FabricLoader.getInstance().isDevelopmentEnvironment() && !SIN_UUID.equals(playerUUID) && !CLAR_UUID.equals(playerUUID)) {
			return;
		}
		Identifier texture = CLAR_UUID.equals(playerUUID) ? HEART_LOC : YUE_LOC;
		poseStack.pushPose();
		getParentModel().body.translateAndRotate(poseStack);
		double yShift = -0.498;
		if (state.isCrouching) {
			//Only modify where it renders if the player's pose is crouching
			poseStack.mulPose(Axis.XN.rotation(0.5F));
			yShift = -0.44;
		}
		poseStack.mulPose(Axis.ZP.rotation(Mth.PI));
		poseStack.scale(3, 3, 3);
		poseStack.translate(-0.5, yShift, -0.5);
		collector.submitCustomGeometry(poseStack, PERenderType.YEU_RENDERER.apply(texture), (pose, buffer) -> {
			buffer.addVertex(pose, 0, 0, 0).setUv(0, 0).setColor(0, 255, 0, 255).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(lightCoords).setNormal(pose, 0, 1, 0);
			buffer.addVertex(pose, 0, 0, 1).setUv(0, 1).setColor(0, 255, 0, 255).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(lightCoords).setNormal(pose, 0, 1, 0);
			buffer.addVertex(pose, 1, 0, 1).setUv(1, 1).setColor(0, 255, 0, 255).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(lightCoords).setNormal(pose, 0, 1, 0);
			buffer.addVertex(pose, 1, 0, 0).setUv(1, 0).setColor(0, 255, 0, 255).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(lightCoords).setNormal(pose, 0, 1, 0);
		});
		poseStack.popPose();
	}

	private static UUID getPlayerUUID(AvatarRenderState state) {
		Level level = Minecraft.getInstance().level;
		Entity entity = level == null ? null : level.getEntity(state.id);
		return entity instanceof Player player ? player.getUUID() : null;
	}
}
