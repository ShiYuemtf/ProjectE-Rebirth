package moze_intel.projecte.utils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import moze_intel.projecte.network.packets.to_client.NovaExplosionSyncPKT;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A projectile explosion that gathers all of the drops it creates into a single stack of item entities, and does not set fire to the world.
 */
public class NovaExplosion implements Explosion {

	private final ServerLevel level;
	private final @Nullable Entity source;
	private final Vec3 center;
	private final float radius;
	private final Explosion.BlockInteraction blockInteraction;
	private final DamageSource damageSource;
	private final ExplosionDamageCalculator damageCalculator = new ExplosionDamageCalculator();

	public NovaExplosion(ServerLevel level, @Nullable Entity source, double x, double y, double z, float radius, Explosion.BlockInteraction blockInteraction) {
		this.level = level;
		this.source = source;
		this.center = new Vec3(x, y, z);
		this.radius = radius;
		this.blockInteraction = blockInteraction;
		this.damageSource = level.damageSources().explosion(this);
	}

	/**
	 * Creates and runs a nova explosion, notifying nearby clients of the particles that should be displayed.
	 */
	public static void create(Level level, @Nullable Entity exploder, double x, double y, double z, float power) {
		if (level instanceof ServerLevel serverLevel) {
			Explosion.BlockInteraction mode = serverLevel.getGameRules().get(GameRules.TNT_EXPLOSION_DROP_DECAY)
					? Explosion.BlockInteraction.DESTROY_WITH_DECAY : Explosion.BlockInteraction.DESTROY;
			NovaExplosion explosion = new NovaExplosion(serverLevel, exploder, x, y, z, power, mode);
			List<BlockPos> particlePositions = explosion.explode();
			NovaExplosionSyncPKT packet = new NovaExplosionSyncPKT(explosion.center(), explosion.radius(), explosion.getExplosionSound(), particlePositions);
			for (net.minecraft.server.level.ServerPlayer player : serverLevel.players()) {
				//Based on ServerLevel#explode's range check
				if (player.distanceToSqr(x, y, z) < 4_096.0) {
					moze_intel.projecte.network.PENetwork.sendToPlayer(player, packet); //26.3: missing import
				}
			}
		}
	}

	public Holder<SoundEvent> getExplosionSound() {
		return SoundEvents.GENERIC_EXPLODE;
	}

	/**
	 * Runs the explosion, returning the positions that particles should be spawned at.
	 */
	public List<BlockPos> explode() {
		level.gameEvent(source, GameEvent.EXPLODE, center);
		List<BlockPos> toBlow = calculateExplodedPositions();
		hurtEntities();
		List<BlockPos> particlePositions = new ArrayList<>();
		if (blockInteraction != Explosion.BlockInteraction.KEEP) {
			NonNullList<ItemStack> allDrops = NonNullList.create();
			Util.shuffle(toBlow, level.getRandom());
			for (BlockPos pos : toBlow) {
				BlockState state = level.getBlockState(pos);
				if (!state.isAir()) {
					particlePositions.add(pos);
				}
				//Collect the drops we can, spawn the stuff we can't
				state.onExplosionHit(level, pos, this, (stack, position) -> allDrops.add(stack));
			}
			//Drop all the collected drops together
			LivingEntity placer = getIndirectSourceEntity();
			WorldHelper.createLootDrop(allDrops, level, placer == null ? center : placer.position());
		}
		return particlePositions;
	}

