package moze_intel.projecte.handlers;

import com.google.common.base.Predicates;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import moze_intel.projecte.PECore;
import moze_intel.projecte.gameObjs.items.ItemPE;
import moze_intel.projecte.gameObjs.items.armor.GemFeet;
import moze_intel.projecte.gameObjs.registries.PEAttachmentTypes;
import moze_intel.projecte.gameObjs.registries.PEItems;
import moze_intel.projecte.utils.PlayerHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

public class InternalAbilities {

	private static final AttributeModifier WATER_SPEED_BOOST = new AttributeModifier(PECore.rl("water_speed_boost"), 0.15, Operation.ADD_VALUE);
	private static final AttributeModifier LAVA_SPEED_BOOST = new AttributeModifier(PECore.rl("lava_speed_boost"), 0.15, Operation.ADD_VALUE);
	/**
	 * The gem boots speed bonus, applied the same way the fluid walking boosts are.
	 * <p>
	 * It duplicates the modifier baked into the boots' ATTRIBUTE_MODIFIERS component on purpose and uses the exact same {@code projecte:armor} id, so
	 * {@link #updateAttribute} sees the component's copy as "already present" and adds nothing, and if the component path ever fails to reach the entity this
	 * still puts the bonus on the player. Same id means never two copies.
	 */
	private static final AttributeModifier GEM_BOOTS_SPEED = new AttributeModifier(PECore.rl("armor"), 1.0, Operation.ADD_MULTIPLIED_TOTAL);

	/**
	 * How far below the surface the player still counts as standing on it.
	 * <p>
	 * This is the band that makes a long fall survivable: a player who drops into water from height is moving far faster than one tick's worth of sinking, so a narrow
	 * band would be passed through between two ticks and the water would never catch him. It is also why the band cannot be wide in the other direction - see
	 * {@link #HOVER_TOLERANCE}.
	 * <p>
	 * Skipping the swimming physics inside this band is safe because the tick puts the player back on the surface every frame; sneaking is the way out, and that is
	 * checked before the band is ever consulted.
	 */
	private static final double STAND_DEPTH = 1.0D;

	/**
	 * How far above the surface still counts as standing on it.
	 * <p>
	 * Deliberately small. Above the surface there is nothing holding the player up, so a wide band would cancel a jump the moment it started. The one case that has to
	 * fit is the landing: a jump peaks at 0.42 blocks and comes back down at well under 0.25 blocks per tick, so the tick still sees the surface on the way in.
	 */
	private static final double HOVER_TOLERANCE = 0.25D;

	/**
	 * How many blocks below the feet are searched for a walkable surface.
	 */
	private static final int SURFACE_SEARCH_DEPTH = 2;

	/**
	 * Per player ability snapshot, refreshed once per tick.
	 * <p>
	 * {@link #canStandOnFluid} is consulted from the movement code, which calls it dozens of times per tick, so the inventory sweep is cached. Synchronized because the
	 * client and the server tick on different threads and both populate this map.
	 */
	private static final Map<Player, WalkAbilities> WALK_ABILITIES = Collections.synchronizedMap(new WeakHashMap<>());

	/**
	 * Backs {@code LivingEntity#canStandOnFluid} for players.
	 * <p>
	 * This is the switch that actually matters. 26.3 routes movement through {@code LivingEntity#shouldTravelInFluid}, which is
	 * {@code isInLiquid() && isAffectedByFluids() && !canStandOnFluid(fluidState)}. While this returns false the player gets the full swimming physics - dragged down,
	 * slowed to a crawl, no footing - and no amount of position fixing in a tick handler hides that. Returning true skips the branch entirely.
	 * <p>
	 * The band lives in {@link #findSurface}'s caller: above the surface it is capped by {@link #HOVER_TOLERANCE} so a jump is not mistaken for standing on the water,
	 * below it reaches {@link #STAND_DEPTH} so a player who fell in is still caught. Diving is not done by leaving the band - it is done by sneaking, which this method
	 * already rejects above.
	 * <p>
	 * Both halves are used here, not only the narrow one: inside the band the tick puts the player back on the surface every frame, so he is genuinely standing on it
	 * even while a little under. Outside the band the swimming physics has to come back, otherwise a player who dived has no way up.
	 */
	public static boolean canStandOnFluid(Player player, FluidState fluid) {
		//Sneaking has to reach this answer too, not only the tick: while this returns true the player is exempt from the swimming physics entirely, so without this check
		//the shift key would stop the surface hold and yet still leave the player unable to sink.
		if (player.isShiftKeyDown() || !abilities(player).canWalkOn(fluid)) {
			return false;
		}
		Surface surface = findSurface(player);
		if (surface == null || !surface.fluid.getType().isSame(fluid.getType())) {
			return false;
		}
		return withinHoldBand(player, surface);
	}

