package moze_intel.projecte.client;

import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import moze_intel.projecte.gameObjs.registries.PEItems;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * 26.3 removed the client side Item#inventoryTick call: ItemStack#inventoryTick only forwards to
 * Item#inventoryTick when the level is a ServerLevel, and EntityEquipment#tick therefore never runs the
 * item tick on the client. The gem armor movement code has to tick from the player tick instead.
 */
public final class GemArmorClientTick {

	private static final Vec3 VERTICAL_MOVEMENT = new Vec3(0, 0.1, 0);
	private static final Vec3 DOWNWARD_MOVEMENT = new Vec3(0, -0.32F, 0);
	private static final Int2LongMap LAST_JUMP = new Int2LongOpenHashMap();
	private static Player lastPlayer;
	private static int lastTickCount = -1;

	private GemArmorClientTick() {
	}

	public static void tick(Player player) {
		if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) {
			return;
		}
		//26.x: START_CLIENT_TICK fires once per rendered frame, and a paused single player game keeps firing it while
		//the player itself is not ticking. Boosting once per frame for the length of the pause stacks into hundreds of
		//m/tick of velocity, so the game looked like it launched the player on resume (fly up / speed burst). Gate on
		//the player's own tick counter so the boost stays one per real tick.
		if (player == lastPlayer && player.tickCount == lastTickCount) {
			return;
		}
		lastPlayer = player;
		lastTickCount = player.tickCount;
		if (hasPiece(player, EquipmentSlot.FEET, PEItems.GEM_BOOTS.get())) {
			tickBoots(player);
		}
		if (hasPiece(player, EquipmentSlot.LEGS, PEItems.GEM_LEGGINGS.get())) {
			tickLegs(player);
		}
	}

	private static boolean hasPiece(Player player, EquipmentSlot slot, net.minecraft.world.item.Item item) {
		ItemStack stack = player.getItemBySlot(slot);
		return !stack.isEmpty() && stack.is(item);
	}

	private static void tickBoots(Player player) {
		boolean flying = player.getAbilities().flying;
		if (!flying && Input.isJumpPressed(player)) {
			player.addDeltaMovement(VERTICAL_MOVEMENT);
		}
		if (!player.onGround()) {
			Vec3 deltaMovement = player.getDeltaMovement();
			if (deltaMovement.y() <= 0) {
				player.setDeltaMovement(deltaMovement = deltaMovement.multiply(1, 0.9, 1));
			}
			if (!flying) {
				if (player.zza < 0) {//Moving backwards
					player.setDeltaMovement(deltaMovement.multiply(0.9, 1, 0.9));
				} else if (player.zza > 0 && deltaMovement.lengthSqr() < 3) {//Moving forwards
					player.setDeltaMovement(deltaMovement.multiply(1.1, 1, 1.1));
				}
			}
		}
	}

	private static boolean jumpedRecently(Player player) {
		return LAST_JUMP.containsKey(player.getId()) && player.level().getGameTime() - LAST_JUMP.get(player.getId()) < 5;
	}

	private static void tickLegs(Player player) {
		//Fabric has no LivingJumpEvent, so approximate the jump moment client side as the first tick the player rises while airborne
		if (!player.onGround() && player.getDeltaMovement().y() > 0 && !jumpedRecently(player)) {
			LAST_JUMP.put(player.getId(), player.level().getGameTime());
		}
		if (player.isSecondaryUseActive() && !player.onGround() && player.getDeltaMovement().y() > -8 && !jumpedRecently(player)) {
			player.addDeltaMovement(DOWNWARD_MOVEMENT);
		}
	}

	/**
	 * Nested so that the client only LocalPlayer type is never resolved on a dedicated server.
	 */
	private static final class Input {

		private static boolean isJumpPressed(Player player) {
			return player instanceof LocalPlayer clientPlayer && clientPlayer.input.keyPresses.jump(); //26.3: ClientInput exposes an Input record
		}
	}
}
