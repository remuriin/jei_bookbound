package io.github.remuriin.bookbound.jei.bridge;

import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.core.MethodTabs;
import io.github.remuriin.bookbound.core.PanelState;
import io.github.remuriin.bookbound.ui.ScreenHooks;
import io.github.remuriin.bookbound.ui.StandalonePanelScreen;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.runtime.IRecipesGui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import java.util.List;
import java.util.Optional;

public final class BookboundRecipesGui implements IRecipesGui {
	@Override
	public void show(List<IFocus<?>> focuses) {
		if (focuses == null || focuses.isEmpty()) return;
		Bookbound bb = Bookbound.get();
		bb.runtime().ifPresent(rt -> {
			IFocus<?> first = focuses.getFirst();
			boolean uses = first.getRole() == RecipeIngredientRole.INPUT || first.getRole() == RecipeIngredientRole.CRAFTING_STATION;
			if (uses) bb.state().openUses(first.getTypedValue());
			else bb.state().openRecipe(first.getTypedValue());
			bb.recordLookup(first.getTypedValue());
			bb.methodTabs().showFocuses(rt, focuses, bb.state());
			openHostScreen(bb);
		});
	}

	@Override
	public List<IFocus<?>> getFocuses() {
		return Bookbound.get().methodTabs().focuses();
	}

	@Override
	public void showTypes(List<IRecipeType<?>> recipeTypes) {
		if (recipeTypes == null || recipeTypes.isEmpty()) return;
		Bookbound bb = Bookbound.get();
		bb.runtime().ifPresent(rt -> {
			bb.state().openRecipe(recipeTypes.getFirst());
			bb.methodTabs().showTypes(rt, recipeTypes, bb.state());
			openHostScreen(bb);
		});
	}

	@Override
	public List<IRecipeCategory<?>> getRecipeCategories() {
		return Bookbound.get().methodTabs().categories();
	}

	@Override
	public Optional<IRecipeCategory<?>> getSelectedRecipeCategory() {
		return Bookbound.get().methodTabs().activeCategory(Bookbound.get().state());
	}

	@Override
	public boolean setRecipeCategory(IRecipeType<?> recipeType) {
		Bookbound bb = Bookbound.get();
		return bb.runtime()
			.map(rt -> bb.methodTabs().selectCategory(rt, recipeType, bb.state(), bb.panel().attachedScreen()))
			.orElse(false);
	}

	@Override
	public <T> void showRecipes(IRecipeCategory<T> category, List<T> recipes, List<IFocus<?>> focuses) {
		Bookbound bb = Bookbound.get();
		bb.runtime().ifPresent(rt -> {
			bb.state().openRecipe(category.getRecipeType());
			bb.methodTabs().showExplicitRecipes(rt, category, recipes, focuses, bb.state());
			openHostScreen(bb);
		});
	}

	@Override
	public int getPageIndex() {
		return Bookbound.get().state().recipePage();
	}

	@Override
	public int getPageCount() {
		Bookbound bb = Bookbound.get();
		if (bb.panel().layout() == null) return 1;
		return bb.panel().recipeView().pageCount(bb.panel().layout(), bb.methodTabs());
	}

	@Override
	public List<IRecipeLayoutDrawable<?>> getVisibleRecipeLayouts() {
		return Bookbound.get().panel().recipeView().visibleLayouts();
	}

	@Override
	public <T> Optional<T> getIngredientUnderMouse(IIngredientType<T> ingredientType) {
		return Bookbound.get().panel().getLastIngredientUnderMouse()
			.flatMap(typed -> typed.getIngredient(ingredientType));
	}

	@Override
	public boolean isOpen() {
		return Bookbound.get().isPanelOpen() && Bookbound.get().state().isRecipeContext();
	}

	@Override
	public Optional<Screen> getParentScreen() {
		Screen current = Minecraft.getInstance().gui.screen();
		if (current instanceof StandalonePanelScreen standalone) {
			return Optional.ofNullable(standalone.parent());
		}
		return Optional.ofNullable(current);
	}

	private static void openHostScreen(Bookbound bb) {
		Minecraft mc = Minecraft.getInstance();
		Screen current = mc.gui.screen();
		boolean wasOpen = bb.isPanelOpen();
		bb.setPanelOpen(true);

		if (current instanceof AbstractContainerScreen<?> container && ScreenHooks.isSupportedScreen(container)) {
			if (!wasOpen) {
				container.init(container.width, container.height);
			}
			return;
		}
		if (current instanceof StandalonePanelScreen) {
			return;
		}
		mc.gui.setScreen(new StandalonePanelScreen(current));
	}
}
