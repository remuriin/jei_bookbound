package io.github.remuriin.bookbound.core;

import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.IIngredientSupplier;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.transfer.IRecipeTransferManager;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.BlastFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.client.gui.screens.inventory.SmokerScreen;
import net.minecraft.client.gui.screens.inventory.StonecutterScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Option A screen-aware craftability service: evaluates whether the player currently holds ingredients
 * for a recipe playable in the currently open container screen (falling back to 2x2 pocket crafting
 * on non-crafting containers like chests or backpacks).
 */
public final class CraftabilityService {
	private Class<?> cachedScreenClass;
	private int cachedInventoryRevision = -1;
	private boolean pocket2x2Only = true;
	private List<IRecipeCategory<?>> activeCategories = List.of();
	private final StackedItemContents stackedContents = new StackedItemContents();
	private final Map<Item, Integer> itemCounts = new HashMap<>();
	private final Map<Item, Boolean> itemCache = new HashMap<>();

	public void invalidate() {
		this.cachedInventoryRevision = -1;
		this.itemCache.clear();
	}

	public void sync(AbstractContainerScreen<?> screen, IJeiRuntime runtime) {
		Player player = Minecraft.getInstance().player;
		if (player == null || runtime == null) return;

		Inventory inv = player.getInventory();
		int rev = inv.getTimesChanged();
		Class<?> screenClass = screen != null ? screen.getClass() : null;
		if (rev == this.cachedInventoryRevision && screenClass == this.cachedScreenClass) {
			return;
		}

		this.cachedInventoryRevision = rev;
		this.cachedScreenClass = screenClass;
		this.itemCache.clear();
		this.stackedContents.clear();
		this.itemCounts.clear();

		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (!stack.isEmpty()) {
				this.stackedContents.accountStack(stack);
				this.itemCounts.merge(stack.getItem(), stack.getCount(), Integer::sum);
			}
		}

		resolveScreenCategories(screen, runtime);
	}

	public boolean isCraftable(ITypedIngredient<?> ingredient, AbstractContainerScreen<?> screen, IJeiRuntime runtime) {
		if (runtime == null || ingredient == null) return false;
		sync(screen, runtime);
		return ingredient.getItemStack()
			.map(stack -> this.itemCache.computeIfAbsent(stack.getItem(), item -> evaluateItem(ingredient, runtime)))
			.orElse(false);
	}

	private void resolveScreenCategories(AbstractContainerScreen<?> screen, IJeiRuntime runtime) {
		IRecipeManager rm = runtime.getRecipeManager();
		this.pocket2x2Only = false;

		if (screen == null || screen instanceof InventoryScreen) {
			this.pocket2x2Only = true;
			this.activeCategories = List.of(rm.getRecipeCategory(RecipeTypes.CRAFTING));
			return;
		}
		if (screen instanceof CraftingScreen) {
			this.activeCategories = List.of(rm.getRecipeCategory(RecipeTypes.CRAFTING));
			return;
		}
		if (screen instanceof FurnaceScreen) {
			this.activeCategories = List.of(rm.getRecipeCategory(RecipeTypes.SMELTING));
			return;
		}
		if (screen instanceof SmokerScreen) {
			this.activeCategories = List.of(rm.getRecipeCategory(RecipeTypes.SMOKING));
			return;
		}
		if (screen instanceof BlastFurnaceScreen) {
			this.activeCategories = List.of(rm.getRecipeCategory(RecipeTypes.BLASTING));
			return;
		}
		if (screen instanceof StonecutterScreen) {
			this.activeCategories = List.of(rm.getRecipeCategory(RecipeTypes.STONECUTTING));
			return;
		}
		if (screen instanceof SmithingScreen) {
			this.activeCategories = List.of(rm.getRecipeCategory(RecipeTypes.SMITHING));
			return;
		}

		// Modded workstations: query JEI transfer handlers for this screen's menu
		AbstractContainerMenu menu = screen.getMenu();
		IRecipeTransferManager transferManager = runtime.getRecipeTransferManager();
		List<IRecipeCategory<?>> matched = new ArrayList<>();
		rm.createRecipeCategoryLookup().get().forEach(cat -> {
			if (hasHandler(transferManager, menu, cat)) {
				matched.add(cat);
			}
		});

		if (!matched.isEmpty()) {
			this.activeCategories = matched;
		} else {
			// Non-crafting containers (chests, barrels, backpacks) fall back to 2x2 pocket crafting
			this.pocket2x2Only = true;
			this.activeCategories = List.of(rm.getRecipeCategory(RecipeTypes.CRAFTING));
		}
	}

	private static <C extends AbstractContainerMenu, R> boolean hasHandler(
		IRecipeTransferManager manager, C menu, IRecipeCategory<R> category
	) {
		return manager.getRecipeTransferHandler(menu, category).isPresent();
	}

	private boolean evaluateItem(ITypedIngredient<?> ingredient, IJeiRuntime runtime) {
		List<IFocus<?>> outputFocus = MethodTabs.singleFocus(runtime, ingredient, RecipeIngredientRole.OUTPUT);
		IRecipeManager rm = runtime.getRecipeManager();
		for (IRecipeCategory<?> category : this.activeCategories) {
			if (hasCraftableRecipeInCategory(rm, category, outputFocus)) {
				return true;
			}
		}
		return false;
	}

	private <R> boolean hasCraftableRecipeInCategory(
		IRecipeManager rm, IRecipeCategory<R> category, List<IFocus<?>> outputFocus
	) {
		IRecipeType<R> type = category.getRecipeType();
		return rm.createRecipeLookup(type).limitFocus(outputFocus).get()
			.anyMatch(recipe -> canCraftRecipe(rm, category, recipe));
	}

	private <R> boolean canCraftRecipe(IRecipeManager rm, IRecipeCategory<R> category, R recipe) {
		if (recipe instanceof RecipeHolder<?> holder) {
			Recipe<?> value = holder.value();
			if (this.pocket2x2Only && value instanceof CraftingRecipe crafting && !fitsIn2x2(crafting)) {
				return false;
			}
			return this.stackedContents.canCraft(value, null);
		}
		// Modded non-RecipeHolder recipes: verify player holds at least one required input item
		IIngredientSupplier supplier = rm.getRecipeIngredients(category, recipe, Set.of(RecipeIngredientRole.INPUT));
		List<ITypedIngredient<?>> inputs = supplier.getIngredients(RecipeIngredientRole.INPUT);
		if (inputs.isEmpty()) return false;
		Map<Item, Integer> needed = new HashMap<>();
		for (ITypedIngredient<?> in : inputs) {
			ItemStack stack = in.getItemStack().orElse(ItemStack.EMPTY);
			if (!stack.isEmpty()) {
				needed.merge(stack.getItem(), Math.max(1, stack.getCount()), Integer::sum);
			}
		}
		if (needed.isEmpty()) return false;
		for (Map.Entry<Item, Integer> e : needed.entrySet()) {
			if (this.itemCounts.getOrDefault(e.getKey(), 0) < e.getValue()) {
				return false;
			}
		}
		return true;
	}

	private static boolean fitsIn2x2(CraftingRecipe recipe) {
		if (recipe instanceof ShapedRecipe shaped) {
			return shaped.getWidth() <= 2 && shaped.getHeight() <= 2;
		}
		return recipe.placementInfo().ingredients().size() <= 4;
	}
}
