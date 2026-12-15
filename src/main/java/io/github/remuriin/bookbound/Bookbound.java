package io.github.remuriin.bookbound;

import io.github.remuriin.bookbound.config.BookboundConfig;
import io.github.remuriin.bookbound.core.CategoryResolver;
import io.github.remuriin.bookbound.core.MethodTabs;
import io.github.remuriin.bookbound.core.PanelState;
import io.github.remuriin.bookbound.core.SideTab;
import io.github.remuriin.bookbound.jei.IngredientSearchBackend;
import io.github.remuriin.bookbound.jei.JeiInternals;
import io.github.remuriin.bookbound.ui.BookboundPanel;
import io.github.remuriin.bookbound.ui.ScreenHooks;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRuntimeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.Identifier;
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
	private final BookboundPanel panel = new BookboundPanel();

	private IRuntimeRegistration runtimeRegistration;
	private IJeiRuntime runtime;
	private IngredientSearchBackend searchBackend;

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
		registration.setIngredientFilter(this.searchBackend);
	}

	public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
		this.runtime = jeiRuntime;
		this.categoryResolver.rebuild(
			jeiRuntime.getIngredientManager(),
			jeiRuntime.getRecipeManager(),
			this.config
		);
		LOGGER.info("JEI Bookbound attached to JEI runtime ({} side tabs)", this.categoryResolver.tabs().size());
	}

	public void onRuntimeRefreshed() {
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
		this.runtime = null;
		this.runtimeRegistration = null;
		this.searchBackend = null;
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
		return this.categoryResolver.tabs();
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
		if (this.searchBackend == null) {
			return List.of();
		}
		List<ITypedIngredient<?>> matches = this.searchBackend.getMatchingIngredients();
		String activeTab = this.state.sideTabId();
		if (PanelState.TAB_ALL.equals(activeTab)) {
			return matches;
		}
		List<ITypedIngredient<?>> filtered = new ArrayList<>();
		for (ITypedIngredient<?> typed : matches) {
			if (this.categoryResolver.matchesTab(typed, activeTab)) {
				filtered.add(typed);
			}
		}
		return filtered;
	}

	public boolean isCraftableForDisplay(ITypedIngredient<?> ingredient) {
		// Wired to CraftabilityService in P4
		return true;
	}

	public MethodTabs methodTabs() {
		return this.methodTabs;
	}

	public void openRecipe(ITypedIngredient<?> ingredient) {
		if (ingredient == null) return;
		this.setPanelOpen(true);
		this.state.openRecipe(ingredient);
		if (this.runtime != null) {
			List<IFocus<?>> focuses = MethodTabs.singleFocus(this.runtime, ingredient, RecipeIngredientRole.OUTPUT);
			this.methodTabs.showFocuses(this.runtime, focuses, this.state);
		}
	}

	public void openUses(ITypedIngredient<?> ingredient) {
		if (ingredient == null) return;
		this.setPanelOpen(true);
		this.state.openUses(ingredient);
		if (this.runtime != null) {
			List<IFocus<?>> focuses = MethodTabs.singleFocus(this.runtime, ingredient, RecipeIngredientRole.INPUT);
			this.methodTabs.showFocuses(this.runtime, focuses, this.state);
		}
	}

	public void toggleBookmark(ITypedIngredient<?> ingredient) {
		// Wired to Bookmark service in P4
	}

	public <R> boolean isRecipeBookmarked(IRecipeType<R> type, R recipe) {
		// Wired to Bookmark service in P4
		return false;
	}

	public <R> void toggleRecipeBookmark(IRecipeType<R> type, R recipe) {
		// Wired to Bookmark service in P4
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
