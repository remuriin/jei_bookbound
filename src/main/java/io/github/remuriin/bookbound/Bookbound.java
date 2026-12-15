package io.github.remuriin.bookbound;

import io.github.remuriin.bookbound.config.BookboundConfig;
import io.github.remuriin.bookbound.core.CategoryResolver;
import io.github.remuriin.bookbound.core.CraftabilityService;
import io.github.remuriin.bookbound.core.LookupHistory;
import io.github.remuriin.bookbound.core.MethodTabs;
import io.github.remuriin.bookbound.core.PanelState;
import io.github.remuriin.bookbound.core.SideTab;
import io.github.remuriin.bookbound.core.UnlockFilter;
import io.github.remuriin.bookbound.jei.BookmarkBackend;
import io.github.remuriin.bookbound.jei.IngredientSearchBackend;
import io.github.remuriin.bookbound.jei.JeiInternals;
import io.github.remuriin.bookbound.jei.bridge.BookmarkOverlayBridge;
import io.github.remuriin.bookbound.jei.bridge.BookboundRecipesGui;
import io.github.remuriin.bookbound.jei.bridge.GuiRuntimeBridge;
import io.github.remuriin.bookbound.jei.bridge.IngredientListBridge;
import io.github.remuriin.bookbound.ui.BookboundPanel;
import io.github.remuriin.bookbound.ui.ScreenHooks;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.IIngredientHelper;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRuntimeRegistration;
import mezz.jei.api.runtime.IBookmarkManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class Bookbound {
	public static final String MOD_ID = "jei_bookbound";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final Bookbound INSTANCE = new Bookbound();

	private BookboundConfig config = new BookboundConfig();
	private final PanelState state = new PanelState();
	private final CategoryResolver categoryResolver = new CategoryResolver();
	private final MethodTabs methodTabs = new MethodTabs();
	private final CraftabilityService craftability = new CraftabilityService();
	private final LookupHistory<ITypedIngredient<?>> lookupHistory = new LookupHistory<>(100);
	private final BookboundPanel panel = new BookboundPanel();
	private final BookboundRecipesGui recipesGui = new BookboundRecipesGui();
	private final IngredientListBridge ingredientListBridge = new IngredientListBridge();
	private final BookmarkOverlayBridge bookmarkOverlayBridge = new BookmarkOverlayBridge();

	private IRuntimeRegistration runtimeRegistration;
	private IJeiRuntime runtime;
	private IngredientSearchBackend searchBackend;
	private BookmarkBackend bookmarkManager;
	private Runnable overlayListenerRemoval = () -> {};

	private boolean panelOpen = false;
	private boolean hooksRegistered = false;
	private boolean clientInitialized = false;

	private Bookbound() {
	}

	public static Bookbound get() {
		return INSTANCE;
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public void onClientInit() {
		LOGGER.info("Initializing JEI Bookbound");
		this.config = BookboundConfig.load();
		this.clientInitialized = true;
		if (this.config.rememberOpenState) {
			this.panelOpen = this.config.lastPanelOpen;
		}
		if (!this.hooksRegistered) {
			ScreenHooks.register();
			this.hooksRegistered = true;
		}
	}

	public void start(IRuntimeRegistration registration) {
		this.runtimeRegistration = registration;
		this.searchBackend = JeiInternals.createSearchBackend(registration);
		this.searchBackend.setFilterText(this.state.searchQuery());
		this.bookmarkManager = JeiInternals.createBookmarkManager(registration);
		this.lookupHistory.setMaxSize(this.config.historySize);

		registration.setIngredientFilter(this.searchBackend);
		registration.setBookmarkManager(this.bookmarkManager);
		registration.setRecipesGui(this.recipesGui);
		registration.setIngredientListOverlay(this.ingredientListBridge);
		registration.setBookmarkOverlay(this.bookmarkOverlayBridge);
		registration.setGuiRuntime(new GuiRuntimeBridge(
			this.recipesGui,
			this.ingredientListBridge,
			this.searchBackend,
			this.bookmarkOverlayBridge,
			this.bookmarkManager
		));
		this.overlayListenerRemoval.run();
		this.overlayListenerRemoval = JeiInternals.addOverlayToggleListener(enabled -> {
			this.togglePanel();
			net.minecraft.client.gui.screens.Screen current = net.minecraft.client.Minecraft.getInstance().gui.screen();
			if (current instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> cs) {
				cs.init(cs.width, cs.height);
			}
		});
	}

	public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
		this.runtime = jeiRuntime;
		this.craftability.invalidate();
		this.categoryResolver.rebuild(
			jeiRuntime.getIngredientManager(),
			jeiRuntime.getRecipeManager(),
			this.config
		);
		restoreHistory(jeiRuntime);
		LOGGER.info("JEI Bookbound attached to JEI runtime ({} side tabs)", this.categoryResolver.tabs().size());
	}

	public void onRuntimeRefreshed() {
		this.craftability.invalidate();
		if (this.runtime != null) {
			this.categoryResolver.rebuild(
				this.runtime.getIngredientManager(),
				this.runtime.getRecipeManager(),
				this.config
			);
		}
		if (this.searchBackend != null) {
			this.searchBackend.rebuild();
		}
	}

	public void stop() {
		this.overlayListenerRemoval.run();
		this.overlayListenerRemoval = () -> {};
		this.lookupHistory.saveKeys();
		this.runtime = null;
		this.runtimeRegistration = null;
		this.searchBackend = null;
		this.bookmarkManager = null;
		this.craftability.invalidate();
	}

	public BookboundConfig config() {
		return this.config;
	}

	public PanelState state() {
		return this.state;
	}

	public CategoryResolver categoryResolver() {
		return this.categoryResolver;
	}

	public List<SideTab> visibleSideTabs() {
		List<SideTab> allTabs = this.categoryResolver.tabs();
		if (this.config.unlockMode == BookboundConfig.UnlockMode.SHOW_ALL || this.searchBackend == null) {
			return allTabs;
		}
		java.util.Set<Item> unlocked = UnlockFilter.collectUnlockedItems();
		List<ITypedIngredient<?>> allMatches = this.searchBackend.getMatchingIngredients();
		List<SideTab> visible = new ArrayList<>();
		for (SideTab tab : allTabs) {
			if (PanelState.TAB_ALL.equals(tab.id())) {
				visible.add(tab);
				continue;
			}
			boolean hasUnlocked = false;
			for (ITypedIngredient<?> ing : allMatches) {
				if (this.categoryResolver.matchesTab(ing, tab.id()) && UnlockFilter.isAllowed(ing, this.config, unlocked)) {
					hasUnlocked = true;
					break;
				}
			}
			if (hasUnlocked) visible.add(tab);
		}
		return visible;
	}

	public BookboundPanel panel() {
		return this.panel;
	}

	public Optional<IJeiRuntime> runtime() {
		return Optional.ofNullable(this.runtime);
	}

	public Optional<IRuntimeRegistration> runtimeRegistration() {
		return Optional.ofNullable(this.runtimeRegistration);
	}

	public Optional<IngredientSearchBackend> searchBackend() {
		return Optional.ofNullable(this.searchBackend);
	}

	public void updateSearchQuery(String query) {
		this.state.setSearchQuery(query);
		if (this.searchBackend != null) {
			this.searchBackend.setFilterText(this.state.searchQuery());
		}
		this.panel.syncSearchText(this.state.searchQuery());
	}

	public void refreshSearch() {
		if (this.searchBackend != null) {
			this.searchBackend.rebuild();
		}
	}

	public List<ITypedIngredient<?>> getDisplayedGridIngredients() {
		if (this.searchBackend == null) return List.of();
		List<ITypedIngredient<?>> matches = this.searchBackend.getMatchingIngredients();
		String activeTab = this.state.sideTabId();
		boolean filterTab = !PanelState.TAB_ALL.equals(activeTab);
		boolean filterBookmarks = this.state.bookmarksOnly() && this.bookmarkManager != null;
		boolean filterCraftables = this.state.craftablesOnly() && this.runtime != null;
		boolean filterMachine = this.runtime != null
			&& this.craftability.isMachineScoped(this.panel.attachedScreen(), this.runtime);
		boolean filterUnlocks = this.config.unlockMode == BookboundConfig.UnlockMode.VANILLA_UNLOCKS;
		if (!filterTab && !filterBookmarks && !filterCraftables && !filterMachine && !filterUnlocks) return matches;

		java.util.Set<Item> unlocked = filterUnlocks ? UnlockFilter.collectUnlockedItems() : java.util.Set.of();
		List<ITypedIngredient<?>> filtered = new ArrayList<>();
		for (ITypedIngredient<?> typed : matches) {
			if (filterUnlocks && !UnlockFilter.isAllowed(typed, this.config, unlocked)) continue;
			if (filterMachine && !this.craftability.isInMachineScope(typed, this.panel.attachedScreen(), this.runtime)) continue;
			if (filterTab && !this.categoryResolver.matchesTab(typed, activeTab)) continue;
			if (filterBookmarks && !this.bookmarkManager.isIngredientOrRecipeOutputBookmarked(typed)) continue;
			if (filterCraftables && !isCraftableForDisplay(typed)) continue;
			filtered.add(typed);
		}
		return filtered;
	}

	public boolean isCraftableForDisplay(ITypedIngredient<?> ingredient) {
		if (this.runtime == null) return true;
		return this.craftability.isCraftable(ingredient, this.panel.attachedScreen(), this.runtime);
	}

	public CraftabilityService craftability() { return this.craftability; }
	public LookupHistory<ITypedIngredient<?>> lookupHistory() { return this.lookupHistory; }
	public IBookmarkManager bookmarkManager() { return this.bookmarkManager; }
	public MethodTabs methodTabs() { return this.methodTabs; }

	public void openRecipe(ITypedIngredient<?> ingredient) {
		if (ingredient == null) return;
		recordHistory(ingredient);
		this.setPanelOpen(true);
		this.state.openRecipe(ingredient);
		if (this.runtime != null) {
			List<IFocus<?>> focuses = MethodTabs.singleFocus(this.runtime, ingredient, RecipeIngredientRole.OUTPUT);
			this.methodTabs.showFocuses(this.runtime, focuses, this.state);
		}
	}

	public void openUses(ITypedIngredient<?> ingredient) {
		if (ingredient == null) return;
		recordHistory(ingredient);
		this.setPanelOpen(true);
		this.state.openUses(ingredient);
		if (this.runtime != null) {
			List<IFocus<?>> focuses = MethodTabs.singleFocus(this.runtime, ingredient, RecipeIngredientRole.INPUT);
			this.methodTabs.showFocuses(this.runtime, focuses, this.state);
		}
	}

	public void toggleBookmark(ITypedIngredient<?> ingredient) {
		if (this.bookmarkManager == null || ingredient == null) return;
		ITypedIngredient<?> normalized = this.runtime != null
			? this.runtime.getIngredientManager().normalizeTypedIngredient(ingredient)
			: ingredient;
		if (this.bookmarkManager.contains(normalized)) {
			this.bookmarkManager.remove(normalized);
		} else {
			this.bookmarkManager.add(normalized);
		}
		io.github.remuriin.bookbound.ui.BookboundSounds.playClick();
	}

	public <R> boolean isRecipeBookmarked(IRecipeType<R> type, R recipe) {
		return this.bookmarkManager != null && this.bookmarkManager.contains(type, recipe);
	}

	public <R> void toggleRecipeBookmark(IRecipeType<R> type, R recipe) {
		if (this.bookmarkManager == null) return;
		if (this.bookmarkManager.contains(type, recipe)) {
			this.bookmarkManager.remove(type, recipe);
		} else {
			this.bookmarkManager.add(type, recipe);
		}
		this.methodTabs.invalidateLayouts();
	}

	public void recordLookup(ITypedIngredient<?> ingredient) {
		recordHistory(ingredient);
	}

	private void recordHistory(ITypedIngredient<?> ingredient) {
		String key = historyKeyOf(ingredient);
		if (key != null) {
			this.lookupHistory.record(key, ingredient);
			this.lookupHistory.saveKeys();
		}
	}

	private <V> String historyKeyOf(ITypedIngredient<V> typed) {
		if (typed.getItemStack().isPresent()) {
			return BuiltInRegistries.ITEM.getKey(typed.getItemStack().get().getItem()).toString();
		}
		if (this.runtime == null) return null;
		IIngredientHelper<V> helper = this.runtime.getIngredientManager().getIngredientHelper(typed.getType());
		return typed.getType().getUid() + "|" + helper.getUid(typed, UidContext.Ingredient);
	}

	private void restoreHistory(IJeiRuntime rt) {
		this.lookupHistory.clear();
		List<String> keys = LookupHistory.loadSavedKeys();
		for (int i = keys.size() - 1; i >= 0; i--) {
			String key = keys.get(i);
			if (key.contains("|")) continue;
			Identifier id = Identifier.tryParse(key);
			if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) continue;
			Item item = BuiltInRegistries.ITEM.getValue(id);
			rt.getIngredientManager()
				.createTypedIngredient(VanillaTypes.ITEM_STACK, new ItemStack(item), false)
				.ifPresent(typed -> this.lookupHistory.record(key, typed));
		}
	}

	public boolean isPanelOpen() {
		return this.panelOpen;
	}

	public void setPanelOpen(boolean open) {
		this.panelOpen = open;
		if (this.clientInitialized && this.config.rememberOpenState) {
			this.config.lastPanelOpen = open;
			this.config.save();
		}
	}

	public void togglePanel() {
		this.setPanelOpen(!this.panelOpen);
	}
}
