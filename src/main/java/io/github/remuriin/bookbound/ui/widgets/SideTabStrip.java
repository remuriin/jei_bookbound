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

	public int visibleWindowSize(PanelLayout layout, PanelState state) {
		if (state.isRecipeContext() && layout.body().height() < 215) {
			return 4;
		}
		return PanelState.SIDE_TAB_WINDOW;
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

		int window = visibleWindowSize(layout, state);
		boolean hasPaging = tabs.size() > window;
		int maxPage = Math.max(0, (tabs.size() - 1) / window);
		int page = Math.max(0, Math.min(maxPage, state.sideTabPage()));

		int bodyX = layout.body().x();
		int bodyY = layout.body().y();

		int startY = hasPaging ? bodyY + 17 : bodyY + 3;
		int startIndex = page * window;
		int endIndex = Math.min(tabs.size(), startIndex + window);

		if (!selectedPass && hasPaging) {
			Rect upRect = upArrowRect(layout);
			if (page > 0) {
				Identifier upSprite = upRect.contains(mouseX, mouseY)
					? BookboundSprites.TAB_SCROLL_UP_HIGHLIGHTED
					: BookboundSprites.TAB_SCROLL_UP;
				BookboundSprites.draw(graphics, upSprite, upRect);
			}
			Rect downRect = downArrowRect(layout, window, startY);
			if (page < maxPage) {
				Identifier downSprite = downRect.contains(mouseX, mouseY)
					? BookboundSprites.TAB_SCROLL_DOWN_HIGHLIGHTED
					: BookboundSprites.TAB_SCROLL_DOWN;
				BookboundSprites.draw(graphics, downSprite, downRect);
			}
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

		int window = visibleWindowSize(layout, state);
		boolean hasPaging = tabs.size() > window;
		int maxPage = Math.max(0, (tabs.size() - 1) / window);
		int page = Math.max(0, Math.min(maxPage, state.sideTabPage()));
		int startY = hasPaging ? layout.body().y() + 17 : layout.body().y() + 3;

		if (hasPaging) {
			if (page > 0 && upArrowRect(layout).contains(mx, my)) {
				state.setSideTabPage(page - 1, tabs.size());
				BookboundSounds.playClick();
				return true;
			}
			if (page < maxPage && downArrowRect(layout, window, startY).contains(mx, my)) {
				state.setSideTabPage(page + 1, tabs.size());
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
		int window = visibleWindowSize(layout, state);
		if (tabs.size() <= window || scrollY == 0) {
			return false;
		}
		int maxPage = Math.max(0, (tabs.size() - 1) / window);
		int delta = scrollY > 0 ? -1 : 1;
		int next = Math.max(0, Math.min(maxPage, state.sideTabPage() + delta));
		state.setSideTabPage(next, tabs.size());
		return true;
	}

	private static Rect upArrowRect(PanelLayout layout) {
		return new Rect(layout.body().x() - 23, layout.body().y() + 4, ARROW_WIDTH, ARROW_HEIGHT);
	}

	private static Rect downArrowRect(PanelLayout layout, int window, int startY) {
		return new Rect(layout.body().x() - 23, startY + window * TAB_PITCH + 1, ARROW_WIDTH, ARROW_HEIGHT);
	}
}
