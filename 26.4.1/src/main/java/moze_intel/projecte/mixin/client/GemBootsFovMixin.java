package moze_intel.projecte.mixin.client;

import moze_intel.projecte.gameObjs.items.armor.GemFeet;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes the gem boots widen the field of view with how fast the player is actually moving, instead of leaving a flat widening on.
 * <p>
 * Vanilla drives the fov from the {@code MOVEMENT_SPEED} attribute only, and an attribute is a constant while the player walks, so a +100% speed bonus would pin the
 * fov at one value forever - wide while standing still, same width while sprinting. What the boots should look like is the vanilla walking fov while walking and a
 * wider one while sprinting, which is the shape the horizontal velocity already has.
 * <p>
 * The ratio is measured against the walked speed rather than a fixed number, so speed potions, the fluid walking boosts and the boots' own bonus all shift the
 * quantity that drives the fov, and the widening stacks the way the player expects. 1.0 is a plain walk (no widening at all, exactly the vanilla fov) and 1.3 is a
 * sprint (full widening), so the boots change nothing while standing and everything while sprinting.
 */
@Mixin(AbstractClientPlayer.class)
public abstract class GemBootsFovMixin {

	/**
	 * A sprinting player moves 1.3 times the walked speed; that is the last third of the ramp.
	 */
	private static final float PROJECTE_SPRINT_RATIO = 0.3F;

	/**
	 * Widening at a full sprint. Adds up with the vanilla 1.5 ceiling, which {@code Camera#tickFov} still clamps to.
	 */
	private static final float PROJECTE_MAX_WIDENING = 0.5F;

	@Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
	private void projecte$gemBootsSpeedFov(boolean firstPerson, float effectScale, CallbackInfoReturnable<Float> cir) {
		//Scoping returns a flat 0.1 and a bow draw pulls below 1.0; neither is a speed widening, leave both alone.
		if (cir.getReturnValueF() < 0.5F) {
			return;
		}
		AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
		if (!GemFeet.wearing(self)) {
			return;
		}
		float walkSpeed = self.getAbilities().getWalkingSpeed();
		if (walkSpeed == 0.0F) {
			return;
		}
		Vec3 movement = self.getDeltaMovement();
		float horizontal = (float) Math.sqrt(movement.x * movement.x + movement.z * movement.z);
		//1.0 walking, 1.3 sprinting. Below a walk (standing, or sliding to a stop) there is no widening at all.
		float ratio = horizontal / walkSpeed;
		float widening = PROJECTE_MAX_WIDENING * Math.clamp((ratio - 1.0F) / PROJECTE_SPRINT_RATIO, 0.0F, 1.0F);
		float modifier = 1.0F;
		if (self.getAbilities().flying) {
			modifier *= 1.1F;
		}
		modifier *= 1.0F + widening;
		//The original value already went through Mth.lerp(effectScale, 1.0, modifier); the replacement has to as well or the
		//"fov effects" accessibility slider stops working for players wearing the boots.
		cir.setReturnValue(Mth.lerp(effectScale, 1.0F, modifier));
	}
}
