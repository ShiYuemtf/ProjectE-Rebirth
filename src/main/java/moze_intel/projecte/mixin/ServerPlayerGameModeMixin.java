package moze_intel.projecte.mixin;

import moze_intel.projecte.gameObjs.items.tools.PEKatar;
import moze_intel.projecte.gameObjs.items.tools.PEShears;
import moze_intel.projecte.utils.ToolHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
public class ServerPlayerGameModeMixin {

	@Shadow
	@Final
	protected ServerPlayer player;

	//上游靠 IForgeItem#onBlockStartBreak 拦截左键；vanilla 没有这个钩子，只能在服务端挖方块入口前拦
	@Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
	private void projecte$shearInsteadOfBreaking(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		ItemStack stack = player.getMainHandItem();
		if (stack.getItem() instanceof PEShears || stack.getItem() instanceof PEKatar) {
			if (ToolHelper.shearBlock(stack, pos, player).consumesAction()) {
				cir.setReturnValue(true);
			}
		}
	}
}
