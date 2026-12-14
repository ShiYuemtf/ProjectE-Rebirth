package moze_intel.projecte.network.packets.to_server;

import moze_intel.projecte.events.PlayerEvents;
import moze_intel.projecte.network.packets.IPEPacket;
import moze_intel.projecte.platform.network.NetworkEvent;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/**
 * Sent by the client whenever vanilla rebuilds its {@code LocalPlayer} (dimension change / respawn) or when it
 * detects its knowledge snapshot is empty. The client's capability providers are keyed by the Player instance,
 * so every rebuild starts with an empty transmutation table until the server re-sends the snapshot.
 */
public class RequestSyncPKT implements IPEPacket {

	@Override
	public void handle(NetworkEvent.Context context) {
		ServerPlayer player = context.getSender();
		if (player != null) {
			PlayerEvents.fullSync(player);
		}
	}

	@Override
	public void encode(FriendlyByteBuf buffer) {
	}

	public static RequestSyncPKT decode(FriendlyByteBuf buffer) {
		return new RequestSyncPKT();
	}
}
