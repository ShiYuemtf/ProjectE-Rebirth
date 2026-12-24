package moze_intel.projecte.gameObjs.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.NotNull;

public abstract class PEContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {

	public boolean switchingToJEI;

	public PEContainerScreen(T container, Inventory invPlayer, Component title, int imageWidth, int imageHeight) {
		super(container, invPlayer, title, imageWidth, imageHeight);
	}

	@Override
	public void removed() {
		if (!switchingToJEI) {
			//If we are not switching to JEI then run the super close method
			// which will exit the container. We don't want to mark the
			// container as exited if it will be revived when leaving JEI
			super.removed();
		}
	}

	//Note: Technically this really should be init(@NotNull Minecraft minecraft, int width, int height)
	// but given we don't actually have any data that would use the resize params we can get away with
	// just resetting the switchingToJEI here
	@Override
	public void init() {
		//Mark that we are not switching to JEI if we start being initialized again
		switchingToJEI = false;
		super.init();
	}

	//26.4: slot widgets are grouped into SlotGroups covering the bounding box of their slots. Those groups are added
	//to children() before widgets created in init(), so an empty gap inside a group (e.g. between the transmutation
	//ring slots) would swallow clicks meant for our buttons and search box. Check our widgets before slot groups.
	@Override
	public Optional<GuiEventListener> getChildAt(double mouseX, double mouseY) {
		List<? extends GuiEventListener> children = children();
		for (GuiEventListener child : children) {
			if (!(child instanceof SlotGroup) && child.isMouseOver(mouseX, mouseY)) {
				return Optional.of(child);
			}
		}
		for (GuiEventListener child : children) {
			if (child instanceof SlotGroup && child.isMouseOver(mouseX, mouseY)) {
				return Optional.of(child);
			}
		}
		return Optional.empty();
	}
}
