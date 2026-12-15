package io.github.remuriin.bookbound.core;

import io.github.remuriin.bookbound.config.BookboundConfig;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.IIngredientSupplier;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.IFocusFactory;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IIngredientVisibility;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CategoryResolver {
	private final List<SideTab> tabs = new ArrayList<>();
	private final Map<Item, Set<String>> itemToTabs = new HashMap<>();

	public List<SideTab> tabs() {
		return Collections.unmodifiableList(this.tabs);
	}

	public boolean matchesTab(ITypedIngredient<?> ingredient, String tabId) {
		if (tabId == null || PanelState.TAB_ALL.equals(tabId)) {
			return true;
		}
		return ingredient.getItemStack()
			.map(stack -> {
				Set<String> assigned = this.itemToTabs.get(stack.getItem());
				return assigned != null && assigned.contains(tabId);
			})
			.orElse(false);
	}

	public void rebuild(IJeiRuntime runtime, BookboundConfig config) {
		IIngredientManager ingredientManager = runtime.getIngredientManager();
		IRecipeManager recipeManager = runtime.getRecipeManager();
		IIngredientVisibility visibility = runtime.getJeiHelpers().getIngredientVisibility();
		IFocusFactory focusFactory = runtime.getJeiHelpers().getFocusFactory();
		this.tabs.clear();
		this.itemToTabs.clear();

		// 1. Always pin the 6 vanilla tabs first (with Food split from Misc)
		this.tabs.add(new SideTab(
			PanelState.TAB_ALL,
			Component.translatable("jei_bookbound.tab.all"),
			new ItemStack(Items.COMPASS),
			true
		));
		this.tabs.add(new SideTab(
			PanelState.TAB_EQUIPMENT,
			Component.translatable("jei_bookbound.tab.equipment"),
			new ItemStack(Items.IRON_AXE),
			new ItemStack(Items.GOLDEN_SWORD),
			true
		));
		this.tabs.add(new SideTab(
			PanelState.TAB_BUILDING,
			Component.translatable("jei_bookbound.tab.building"),
			new ItemStack(Items.BRICKS),
			true
		));
		this.tabs.add(new SideTab(
			PanelState.TAB_FOOD,
			Component.translatable("jei_bookbound.tab.food"),
			new ItemStack(Items.APPLE),
			true
		));
		this.tabs.add(new SideTab(
			PanelState.TAB_MISC,
			Component.translatable("jei_bookbound.tab.misc"),
			new ItemStack(Items.LAVA_BUCKET),
			true
		));
		this.tabs.add(new SideTab(
			PanelState.TAB_REDSTONE,
			Component.translatable("jei_bookbound.tab.redstone"),
			new ItemStack(Items.REDSTONE),
			true
		));

		ensureCreativeTabsBuilt();

		// 2. Gather crafting book categories for output items
		Map<Item, CraftingBookCategory> craftingCategories = collectCraftingBookCategories(recipeManager);

		// 3. Index creative tab memberships (both vanilla creative tabs for fallback & modded creative tabs)
		Map<Item, Set<String>> vanillaCreativeFallback = new HashMap<>();
		Map<String, SideTab> moddedTabs = new LinkedHashMap<>();
		Map<Item, Set<String>> moddedItemTabs = new HashMap<>();

		for (Map.Entry<net.minecraft.resources.ResourceKey<CreativeModeTab>, CreativeModeTab> entry : BuiltInRegistries.CREATIVE_MODE_TAB.entrySet()) {
			Identifier tabKey = entry.getKey().identifier();
			CreativeModeTab tab = entry.getValue();
			if (tab.getType() != CreativeModeTab.Type.CATEGORY) {
				continue;
			}

			if ("minecraft".equals(tabKey.getNamespace())) {
				String mappedVanillaTab = mapVanillaCreativeTabPath(tabKey.getPath());
				if (mappedVanillaTab != null) {
					for (ItemStack stack : tab.getDisplayItems()) {
						if (!stack.isEmpty()) {
							vanillaCreativeFallback
								.computeIfAbsent(stack.getItem(), k -> new LinkedHashSet<>())
								.add(mappedVanillaTab);
						}
					}
				}
			} else if (config.modTabs == BookboundConfig.ModTabsMode.PER_CREATIVE_TAB) {
				String sideTabId = "mod:" + tabKey.getNamespace() + ":" + tabKey.getPath();
				boolean hasAny = false;
				for (ItemStack stack : tab.getDisplayItems()) {
					if (!stack.isEmpty()) {
						hasAny = true;
						moddedItemTabs
							.computeIfAbsent(stack.getItem(), k -> new LinkedHashSet<>())
							.add(sideTabId);
					}
				}
				if (hasAny) {
					ItemStack icon = tab.getIconItem();
					if (icon == null || icon.isEmpty()) {
						icon = new ItemStack(Items.BOOK);
					}
					moddedTabs.put(sideTabId, new SideTab(sideTabId, tab.getDisplayName(), icon.copy(), false));
				}
			}
		}

		// 4. Assign every visible registered ItemStack ingredient
		Map<String, SideTab> fallbackModTabs = new LinkedHashMap<>();
		Map<String, List<ItemStack>> modTabVisibleItems = new HashMap<>();
		for (ItemStack stack : ingredientManager.getAllIngredients(VanillaTypes.ITEM_STACK)) {
			if (stack.isEmpty() || !visibility.isIngredientVisible(VanillaTypes.ITEM_STACK, stack)) {
				continue;
			}
			Item item = stack.getItem();
			if (this.itemToTabs.containsKey(item)) {
				continue;
			}

			Identifier itemId = BuiltInRegistries.ITEM.getKey(item);
			boolean isVanillaItem = "minecraft".equals(itemId.getNamespace());

			if (isVanillaItem || config.modTabs == BookboundConfig.ModTabsMode.FOLD_INTO_VANILLA) {
				boolean hasFood = stack.has(DataComponents.FOOD);
				CraftingBookCategory craftCat = craftingCategories.get(item);
				String craftCatName = craftCat != null ? craftCat.name() : null;
				Set<String> creativeHints = vanillaCreativeFallback.getOrDefault(item, Set.of());
				boolean isEquipment = stack.has(DataComponents.TOOL)
					|| stack.has(DataComponents.EQUIPPABLE)
					|| stack.has(DataComponents.WEAPON)
					|| creativeHints.contains(PanelState.TAB_EQUIPMENT);
				boolean isRedstone = creativeHints.contains(PanelState.TAB_REDSTONE);
				boolean isBuilding = creativeHints.contains(PanelState.TAB_BUILDING)
					|| (craftCat == null && creativeHints.isEmpty() && item instanceof BlockItem);

				String resolved = classifyVanillaTab(hasFood, craftCatName, isEquipment, isRedstone, isBuilding);
				this.itemToTabs.put(item, Set.of(resolved));
			} else {
				Set<String> assignedModTabs = moddedItemTabs.get(item);
				if (assignedModTabs != null && !assignedModTabs.isEmpty()) {
					this.itemToTabs.put(item, assignedModTabs);
					for (String tabId : assignedModTabs) {
						modTabVisibleItems.computeIfAbsent(tabId, k -> new ArrayList<>()).add(stack);
					}
				} else {
					String fallbackId = "mod:" + itemId.getNamespace() + ":default";
					fallbackModTabs.computeIfAbsent(fallbackId, id -> new SideTab(
						id,
						Component.literal(formatModId(itemId.getNamespace())),
						stack.copyWithCount(1),
						false
					));
					this.itemToTabs.put(item, Set.of(fallbackId));
					modTabVisibleItems.computeIfAbsent(fallbackId, k -> new ArrayList<>()).add(stack);
				}
			}
		}

		// Only include modded tabs that have visible JEI items AND provide at least one recipe
		addPopulatedModTabs(moddedTabs, modTabVisibleItems, recipeManager, focusFactory);
		addPopulatedModTabs(fallbackModTabs, modTabVisibleItems, recipeManager, focusFactory);
	}

	private void addPopulatedModTabs(
		Map<String, SideTab> candidates,
		Map<String, List<ItemStack>> visibleItemsByTab,
		IRecipeManager recipeManager,
		IFocusFactory focusFactory
	) {
		for (Map.Entry<String, SideTab> entry : candidates.entrySet()) {
			List<ItemStack> items = visibleItemsByTab.get(entry.getKey());
			if (items == null || items.isEmpty()) continue;
			if (hasAnyRecipe(recipeManager, focusFactory, items)) {
				this.tabs.add(entry.getValue());
			}
		}
	}

	private static boolean hasAnyRecipe(IRecipeManager rm, IFocusFactory focusFactory, List<ItemStack> items) {
		for (ItemStack stack : items) {
			var focus = focusFactory.createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack);
			if (rm.createRecipeCategoryLookup().limitFocus(List.of(focus)).get().findAny().isPresent()) {
				return true;
			}
		}
		return false;
	}

	public static String classifyVanillaTab(
		boolean hasFood,
		String craftingBookCategory,
		boolean isEquipmentHint,
		boolean isRedstoneHint,
		boolean isBuildingHint
	) {
		if (hasFood) {
			return PanelState.TAB_FOOD;
		}
		if ("EQUIPMENT".equals(craftingBookCategory)) {
			return PanelState.TAB_EQUIPMENT;
		}
		if ("BUILDING".equals(craftingBookCategory)) {
			return PanelState.TAB_BUILDING;
		}
		if ("REDSTONE".equals(craftingBookCategory)) {
			return PanelState.TAB_REDSTONE;
		}
		if (isEquipmentHint) {
			return PanelState.TAB_EQUIPMENT;
		}
		if (isRedstoneHint) {
			return PanelState.TAB_REDSTONE;
		}
		if (isBuildingHint) {
			return PanelState.TAB_BUILDING;
		}
		return PanelState.TAB_MISC;
	}

	public static String mapVanillaCreativeTabPath(String path) {
		if (path == null) {
			return null;
		}
		return switch (path) {
			case "building_blocks", "colored_blocks", "natural_blocks" -> PanelState.TAB_BUILDING;
			case "tools_and_utilities", "combat" -> PanelState.TAB_EQUIPMENT;
			case "redstone_blocks" -> PanelState.TAB_REDSTONE;
			case "food_and_drinks" -> PanelState.TAB_FOOD;
			case "functional_blocks", "ingredients", "spawn_eggs", "op_blocks" -> PanelState.TAB_MISC;
			default -> null;
		};
	}

	private static String formatModId(String namespace) {
		if (namespace == null || namespace.isEmpty()) {
			return "Modded";
		}
		String spaced = namespace.replace('_', ' ').replace('-', ' ');
		return Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
	}

	private static void ensureCreativeTabsBuilt() {
		Minecraft mc = Minecraft.getInstance();
		if (mc != null && mc.level != null) {
			CreativeModeTabs.tryRebuildTabContents(
				mc.level.enabledFeatures(),
				mc.player != null && mc.player.canUseGameMasterBlocks(),
				mc.level.registryAccess()
			);
		}
	}

	private static Map<Item, CraftingBookCategory> collectCraftingBookCategories(IRecipeManager recipeManager) {
		Map<Item, CraftingBookCategory> result = new HashMap<>();
		try {
			IRecipeCategory<RecipeHolder<CraftingRecipe>> category = recipeManager.getRecipeCategory(RecipeTypes.CRAFTING);
			recipeManager.createRecipeLookup(RecipeTypes.CRAFTING).get().forEach(holder -> {
				CraftingBookCategory bookCat = holder.value().category();
				IIngredientSupplier supplier = recipeManager.getRecipeIngredients(
					category,
					holder,
					Set.of(RecipeIngredientRole.OUTPUT)
				);
				supplier.getIngredients(RecipeIngredientRole.OUTPUT).forEach(typed ->
					typed.getItemStack().ifPresent(out -> {
						if (!out.isEmpty()) result.putIfAbsent(out.getItem(), bookCat);
					})
				);
			});
		} catch (Exception ignored) {
		}
		return result;
	}
}
