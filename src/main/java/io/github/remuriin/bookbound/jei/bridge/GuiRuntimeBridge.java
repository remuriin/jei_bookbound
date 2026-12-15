package io.github.remuriin.bookbound.jei.bridge;

import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.core.PanelLayout;
import mezz.jei.api.gui.buttons.ButtonSnapshot;
import mezz.jei.api.runtime.IBookmarkManager;
import mezz.jei.api.runtime.IBookmarkOverlay;
import mezz.jei.api.runtime.IIngredientFilter;
import mezz.jei.api.runtime.IIngredientListOverlay;
import mezz.jei.api.runtime.IJeiGuiRuntime;
import mezz.jei.api.runtime.IRecipesGui;

import java.util.Optional;

public final class GuiRuntimeBridge implements IJeiGuiRuntime {
	private final IRecipesGui recipesGui;
	private final IIngredientListOverlay ingredientList;
	private final IIngredientFilter filter;
	private final IBookmarkOverlay bookmarkOverlay;
	private final IBookmarkManager bookmarkManager;

	public GuiRuntimeBridge(
		IRecipesGui recipesGui,
		IIngredientListOverlay ingredientList,
		IIngredientFilter filter,
		IBookmarkOverlay bookmarkOverlay,
		IBookmarkManager bookmarkManager
	) {
		this.recipesGui = recipesGui;
		this.ingredientList = ingredientList;
		this.filter = filter;
		this.bookmarkOverlay = bookmarkOverlay;
		this.bookmarkManager = bookmarkManager;
	}

	@Override public IRecipesGui getRecipesGui() { return this.recipesGui; }
	@Override public IIngredientListOverlay getIngredientListOverlay() { return this.ingredientList; }
	@Override public IIngredientFilter getIngredientFilter() { return this.filter; }
	@Override public IBookmarkOverlay getBookmarkOverlay() { return this.bookmarkOverlay; }
	@Override public IBookmarkManager getBookmarkManager() { return this.bookmarkManager; }

	@Override
	public Optional<ButtonSnapshot> getConfigButton() {
		PanelLayout l = Bookbound.get().panel().layout();
		if (l == null || !Bookbound.get().panel().isVisible()) return Optional.empty();
		return Optional.of(new ButtonSnapshot(IngredientListBridge.toScreenRect(l.wrenchButton()), true, true));
	}

	@Override
	public Optional<ButtonSnapshot> getBookmarkToggleButton() {
		PanelLayout l = Bookbound.get().panel().layout();
		if (l == null || !Bookbound.get().panel().isVisible()) return Optional.empty();
		return Optional.of(new ButtonSnapshot(IngredientListBridge.toScreenRect(l.bookmarkToggle()), true, true));
	}
}
