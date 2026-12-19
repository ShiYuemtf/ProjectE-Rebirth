package moze_intel.projecte.client;

import moze_intel.projecte.PECore;
import moze_intel.projecte.gameObjs.container.DMFurnaceContainer;
import moze_intel.projecte.gameObjs.entity.EntitySWRGProjectile;
import moze_intel.projecte.gameObjs.gui.AbstractCollectorScreen;
import moze_intel.projecte.gameObjs.gui.AbstractCondenserScreen;
import moze_intel.projecte.gameObjs.gui.AlchBagScreen;
import moze_intel.projecte.gameObjs.gui.AlchChestScreen;
import moze_intel.projecte.gameObjs.gui.GUIDMFurnace;
import moze_intel.projecte.gameObjs.gui.GUIEternalDensity;
import moze_intel.projecte.gameObjs.gui.GUIMercurialEye;
import moze_intel.projecte.gameObjs.gui.GUIRMFurnace;
import moze_intel.projecte.gameObjs.gui.GUIRelay.GUIRelayMK1;
import moze_intel.projecte.gameObjs.gui.GUIRelay.GUIRelayMK2;
import moze_intel.projecte.gameObjs.gui.GUIRelay.GUIRelayMK3;
import moze_intel.projecte.gameObjs.gui.GUITransmutation;
import moze_intel.projecte.gameObjs.registries.PEBlockEntityTypes;
import moze_intel.projecte.gameObjs.registries.PEBlocks;
import moze_intel.projecte.gameObjs.registries.PEContainerTypes;
import moze_intel.projecte.gameObjs.registries.PEDataComponentTypes;
import moze_intel.projecte.gameObjs.registries.PEEntityTypes;
import moze_intel.projecte.gameObjs.registries.PEItems;
import moze_intel.projecte.events.ToolTipEvent;
import moze_intel.projecte.gameObjs.sound.MovingSoundSWRG;
import moze_intel.projecte.network.PacketHandler;
import moze_intel.projecte.network.PacketHandler.ClientboundRegistration;
import moze_intel.projecte.network.ThreadCheckUpdate;
import moze_intel.projecte.network.commands.client.DumpMissingEmc;
import moze_intel.projecte.rendering.ChestRenderer;
import moze_intel.projecte.rendering.EntitySpriteRenderer;
import moze_intel.projecte.rendering.LayerYue;
import moze_intel.projecte.rendering.PedestalRenderer;
import moze_intel.projecte.rendering.TransmutationRenderingOverlay;
import moze_intel.projecte.utils.ClientKeyHelper;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.TippableArrowRenderer;
import net.minecraft.client.renderer.entity.TntRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.HitResult;

public class PECoreClient implements ClientModInitializer {

	public static final Identifier ACTIVE_OVERRIDE = PECore.rl("active");
	public static final Identifier MODE_OVERRIDE = PECore.rl("mode");