	/**
	 * The height the player is held at, in blocks above the fluid block's own base.
	 */
	public static double surfaceHeight(FluidState fluid, BlockGetter level, BlockPos pos) {
		return fluid.getHeight(level, pos);
	}

	/**
	 * Whether this player has any form of fluid walking at all, regardless of what is under him right now.
	 * <p>
	 * Backs {@code LivingEntity#getLiquidCollisionShape}: the vanilla caller already checks that the player is above the fluid before it applies the shape, so this
	 * only has to answer "could he stand on something", not "is he standing on it this instant".
	 */
	public static boolean standsOnFluid(Player player) {
		WalkAbilities abilities = abilities(player);
		return abilities.water().canWalk() || abilities.lava().canWalk();
	}

	public static void tick(Player player) {
		Predicate<Player> applyWaterSpeed = Predicates.alwaysFalse();
		Predicate<Player> applyLavaSpeed = Predicates.alwaysFalse();
		//perf: a single sweep of hotbar/offhand/accessories feeds water walking, lava walking, flight and the cached canStandOnFluid answer
		HeldItems held = HeldItems.scan(player);
		WalkOnType waterWalkOnType = canWalkOnWater(player, held);
		WalkOnType lavaWalkOnType = canWalkOnLava(player, held);
		WALK_ABILITIES.put(player, new WalkAbilities(waterWalkOnType, lavaWalkOnType));
		if (waterWalkOnType.canWalk() || lavaWalkOnType.canWalk()) {
			Surface surface = findSurface(player);
			boolean water = surface != null && waterWalkOnType.canWalk() && surface.fluid.is(FluidTags.WATER);
			//A block can be both water and lava in a datapack, so both boosts may apply at once.
			boolean lava = surface != null && lavaWalkOnType.canWalk() && surface.fluid.is(FluidTags.LAVA);
			//Only a fluid this player can actually walk on counts, otherwise standing on lava with a water amulet would still hold him up.
			boolean onSurface = (water || lava) && withinHoldBand(player, surface);
			if (onSurface) {
				if (!player.isShiftKeyDown()) {
					holdOnSurface(player, surface.y);
				}
				applyWaterSpeed = waterWalkOnType.applySpeed(water);
				applyLavaSpeed = lavaWalkOnType.applySpeed(lava);
			} else if (!player.level().isClientSide() && waterWalkOnType.canWalk() && player.isInWater()) {
				//Things that apply water walking also refresh air supply when in water
				player.setAirSupply(player.getMaxAirSupply());
			}
		}
		if (!player.level().isClientSide()) {
			updateAttribute(player, Attributes.MOVEMENT_SPEED, WATER_SPEED_BOOST, applyWaterSpeed);
			updateAttribute(player, Attributes.MOVEMENT_SPEED, LAVA_SPEED_BOOST, applyLavaSpeed);
			updateAttribute(player, Attributes.MOVEMENT_SPEED, GEM_BOOTS_SPEED, GemFeet::wearing);
			updateFlight(player, held);
			debugSpeed(player);
		}
	}

	/**
	 * One line every five seconds while the boots are worn and the bonus is missing, so a "no fov change" report can be traced to the attribute map instead of guessed at.
	 */
	private static void debugSpeed(Player player) {
		if (player.tickCount % 100 != 0 || !GemFeet.wearing(player)) {
			return;
		}
		double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
		if (speed < 0.19D) {
			PECore.LOGGER.warn("ProjectE gem boots: worn but MOVEMENT_SPEED is still {}", speed);
		}
	}

	private static WalkAbilities abilities(Player player) {
		WalkAbilities abilities = WALK_ABILITIES.get(player);
		if (abilities == null) {
			HeldItems held = HeldItems.scan(player);
			abilities = new WalkAbilities(canWalkOnWater(player, held), canWalkOnLava(player, held));
			WALK_ABILITIES.put(player, abilities);
		}
		return abilities;
	}

