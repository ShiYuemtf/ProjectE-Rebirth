package moze_intel.projecte.events;

import javax.annotation.Nullable;
import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.capability.CapabilityHelper;
import moze_intel.projecte.emc.EMCMappingHandler;
import moze_intel.projecte.network.PacketHandler;
import moze_intel.projecte.network.packets.to_server.RequestSyncPKT;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;

/**
 * Client-side guard for the login snapshot. Knowledge and alchemical bag providers live in an identity map keyed by
 * the {@link Player} instance (see {@code CapabilityHelper}), and vanilla builds a brand new {@code LocalPlayer} on
 * every dimension change / respawn. The server's world-change sync can be handled before that rebuild, so the new
 * instance would otherwise stay blank until the player quits and rejoins the world.
 */
public final class ClientSyncState {

	private static final int CHECK_INTERVAL = 20;
	private static final int MAX_REQUESTS = 5;

	@Nullable
	private static Player lastPlayer;
	@Nullable
	private static CompoundTag lastSnapshot;
	private static int cooldown;
	private static int failedRequests;

	/**
	 * Records the last complete snapshot received, so an empty knowledge set can be told apart from a lost packet.
	 */
	public static void noteSnapshot(CompoundTag nbt) {
		lastSnapshot = nbt.copy();
		failedRequests = 0;
	}

	/**
	 * The server explicitly cleared knowledge; an empty table is now the expected state.
	 */
	public static void noteCleared() {
		lastSnapshot = new CompoundTag();
		failedRequests = 0;
	}

	public static void reset() {
		lastPlayer = null;
		lastSnapshot = null;
		cooldown = 0;
		failedRequests = 0;
	}

	public static void tick(Minecraft client) {
		Player player = client.player;
		if (player == null) {
			lastPlayer = null;
			return;
		}
		if (player != lastPlayer) {
			//A fresh LocalPlayer means a fresh, empty capability set: always re-request, whatever the ordering of
			//the vanilla respawn packet and the server's own sync packets was.
			lastPlayer = player;
			failedRequests = 0;
			cooldown = CHECK_INTERVAL;
			request();
			return;
		}
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		cooldown = CHECK_INTERVAL;
		if (failedRequests >= MAX_REQUESTS) {
			return;
		}
		//An empty EMC table also leaves the table's output slots blank even when knowledge survived.
		if (EMCMappingHandler.getEmcMapSize() > 0) {
			CompoundTag snapshot = lastSnapshot;
			boolean expected = snapshot == null || snapshot.getBoolean("fullknowledge")
					|| !snapshot.getList("knowledge", Tag.TAG_COMPOUND).isEmpty();
			if (!expected || !CapabilityHelper.getCapability(player, PECapabilities.KNOWLEDGE_CAPABILITY)
					.map(cap -> !cap.getKnowledge().isEmpty()).orElse(false)) {
				//Knowledge was populated on the server but not here: the sync landed on the old LocalPlayer.
				if (expected) {
					request();
				}
			}
		} else {
			request();
		}
	}

	private static void request() {
		failedRequests++;
		PacketHandler.sendToServer(new RequestSyncPKT());
	}

	private ClientSyncState() {
	}
}
