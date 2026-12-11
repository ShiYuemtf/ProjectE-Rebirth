package moze_intel.projecte.gameObjs.gui;

import java.math.BigInteger;
import moze_intel.projecte.PECore;
import moze_intel.projecte.gameObjs.container.TransmutationContainer;
import moze_intel.projecte.gameObjs.container.inventory.TransmutationInventory;
import moze_intel.projecte.utils.EMCHelper;
import moze_intel.projecte.utils.TransmutationEMCFormatter;
import moze_intel.projecte.utils.text.PELang;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.NotNull;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

public class GUITransmutation extends PEContainerScreen<TransmutationContainer> {

	private static final BigInteger MAX_EXACT_TRANSMUTATION_DISPLAY = BigInteger.valueOf(1_000_000_000_000L);
	private static final Identifier texture = PECore.rl("textures/gui/transmute.png");
	//perf: static text, build the components once instead of allocating them every frame
	private static final Component[] LEARNED = {
			PELang.TRANSMUTATION_LEARNED_1.translate(), PELang.TRANSMUTATION_LEARNED_2.translate(),
			PELang.TRANSMUTATION_LEARNED_3.translate(), PELang.TRANSMUTATION_LEARNED_4.translate(),
			PELang.TRANSMUTATION_LEARNED_5.translate(), PELang.TRANSMUTATION_LEARNED_6.translate(),
			PELang.TRANSMUTATION_LEARNED_7.translate(), PELang.TRANSMUTATION_LEARNED_8.translate()
	};
	private static final int[] LEARNED_X = {98, 99, 100, 101, 102, 103, 104, 107};
	private static final int[] LEARNED_Y = {30, 38, 46, 54, 62, 70, 78, 86};
	private static final Component[] UNLEARNED = {
			PELang.TRANSMUTATION_UNLEARNED_1.translate(), PELang.TRANSMUTATION_UNLEARNED_2.translate(),
			PELang.TRANSMUTATION_UNLEARNED_3.translate(), PELang.TRANSMUTATION_UNLEARNED_4.translate(),
			PELang.TRANSMUTATION_UNLEARNED_5.translate(), PELang.TRANSMUTATION_UNLEARNED_6.translate(),
			PELang.TRANSMUTATION_UNLEARNED_7.translate(), PELang.TRANSMUTATION_UNLEARNED_8.translate(),
			PELang.TRANSMUTATION_UNLEARNED_9.translate()
	};
	private static final int[] UNLEARNED_X = {97, 98, 99, 100, 101, 102, 103, 104, 107};
	private static final int[] UNLEARNED_Y = {22, 30, 38, 46, 54, 62, 70, 78, 86};

	private final TransmutationInventory inv;
	private EditBox textBoxFilter;
	private Button previous, next;
	//perf: the screen redraws every frame, so only rebuild the EMC label when the value actually changes
	@Nullable
	private Component cachedEmcText;
	@Nullable
	private BigInteger cachedEmcValue;

	public GUITransmutation(TransmutationContainer container, Inventory invPlayer, Component title) {
		super(container, invPlayer, title, 228, 196);
		this.inv = container.transmutationInventory;
		
		
		this.titleLabelX = 6;
		this.titleLabelY = 8;
	}

	@Override
	public void init() {
		super.init();

		this.textBoxFilter = addWidget(new EditBox(this.font, leftPos + 83, topPos + 8, 55, 10, Component.empty()));
		this.textBoxFilter.setResponder(inv::updateFilter);

		//Note: We don't have to change the filter when changing pages as the filter should already be set
		previous = addRenderableWidget(Button.builder(Component.literal("<"), b -> inv.previousPage())
				.pos(leftPos + 125, topPos + 100)
				.size(14, 14)
				.build());
		next = addRenderableWidget(Button.builder(Component.literal(">"), b -> inv.nextPage())
				.pos(leftPos + 193, topPos + 100)
				.size(14, 14)
				.build());
		updateButtons();
	}

