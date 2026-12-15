package io.github.remuriin.bookbound.ui;

import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.core.LayoutCalculator;
import io.github.remuriin.bookbound.core.PanelLayout;
import io.github.remuriin.bookbound.core.Rect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class BookboundPanel {
	private AbstractContainerScreen<?> attachedScreen;
	private PanelLayout layout;

	public void attach(AbstractContainerScreen<?> screen, List<Rect> exclusionAreas) {
		this.attachedScreen = screen;
		Rect invRect = new Rect(screen.leftPos, screen.topPos, screen.imageWidth, screen.imageHeight);
		this.layout = LayoutCalculator.calculate(
			screen.width,
			screen.height,
			invRect,
			exclusionAreas,
			Bookbound.get().config()
		);
	}

	public void detach(Screen screen) {
		if (this.attachedScreen == screen) {
			this.attachedScreen = null;
			this.layout = null;
		}
	}

	public boolean isVisible() {
		return Bookbound.get().isPanelOpen() && this.layout != null;
	}

	public PanelLayout layout() {
		return this.layout;
	}

	public boolean isBlockingMouse(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
		if (!this.isVisible() || this.attachedScreen != screen) {
			return false;
		}
		return this.layout.containsInteractivePoint(mouseX, mouseY, false, false, false);
	}

	public Collection<Rect2i> getExtraGuiAreas() {
		if (!this.isVisible() || this.attachedScreen == null) {
			return List.of();
		}
		List<Rect2i> areas = new ArrayList<>(3);
		Rect body = this.layout.body();
		areas.add(new Rect2i(
			body.x() - LayoutCalculator.SIDE_TAB_OVERHANG,
			body.y() - LayoutCalculator.TOP_TAB_OVERHANG,
			body.width() + LayoutCalculator.SIDE_TAB_OVERHANG,
			body.height() + LayoutCalculator.TOP_TAB_OVERHANG + LayoutCalculator.BOTTOM_ROW_OVERHANG
		));
		return areas;
	}

	public void extract(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tickDelta) {
		if (!this.isVisible()) {
			return;
		}
		if (this.attachedScreen != screen) {
			return;
		}

		PanelLayout l = this.layout;
		BookboundSprites.draw(graphics, BookboundSprites.PANEL_BACKGROUND, l.body());

		// Search bar shell & craftables toggle placeholder
		BookboundSprites.draw(graphics, BookboundSprites.SEARCH_ICON, l.searchIcon());
		BookboundSprites.draw(graphics, BookboundSprites.SEARCH_FIELD, l.searchField());
		graphics.text(
			Minecraft.getInstance().font,
			Component.translatable("jei_bookbound.search.hint"),
			l.searchField().x() + 4,
			l.searchField().y() + 5,
			0xFF8B8B8B,
			false
		);
		BookboundSprites.draw(graphics, BookboundSprites.CRAFTABLES_OFF, l.craftablesToggle());

		// Adaptive 5 x rows empty slot frames
		for (int row = 0; row < l.rows(); row++) {
			for (int col = 0; col < LayoutCalculator.GRID_COLUMNS; col++) {
				int sx = l.gridArea().x() + col * LayoutCalculator.SLOT_SIZE;
				int sy = l.gridArea().y() + row * LayoutCalculator.SLOT_SIZE;
				BookboundSprites.draw(
					graphics,
					BookboundSprites.SLOT_CRAFTABLE,
					sx,
					sy,
					LayoutCalculator.SLOT_SIZE,
					LayoutCalculator.SLOT_SIZE
				);
			}
		}

		// Pager text placeholder
		graphics.centeredText(
			Minecraft.getInstance().font,
			"1/1",
			l.pagerArea().centerX(),
			l.pagerArea().y() + 5,
			0xFFFFFFFF
		);

		// Bottom row shell (floating wrench + bookmark on left, boxed history tab on right)
		BookboundSprites.draw(graphics, BookboundSprites.BOTTOM_WRENCH, l.wrenchButton());
		BookboundSprites.draw(graphics, BookboundSprites.BOTTOM_BOOKMARK, l.bookmarkToggle());
		BookboundSprites.draw(graphics, BookboundSprites.BOTTOM_HISTORY_TAB, l.historyTab());
	}

	public boolean onMouseClicked(AbstractContainerScreen<?> screen, MouseButtonEvent event) {
		return this.isBlockingMouse(screen, event.x(), event.y());
	}
}
