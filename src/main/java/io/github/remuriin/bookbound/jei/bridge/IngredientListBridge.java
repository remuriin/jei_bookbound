package io.github.remuriin.bookbound.jei.bridge;

import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.core.PanelLayout;
import io.github.remuriin.bookbound.core.Rect;
import io.github.remuriin.bookbound.ui.widgets.ItemGrid;
import mezz.jei.api.gui.buttons.ButtonSnapshot;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.runtime.IIngredientListOverlay;
import net.minecraft.client.gui.navigation.ScreenRectangle;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class IngredientListBridge implements IIngredientListOverlay {
	@Override
	public Optional<ITypedIngredient<?>> getIngredientUnderMouse() {
		return Bookbound.get().panel().getLastIngredientUnderMouse();
	}

	@Override
	public <T> T getIngredientUnderMouse(IIngredientType<T> ingredientType) {
		return getIngredientUnderMouse().flatMap(i -> i.getIngredient(ingredientType)).orElse(null);
	}

	@Override
	public boolean isListDisplayed() {
		return Bookbound.get().panel().isVisible();
	}

	@Override
	public boolean hasRoom() {
		return Bookbound.get().panel().layout() != null;
	}

	@Override
	public ScreenRectangle getBounds() {
		PanelLayout l = Bookbound.get().panel().layout();
		return l == null ? ScreenRectangle.empty() : toScreenRect(l.body());
	}

	@Override
	public ScreenRectangle getGridBounds() {
		PanelLayout l = Bookbound.get().panel().layout();
		return l == null ? ScreenRectangle.empty() : toScreenRect(l.gridArea());
	}

	@Override
	public int getPageIndex() {
		return Bookbound.get().state().gridPage();
	}

	@Override
	public int getPageCount() {
		PanelLayout l = Bookbound.get().panel().layout();
		if (l == null) return 1;
		return Bookbound.get().panel().itemGrid().pageCount(l, Bookbound.get().getDisplayedGridIngredients());
	}

	@Override
	public ButtonSnapshot getNextButton() {
		PanelLayout l = Bookbound.get().panel().layout();
		if (l == null) return new ButtonSnapshot(ScreenRectangle.empty(), false, false);
		boolean hasNext = getPageIndex() < getPageCount() - 1;
		return new ButtonSnapshot(toScreenRect(ItemGrid.nextArrowRect(l)), hasNext, hasNext);
	}

	@Override
	public ButtonSnapshot getBackButton() {
		PanelLayout l = Bookbound.get().panel().layout();
		if (l == null) return new ButtonSnapshot(ScreenRectangle.empty(), false, false);
		boolean hasBack = getPageIndex() > 0;
		return new ButtonSnapshot(toScreenRect(ItemGrid.prevArrowRect(l)), hasBack, hasBack);
	}

	@Override
	public boolean hasKeyboardFocus() {
		return Bookbound.get().panel().isSearchFocused();
	}

	@Override
	public <T> List<T> getVisibleIngredients(IIngredientType<T> ingredientType) {
		PanelLayout l = Bookbound.get().panel().layout();
		if (l == null) return List.of();
		List<ITypedIngredient<?>> all = Bookbound.get().getDisplayedGridIngredients();
		int cap = Bookbound.get().panel().itemGrid().pageCapacity(l);
		int start = Math.min(all.size(), getPageIndex() * cap);
		int end = Math.min(all.size(), start + cap);
		List<T> out = new ArrayList<>();
		for (int i = start; i < end; i++) {
			all.get(i).getIngredient(ingredientType).ifPresent(out::add);
		}
		return out;
	}

	public static ScreenRectangle toScreenRect(Rect r) {
		return new ScreenRectangle(r.x(), r.y(), r.width(), r.height());
	}
}