	/**
	 * Finds the fluid surface directly under the player, if any.
	 * <p>
	 * 26.3 dropped {@code getMyRidingOffset()}, but {@code Player#getY()} already reports the feet, so the block under them is {@code BlockPos.containing} at the feet
	 * minus a hair.
	 * <p>
	 * A block whose own fluid continues above it is not a surface and is skipped, otherwise a player inside a deep column would be "lifted" to the top of the column.
	 * <p>
	 * This deliberately does not decide whether the player is close enough to that surface to stand on it - the tick and {@link #canStandOnFluid} use different bands,
	 * because being exempt from the swimming physics and being pulled back up are two different questions.
	 */
	private static Surface findSurface(Player player) {
		Level level = player.level();
		double feet = player.getY();
		BlockPos origin = BlockPos.containing(player.getX(), feet - 0.05D, player.getZ());
		for (int dy = 0; dy >= -SURFACE_SEARCH_DEPTH; dy--) {
			BlockPos pos = origin.offset(0, dy, 0);
			FluidState fluid = level.getFluidState(pos);
			if (fluid.isEmpty()) {
				continue;
			}
			Fluid type = fluid.getType();
			FluidState above = level.getFluidState(pos.above());
			if (!above.isEmpty() && above.getType().isSame(type)) {
				//still inside the column, the surface is higher up
				continue;
			}
			//getHeight is the fluid's own render height, so flowing water gets its real level instead of the 14/16 of a source block
			return new Surface(pos, fluid, pos.getY() + surfaceHeight(fluid, level, pos));
		}
		return null;
	}

	/**
	 * Whether the tick should still treat this surface as something the player is standing on.
	 * <p>
	 * The upper bound is what makes a jump work: a player who leaves the surface and comes back down moves up to 0.4 blocks in one tick, so the band has to reach that
	 * far or the landing is missed and the player drops into the water. The lower bound catches a player who already sank a little before the tick saw him.
	 */
	private static boolean withinHoldBand(Player player, Surface surface) {
		double feet = player.getY();
		return feet >= surface.y - STAND_DEPTH && feet <= surface.y + HOVER_TOLERANCE;
	}

	/**
	 * Keeps the player on top of the fluid.
	 * <p>
	 * There is no collision shape behind this - 26.3 only offers one through {@code EntityCollisionContext#isAbove}, whose 1.0E-5 tolerance means the player has to be
	 * already held up for it to apply, which is circular. So the surface is held here, the same way the 1.20.1 original did it, with one addition: the original only
	 * zeroed the downward motion, which in this version still lets gravity move the player 0.08 blocks per tick before the tick handler runs, so the position is snapped
	 * back as well.
	 * <p>
	 * The snap is unconditional once the player is at or below the surface. Gravity has already been applied by the time this runs, so a player resting on the surface
	 * is always a fraction under it; snapping only when he was "far enough" under would let him bob 0.08 blocks every tick instead of standing still.
	 */
	private static void holdOnSurface(Player player, double surfaceY) {
		Vec3 delta = player.getDeltaMovement();
		if (delta.y > 0) {
			//Jumping: leave the impulse alone, only stop the sinking.
			return;
		}
		//The collision shape from getLiquidCollisionShape already keeps the feet on the surface, so this only catches the cases where it could not apply
		//(a flowing fluid block, or the 1.0E-5 epsilon on a boundary). Server side only: a client that snaps itself fights the position packet and jitters.
		if (!player.level().isClientSide() && player.getY() < surfaceY - 0.05D) {
			player.setPos(player.getX(), surfaceY, player.getZ());
		}
		//Only kill downward motion. Zeroing unconditionally ate the jump impulse on the tick after jumpFromGround().
		player.setDeltaMovement(delta.x, 0, delta.z);
		player.resetFallDistance();
		player.setOnGround(true);
	}

	//Note: The attributes that currently use this cannot be converted to just being attributes on the items, as they can be disabled based on the player state
	private static void updateAttribute(Player player, Holder<Attribute> attribute, AttributeModifier modifier, Predicate<Player> applyAttribute) {
		AttributeInstance attributeInstance = player.getAttribute(attribute);
		if (attributeInstance != null) {
			boolean hasModifier = attributeInstance.hasModifier(modifier.id());
			if (applyAttribute.test(player)) {
				if (!hasModifier) {
					//Should have it, but doesn't have the modifier yet, add it
					attributeInstance.addTransientModifier(modifier);
				}
			} else if (hasModifier) {
				//Shouldn't have the modifier, remove it
				attributeInstance.removeModifier(modifier.id());
			}
		}
	}

