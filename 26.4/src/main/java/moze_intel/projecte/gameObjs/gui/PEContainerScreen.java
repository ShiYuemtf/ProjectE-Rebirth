package moze_intel.projecte.gameObjs.gui;

import java.util.Optional;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

public abstract class PEContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {

	public boolean switchingToJEI;

	public PEContainerScreen(T container, Inventory invPlayer, Component title, int imageWidth, int imageHeight) {
		super(container, invPlayer, title, imageWidth, imageHeight);
	}

	@Override
	public Optional<GuiEventListener> getChildAt(double x, double y) {
		//26.4: AbstractContainerScreen registers slot groups as children whose bounding boxes cover the whole
		//slot area, and the default lookup stops at the first child under the cursor. Check regular widgets
		//(buttons, text boxes, ...) first so the slot groups cannot shadow them.
		for (GuiEventListener child : children()) {
			if (!(child instanceof SlotGroup) && child.isMouseOver(x, y)) {
				return Optional.of(child);
			}
		}
		for (GuiEventListener child : children()) {
			if (child instanceof SlotGroup && child.isMouseOver(x, y)) {
				return Optional.of(child);
			}
		}
		return Optional.empty();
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
}
