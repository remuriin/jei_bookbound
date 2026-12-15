package io.github.remuriin.bookbound.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.core.LayoutCalculator;
import io.github.remuriin.bookbound.core.PanelLayout;
import io.github.remuriin.bookbound.core.PanelState;
import io.github.remuriin.bookbound.core.Rect;
import io.github.remuriin.bookbound.core.SideTab;
import io.github.remuriin.bookbound.jei.JeiInternals;
import io.github.remuriin.bookbound.ui.widgets.HistoryList;
import io.github.remuriin.bookbound.ui.widgets.ItemGrid;
import io.github.remuriin.bookbound.ui.widgets.QuickMenuOverlay;
import io.github.remuriin.bookbound.ui.widgets.RecipeView;
import io.github.remuriin.bookbound.ui.widgets.SearchBar;
import io.github.remuriin.bookbound.ui.widgets.SideTabStrip;
import io.github.remuriin.bookbound.ui.widgets.TopTabStrip;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.runtime.IClickableIngredient;
import mezz.jei.api.runtime.IJeiKeyMappings;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public final class BookboundPanel {
	private final SideTabStrip sideTabStrip = new SideTabStrip();
	private final TopTabStrip topTabStrip = new TopTabStrip();
	private final SearchBar searchBar = new SearchBar(query -> Bookbound.get().updateSearchQuery(query));
	private final ItemGrid itemGrid = new ItemGrid();
	private final RecipeView recipeView = new RecipeView();
	private final HistoryList historyList = new HistoryList();
	private final QuickMenuOverlay quickMenu = new QuickMenuOverlay();

	private AbstractContainerScreen<?> attachedScreen;
	private Screen standaloneScreen;
	private PanelLayout layout;
	private int lastMouseX;
	private int lastMouseY;

	public void attach(AbstractContainerScreen<?> screen, List<Rect> exclusionAreas) {
		this.standaloneScreen = null;
		this.attachedScreen = screen;
		Rect invRect = new Rect(screen.leftPos, screen.topPos, screen.imageWidth, screen.imageHeight);
		this.layout = LayoutCalculator.calculate(
			screen.width,
			screen.height,
			invRect,
			exclusionAreas,
			Bookbound.get().config()
		);
		this.searchBar.attach(this.layout, Bookbound.get().state());
	}

	public void attachStandalone(Screen screen, Rect virtualInv, List<Rect> exclusionAreas) {
		this.attachedScreen = null;
		this.standaloneScreen = screen;
		this.layout = LayoutCalculator.calculate(
			screen.width,
			screen.height,
			virtualInv,
			exclusionAreas,
			Bookbound.get().config()
		);
		this.searchBar.attach(this.layout, Bookbound.get().state());
	}

	public void detach(Screen screen) {
		if (this.attachedScreen == screen) {
			this.attachedScreen = null;
			this.layout = null;
			this.searchBar.unfocus();
			Bookbound.get().state().setQuickMenuOpen(false);
		} else if (this.standaloneScreen == screen) {
			this.standaloneScreen = null;
			this.layout = null;
			this.searchBar.unfocus();
			Bookbound.get().state().setQuickMenuOpen(false);
		}
	}

	public Optional<ITypedIngredient<?>> getLastIngredientUnderMouse() {
		return getIngredientUnderMouse(this.lastMouseX, this.lastMouseY);
	}

	public boolean isSearchFocused() {
		return this.searchBar.isFocused(Bookbound.get().state());
	}

	public void syncSearchText(String query) {
		this.searchBar.syncText(query);
	}

	public boolean isVisible() {
		return Bookbound.get().isPanelOpen() && this.layout != null;
	}

	public PanelLayout layout() {
		return this.layout;
	}

	public AbstractContainerScreen<?> attachedScreen() {
		return this.attachedScreen;
	}

	public boolean isBlockingMouse(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
		if (!this.isVisible() || this.attachedScreen != screen) {
			return false;
		}
		PanelState state = Bookbound.get().state();
		if (state.quickMenuOpen()) return true;
		return this.layout.containsInteractivePoint(
			mouseX,
			mouseY,
			state.isRecipeContext(),
			state.isRecipeContext(),
			state.isRecipeContext()
		);
	}

	public Collection<Rect2i> getExtraGuiAreas() {
		if (!this.isVisible() || this.attachedScreen == null) {
			return List.of();
		}
		List<Rect2i> areas = new ArrayList<>(2);
		Rect body = this.layout.body();
		areas.add(new Rect2i(
			body.x() - LayoutCalculator.SIDE_TAB_OVERHANG,
			body.y() - LayoutCalculator.TOP_TAB_OVERHANG,
			body.width() + LayoutCalculator.SIDE_TAB_OVERHANG,
			body.height() + LayoutCalculator.TOP_TAB_OVERHANG + LayoutCalculator.BOTTOM_ROW_OVERHANG
		));
		return areas;
	}

	public Optional<ITypedIngredient<?>> getIngredientUnderMouse(double mouseX, double mouseY) {
		if (!this.isVisible() || this.layout == null) {
			return Optional.empty();
		}
		PanelState state = Bookbound.get().state();
		if (state.context() == PanelState.Context.ITEM_GRID) {
			return this.itemGrid.getIngredientAt(
				this.layout,
				state,
				Bookbound.get().getDisplayedGridIngredients(),
				mouseX,
				mouseY
			);
		}
		if (state.isRecipeContext()) {
			return this.recipeView.getIngredientUnderMouse(mouseX, mouseY);
		}
		if (state.context() == PanelState.Context.HISTORY) {
			return this.historyList.getIngredientAt(this.layout, state, Bookbound.get().lookupHistory().entries(), mouseX, mouseY);
		}
		return Optional.empty();
	}

	public RecipeView recipeView() {
		return this.recipeView;
	}

	public ItemGrid itemGrid() {
		return this.itemGrid;
	}

	public void tick() {
		if (Bookbound.get().state().isRecipeContext()) {
			this.recipeView.tick();
		}
	}

	public void extract(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tickDelta) {
		this.lastMouseX = mouseX;
		this.lastMouseY = mouseY;

		if (!this.isVisible() || this.attachedScreen != screen) {
			return;
		}

		Bookbound bookbound = Bookbound.get();
		PanelState state = bookbound.state();
		PanelLayout l = this.layout;
		List<SideTab> sideTabs = bookbound.visibleSideTabs();

		// 1. Unselected side & top tabs (behind panel body)
		this.sideTabStrip.extractUnselected(graphics, l, state, sideTabs, mouseX, mouseY);
		if (state.isRecipeContext() && bookbound.runtime().isPresent()) {
			this.topTabStrip.extractUnselected(
				graphics,
				l,
				state,
				bookbound.methodTabs().categories(),
				bookbound.runtime().get().getRecipeManager(),
				mouseX,
				mouseY
			);
		}

		// 2. Main nine-slice panel body
		BookboundSprites.draw(graphics, BookboundSprites.PANEL_BACKGROUND, l.body());

		// 2b. Selected side & top tabs (drawn over panel edge so #C6C6C6 merges seamlessly)
		this.sideTabStrip.extractSelected(graphics, l, state, sideTabs, mouseX, mouseY);
		if (state.isRecipeContext() && bookbound.runtime().isPresent()) {
			this.topTabStrip.extractSelected(
				graphics,
				l,
				state,
				bookbound.methodTabs().categories(),
				bookbound.runtime().get().getRecipeManager(),
				mouseX,
				mouseY
			);
		}

		// 3. Search bar & craftables toggle (completely absent in History context)
		if (state.hasSearchBar()) {
			this.searchBar.extract(graphics, l, state, mouseX, mouseY, tickDelta);
			Identifier craftToggleSprite = state.craftablesOnly()
				? BookboundSprites.CRAFTABLES_ON
				: BookboundSprites.CRAFTABLES_OFF;
			BookboundSprites.draw(graphics, craftToggleSprite, l.craftablesToggle());
			if (l.craftablesToggle().contains(mouseX, mouseY)) {
				Component tip = Component.translatable(
					state.craftablesOnly()
						? "jei_bookbound.toggle.craftables.on"
						: "jei_bookbound.toggle.craftables.off"
				);
				graphics.setTooltipForNextFrame(Minecraft.getInstance().font, tip, mouseX, mouseY);
			}
		}

		// 4. Main content box
		if (state.context() == PanelState.Context.ITEM_GRID) {
			List<ITypedIngredient<?>> items = bookbound.getDisplayedGridIngredients();
			this.itemGrid.extract(graphics, l, state, items, mouseX, mouseY);
		} else if (state.isRecipeContext() && bookbound.runtime().isPresent()) {
			this.recipeView.extract(screen, graphics, l, state, bookbound.methodTabs(), bookbound.runtime().get(), mouseX, mouseY);
		} else if (state.context() == PanelState.Context.HISTORY) {
			this.historyList.extract(graphics, l, state, bookbound.lookupHistory().entries(), mouseX, mouseY);
		}

		// 5. Bottom row (floating wrench + bookmark on left, boxed history tab on right)
		drawBottomRow(graphics, l, state, mouseX, mouseY);

		// 6. Full-screen Quick Menu overlay (on top of everything when open)
		if (state.quickMenuOpen()) {
			this.quickMenu.extract(screen, graphics, state, mouseX, mouseY);
		}
	}

	public void extractStandalone(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tickDelta) {
		this.lastMouseX = mouseX;
		this.lastMouseY = mouseY;
		if (this.standaloneScreen != screen || this.layout == null) return;
		renderCore(null, screen, graphics, mouseX, mouseY, tickDelta);
	}

	private void renderCore(
		AbstractContainerScreen<?> container, Screen host, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tickDelta
	) {
		Bookbound bookbound = Bookbound.get();
		PanelState state = bookbound.state();
		PanelLayout l = this.layout;
		this.sideTabStrip.extractUnselected(graphics, l, state, bookbound.visibleSideTabs(), mouseX, mouseY);
		if (state.isRecipeContext() && bookbound.runtime().isPresent()) {
			this.topTabStrip.extractUnselected(graphics, l, state, bookbound.methodTabs().categories(), bookbound.runtime().get().getRecipeManager(), mouseX, mouseY);
		}
		BookboundSprites.draw(graphics, BookboundSprites.PANEL_BACKGROUND, l.body());
		this.sideTabStrip.extractSelected(graphics, l, state, bookbound.visibleSideTabs(), mouseX, mouseY);
		if (state.isRecipeContext() && bookbound.runtime().isPresent()) {
			this.topTabStrip.extractSelected(graphics, l, state, bookbound.methodTabs().categories(), bookbound.runtime().get().getRecipeManager(), mouseX, mouseY);
		}
		if (state.hasSearchBar()) {
			this.searchBar.extract(graphics, l, state, mouseX, mouseY, tickDelta);
			BookboundSprites.draw(graphics, state.craftablesOnly() ? BookboundSprites.CRAFTABLES_ON : BookboundSprites.CRAFTABLES_OFF, l.craftablesToggle());
		}
		if (state.context() == PanelState.Context.ITEM_GRID) {
			this.itemGrid.extract(graphics, l, state, bookbound.getDisplayedGridIngredients(), mouseX, mouseY);
		} else if (state.isRecipeContext() && bookbound.runtime().isPresent()) {
			this.recipeView.extract(container, graphics, l, state, bookbound.methodTabs(), bookbound.runtime().get(), mouseX, mouseY);
		} else if (state.context() == PanelState.Context.HISTORY) {
			this.historyList.extract(graphics, l, state, bookbound.lookupHistory().entries(), mouseX, mouseY);
		}
		drawBottomRow(graphics, l, state, mouseX, mouseY);
		if (state.quickMenuOpen()) {
			this.quickMenu.extract(host, graphics, state, mouseX, mouseY);
		}
	}

	private static void drawBottomRow(
		GuiGraphicsExtractor graphics,
		PanelLayout l,
		PanelState state,
		int mouseX,
		int mouseY
	) {
		Identifier wrenchSprite = JeiInternals.isCheatModeEnabled()
			? BookboundSprites.BOTTOM_WRENCH_CHEAT
			: BookboundSprites.BOTTOM_WRENCH;
		Identifier bookmarkSprite = state.bookmarksOnly()
			? BookboundSprites.BOTTOM_BOOKMARK_ACTIVE
			: BookboundSprites.BOTTOM_BOOKMARK;
		BookboundSprites.draw(graphics, wrenchSprite, l.wrenchButton());
		BookboundSprites.draw(graphics, bookmarkSprite, l.bookmarkToggle());
		if (state.context() == PanelState.Context.HISTORY) {
			BookboundSprites.draw(graphics, BookboundSprites.BOTTOM_HISTORY_TAB_ACTIVE, l.historyTab().x(), l.body().bottom() - 3, 24, 24);
		} else {
			BookboundSprites.draw(graphics, BookboundSprites.BOTTOM_HISTORY_TAB, l.historyTab());
		}

		if (l.wrenchButton().contains(mouseX, mouseY)) {
			graphics.setTooltipForNextFrame(
				Minecraft.getInstance().font,
				Component.translatable("jei_bookbound.button.quick_menu"),
				mouseX,
				mouseY
			);
		} else if (l.bookmarkToggle().contains(mouseX, mouseY)) {
			graphics.setTooltipForNextFrame(
				Minecraft.getInstance().font,
				Component.translatable(
					state.bookmarksOnly()
						? "jei_bookbound.toggle.bookmarks.on"
						: "jei_bookbound.toggle.bookmarks.off"
				),
				mouseX,
				mouseY
			);
		} else if (l.historyTab().contains(mouseX, mouseY)) {
			graphics.setTooltipForNextFrame(
				Minecraft.getInstance().font,
				Component.translatable("jei_bookbound.tab.history"),
				mouseX,
				mouseY
			);
		}
	}

	public boolean onMouseClicked(AbstractContainerScreen<?> screen, MouseButtonEvent event) {
		if (!this.isVisible() || this.attachedScreen != screen) {
			return false;
		}
		if (this.quickMenu.onMouseClicked(screen, event, Bookbound.get().state())) {
			return true;
		}
		return handleMouseClicked(screen, event);
	}

	public boolean onStandaloneMouseClicked(Screen screen, MouseButtonEvent event) {
		if (this.standaloneScreen != screen || this.layout == null) return false;
		if (this.quickMenu.onMouseClicked(screen, event, Bookbound.get().state())) return true;
		return handleMouseClicked(null, event);
	}

	private boolean handleMouseClicked(AbstractContainerScreen<?> screen, MouseButtonEvent event) {
		Bookbound bookbound = Bookbound.get();
		PanelState state = bookbound.state();
		PanelLayout l = this.layout;
		double mx = event.x();
		double my = event.y();

		// Search bar click or focus update
		if (this.searchBar.onMouseClicked(event, l, state)) {
			return true;
		}

		// Craftables toggle
		if (state.hasSearchBar()
			&& event.button() == InputConstants.MOUSE_BUTTON_LEFT
			&& l.craftablesToggle().contains(mx, my)) {
			BookboundSounds.playClick();
			state.toggleCraftablesOnly();
			return true;
		}

		// Top method tabs
		if (state.isRecipeContext() && bookbound.runtime().isPresent()) {
			if (this.topTabStrip.onMouseClicked(event, l, state, bookbound.methodTabs().categories(), idx -> {
				state.selectMethodTab(idx, bookbound.methodTabs().categories().size());
				bookbound.methodTabs().rebuildActiveCategory(bookbound.runtime().get(), state, screen);
			})) {
				return true;
			}
		}

		// Side tabs
		if (this.sideTabStrip.onMouseClicked(event, l, state, bookbound.visibleSideTabs(), state::selectSideTab)) {
			return true;
		}

		// Bottom row buttons
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			if (l.wrenchButton().contains(mx, my)) {
				BookboundSounds.playClick();
				state.toggleQuickMenu();
				return true;
			}
			if (l.bookmarkToggle().contains(mx, my)) {
				BookboundSounds.playClick();
				state.toggleBookmarksOnly();
				bookbound.methodTabs().invalidateLayouts();
				return true;
			}
			if (l.historyTab().contains(mx, my)) {
				BookboundSounds.playClick();
				this.searchBar.unfocus();
				state.activateHistoryTab();
				return true;
			}
		}

		// Content box
		if (state.context() == PanelState.Context.ITEM_GRID) {
			if (this.itemGrid.onMouseClicked(event, l, state, bookbound.getDisplayedGridIngredients())) {
				return true;
			}
		} else if (state.isRecipeContext() && bookbound.runtime().isPresent()) {
			if (this.recipeView.onMouseClicked(screen, event, l, state, bookbound.methodTabs(), bookbound.runtime().get())) {
				return true;
			}
		} else if (state.context() == PanelState.Context.HISTORY) {
			if (this.historyList.onMouseClicked(event, l, state, bookbound.lookupHistory().entries())) {
				return true;
			}
		}

		return screen != null && this.isBlockingMouse(screen, mx, my);
	}

	public boolean onStandaloneMouseScrolled(Screen screen, double mouseX, double mouseY, double scrollY) {
		if (this.standaloneScreen != screen || this.layout == null) return false;
		return handleMouseScrolled(mouseX, mouseY, scrollY);
	}

	public boolean onMouseScrolled(AbstractContainerScreen<?> screen, double mouseX, double mouseY, double scrollY) {
		if (!this.isVisible() || this.attachedScreen != screen) {
			return false;
		}
		if (Bookbound.get().state().quickMenuOpen()) return true;
		return handleMouseScrolled(mouseX, mouseY, scrollY);
	}

	private boolean handleMouseScrolled(double mouseX, double mouseY, double scrollY) {
		Bookbound bookbound = Bookbound.get();
		PanelState state = bookbound.state();
		PanelLayout l = this.layout;

		if (this.sideTabStrip.onMouseScrolled(mouseX, mouseY, scrollY, l, state, bookbound.visibleSideTabs())) {
			return true;
		}
		if (state.context() == PanelState.Context.ITEM_GRID) {
			return this.itemGrid.onMouseScrolled(
				mouseX,
				mouseY,
				scrollY,
				l,
				state,
				bookbound.getDisplayedGridIngredients()
			);
		}
		if (state.isRecipeContext()) {
			return this.recipeView.onMouseScrolled(mouseX, mouseY, scrollY, l, state, bookbound.methodTabs());
		}
		if (state.context() == PanelState.Context.HISTORY) {
			return this.historyList.onMouseScrolled(mouseX, mouseY, scrollY, l, state, bookbound.lookupHistory().entries());
		}
		return false;
	}

	public boolean onStandaloneKeyPressed(Screen screen, KeyEvent event) {
		if (this.standaloneScreen != screen) return false;
		PanelState state = Bookbound.get().state();
		if (this.quickMenu.onKeyPressed(event, state)) return true;
		if (this.searchBar.onKeyPressed(event, state)) return true;
		return event.key() == InputConstants.KEY_BACKSPACE && state.onBackspace(this.searchBar.isFocused(state));
	}

	public boolean onStandaloneCharTyped(Screen screen, CharacterEvent event) {
		return this.standaloneScreen == screen && this.searchBar.onCharTyped(event, Bookbound.get().state());
	}

	public boolean onKeyPressed(AbstractContainerScreen<?> screen, KeyEvent event) {
		if (this.attachedScreen != screen) {
			return false;
		}
		Bookbound bookbound = Bookbound.get();
		PanelState state = bookbound.state();

		if (this.isVisible()) {
			if (this.quickMenu.onKeyPressed(event, state)) {
				return true;
			}
			if (this.searchBar.onKeyPressed(event, state)) {
				return true;
			}
			if (event.key() == InputConstants.KEY_BACKSPACE && state.onBackspace(this.searchBar.isFocused(state))) {
				return true;
			}
		}

		// Handle JEI recipe / uses / bookmark hotkeys over panel AND container slots
		Optional<IJeiRuntime> maybeRuntime = bookbound.runtime();
		if (maybeRuntime.isEmpty()) {
			return false;
		}
		IJeiRuntime runtime = maybeRuntime.get();
		IJeiKeyMappings keys = runtime.getKeyMappings();
		InputConstants.Key pressedKey = InputConstants.getKey(event);

		boolean wantRecipe = keys.getShowRecipe().isActiveAndMatches(pressedKey);
		boolean wantUses = keys.getShowUses().isActiveAndMatches(pressedKey);
		boolean wantBookmark = keys.getBookmark().isActiveAndMatches(pressedKey);
		if (!wantRecipe && !wantUses && !wantBookmark) {
			return false;
		}

		Optional<ITypedIngredient<?>> target = resolveHoveredIngredient(screen, runtime, this.lastMouseX, this.lastMouseY);
		if (target.isEmpty()) {
			return false;
		}

		boolean wasOpen = bookbound.isPanelOpen();
		if (wantRecipe) {
			bookbound.openRecipe(target.get());
		} else if (wantUses) {
			bookbound.openUses(target.get());
		} else {
			bookbound.toggleBookmark(target.get());
		}
		if (!wasOpen && bookbound.isPanelOpen()) {
			screen.init(screen.width, screen.height);
		}
		return true;
	}

	public boolean onCharTyped(AbstractContainerScreen<?> screen, CharacterEvent event) {
		if (!this.isVisible() || this.attachedScreen != screen) {
			return false;
		}
		return this.searchBar.onCharTyped(event, Bookbound.get().state());
	}

	private Optional<ITypedIngredient<?>> resolveHoveredIngredient(
		AbstractContainerScreen<?> screen,
		IJeiRuntime runtime,
		double mouseX,
		double mouseY
	) {
		Optional<ITypedIngredient<?>> fromPanel = this.getIngredientUnderMouse(mouseX, mouseY);
		if (fromPanel.isPresent()) {
			return fromPanel;
		}

		Slot hoveredSlot = screen.hoveredSlot;
		if (hoveredSlot != null && hoveredSlot.hasItem()) {
			ItemStack stack = hoveredSlot.getItem();
			Optional<ITypedIngredient<ItemStack>> typed = runtime.getIngredientManager()
				.createTypedIngredient(VanillaTypes.ITEM_STACK, stack, true);
			if (typed.isPresent()) {
				return Optional.of(typed.get());
			}
		}

		return runtime.getScreenHelper()
			.getClickableIngredientUnderMouse(screen, mouseX, mouseY)
			.<ITypedIngredient<?>>map(IClickableIngredient::getTypedIngredient)
			.findFirst();
	}
}