	private static boolean shouldPlayerFly(Player player, HeldItems held) {
		if (held.arcanaRing) {
			return true;
		}
		//only pay the EMC lookup when the ring is actually being held
		return held.swrg != null && ItemPE.hasEmc(player, held.swrg, 64, true);
	}

	/**
	 * Replaces NeoForge CREATIVE_FLIGHT attribute management with direct mayfly control. As other mods (for example Avaritia's infinity armor) also directly grant
	 * mayfly, we keep track of whether we are the ones that granted it, and only ever revoke flight that we granted.
	 * Only sends an update packet when the ability actually changes.
	 */
	private static void updateFlight(Player player, HeldItems held) {
		// Never interfere with vanilla creative/spectator flight
		if (player.isCreative() || player.isSpectator()) {
			return;
		}
		Abilities abilities = player.getAbilities();
		if (shouldPlayerFly(player, held)) {
			if (!abilities.mayfly) {
				abilities.mayfly = true;
				player.setAttached(PEAttachmentTypes.GRANTED_FLIGHT, true);
				player.onUpdateAbilities();
			}
		} else if (player.hasAttached(PEAttachmentTypes.GRANTED_FLIGHT)) {
			player.removeAttached(PEAttachmentTypes.GRANTED_FLIGHT);
			if (abilities.mayfly) {
				abilities.mayfly = false;
				abilities.flying = false;
				player.onUpdateAbilities();
			}
		}
	}

	private static WalkOnType canWalkOnWater(Player player, HeldItems held) {
		if (held.evertideAmulet) {
			return WalkOnType.ABLE_WITH_SPEED;
		}
		ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
		return !helmet.isEmpty() && helmet.is(PEItems.GEM_HELMET.get()) ? WalkOnType.ABLE : WalkOnType.UNABLE;
	}

	private static WalkOnType canWalkOnLava(Player player, HeldItems held) {
		if (held.volcaniteAmulet) {
			return WalkOnType.ABLE_WITH_SPEED;
		}
		ItemStack chestplate = player.getItemBySlot(EquipmentSlot.CHEST);
		return !chestplate.isEmpty() && chestplate.is(PEItems.GEM_CHESTPLATE.get()) ? WalkOnType.ABLE : WalkOnType.UNABLE;
	}

	private record Surface(BlockPos pos, FluidState fluid, double y) {
	}

	private record WalkAbilities(WalkOnType water, WalkOnType lava) {

		private boolean canWalkOn(FluidState fluid) {
			if (fluid.is(FluidTags.WATER)) {
				return water.canWalk();
			}
			if (fluid.is(FluidTags.LAVA)) {
				return lava.canWalk();
			}
			return false;
		}
	}

	/**
	 * Snapshot of the PE items the player carries, collected in one sweep of the hotbar, offhand and accessory slots.
	 */
	private static final class HeldItems {

		private boolean evertideAmulet;
		private boolean volcaniteAmulet;
		private boolean arcanaRing;
		private ItemStack swrg;

		private static HeldItems scan(Player player) {
			HeldItems held = new HeldItems();
			PlayerHelper.checkHotbarCurios(player, (p, stack) -> {
				if (stack.is(PEItems.EVERTIDE_AMULET.get())) {
					held.evertideAmulet = true;
				} else if (stack.is(PEItems.VOLCANITE_AMULET.get())) {
					held.volcaniteAmulet = true;
				} else if (stack.is(PEItems.ARCANA_RING.get())) {
					held.arcanaRing = true;
				} else if (stack.is(PEItems.SWIFTWOLF_RENDING_GALE.get())) {
					held.swrg = stack;
				}
				//never short circuit: the whole inventory has to be inspected
				return false;
			});
			return held;
		}
	}

	private enum WalkOnType {
		ABLE,
		ABLE_WITH_SPEED,
		UNABLE;

		public boolean canWalk() {
			return this != UNABLE;
		}

		public Predicate<Player> applySpeed(boolean onType) {
			//Note: We do this instead of wrapping it to avoid the capturing lambdas
			if (onType && this == ABLE_WITH_SPEED) {
				return Predicates.alwaysTrue();
			}
			return Predicates.alwaysFalse();
		}
	}
}
