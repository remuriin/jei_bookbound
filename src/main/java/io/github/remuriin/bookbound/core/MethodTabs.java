package io.github.remuriin.bookbound.core;

import io.github.remuriin.bookbound.Bookbound;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.IFocusFactory;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class MethodTabs {
	private List<IFocus<?>> focuses = List.of();
	private List<IRecipeCategory<?>> categories = List.of();
	private List<ITypedIngredient<?>> workstations = List.of();
	private List<IRecipeLayoutDrawable<?>> layouts = List.of();
	private int builtCategoryIndex = -1;

	public List<IFocus<?>> focuses() { return this.focuses; }
	public List<IRecipeCategory<?>> categories() { return this.categories; }
	public List<ITypedIngredient<?>> workstations() { return this.workstations; }
	public List<IRecipeLayoutDrawable<?>> layouts() { return this.layouts; }

	public Optional<IRecipeCategory<?>> activeCategory(PanelState state) {
		if (this.categories.isEmpty()) return Optional.empty();
		int idx = Math.max(0, Math.min(this.categories.size() - 1, state.methodTabIndex()));
		return Optional.of(this.categories.get(idx));
	}

	public void showFocuses(IJeiRuntime runtime, List<IFocus<?>> newFocuses, PanelState state) {
		this.focuses = List.copyOf(newFocuses);
		IRecipeManager rm = runtime.getRecipeManager();
		this.categories = sortCategories(rm.createRecipeCategoryLookup().limitFocus(this.focuses).get().toList());
		this.builtCategoryIndex = -1;
		rebuildActiveCategory(runtime, state, null);
	}

	public void showTypes(IJeiRuntime runtime, List<IRecipeType<?>> types, PanelState state) {
		this.focuses = List.of();
		IRecipeManager rm = runtime.getRecipeManager();
		this.categories = sortCategories(rm.createRecipeCategoryLookup().limitTypes(types).get().toList());
		this.builtCategoryIndex = -1;
		rebuildActiveCategory(runtime, state, null);
	}

	public <T> void showExplicitRecipes(
		IJeiRuntime runtime,
		IRecipeCategory<T> category,
		List<T> recipes,
		List<IFocus<?>> newFocuses,
		PanelState state
	) {
		this.focuses = List.copyOf(newFocuses);
		this.categories = List.of(category);
		this.builtCategoryIndex = 0;
		IFocusGroup group = runtime.getJeiHelpers().getFocusFactory().createFocusGroup(this.focuses);
		this.workstations = lookupWorkstations(runtime.getRecipeManager(), category.getRecipeType());
		List<IRecipeLayoutDrawable<?>> built = new ArrayList<>();
		for (T r : recipes) {
			runtime.getRecipeManager().createRecipeLayoutDrawable(category, r, group).ifPresent(built::add);
		}
		this.layouts = built;
		state.setRecipePage(0, Math.max(1, built.size()));
	}

	public boolean selectCategory(IJeiRuntime runtime, IRecipeType<?> type, PanelState state, AbstractContainerScreen<?> screen) {
		for (int i = 0; i < this.categories.size(); i++) {
			if (this.categories.get(i).getRecipeType().equals(type)) {
				state.selectMethodTab(i, this.categories.size());
				rebuildActiveCategory(runtime, state, screen);
				return true;
			}
		}
		return false;
	}

	public void ensureBuilt(IJeiRuntime runtime, PanelState state, AbstractContainerScreen<?> screen) {
		int idx = this.categories.isEmpty() ? -1 : Math.max(0, Math.min(this.categories.size() - 1, state.methodTabIndex()));
		if (idx != this.builtCategoryIndex) {
			rebuildActiveCategory(runtime, state, screen);
		}
	}

	public void invalidateLayouts() {
		this.builtCategoryIndex = -1;
	}

	public void rebuildActiveCategory(IJeiRuntime runtime, PanelState state, AbstractContainerScreen<?> screen) {
		if (this.categories.isEmpty()) {
			this.workstations = List.of();
			this.layouts = List.of();
			this.builtCategoryIndex = -1;
			return;
		}
		int idx = Math.max(0, Math.min(this.categories.size() - 1, state.methodTabIndex()));
		this.builtCategoryIndex = idx;
		IRecipeCategory<?> category = this.categories.get(idx);
		IRecipeManager rm = runtime.getRecipeManager();
		this.workstations = lookupWorkstations(rm, category.getRecipeType());
		this.layouts = buildLayoutsForCategory(runtime, category, state, screen);
	}

	private <R> List<IRecipeLayoutDrawable<?>> buildLayoutsForCategory(
		IJeiRuntime runtime,
		IRecipeCategory<R> category,
		PanelState state,
		AbstractContainerScreen<?> screen
	) {
		IRecipeManager rm = runtime.getRecipeManager();
		IFocusFactory ff = runtime.getJeiHelpers().getFocusFactory();
		IFocusGroup focusGroup = this.focuses.isEmpty() ? ff.getEmptyFocusGroup() : ff.createFocusGroup(this.focuses);

		List<R> recipes = rm.createRecipeLookup(category.getRecipeType()).limitFocus(this.focuses).get().toList();
		List<IRecipeLayoutDrawable<?>> out = new ArrayList<>(recipes.size());
		for (R recipe : recipes) {
			if (state.bookmarksOnly() && !Bookbound.get().isRecipeBookmarked(category.getRecipeType(), recipe)) {
				continue;
			}
			rm.createRecipeLayoutDrawable(category, recipe, focusGroup).ifPresent(out::add);
		}

		// Sort by bookmarked-first / craftable-first when toggled
		if (state.sortBookmarkedFirst() || state.sortCraftableFirst()) {
			Minecraft mc = Minecraft.getInstance();
			out.sort((a, b) -> {
				if (state.sortBookmarkedFirst()) {
					int cmp = Boolean.compare(isLayoutBookmarked(b), isLayoutBookmarked(a));
					if (cmp != 0) return cmp;
				}
				if (state.sortCraftableFirst() && screen != null && mc.player != null) {
					boolean aOk = canTransfer(runtime, screen, a, mc.player);
					boolean bOk = canTransfer(runtime, screen, b, mc.player);
					return Boolean.compare(bOk, aOk);
				}
				return 0;
			});
		}
		return out;
	}

	private static <R> boolean isLayoutBookmarked(IRecipeLayoutDrawable<R> layout) {
		return Bookbound.get().isRecipeBookmarked(layout.getRecipeCategory().getRecipeType(), layout.getRecipe());
	}

	@SuppressWarnings("unchecked")
	private static <C extends net.minecraft.world.inventory.AbstractContainerMenu, R> boolean canTransfer(
		IJeiRuntime runtime,
		AbstractContainerScreen<?> screen,
		IRecipeLayoutDrawable<R> layout,
		net.minecraft.world.entity.player.Player player
	) {
		return runtime.getRecipeTransferManager()
			.transferRecipe((AbstractContainerScreen<C>) screen, layout, player, false, false)
			.map(err -> err.getType().allowsTransfer)
			.orElse(true);
	}

	public static List<IFocus<?>> singleFocus(IJeiRuntime runtime, ITypedIngredient<?> ingredient, RecipeIngredientRole role) {
		return List.of(createTypedFocus(runtime.getJeiHelpers().getFocusFactory(), role, ingredient));
	}

	private static <V> IFocus<V> createTypedFocus(IFocusFactory ff, RecipeIngredientRole role, ITypedIngredient<V> typed) {
		return ff.createFocus(role, typed);
	}

	public static List<ITypedIngredient<?>> lookupWorkstations(IRecipeManager rm, IRecipeType<?> type) {
		return rm.createCraftingStationLookup(type).get().toList();
	}

	private static List<IRecipeCategory<?>> sortCategories(List<IRecipeCategory<?>> raw) {
		List<IRecipeCategory<?>> sorted = new ArrayList<>(raw);
		sorted.sort(Comparator.comparingInt(c -> c.getRecipeType().equals(RecipeTypes.CRAFTING) ? 0 : 1));
		return sorted;
	}
}
