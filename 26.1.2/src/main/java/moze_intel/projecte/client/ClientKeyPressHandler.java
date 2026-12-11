package moze_intel.projecte.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.EnumMap;
import java.util.Map;
import moze_intel.projecte.network.PENetwork;
import moze_intel.projecte.network.packets.to_server.KeyPressPKT;
import moze_intel.projecte.utils.ClientKeyHelper;
import moze_intel.projecte.utils.PEKeybind;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * 26.3 polls key state instead of letting a {@link KeyMapping} subclass fire the packet.
 *
 * <p>Overriding {@code KeyMapping#setDown} is not reliable in 26.3: {@code KeyboardHandler} only reaches it through the
 * static {@code KeyMapping#set} helper, and the click/down state is reset by screen handling in ways that swallow the
 * edge. Polling the bound key from the client tick is independent of that plumbing and still honours rebinds because the
 * bound key is read back from the mapping.
 */
public final class ClientKeyPressHandler {

	private static final Map<PEKeybind, Boolean> LAST_DOWN = new EnumMap<>(PEKeybind.class);
	private static final PEKeybind[] POLLED = {
			PEKeybind.CHARGE, PEKeybind.EXTRA_FUNCTION, PEKeybind.FIRE_PROJECTILE, PEKeybind.MODE
	};

	private ClientKeyPressHandler() {
	}

	public static void tick() {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || minecraft.screen != null) { //26.1.2: Minecraft#screen is still a public field
			//Never fire while a screen is open, and reset the edge state so the next press is seen
			LAST_DOWN.clear();
			return;
		}
		//Plain X toggles the boots, shift + X toggles the helmet, matching the old NeoForge behaviour
		boolean armorDown = isDown(PEKeybind.BOOTS_TOGGLE);
		if (armorDown && !LAST_DOWN.getOrDefault(PEKeybind.BOOTS_TOGGLE, false)) {
			boolean helmet = isKeyDown(minecraft, InputConstants.KEY_LSHIFT) || isKeyDown(minecraft, InputConstants.KEY_RSHIFT);
			PENetwork.sendToServer(new KeyPressPKT(helmet ? PEKeybind.HELMET_TOGGLE : PEKeybind.BOOTS_TOGGLE));
		}
		LAST_DOWN.put(PEKeybind.BOOTS_TOGGLE, armorDown);
		for (PEKeybind keybind : POLLED) {
			boolean down = isDown(keybind);
			if (down && !LAST_DOWN.getOrDefault(keybind, false)) {
				PENetwork.sendToServer(new KeyPressPKT(keybind));
			}
			LAST_DOWN.put(keybind, down);
		}
	}

	private static boolean isKeyDown(Minecraft minecraft, int keyCode) {
		//26.2: InputConstants.isKeyDown takes the window as well
		return InputConstants.isKeyDown(minecraft.getWindow(), keyCode);
	}

	private static boolean isDown(PEKeybind keybind) {
		KeyMapping mapping = ClientKeyHelper.getKeyMapping(keybind);
		if (mapping == null) {
			return false;
		}
		InputConstants.Key key = KeyMappingHelper.getBoundKeyOf(mapping);
		return key.getType() == InputConstants.Type.KEYSYM && !mapping.isUnbound() && isKeyDown(Minecraft.getInstance(), key.getValue());
	}
}
