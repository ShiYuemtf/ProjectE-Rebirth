package moze_intel.projecte.utils;

import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.platform.InputConstants;
import moze_intel.projecte.utils.text.TextComponentUtil;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class ClientKeyHelper {

	private static ImmutableMap<PEKeybind, KeyMapping> peToMc = ImmutableMap.of();
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("projecte", "main"));

	/**
	 * Called by the client mod initializer to register all ProjectEF key bindings.
	 *
	 * @implNote Fabric's plain {@link KeyMapping} has no modifier support and duplicate physical keys mask one another, so
	 * one armor key is registered and X / shift + X are dispatched by {@code ClientKeyPressHandler}.
	 */
	public static void registerKeyBindings() {
		ImmutableMap.Builder<PEKeybind, KeyMapping> builder = ImmutableMap.builder();
		KeyMapping armorToggle = registerKeyBinding(PEKeybind.BOOTS_TOGGLE, InputConstants.KEY_X);
		builder.put(PEKeybind.HELMET_TOGGLE, armorToggle);
		builder.put(PEKeybind.BOOTS_TOGGLE, armorToggle);
		addKeyBinding(builder, PEKeybind.CHARGE, InputConstants.KEY_V);
		addKeyBinding(builder, PEKeybind.EXTRA_FUNCTION, InputConstants.KEY_C);
		addKeyBinding(builder, PEKeybind.FIRE_PROJECTILE, InputConstants.KEY_R);
		addKeyBinding(builder, PEKeybind.MODE, InputConstants.KEY_G);
		peToMc = builder.build();
	}

	private static void addKeyBinding(ImmutableMap.Builder<PEKeybind, KeyMapping> builder, PEKeybind keyBind, int keyCode) {
		builder.put(keyBind, registerKeyBinding(keyBind, keyCode));
	}

	private static KeyMapping registerKeyBinding(PEKeybind keyBind, int keyCode) {
		KeyMapping keyMapping = new KeyMapping(keyBind.getTranslationKey(), InputConstants.Type.KEYBOARD, keyCode, CATEGORY);
		KeyMappingHelper.registerKeyMapping(keyMapping);
		return keyMapping;
	}

	public static KeyMapping getKeyMapping(PEKeybind keybind) {
		return peToMc.get(keybind);
	}

	public static Component getKeyName(PEKeybind k) {
		KeyMapping keyMapping = peToMc.get(k);
		Component keyName = keyMapping == null ? TextComponentUtil.build(k) : keyMapping.getTranslatedKeyMessage();		if (k == PEKeybind.HELMET_TOGGLE) {
			return Component.translatable("key.keyboard.left.shift").append(" + ").append(keyName);
		}
		return keyName;
	}
}
