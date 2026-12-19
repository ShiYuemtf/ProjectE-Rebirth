package moze_intel.projecte.gameObjs.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import moze_intel.projecte.PECore;
import moze_intel.projecte.gameObjs.container.CondenserContainer;
import moze_intel.projecte.gameObjs.container.CondenserMK2Container;
import moze_intel.projecte.utils.EMCHelper;
import moze_intel.projecte.utils.TransmutationEMCFormatter;
import moze_intel.projecte.utils.text.PELang;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class AbstractCondenserScreen<T extends CondenserContainer> extends PEContainerScreen<T> {

	//perf: the screen redraws every frame, so only rebuild the EMC label when the value actually changes
	private long cachedEmcValue = Long.MIN_VALUE;
	@Nullable
	private Component cachedEmcText;

	public AbstractCondenserScreen(T condenser, Inventory playerInventory, Component title) {
		super(condenser, playerInventory, title, 255, 233);
		
		
	}

	protected abstract Identifier getTexture();

	@Override
	public void extractBackground(@NotNull GuiGraphicsExtractor graphics) {
		//26.3: Screen#extractBackground draws the vanilla dim/blur backdrop; skipping it removes the shading behind the GUI
		super.extractBackground(graphics);
		//26.3: shader state is supplied by RenderPipeline (GUI_TEXTURED) on the blit call
		graphics.blit(GuiPipeline.TEXTURED, getTexture(), leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);

		int progress = menu.getProgressScaled();
		graphics.blit(GuiPipeline.TEXTURED, getTexture(), leftPos + 33, topPos + 10, 0, 235, progress, 10, 256, 256);
	}

	@Override
	protected void extractLabels(@NotNull GuiGraphicsExtractor graphics) {
		//Don't render title or inventory as we don't have space
		long toDisplay = Math.min(menu.displayEmc.get(), menu.requiredEmc.get());
		if (cachedEmcText == null || toDisplay != cachedEmcValue) {
			cachedEmcValue = toDisplay;
			cachedEmcText = TransmutationEMCFormatter.formatEMC(toDisplay);
		}
		graphics.text(font, cachedEmcText, 140, 10, 0xFF404040, false);
	}

	@Override
	public void extractContents(@NotNull GuiGraphicsExtractor graphics) {
		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();
		long toDisplay = Math.min(menu.displayEmc.get(), menu.requiredEmc.get());

		if (toDisplay < 1e12) {
			super.extractContents(graphics);
			return;
		}

		int emcLeft = 140 + leftPos;
		int emcRight = emcLeft + 110;
		int emcTop = 6 + topPos;
		int emcBottom = emcTop + 15;

		if (mouseX > emcLeft && mouseX < emcRight && mouseY > emcTop && mouseY < emcBottom) {
			graphics.setTooltipForNextFrame(font, PELang.EMC_TOOLTIP.translate(EMCHelper.formatEmc(toDisplay)), mouseX, mouseY);
		} else {
			super.extractContents(graphics);
		}
	}

	public static class MK1 extends AbstractCondenserScreen<CondenserContainer> {

		public MK1(CondenserContainer condenser, Inventory playerInventory, Component title) {
			super(condenser, playerInventory, title);
		}

		@Override
		protected Identifier getTexture() {
			return PECore.rl("textures/gui/condenser.png");
		}
	}

	public static class MK2 extends AbstractCondenserScreen<CondenserMK2Container> {

		public MK2(CondenserMK2Container condenser, Inventory playerInventory, Component title) {
			super(condenser, playerInventory, title);
		}

		@Override
		protected Identifier getTexture() {
			return PECore.rl("textures/gui/condenser_mk2.png");
		}
	}
}