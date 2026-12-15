package io.github.remuriin.bookbound.ui.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.remuriin.bookbound.core.PanelLayout;
import io.github.remuriin.bookbound.core.PanelState;
import io.github.remuriin.bookbound.core.Rect;
import io.github.remuriin.bookbound.core.SideTab;
import io.github.remuriin.bookbound.ui.BookboundSounds;
import io.github.remuriin.bookbound.ui.BookboundSprites;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.function.Consumer;

public final class SideTabStrip {
	private static final int TAB_SELECTED_WIDTH = 35;
	private static final int TAB_UNSELECTED_WIDTH = 31;
	private static final int TAB_HEIGHT = 26;
	private static final int TAB_PITCH = 27;
	private static final int ARROW_WIDTH = 17;
	private static final int ARROW_HEIGHT = 11;

	private record LayoutMetrics(int window, boolean hasPaging, int startY) {
	}

	private static LayoutMetrics metrics(PanelLayout layout, PanelState state, int tabCount) {
		int bodyY = layout.body().y();
		int bottomLimit = state.isRecipeContext()
			? layout.sortToggleTab().y() - 3
			: layout.body().bottom() - 3;
		int maxNoArrows = Math.max(1, (bottomLimit - (bodyY + 3) + 1) / TAB_PITCH);
		if (tabCount <= maxNoArrows) {
			return new LayoutMetrics(maxNoArrows, false, bodyY + 3);
		}
		int availWithArrows = (bottomLimit - ARROW_HEIGHT - 2) - (bodyY + 17);
		int window = Math.max(1, (availWithArrows + 1) / TAB_PITCH);
		return new LayoutMetrics(window, true, bodyY + 17);
	}

	public void extractUnselected(
		GuiGraphicsExtractor graphics, PanelLayout layout, PanelState state, List<SideTab> tabs, int mouseX, int mouseY
	) {
		extractLayer(graphics, layout, state, tabs, mouseX, mouseY, false);
	}

	public void extractSelected(
		GuiGraphicsExtractor graphics, PanelLayout layout, PanelState state, List<SideTab> tabs, int mouseX, int mouseY
	) {
		extractLayer(graphics, layout, state, tabs, mouseX, mouseY, true);
	}

	private void extractLayer(
		GuiGraphicsExtractor graphics,
		PanelLayout layout,
		PanelState state,
		List<SideTab> tabs,
		int mouseX,
		int mouseY,
		boolean selectedPass
	) {
		if (tabs.isEmpty()) return;

		LayoutMetrics m = metrics(layout, state, tabs.size());
		int window = m.window();
		boolean hasPaging = m.hasPaging();
		int maxPage = hasPaging ? Math.max(0, (tabs.size() - 1) / window) : 0;
		int page = hasPaging ? Math.max(0, Math.min(maxPage, state.sideTabPage())) : 0;

		int bodyX = layout.body().x();
		int startY = m.startY();
		int startIndex = page * window;
		int endIndex = Math.min(tabs.size(), startIndex + window);

		if (!selectedPass && hasPaging) {
			Rect upRect = upArrowRect(layout);
			Identifier upSprite = page <= 0 ? BookboundSprites.TAB_SCROLL_UP_DISABLED
				: (upRect.contains(mouseX, mouseY) ? BookboundSprites.TAB_SCROLL_UP_HIGHLIGHTED : BookboundSprites.TAB_SCROLL_UP);
			BookboundSprites.draw(graphics, upSprite, upRect);

			Rect downRect = downArrowRect(layout, window, startY);
			Identifier downSprite = page >= maxPage ? BookboundSprites.TAB_SCROLL_DOWN_DISABLED
				: (downRect.contains(mouseX, mouseY) ? BookboundSprites.TAB_SCROLL_DOWN_HIGHLIGHTED : BookboundSprites.TAB_SCROLL_DOWN);
			BookboundSprites.draw(graphics, downSprite, downRect);
		}

		SideTab hoveredTab = null;
		for (int i = startIndex; i < endIndex; i++) {
			SideTab tab = tabs.get(i);
			int row = i - startIndex;
			int tabY = startY + row * TAB_PITCH;
			boolean selected = state.context() != PanelState.Context.HISTORY && tab.id().equals(state.sideTabId());
			if (selected != selectedPass) continue;

			int tabX = selected ? bodyX - 32 : bodyX - 30;
			int tabW = selected ? TAB_SELECTED_WIDTH : TAB_UNSELECTED_WIDTH;
			Identifier sprite = selected ? BookboundSprites.TAB_SIDE_SELECTED : BookboundSprites.TAB_SIDE;
			BookboundSprites.draw(graphics, sprite, tabX, tabY, tabW, TAB_HEIGHT);

			int iconBaseX = selected ? tabX + 9 : tabX + 8;
			int iconY = tabY + 5;
			if (!tab.secondaryIcon().isEmpty()) {
				graphics.fakeItem(tab.primaryIcon(), iconBaseX - 3, iconY);
				graphics.fakeItem(tab.secondaryIcon(), iconBaseX + 4, iconY);
			} else if (!tab.primaryIcon().isEmpty()) {
				graphics.fakeItem(tab.primaryIcon(), iconBaseX, iconY);
			}

			Rect hitRect = new Rect(tabX, tabY, tabW - 3, TAB_HEIGHT);
			if (hitRect.contains(mouseX, mouseY)) {
				hoveredTab = tab;
			}
		}

		if (hoveredTab != null) {
			graphics.setTooltipForNextFrame(Minecraft.getInstance().font, hoveredTab.title(), mouseX, mouseY);
		}
	}

