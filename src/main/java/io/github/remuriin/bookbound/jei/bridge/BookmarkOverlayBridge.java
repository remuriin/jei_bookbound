package io.github.remuriin.bookbound.jei.bridge;

import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.core.PanelLayout;
import mezz.jei.api.gui.buttons.ButtonSnapshot;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.runtime.IBookmarkOverlay;
import net.minecraft.client.gui.navigation.ScreenRectangle;

import java.util.Optional;

public final class BookmarkOverlayBridge implements IBookmarkOverlay {
	@Override
	public Optional<ITypedIngredient<?>> getIngredientUnderMouse() {
		return isListDisplayed() ? Bookbound.get().panel().getLastIngredientUnderMouse() : Optional.empty();
	}

	@Override
	public <T> T getIngredientUnderMouse(IIngredientType<T> ingredientType) {
		return getIngredientUnderMouse().flatMap(i -> i.getIngredient(ingredientType)).orElse(null);
	}

	@Override
	public boolean isListDisplayed() {
		return Bookbound.get().panel().isVisible() && Bookbound.get().state().bookmarksOnly();
	}

	@Override
	public boolean hasRoom() {
		return Bookbound.get().panel().layout() != null;
	}

	@Override
	public ScreenRectangle getBounds() {
		PanelLayout l = Bookbound.get().panel().layout();
		return l == null ? ScreenRectangle.empty() : IngredientListBridge.toScreenRect(l.body());
	}

	@Override
	public ScreenRectangle getGridBounds() {
		PanelLayout l = Bookbound.get().panel().layout();
		return l == null ? ScreenRectangle.empty() : IngredientListBridge.toScreenRect(l.gridArea());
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
		return new ButtonSnapshot(ScreenRectangle.empty(), false, false);
	}

	@Override
	public ButtonSnapshot getBackButton() {
		return new ButtonSnapshot(ScreenRectangle.empty(), false, false);
	}
}
