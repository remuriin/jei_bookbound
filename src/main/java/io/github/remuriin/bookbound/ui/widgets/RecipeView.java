package io.github.remuriin.bookbound.ui.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.core.MethodTabs;
import io.github.remuriin.bookbound.core.PanelLayout;
import io.github.remuriin.bookbound.core.PanelState;
import io.github.remuriin.bookbound.core.Rect;
import io.github.remuriin.bookbound.ui.BookboundSounds;
import io.github.remuriin.bookbound.ui.BookboundSprites;
import io.github.remuriin.bookbound.ui.IngredientTooltipHelper;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.inputs.RecipeSlotUnderMouse;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class RecipeView {
	private static final int CARD_PADDING = 4;
	private static final int MINI_BTN = 13;
	private static final int CARD_GAP = 4;
	private static final int MAX_INNER_W = 117;

	private record CardPlacement(
		IRecipeLayoutDrawable<?> layout,
		Rect cardRect,
		Rect plusBtn,
		Rect bookmarkBtn,
		int recipeDrawX,
		int recipeDrawY,
		float scale
	) {
		double localX(double mouseX) { return (mouseX - this.recipeDrawX) / this.scale; }
		double localY(double mouseY) { return (mouseY - this.recipeDrawY) / this.scale; }
	}

	private record WorkstationSlot(Rect rect, ITypedIngredient<?> ingredient) {
	}

	private List<CardPlacement> visibleCards = List.of();
	private List<WorkstationSlot> visibleWorkstations = List.of();

	public List<IRecipeLayoutDrawable<?>> visibleLayouts() {
		return this.visibleCards.stream().map(CardPlacement::layout).toList();
	}

	public void tick() {
		for (CardPlacement card : this.visibleCards) {
			card.layout().tick();
		}
	}

	public int pageCount(PanelLayout layout, MethodTabs methodTabs) {
		List<IRecipeLayoutDrawable<?>> all = methodTabs.layouts();
		if (all.isEmpty()) return 1;
		int perPage = cardsPerPage(layout, all.getFirst().getRecipeCategory());
		return Math.max(1, (all.size() + perPage - 1) / perPage);
	}

	public Optional<ITypedIngredient<?>> getIngredientUnderMouse(double mouseX, double mouseY) {
		for (CardPlacement card : this.visibleCards) {
			if (!card.cardRect().contains(mouseX, mouseY)) continue;
			Optional<RecipeSlotUnderMouse> slot = card.layout().getSlotUnderMouse(card.localX(mouseX), card.localY(mouseY));
			if (slot.isPresent()) {
				return slot.get().slot().getDisplayedIngredient();
			}
		}
		for (WorkstationSlot station : this.visibleWorkstations) {
			if (station.rect().contains(mouseX, mouseY)) {
				return Optional.of(station.ingredient());
			}
		}
		return Optional.empty();
	}

	public void extract(
		AbstractContainerScreen<?> screen,
		GuiGraphicsExtractor graphics,
		PanelLayout l,
		PanelState state,
		MethodTabs methodTabs,
		IJeiRuntime runtime,
		int mouseX,
		int mouseY
	) {
		methodTabs.ensureBuilt(runtime, state, screen);
		Font font = Minecraft.getInstance().font;
		Player player = Minecraft.getInstance().player;

		// 1. Method header bar (◀ Category ▶)
		drawMethodHeader(graphics, l, methodTabs, state, mouseX, mouseY);

		// 2. Left-protruding sort toggles (craftable-first / bookmarks-first)
		drawSortToggles(graphics, l, state, mouseX, mouseY);

		// 3. Workstation selector box (bottom center)
		drawWorkstationSelector(graphics, l, state, methodTabs.workstations(), mouseX, mouseY);

		// 4. Recipe cards
		List<IRecipeLayoutDrawable<?>> all = methodTabs.layouts();
		if (all.isEmpty()) {
			this.visibleCards = List.of();
			graphics.centeredText(font, Component.literal("No recipes"), l.recipeCardsArea().centerX(), l.recipeCardsArea().y() + 24, 0xFFAAAAAA);
			return;
		}

		IRecipeCategory<?> cat = all.getFirst().getRecipeCategory();
		int perPage = cardsPerPage(l, cat);
		int totalPages = Math.max(1, (all.size() + perPage - 1) / perPage);
		int page = Math.max(0, Math.min(totalPages - 1, state.recipePage()));
		int startIdx = page * perPage;
		int endIdx = Math.min(all.size(), startIdx + perPage);

		this.visibleCards = computePlacements(l, all.subList(startIdx, endIdx), cat, perPage);

		for (CardPlacement card : this.visibleCards) {
			BookboundSprites.draw(graphics, BookboundSprites.RECIPE_CARD, card.cardRect());
			card.layout().setPosition(0, 0);

			int scaledMx = (int) Math.round(card.localX(mouseX));
			int scaledMy = (int) Math.round(card.localY(mouseY));

			graphics.pose().pushMatrix();
			graphics.pose().translate(card.recipeDrawX(), card.recipeDrawY());
			if (card.scale() != 1.0f) {
				graphics.pose().scale(card.scale(), card.scale());
			}
			card.layout().drawRecipe(graphics, scaledMx, scaledMy);
			card.layout().drawOverlays(graphics, scaledMx, scaledMy);
			graphics.pose().popMatrix();

			// "+" Quick-Insert button
			Optional<IRecipeTransferError> error = previewTransfer(runtime, screen, card.layout(), player);
			boolean canTransfer = screen != null && player != null
				&& error.map(e -> e.getType().allowsTransfer).orElse(true);
			boolean plusHover = card.plusBtn().contains(mouseX, mouseY);
			Identifier plusSprite = !canTransfer ? BookboundSprites.RECIPE_PLUS_DISABLED
				: (plusHover ? BookboundSprites.RECIPE_PLUS_HIGHLIGHTED : BookboundSprites.RECIPE_PLUS);
			BookboundSprites.draw(graphics, plusSprite, card.plusBtn());

			// Recipe bookmark mini-button
			boolean bookmarked = isBookmarked(card.layout());
			boolean bmHover = card.bookmarkBtn().contains(mouseX, mouseY);
			Identifier bmSprite = bookmarked ? BookboundSprites.RECIPE_BOOKMARK_ACTIVE
				: (bmHover ? BookboundSprites.RECIPE_BOOKMARK_HIGHLIGHTED : BookboundSprites.RECIPE_BOOKMARK);
			BookboundSprites.draw(graphics, bmSprite, card.bookmarkBtn());

			// Tooltips & transfer error overlay
			if (plusHover) {
				if (error.isPresent() && error.get().getType() != IRecipeTransferError.Type.INTERNAL) {
					graphics.pose().pushMatrix();
					graphics.pose().translate(card.recipeDrawX(), card.recipeDrawY());
					if (card.scale() != 1.0f) graphics.pose().scale(card.scale(), card.scale());
					error.get().showError(graphics, scaledMx, scaledMy, card.layout().getRecipeSlotsView(), 0, 0);
					graphics.pose().popMatrix();
				} else if (canTransfer) {
					graphics.setTooltipForNextFrame(font, Component.translatable("jei_bookbound.button.quick_insert"), mouseX, mouseY);
				}
			} else if (bmHover) {
				graphics.setTooltipForNextFrame(font, Component.translatable("jei_bookbound.button.bookmark_recipe"), mouseX, mouseY);
			} else if (card.cardRect().contains(mouseX, mouseY)) {
				card.layout().getSlotUnderMouse(card.localX(mouseX), card.localY(mouseY))
					.ifPresent(slot -> slot.slot().drawTooltip(graphics, mouseX, mouseY));
			}
		}

		// 5. Pager
		graphics.centeredText(font, (page + 1) + "/" + totalPages, l.pagerArea().centerX(), l.pagerArea().y() + 5, 0xFFFFFFFF);
		if (page > 0) {
			Rect prev = ItemGrid.prevArrowRect(l);
			BookboundSprites.draw(graphics, prev.contains(mouseX, mouseY)
				? BookboundSprites.PAGE_BACKWARD_HIGHLIGHTED : BookboundSprites.PAGE_BACKWARD, prev);
		}
		if (page < totalPages - 1) {
			Rect next = ItemGrid.nextArrowRect(l);
			BookboundSprites.draw(graphics, next.contains(mouseX, mouseY)
				? BookboundSprites.PAGE_FORWARD_HIGHLIGHTED : BookboundSprites.PAGE_FORWARD, next);
		}
	}

	public boolean onMouseClicked(
		AbstractContainerScreen<?> screen,
		MouseButtonEvent event,
		PanelLayout l,
		PanelState state,
		MethodTabs methodTabs,
		IJeiRuntime runtime
	) {
		double mx = event.x(), my = event.y();

		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			// Method header ◀ / ▶
			if (methodTabs.categories().size() > 1) {
				if (headerLeftRect(l).contains(mx, my)) {
					BookboundSounds.playClick();
					state.cycleMethodTab(-1, methodTabs.categories().size());
					methodTabs.rebuildActiveCategory(runtime, state, screen);
					return true;
				}
				if (headerRightRect(l).contains(mx, my)) {
					BookboundSounds.playClick();
					state.cycleMethodTab(1, methodTabs.categories().size());
					methodTabs.rebuildActiveCategory(runtime, state, screen);
					return true;
				}
			}

			// Sort toggles
			if (sortCraftableRect(l).contains(mx, my)) {
				BookboundSounds.playClick();
				state.toggleSortCraftableFirst();
				methodTabs.rebuildActiveCategory(runtime, state, screen);
				return true;
			}
			if (sortBookmarksRect(l).contains(mx, my)) {
				BookboundSounds.playClick();
				state.toggleSortBookmarkedFirst();
				methodTabs.rebuildActiveCategory(runtime, state, screen);
				return true;
			}

			// Pager arrows
			int totalPages = pageCount(l, methodTabs);
			int page = Math.max(0, Math.min(totalPages - 1, state.recipePage()));
			if (page > 0 && ItemGrid.prevArrowRect(l).contains(mx, my)) {
				BookboundSounds.playClick();
				state.setRecipePage(page - 1, totalPages);
				return true;
			}
			if (page < totalPages - 1 && ItemGrid.nextArrowRect(l).contains(mx, my)) {
				BookboundSounds.playClick();
				state.setRecipePage(page + 1, totalPages);
				return true;
			}
		}

		// Workstation strip (left-click: page arrows or recipe, right-click: uses)
		if (handleWorkstationClick(event, l, state, methodTabs.workstations())) {
			return true;
		}

		// Recipe card buttons & slot drilling
		Player player = Minecraft.getInstance().player;
		for (CardPlacement card : this.visibleCards) {
			if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
				if (card.plusBtn().contains(mx, my) && screen != null && player != null) {
					BookboundSounds.playClick();
					executeTransfer(runtime, screen, card.layout(), player, event.hasShiftDown());
					return true;
				}
				if (card.bookmarkBtn().contains(mx, my)) {
					BookboundSounds.playClick();
					toggleBookmark(card.layout());
					return true;
				}
			}
			if (card.cardRect().contains(mx, my)) {
				Optional<ITypedIngredient<?>> clicked = card.layout()
					.getSlotUnderMouse(card.localX(mx), card.localY(my))
					.flatMap(s -> s.slot().getDisplayedIngredient());
				if (clicked.isPresent()) {
					if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
						BookboundSounds.playClick();
						Bookbound.get().openRecipe(clicked.get());
						return true;
					}
					if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
						BookboundSounds.playClick();
						Bookbound.get().openUses(clicked.get());
						return true;
					}
				}
			}
		}
		return false;
	}

	public boolean onMouseScrolled(double mouseX, double mouseY, double scrollY, PanelLayout l, PanelState state, MethodTabs methodTabs) {
		if (!l.recipeCardsArea().contains(mouseX, mouseY) && !l.pagerArea().contains(mouseX, mouseY)) return false;
		int totalPages = pageCount(l, methodTabs);
		if (totalPages <= 1 || scrollY == 0) return false;
		int delta = scrollY > 0 ? -1 : 1;
		state.setRecipePage(state.recipePage() + delta, totalPages);
		return true;
	}

	private static void drawMethodHeader(
		GuiGraphicsExtractor g, PanelLayout l, MethodTabs tabs, PanelState state, int mx, int my
	) {
		Rect bar = l.methodHeader();
		BookboundSprites.draw(g, BookboundSprites.HEADER_BAR, bar);
		boolean multi = tabs.categories().size() > 1;
		if (multi) {
			Rect left = headerLeftRect(l), right = headerRightRect(l);
			BookboundSprites.draw(g, left.contains(mx, my)
				? BookboundSprites.HEADER_ARROW_LEFT_HIGHLIGHTED : BookboundSprites.HEADER_ARROW_LEFT, left);
			BookboundSprites.draw(g, right.contains(mx, my)
				? BookboundSprites.HEADER_ARROW_RIGHT_HIGHLIGHTED : BookboundSprites.HEADER_ARROW_RIGHT, right);
		}
		Component title = tabs.activeCategory(state).map(IRecipeCategory::getTitle).orElse(Component.literal("Recipes"));
		Font font = Minecraft.getInstance().font;
		String text = font.plainSubstrByWidth(title.getString(), bar.width() - 30);
		g.centeredText(font, text, bar.centerX(), bar.y() + 3, 0xFFFFFFFF);
	}

	private static void drawSortToggles(GuiGraphicsExtractor g, PanelLayout l, PanelState state, int mx, int my) {
		BookboundSprites.draw(g, BookboundSprites.SORT_TAB_FRAME, l.sortToggleTab());
		Rect craft = sortCraftableRect(l), bm = sortBookmarksRect(l);
		BookboundSprites.draw(g, state.sortCraftableFirst()
			? BookboundSprites.SORT_CRAFTABLE_FIRST_ON : BookboundSprites.SORT_CRAFTABLE_FIRST_OFF, craft);
		BookboundSprites.draw(g, state.sortBookmarkedFirst()
			? BookboundSprites.SORT_BOOKMARKS_FIRST_ON : BookboundSprites.SORT_BOOKMARKS_FIRST_OFF, bm);

		Font font = Minecraft.getInstance().font;
		if (craft.contains(mx, my)) {
			g.setTooltipForNextFrame(font, Component.translatable("jei_bookbound.sort.craftable_first"), mx, my);
		} else if (bm.contains(mx, my)) {
			g.setTooltipForNextFrame(font, Component.translatable("jei_bookbound.sort.bookmarks_first"), mx, my);
		}
	}

	private void drawWorkstationSelector(
		GuiGraphicsExtractor g, PanelLayout l, PanelState state, List<ITypedIngredient<?>> stations, int mx, int my
	) {
		if (stations.isEmpty()) {
			this.visibleWorkstations = List.of();
			return;
		}
		Rect box = l.workstationBox();
		BookboundSprites.draw(g, BookboundSprites.WORKSTATION_BOX, box);

		int maxPage = Math.max(0, (stations.size() - 1) / 3);
		int page = Math.max(0, Math.min(maxPage, state.workstationPage()));
		boolean canPrev = stations.size() > 3 && page > 0;
		boolean canNext = stations.size() > 3 && page < maxPage;

		Rect leftArrow = workstationLeftArrow(box);
		Rect rightArrow = workstationRightArrow(box);
		Identifier leftSprite = !canPrev ? BookboundSprites.WORKSTATION_ARROW_LEFT_DISABLED
			: (leftArrow.contains(mx, my) ? BookboundSprites.WORKSTATION_ARROW_LEFT_HIGHLIGHTED : BookboundSprites.WORKSTATION_ARROW_LEFT);
		Identifier rightSprite = !canNext ? BookboundSprites.WORKSTATION_ARROW_RIGHT_DISABLED
			: (rightArrow.contains(mx, my) ? BookboundSprites.WORKSTATION_ARROW_RIGHT_HIGHLIGHTED : BookboundSprites.WORKSTATION_ARROW_RIGHT);
		BookboundSprites.draw(g, leftSprite, leftArrow);
		BookboundSprites.draw(g, rightSprite, rightArrow);

		ITypedIngredient<?> hovered = null;
		int start = page * 3;
		int end = Math.min(stations.size(), start + 3);
		int sy = box.y() + 2;
		List<WorkstationSlot> slots = new ArrayList<>(end - start);
		for (int i = start; i < end; i++) {
			int sx = box.x() + 14 + (i - start) * 16;
			ITypedIngredient<?> station = stations.get(i);
			IngredientTooltipHelper.renderIngredient(g, station, sx, sy);
			Rect slotRect = new Rect(sx, sy, 16, 16);
			slots.add(new WorkstationSlot(slotRect, station));
			if (slotRect.contains(mx, my)) {
				hovered = station;
			}
		}
		this.visibleWorkstations = slots;
		if (hovered != null) {
			IngredientTooltipHelper.showIngredientTooltip(g, hovered, mx, my);
		}
	}

	private static boolean handleWorkstationClick(
		MouseButtonEvent event, PanelLayout l, PanelState state, List<ITypedIngredient<?>> stations
	) {
		double mx = event.x(), my = event.y();
		Rect box = l.workstationBox();
		if (stations.isEmpty() || !box.contains(mx, my)) return false;

		int maxPage = Math.max(0, (stations.size() - 1) / 3);
		int page = Math.max(0, Math.min(maxPage, state.workstationPage()));
		boolean canPrev = stations.size() > 3 && page > 0;
		boolean canNext = stations.size() > 3 && page < maxPage;

		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			if (workstationLeftArrow(box).contains(mx, my)) {
				if (canPrev) {
					BookboundSounds.playClick();
					state.setWorkstationPage(page - 1, stations.size());
				}
				return true;
			}
			if (workstationRightArrow(box).contains(mx, my)) {
				if (canNext) {
					BookboundSounds.playClick();
					state.setWorkstationPage(page + 1, stations.size());
				}
				return true;
			}
		}
		if (mx >= box.x() + 14 && mx < box.x() + 62 && my >= box.y() + 2 && my < box.y() + 18) {
			int idx = page * 3 + (int) ((mx - (box.x() + 14)) / 16);
			if (idx >= 0 && idx < stations.size()) {
				if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
					BookboundSounds.playClick();
					Bookbound.get().openRecipe(stations.get(idx));
					return true;
				}
				if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
					BookboundSounds.playClick();
					Bookbound.get().openUses(stations.get(idx));
					return true;
				}
			}
		}
		return true;
	}

	private static Rect workstationLeftArrow(Rect box) {
		return new Rect(box.x() + 6, box.y() + 6, 6, 8);
	}

	private static Rect workstationRightArrow(Rect box) {
		return new Rect(box.x() + 64, box.y() + 6, 6, 8);
	}

	private static int cardsPerPage(PanelLayout l, IRecipeCategory<?> cat) {
		int availH = l.recipeCardsArea().height() - 2;
		float wScale = Math.min(1.0f, (float) MAX_INNER_W / Math.max(1, cat.getWidth()));
		int drawnH = Math.round(cat.getHeight() * wScale);
		int extraBottom = drawnH < 48 ? MINI_BTN + 2 : 0;
		int cardH = drawnH + CARD_PADDING * 2 + extraBottom;
		return Math.max(1, (availH + CARD_GAP) / (cardH + CARD_GAP));
	}

	private static List<CardPlacement> computePlacements(
		PanelLayout l, List<IRecipeLayoutDrawable<?>> slice, IRecipeCategory<?> cat, int perPage
	) {
		Rect area = l.recipeCardsArea();
		int availH = area.height() - 2;
		int maxSlotH = Math.max(36, (availH - (perPage - 1) * CARD_GAP) / perPage);
		int rawW = Math.max(1, cat.getWidth());
		int rawH = Math.max(1, cat.getHeight());
		int prelimH = Math.round(rawH * Math.min(1.0f, (float) MAX_INNER_W / rawW));
		int extraBottom = prelimH < 48 ? MINI_BTN + 2 : 0;
		float scale = Math.min(1.0f, Math.min((float) MAX_INNER_W / rawW, (float) (maxSlotH - CARD_PADDING * 2 - extraBottom) / rawH));

		int drawnW = Math.round(rawW * scale);
		int drawnH = Math.round(rawH * scale);
		int cardH = drawnH + CARD_PADDING * 2 + extraBottom;
		int y = area.y() + 2;

		List<CardPlacement> out = new ArrayList<>(slice.size());
		for (IRecipeLayoutDrawable<?> layout : slice) {
			Rect cardRect = new Rect(area.x(), y, area.width(), cardH);
			int rx = cardRect.x() + (cardRect.width() - drawnW) / 2;
			int ry = cardRect.y() + CARD_PADDING;
			Rect bm = new Rect(cardRect.right() - MINI_BTN - 4, cardRect.bottom() - MINI_BTN - 4, MINI_BTN, MINI_BTN);
			Rect plus = new Rect(bm.x() - MINI_BTN - 2, bm.y(), MINI_BTN, MINI_BTN);
			out.add(new CardPlacement(layout, cardRect, plus, bm, rx, ry, scale));
			y += cardH + CARD_GAP;
		}
		return out;
	}

	@SuppressWarnings("unchecked")
	private static <C extends net.minecraft.world.inventory.AbstractContainerMenu, R> Optional<IRecipeTransferError> previewTransfer(
		IJeiRuntime runtime, AbstractContainerScreen<?> screen, IRecipeLayoutDrawable<R> layout, Player player
	) {
		if (screen == null || player == null) return Optional.empty();
		return runtime.getRecipeTransferManager().transferRecipe((AbstractContainerScreen<C>) screen, layout, player, false, false);
	}

	@SuppressWarnings("unchecked")
	private static <C extends net.minecraft.world.inventory.AbstractContainerMenu, R> void executeTransfer(
		IJeiRuntime runtime, AbstractContainerScreen<?> screen, IRecipeLayoutDrawable<R> layout, Player player, boolean max
	) {
		runtime.getRecipeTransferManager().transferRecipe((AbstractContainerScreen<C>) screen, layout, player, max, true);
	}

	private static <R> boolean isBookmarked(IRecipeLayoutDrawable<R> layout) {
		return Bookbound.get().isRecipeBookmarked(layout.getRecipeCategory().getRecipeType(), layout.getRecipe());
	}

	private static <R> void toggleBookmark(IRecipeLayoutDrawable<R> layout) {
		Bookbound.get().toggleRecipeBookmark(layout.getRecipeCategory().getRecipeType(), layout.getRecipe());
	}

	private static Rect headerLeftRect(PanelLayout l) {
		return new Rect(l.methodHeader().x(), l.methodHeader().y(), 13, 13);
	}

	private static Rect headerRightRect(PanelLayout l) {
		return new Rect(l.methodHeader().right() - 13, l.methodHeader().y(), 13, 13);
	}

	private static Rect sortCraftableRect(PanelLayout l) {
		return new Rect(l.sortToggleTab().x() + 4, l.sortToggleTab().y() + 6, 24, 15);
	}

	private static Rect sortBookmarksRect(PanelLayout l) {
		return new Rect(l.sortToggleTab().x() + 4, l.sortToggleTab().y() + 23, 24, 15);
	}
}
