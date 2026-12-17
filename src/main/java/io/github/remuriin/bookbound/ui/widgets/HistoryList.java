package io.github.remuriin.bookbound.ui.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.core.LayoutCalculator;
import io.github.remuriin.bookbound.core.PanelLayout;
import io.github.remuriin.bookbound.core.PanelState;
import io.github.remuriin.bookbound.core.Rect;
import io.github.remuriin.bookbound.ui.BookboundSounds;
import io.github.remuriin.bookbound.ui.BookboundSprites;
import io.github.remuriin.bookbound.ui.IngredientTooltipHelper;
import mezz.jei.api.ingredients.ITypedIngredient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Optional;

public final class HistoryList {
	public Optional<ITypedIngredient<?>> getIngredientAt(
		PanelLayout l, PanelState state, List<ITypedIngredient<?>> entries, double mx, double my
	) {
		Rect area = historyGridArea(l);
		if (!area.contains(mx, my)) return Optional.empty();
		int col = (int) ((mx - area.x()) / LayoutCalculator.SLOT_SIZE);
		int row = (int) ((my - area.y()) / LayoutCalculator.SLOT_SIZE);
		if (col < 0 || col >= LayoutCalculator.GRID_COLUMNS || row < 0 || row >= l.rows()) return Optional.empty();
		int cap = LayoutCalculator.GRID_COLUMNS * l.rows();
		int totalPages = Math.max(1, (entries.size() + cap - 1) / cap);
		int page = Math.max(0, Math.min(totalPages - 1, state.gridPage()));
		int idx = page * cap + row * LayoutCalculator.GRID_COLUMNS + col;
		return idx >= 0 && idx < entries.size() ? Optional.of(entries.get(idx)) : Optional.empty();
	}

	public void extract(
		GuiGraphicsExtractor g, PanelLayout l, PanelState state, List<ITypedIngredient<?>> entries, int mx, int my
	) {
		// Header title replaces search bar in Lookup History context
		g.centeredText(
			Minecraft.getInstance().font,
			Component.translatable("jei_bookbound.tab.history"),
			l.body().centerX(),
			l.body().y() + 14,
			0xFFFFFFFF
		);

		Rect area = historyGridArea(l);
		int cap = LayoutCalculator.GRID_COLUMNS * l.rows();
		int totalPages = Math.max(1, (entries.size() + cap - 1) / cap);
		int page = Math.max(0, Math.min(totalPages - 1, state.gridPage()));
		int start = page * cap;

		ITypedIngredient<?> hovered = null;
		for (int row = 0; row < l.rows(); row++) {
			for (int col = 0; col < LayoutCalculator.GRID_COLUMNS; col++) {
				int idx = start + row * LayoutCalculator.GRID_COLUMNS + col;
				if (idx >= entries.size()) continue;
				int sx = area.x() + col * LayoutCalculator.SLOT_SIZE;
				int sy = area.y() + row * LayoutCalculator.SLOT_SIZE;
				BookboundSprites.draw(g, BookboundSprites.SLOT_CRAFTABLE, sx, sy, LayoutCalculator.SLOT_SIZE, LayoutCalculator.SLOT_SIZE);
				ITypedIngredient<?> entry = entries.get(idx);
				IngredientTooltipHelper.renderIngredient(g, entry, sx + 2, sy + 2);
				if (mx >= sx && mx < sx + LayoutCalculator.SLOT_SIZE && my >= sy && my < sy + LayoutCalculator.SLOT_SIZE) {
					g.fill(sx + 2, sy + 2, sx + 18, sy + 18, 0x55FFFFFF);
					hovered = entry;
				}
			}
		}

		g.centeredText(Minecraft.getInstance().font, (page + 1) + "/" + totalPages, l.pagerArea().centerX(), l.pagerArea().y() + 5, 0xFFFFFFFF);
		if (page > 0) {
			Rect prev = ItemGrid.prevArrowRect(l);
			BookboundSprites.draw(g, prev.contains(mx, my) ? BookboundSprites.PAGE_BACKWARD_HIGHLIGHTED : BookboundSprites.PAGE_BACKWARD, prev);
		}
		if (page < totalPages - 1) {
			Rect next = ItemGrid.nextArrowRect(l);
			BookboundSprites.draw(g, next.contains(mx, my) ? BookboundSprites.PAGE_FORWARD_HIGHLIGHTED : BookboundSprites.PAGE_FORWARD, next);
		}
		if (hovered != null) {
			IngredientTooltipHelper.showIngredientTooltip(g, hovered, mx, my);
		}
	}

	public boolean onMouseClicked(
		MouseButtonEvent event, PanelLayout l, PanelState state, List<ITypedIngredient<?>> entries
	) {
		double mx = event.x(), my = event.y();
		int cap = LayoutCalculator.GRID_COLUMNS * l.rows();
		int totalPages = Math.max(1, (entries.size() + cap - 1) / cap);
		int page = Math.max(0, Math.min(totalPages - 1, state.gridPage()));

		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			if (page > 0 && ItemGrid.prevArrowRect(l).contains(mx, my)) {
				state.setGridPage(page - 1, totalPages);
				BookboundSounds.playClick();
				return true;
			}
			if (page < totalPages - 1 && ItemGrid.nextArrowRect(l).contains(mx, my)) {
				state.setGridPage(page + 1, totalPages);
				BookboundSounds.playClick();
				return true;
			}
		}

		Optional<ITypedIngredient<?>> clicked = getIngredientAt(l, state, entries, mx, my);
		if (clicked.isEmpty()) return false;
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			BookboundSounds.playClick();
			Bookbound.get().openRecipe(clicked.get());
			return true;
		}
		if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
			BookboundSounds.playClick();
			Bookbound.get().openUses(clicked.get());
			return true;
		}
		return false;
	}

	public boolean onMouseScrolled(double mx, double my, double scrollY, PanelLayout l, PanelState state, List<ITypedIngredient<?>> entries) {
		if (!historyGridArea(l).contains(mx, my) && !l.pagerArea().contains(mx, my)) return false;
		int cap = LayoutCalculator.GRID_COLUMNS * l.rows();
		int totalPages = Math.max(1, (entries.size() + cap - 1) / cap);
		if (totalPages <= 1 || scrollY == 0) return false;
		state.setGridPage(state.gridPage() + (scrollY > 0 ? -1 : 1), totalPages);
		return true;
	}

	private static Rect historyGridArea(PanelLayout l) {
		return l.gridArea();
	}
}