	public boolean onMouseClicked(
		MouseButtonEvent event,
		PanelLayout layout,
		PanelState state,
		List<SideTab> tabs,
		Consumer<String> onSelectTab
	) {
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT || tabs.isEmpty()) {
			return false;
		}
		double mx = event.x();
		double my = event.y();

		LayoutMetrics m = metrics(layout, state, tabs.size());
		int window = m.window();
		boolean hasPaging = m.hasPaging();
		int maxPage = hasPaging ? Math.max(0, (tabs.size() - 1) / window) : 0;
		int page = hasPaging ? Math.max(0, Math.min(maxPage, state.sideTabPage())) : 0;
		int startY = m.startY();

		if (hasPaging) {
			if (page > 0 && upArrowRect(layout).contains(mx, my)) {
				state.setSideTabPage(page - 1, tabs.size(), window);
				BookboundSounds.playClick();
				return true;
			}
			if (page < maxPage && downArrowRect(layout, window, startY).contains(mx, my)) {
				state.setSideTabPage(page + 1, tabs.size(), window);
				BookboundSounds.playClick();
				return true;
			}
		}

		int startIndex = page * window;
		int endIndex = Math.min(tabs.size(), startIndex + window);
		int bodyX = layout.body().x();
		for (int i = startIndex; i < endIndex; i++) {
			SideTab tab = tabs.get(i);
			int row = i - startIndex;
			int tabY = startY + row * TAB_PITCH;
			boolean selected = state.context() != PanelState.Context.HISTORY && tab.id().equals(state.sideTabId());
			int tabX = selected ? bodyX - 32 : bodyX - 30;
			int tabW = selected ? TAB_SELECTED_WIDTH : TAB_UNSELECTED_WIDTH;
			Rect hit = new Rect(tabX, tabY, tabW - 3, TAB_HEIGHT);
			if (hit.contains(mx, my)) {
				BookboundSounds.playClick();
				onSelectTab.accept(tab.id());
				return true;
			}
		}
		return false;
	}

	public boolean onMouseScrolled(
		double mouseX,
		double mouseY,
		double scrollY,
		PanelLayout layout,
		PanelState state,
		List<SideTab> tabs
	) {
		if (!layout.sideTabsArea().contains(mouseX, mouseY)) {
			return false;
		}
		LayoutMetrics m = metrics(layout, state, tabs.size());
		if (!m.hasPaging() || scrollY == 0) {
			return false;
		}
		int maxPage = Math.max(0, (tabs.size() - 1) / m.window());
		int delta = scrollY > 0 ? -1 : 1;
		int next = Math.max(0, Math.min(maxPage, state.sideTabPage() + delta));
		state.setSideTabPage(next, tabs.size(), m.window());
		return true;
	}

	private static Rect upArrowRect(PanelLayout layout) {
		return new Rect(layout.body().x() - 23, layout.body().y() + 4, ARROW_WIDTH, ARROW_HEIGHT);
	}

	private static Rect downArrowRect(PanelLayout layout, int window, int startY) {
		return new Rect(layout.body().x() - 23, startY + window * TAB_PITCH + 1, ARROW_WIDTH, ARROW_HEIGHT);
	}
}
