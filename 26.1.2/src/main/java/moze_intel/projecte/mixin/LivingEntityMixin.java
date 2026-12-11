package moze_intel.projecte.mixin;

import moze_intel.projecte.events.PlayerEvents;
import moze_intel.projecte.gameObjs.items.armor.PEArmor.ReductionInfo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Applies the damage reduction of worn ProjectEF armor, replacing the incoming damage event.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

	@Inject(method = "hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z", at = @At("HEAD"), cancellable = true)
	private void projecte$fullDamageBlock(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		if (amount > 0) {
			ReductionInfo reductionInfo = PlayerEvents.getArmorReduction((LivingEntity) (Object) this, source);
			if (reductionInfo.percentReduced() >= 1) {
				cir.setReturnValue(false);
			}
		}
	}

	//26.x: handled with a plain @Inject instead of MixinExtras' @ModifyReturnValue so the mod does not depend on the MixinExtras version bundled by the loader
	@Inject(method = "getDamageAfterArmorAbsorb", at = @At("RETURN"), cancellable = true)
	private void projecte$armorDamageReduction(DamageSource source, float originalDamage, CallbackInfoReturnable<Float> cir) {
		float damage = cir.getReturnValueF();
		if (damage > 0) {
			ReductionInfo reductionInfo = PlayerEvents.getArmorReduction((LivingEntity) (Object) this, source);
			if (reductionInfo.maxDamagedAbsorbed() > 0 && reductionInfo.percentReduced() > 0 && reductionInfo.percentReduced() < 1) {
				float damageAbsorbed = Math.min(damage * reductionInfo.percentReduced(), reductionInfo.maxDamagedAbsorbed());
				cir.setReturnValue(Math.max(0, damage - damageAbsorbed));
			}
		}
	}

	/**
	 * 26.3 removed vanilla's "full armor set grants knockback immunity" behaviour, and our materials only carry a per-piece knockback resistance (10%/20%/25%), so a full
	 * ProjectEF set still got pushed around. Cancel the knockback entirely while a matching full set is worn.
	 */
	//26.1.2: knockback only has the (double, double, double) overload here; the DamageSource/float variant arrived later
	@Inject(
			method = "knockback(DDD)V",
			at = @At("HEAD"),
			cancellable = true
	)
	private void projecte$cancelFullSetKnockback(double power, double xd, double zd, CallbackInfo ci) {
		if (power > 0 && ((LivingEntity) (Object) this) instanceof Player player && PlayerEvents.hasFullProjectEArmorSet(player)) {
			ci.cancel();
		}
	}
}