	@Override
	protected void repositionElements() {
		if (textBoxFilter == null) return;
		String filter = this.textBoxFilter.getValue();
		rebuildWidgets();
		this.textBoxFilter.setValue(filter);
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		updateButtons();
	}

	private void updateButtons() {
		if (previous != null) {
			previous.active = inv.hasPreviousPage();
		}
		if (next != null) {
			next.active = inv.hasNextPage();
		}
	}

	@Override
	public void extractBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		//26.3: Screen#extractBackground draws the vanilla dim/blur backdrop; skipping it removes the shading behind the GUI
		super.extractBackground(graphics, mouseX, mouseY, partialTicks);
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
		this.textBoxFilter.extractWidgetRenderState(graphics, mouseX, mouseY, partialTicks);
	}

	@Override
	protected void extractLabels(@NotNull GuiGraphicsExtractor graphics, int x, int y) {
		graphics.text(font, title, titleLabelX, titleLabelY, 0xFF404040, false);
		//Don't render inventory as we don't have space
		graphics.text(font, PELang.EMC_TOOLTIP.translate(""), 6, this.imageHeight - 104, 0xFF404040, false);
		graphics.text(font, formatAvailableEmc(), 6, this.imageHeight - 94, 0xFF404040, false);

		if (inv.learnFlag > 0) {
			for (int i = 0; i < LEARNED.length; i++) {
				graphics.text(font, LEARNED[i], LEARNED_X[i], LEARNED_Y[i], 0xFF404040, false);
			}

			inv.learnFlag--;
		}

		if (inv.unlearnFlag > 0) {
			for (int i = 0; i < UNLEARNED.length; i++) {
				graphics.text(font, UNLEARNED[i], UNLEARNED_X[i], UNLEARNED_Y[i], 0xFF404040, false);
			}

			inv.unlearnFlag--;
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (textBoxFilter.isFocused()) {
			//Manually make it so that hitting escape when the filter is focused will exit the focus
			if (event.key() == InputConstants.KEY_ESCAPE) {
				textBoxFilter.setFocused(false);
				return true;
			}
			//Otherwise have it handle the key press
			//This is where key combos and deletion is handled, and where we bypass the inventory key closing the screen
			return textBoxFilter.keyPressed(event);
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double x = event.x(), y = event.y();
		if (textBoxFilter.isMouseOver(x, y)) {
			if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
				//Note: Clearing filter will be handled by the text box's responder
				this.textBoxFilter.setValue("");
			}
		} else if (textBoxFilter.isFocused()) {
			if (hoveredSlot == null || (!hoveredSlot.hasItem() && menu.getCarried().isEmpty())) {
				textBoxFilter.setFocused(false);
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	private Component formatAvailableEmc() {
		BigInteger value = inv.getAvailableEmc();
		if (cachedEmcText == null || !value.equals(cachedEmcValue)) {
			cachedEmcValue = value;
			cachedEmcText = TransmutationEMCFormatter.formatEMC(value);
		}
		return cachedEmcText;
	}

	@Override
	public void removed() {
		super.removed();
		inv.learnFlag = 0;
		inv.unlearnFlag = 0;
	}

	@Override
	protected void extractTooltip(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		BigInteger emcAmount = inv.getAvailableEmc();

		if (emcAmount.compareTo(MAX_EXACT_TRANSMUTATION_DISPLAY) < 0) {
			super.extractTooltip(graphics, mouseX, mouseY);
			return;
		}

		int emcLeft = leftPos;
		int emcRight = emcLeft + 82;
		int emcTop = 95 + topPos;
		int emcBottom = emcTop + 15;

		if (mouseX > emcLeft && mouseX < emcRight && mouseY > emcTop && mouseY < emcBottom) {
			//26.3 moved the tooltip queue onto GuiGraphicsExtractor
			graphics.setTooltipForNextFrame(font, PELang.EMC_TOOLTIP.translate(EMCHelper.formatEmc(emcAmount)), mouseX, mouseY);
		} else {
			super.extractTooltip(graphics, mouseX, mouseY);
		}
	}
}