	private List<BlockPos> calculateExplodedPositions() {
		Set<BlockPos> toBlow = new HashSet<>();
		for (int xx = 0; xx < 16; xx++) {
			for (int yy = 0; yy < 16; yy++) {
				for (int zz = 0; zz < 16; zz++) {
					if (xx == 0 || xx == 15 || yy == 0 || yy == 15 || zz == 0 || zz == 15) {
						double xd = xx / 15.0F * 2.0F - 1.0F;
						double yd = yy / 15.0F * 2.0F - 1.0F;
						double zd = zz / 15.0F * 2.0F - 1.0F;
						double distance = Math.sqrt(xd * xd + yd * yd + zd * zd);
						xd /= distance;
						yd /= distance;
						zd /= distance;
						float remainingPower = radius * (0.7F + level.getRandom().nextFloat() * 0.6F);
						double xp = center.x;
						double yp = center.y;
						double zp = center.z;

						while (remainingPower > 0.0F) {
							BlockPos pos = BlockPos.containing(xp, yp, zp);
							if (!level.isInWorldBounds(pos)) {
								break;
							}
							BlockState state = level.getBlockState(pos);
							FluidState fluid = level.getFluidState(pos);
							java.util.Optional<Float> resistance = damageCalculator.getBlockExplosionResistance(this, level, pos, state, fluid);
							if (resistance.isPresent()) {
								remainingPower -= (resistance.get() + 0.3F) * 0.3F;
							}
							if (remainingPower > 0.0F && damageCalculator.shouldBlockExplode(this, level, pos, state, remainingPower)) {
								toBlow.add(pos);
							}
							xp += xd * 0.3F;
							yp += yd * 0.3F;
							zp += zd * 0.3F;
							remainingPower -= 0.22500001F;
						}
					}
				}
			}
		}
		return new ArrayList<>(toBlow);
	}

	private void hurtEntities() {
		if (radius < 1.0E-5F) {
			return;
		}
		float doubleRadius = radius * 2.0F;
		int x0 = Mth.floor(center.x - doubleRadius - 1.0);
		int x1 = Mth.floor(center.x + doubleRadius + 1.0);
		int y0 = Mth.floor(center.y - doubleRadius - 1.0);
		int y1 = Mth.floor(center.y + doubleRadius + 1.0);
		int z0 = Mth.floor(center.z - doubleRadius - 1.0);
		int z1 = Mth.floor(center.z + doubleRadius + 1.0);
		for (Entity entity : level.getEntities(source, new AABB(x0, y0, z0, x1, y1, z1))) {
			if (entity.ignoreExplosion(this)) {
				continue;
			}
			double dist = Math.sqrt(entity.distanceToSqr(center)) / doubleRadius;
			if (dist > 1.0) {
				continue;
			}
			Vec3 entityOrigin = entity instanceof PrimedTnt ? entity.position() : entity.getEyePosition();
			Vec3 direction = entityOrigin.subtract(center).normalize();
			boolean shouldDamageEntity = damageCalculator.shouldDamageEntity(this, entity);
			float knockbackMultiplier = damageCalculator.getKnockbackMultiplier(entity);
			float exposure = !shouldDamageEntity && knockbackMultiplier == 0.0F ? 0.0F : ServerExplosion.getSeenPercent(center, entity);
			if (shouldDamageEntity && (source == null || !source.isAlliedTo(entity))) { //26.2: doTeamsAllowDamage was added later
				entity.hurtServer(level, damageSource, damageCalculator.getEntityDamageAmount(this, entity, exposure));
			}
			double knockbackResistance = entity instanceof LivingEntity livingEntity ? livingEntity.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE) : 0.0;
			double knockbackPower = (1.0 - dist) * exposure * knockbackMultiplier * (1.0 - knockbackResistance);
			entity.push(direction.scale(knockbackPower)); //26.2: pushFromExplosion was added later
			if (entity.is(EntityTypeTags.REDIRECTABLE_PROJECTILE) && entity instanceof Projectile projectile) {
				projectile.setOwner(damageSource.getEntity());
			}
			entity.onExplosionHit(source);
		}
	}

	@Override
	public ServerLevel level() {
		return level;
	}

	@Override
	public Explosion.BlockInteraction getBlockInteraction() {
		return blockInteraction;
	}

	@Override
	public @Nullable LivingEntity getIndirectSourceEntity() {
		return getIndirectSourceEntity(source);
	}

	private static @Nullable LivingEntity getIndirectSourceEntity(@Nullable Entity source) {
		return source instanceof LivingEntity living ? living : null;
	}

	@Override
	public @Nullable Entity getDirectSourceEntity() {
		return source;
	}

	@Override
	public float radius() {
		return radius;
	}

	@Override
	public Vec3 center() {
		return center;
	}

	@Override
	public boolean canTriggerBlocks() {
		return blockInteraction == Explosion.BlockInteraction.TRIGGER_BLOCK;
	}

	@Override
	public boolean shouldAffectBlocklikeEntities() {
		return blockInteraction.shouldAffectBlocklikeEntities();
	}
}