	@Override
	public void onInitializeClient() {
		ThreadCheckUpdate.registerClient();
		registerClientPacketReceivers();
		registerScreens();
		registerKeybindings();
		registerOverlays();
		registerRenderers();
		addLayers();
		DumpMissingEmc.registerClientCommand();

		ClientEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof EntitySWRGProjectile projectile && Minecraft.getInstance().mouseHandler.isMouseGrabbed()) {
				Minecraft.getInstance().getSoundManager().play(new MovingSoundSWRG(projectile, level.getRandom()));
			}
		});

		ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipFlag, lines) ->
				ToolTipEvent.onTooltip(lines, stack, Minecraft.getInstance().player, com.mojang.blaze3d.platform.InputConstants.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_LSHIFT))); //26.3: Screen.hasShiftDown removed

		//Left clicking into empty air with the archangel smite fires a volley, handled server side through the existing packet
		ClientPreAttackCallback.EVENT.register((client, player, clickCount) -> {
			if (clickCount > 0 && player.getMainHandItem().is(PEItems.ARCHANGEL_SMITE.get())
				&& (client.hitResult == null || client.hitResult.getType() == HitResult.Type.MISS)) {
				PECore.packetHandler().activateArchangel();
			}
			return false;
		});
	}

	private void registerClientPacketReceivers() {
		for (ClientboundRegistration<?> registration : PacketHandler.getClientboundRegistrations()) {
			registerClientReceiver(registration);
		}
	}

	private <MSG extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> void registerClientReceiver(ClientboundRegistration<MSG> registration) {
		ClientPlayNetworking.registerGlobalReceiver(registration.type(), (payload, context) -> registration.handler().handle(payload, context::player));
	}

	private void registerScreens() {
		registerScreen(PEContainerTypes.RM_FURNACE_CONTAINER.get(), GUIRMFurnace::new);
		//noinspection RedundantTypeArguments (necessary for it to actually compile)
		PECoreClient.<DMFurnaceContainer, GUIDMFurnace<DMFurnaceContainer>>registerScreen(PEContainerTypes.DM_FURNACE_CONTAINER.get(), GUIDMFurnace::new);
		registerScreen(PEContainerTypes.CONDENSER_CONTAINER.get(), AbstractCondenserScreen.MK1::new);
		registerScreen(PEContainerTypes.CONDENSER_MK2_CONTAINER.get(), AbstractCondenserScreen.MK2::new);
		registerScreen(PEContainerTypes.ALCH_CHEST_CONTAINER.get(), AlchChestScreen::new);
		registerScreen(PEContainerTypes.ALCH_BAG_CONTAINER.get(), AlchBagScreen::new);
		registerScreen(PEContainerTypes.ETERNAL_DENSITY_CONTAINER.get(), GUIEternalDensity::new);
		registerScreen(PEContainerTypes.TRANSMUTATION_CONTAINER.get(), GUITransmutation::new);
		registerScreen(PEContainerTypes.RELAY_MK1_CONTAINER.get(), GUIRelayMK1::new);
		registerScreen(PEContainerTypes.RELAY_MK2_CONTAINER.get(), GUIRelayMK2::new);
		registerScreen(PEContainerTypes.RELAY_MK3_CONTAINER.get(), GUIRelayMK3::new);
		registerScreen(PEContainerTypes.COLLECTOR_MK1_CONTAINER.get(), AbstractCollectorScreen.MK1::new);
		registerScreen(PEContainerTypes.COLLECTOR_MK2_CONTAINER.get(), AbstractCollectorScreen.MK2::new);
		registerScreen(PEContainerTypes.COLLECTOR_MK3_CONTAINER.get(), AbstractCollectorScreen.MK3::new);
		registerScreen(PEContainerTypes.MERCURIAL_EYE_CONTAINER.get(), GUIMercurialEye::new);
	}

	//TODO: 26.3 replaced item property overrides with data driven item models (assets/<ns>/items/<item>.json with range_dispatch),
	// so the ACTIVE/MODE model variants still need to be expressed as item model json files.

	private void registerKeybindings() {
		ClientKeyHelper.registerKeyBindings();
		//26.3: key presses are polled from the client tick, overriding KeyMapping#setDown is no longer reached reliably
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> ClientKeyPressHandler.tick());
		//26.3: Item#inventoryTick only runs on the server now, so the gem armor movement runs before the player tick
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.START_CLIENT_TICK.register(client -> {
			if (client.player != null) {
				GemArmorClientTick.tick(client.player);
			}
		});
	}

	private void registerOverlays() {
		TransmutationRenderingOverlay overlay = new TransmutationRenderingOverlay();
		LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register(overlay::beforeBlockOutline);
		HudElementRegistry.addLast(PECore.rl("transmutation_overlay"), overlay);
	}

	private void registerRenderers() {
		//Block Entity renderers
		registerBER(PEBlockEntityTypes.ALCHEMICAL_CHEST.get(), context -> new ChestRenderer(context, PECore.rl("textures/block/alchemical_chest.png"), PEBlocks.ALCHEMICAL_CHEST));
		registerBER(PEBlockEntityTypes.CONDENSER.get(), context -> new ChestRenderer(context, PECore.rl("textures/block/condenser_mk1.png"), PEBlocks.CONDENSER));
		registerBER(PEBlockEntityTypes.CONDENSER_MK2.get(), context -> new ChestRenderer(context, PECore.rl("textures/block/condenser_mk2.png"), PEBlocks.CONDENSER_MK2));
		registerBER(PEBlockEntityTypes.DARK_MATTER_PEDESTAL.get(), PedestalRenderer::new);

		//Entity renderers
		registerEntityRenderer(PEEntityTypes.WATER_PROJECTILE.get(), context -> new EntitySpriteRenderer<>(context, PECore.rl("textures/entity/water_orb.png")));
		registerEntityRenderer(PEEntityTypes.LAVA_PROJECTILE.get(), context -> new EntitySpriteRenderer<>(context, PECore.rl("textures/entity/lava_orb.png")));
		registerEntityRenderer(PEEntityTypes.MOB_RANDOMIZER.get(), context -> new EntitySpriteRenderer<>(context, PECore.rl("textures/entity/randomizer.png")));
		registerEntityRenderer(PEEntityTypes.LENS_PROJECTILE.get(), context -> new EntitySpriteRenderer<>(context, PECore.rl("textures/entity/lens_explosive.png")));
		registerEntityRenderer(PEEntityTypes.FIRE_PROJECTILE.get(), context -> new EntitySpriteRenderer<>(context, PECore.rl("textures/entity/fireball.png")));
		registerEntityRenderer(PEEntityTypes.SWRG_PROJECTILE.get(), context -> new EntitySpriteRenderer<>(context, PECore.rl("textures/entity/lightning.png")));
		registerEntityRenderer(PEEntityTypes.NOVA_CATALYST_PRIMED.get(), TntRenderer::new);
		registerEntityRenderer(PEEntityTypes.NOVA_CATACLYSM_PRIMED.get(), TntRenderer::new);
		registerEntityRenderer(PEEntityTypes.HOMING_ARROW.get(), TippableArrowRenderer::new);
	}

	private void addLayers() {
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, registrationHelper, context) -> {
			if (renderer instanceof AvatarRenderer<?> playerRenderer) {
				registrationHelper.register(new LayerYue(playerRenderer));
			}
		});
	}
	//26.4: screens, block entity renderers and entity renderers are now client-side registries instead of static register methods
	private static <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void registerScreen(MenuType<? extends M> type,
			MenuScreens.ScreenConstructor<M, U> constructor) {
		Registry.register(BuiltInClientRegistries.MENU_SCREEN,
				ResourceKey.create(ClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(type)),
				(MenuScreens.ScreenConstructor<?, ?>) constructor);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void registerBER(BlockEntityType<?> type, BlockEntityRendererProvider provider) {
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
				ResourceKey.create(ClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type)),
				provider);
	}

	private static <T extends net.minecraft.world.entity.Entity> void registerEntityRenderer(EntityType<? extends T> type,
			EntityRendererProvider<T> provider) {
		Registry.register(BuiltInClientRegistries.ENTITY_RENDERER,
				ResourceKey.create(ClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type)),
				(EntityRendererProvider<?>) provider);
	}
}
