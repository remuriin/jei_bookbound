package io.github.remuriin.bookbound.ui.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.core.LayoutCalculator;
import io.github.remuriin.bookbound.core.PanelLayout;
import io.github.remuriin.bookbound.core.PanelState;
import io.github.remuriin.bookbound.core.Rect;
import io.github.remuriin.bookbound.jei.JeiInternals;
import io.github.remuriin.bookbound.ui.BookboundSounds;
import io.github.remuriin.bookbound.ui.BookboundSprites;
import io.github.remuriin.bookbound.ui.IngredientTooltipHelper;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.runtime.IEditModeConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;

public final class ItemGrid {
	private static final int PAGER_ARROW_WIDTH = 9;
	private static final int PAGER_ARROW_HEIGHT = 16;

	public int pageCapacity(PanelLayout layout) {
		return LayoutCalculator.GRID_COLUMNS * layout.rows();
	}

	public int pageCount(PanelLayout layout, List<ITypedIngredient<?>> items) {
		int cap = Math.max(1, pageCapacity(layout));
		return Math.max(1, (items.size() + cap - 1) / cap);
	}

	public Optional<ITypedIngredient<?>> getIngredientAt(
		PanelLayout layout,
		PanelState state,
		List<ITypedIngredient<?>> items,
		double mouseX,
		double mouseY
	) {
		Rect grid = layout.gridArea();
		if (!grid.contains(mouseX, mouseY)) {
			return Optional.empty();
		}
		int col = (int) ((mouseX - grid.x()) / LayoutCalculator.SLOT_SIZE);
		int row = (int) ((mouseY - grid.y()) / LayoutCalculator.SLOT_SIZE);
		if (col < 0 || col >= LayoutCalculator.GRID_COLUMNS || row < 0 || row >= layout.rows()) {
			return Optional.empty();
		}
		int totalPages = pageCount(layout, items);
		int page = Math.max(0, Math.min(totalPages - 1, state.gridPage()));
		int index = page * pageCapacity(layout) + row * LayoutCalculator.GRID_COLUMNS + col;
		if (index < 0 || index >= items.size()) {
			return Optional.empty();
		}
		return Optional.of(items.get(index));
	}

	public void extract(
		GuiGraphicsExtractor graphics,
		PanelLayout layout,
		PanelState state,
		List<ITypedIngredient<?>> items,
		int mouseX,
		int mouseY
	) {
		int cap = pageCapacity(layout);
		int totalPages = pageCount(layout, items);
		int page = Math.max(0, Math.min(totalPages - 1, state.gridPage()));
		int startIndex = page * cap;

		ITypedIngredient<?> hovered = null;
		for (int row = 0; row < layout.rows(); row++) {
			for (int col = 0; col < LayoutCalculator.GRID_COLUMNS; col++) {
				int idx = startIndex + row * LayoutCalculator.GRID_COLUMNS + col;
				if (idx >= items.size()) {
					continue;
				}
				int sx = layout.gridArea().x() + col * LayoutCalculator.SLOT_SIZE;
				int sy = layout.gridArea().y() + row * LayoutCalculator.SLOT_SIZE;
				ITypedIngredient<?> entry = items.get(idx);

				boolean craftable = Bookbound.get().isCraftableForDisplay(entry);
				Identifier slotSprite = craftable
					? BookboundSprites.SLOT_CRAFTABLE
					: BookboundSprites.SLOT_UNCRAFTABLE;
				BookboundSprites.draw(graphics, slotSprite, sx, sy, LayoutCalculator.SLOT_SIZE, LayoutCalculator.SLOT_SIZE);

				IngredientTooltipHelper.renderIngredient(graphics, entry, sx + 4, sy + 4);
				if (mouseX >= sx && mouseX < sx + LayoutCalculator.SLOT_SIZE
					&& mouseY >= sy && mouseY < sy + LayoutCalculator.SLOT_SIZE) {
					graphics.fill(sx + 2, sy + 2, sx + 22, sy + 22, 0x55FFFFFF);
					hovered = entry;
				}
			}
		}

		// Pager row ("1/2" + backward/forward arrows)
		String pageText = (page + 1) + "/" + totalPages;
		graphics.centeredText(
			Minecraft.getInstance().font,
			pageText,
			layout.pagerArea().centerX(),
			layout.pagerArea().y() + 5,
			0xFFFFFFFF
		);

		if (page > 0) {
			Rect prev = prevArrowRect(layout);
			Identifier sprite = prev.contains(mouseX, mouseY)
				? BookboundSprites.PAGE_BACKWARD_HIGHLIGHTED
				: BookboundSprites.PAGE_BACKWARD;
			BookboundSprites.draw(graphics, sprite, prev);
		}
		if (page < totalPages - 1) {
			Rect next = nextArrowRect(layout);
			Identifier sprite = next.contains(mouseX, mouseY)
				? BookboundSprites.PAGE_FORWARD_HIGHLIGHTED
				: BookboundSprites.PAGE_FORWARD;
			BookboundSprites.draw(graphics, sprite, next);
		}

		if (hovered != null) {
			IngredientTooltipHelper.showIngredientTooltip(graphics, hovered, mouseX, mouseY);
		}
	}

	public boolean onMouseClicked(
		MouseButtonEvent event,
		PanelLayout layout,
		PanelState state,
		List<ITypedIngredient<?>> items
	) {
		double mx = event.x();
		double my = event.y();
		int totalPages = pageCount(layout, items);
		int page = Math.max(0, Math.min(totalPages - 1, state.gridPage()));

		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			if (page > 0 && prevArrowRect(layout).contains(mx, my)) {
				state.setGridPage(page - 1, totalPages);
				BookboundSounds.playClick();
				return true;
			}
			if (page < totalPages - 1 && nextArrowRect(layout).contains(mx, my)) {
				state.setGridPage(page + 1, totalPages);
				BookboundSounds.playClick();
				return true;
			}
		}

		Optional<ITypedIngredient<?>> clicked = getIngredientAt(layout, state, items, mx, my);
		if (clicked.isEmpty()) {
			return false;
		}
		ITypedIngredient<?> ingredient = clicked.get();

		if (JeiInternals.isEditModeEnabled() && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			toggleHideIngredient(ingredient);
			BookboundSounds.playClick();
			return true;
		}

		if (JeiInternals.isCheatModeEnabled()) {
			ingredient.getItemStack().ifPresent(stack -> {
				int count = (event.button() == InputConstants.MOUSE_BUTTON_RIGHT || event.hasShiftDown())
					? 1
					: stack.getMaxStackSize();
				JeiInternals.giveItemStack(stack, count);
			});
			BookboundSounds.playClick();
			return true;
		}

		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			BookboundSounds.playClick();
			Bookbound.get().openRecipe(ingredient);
			return true;
		}
		if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
			BookboundSounds.playClick();
			Bookbound.get().openUses(ingredient);
			return true;
		}
		return false;
	}

	public boolean onMouseScrolled(
		double mouseX,
		double mouseY,
		double scrollY,
		PanelLayout layout,
		PanelState state,
		List<ITypedIngredient<?>> items
	) {
		if (!layout.gridArea().contains(mouseX, mouseY) && !layout.pagerArea().contains(mouseX, mouseY)) {
			return false;
		}
		int totalPages = pageCount(layout, items);
		if (totalPages <= 1 || scrollY == 0) {
			return false;
		}
		int delta = scrollY > 0 ? -1 : 1;
		int next = Math.max(0, Math.min(totalPages - 1, state.gridPage() + delta));
		state.setGridPage(next, totalPages);
		return true;
	}

	private static <T> void toggleHideIngredient(ITypedIngredient<T> ingredient) {
		Bookbound.get().runtime().ifPresent(rt -> {
			IEditModeConfig editConfig = rt.getEditModeConfig();
			if (editConfig.isIngredientHiddenUsingConfigFile(ingredient)) {
				editConfig.showIngredientUsingConfigFile(ingredient, IEditModeConfig.HideMode.SINGLE);
			} else {
				editConfig.hideIngredientUsingConfigFile(ingredient, IEditModeConfig.HideMode.SINGLE);
			}
			Bookbound.get().refreshSearch();
		});
	}

	public static Rect prevArrowRect(PanelLayout layout) {
		return new Rect(layout.pagerArea().centerX() - 29, layout.pagerArea().y() + 1, PAGER_ARROW_WIDTH, PAGER_ARROW_HEIGHT);
	}

	public static Rect nextArrowRect(PanelLayout layout) {
		return new Rect(layout.pagerArea().centerX() + 20, layout.pagerArea().y() + 1, PAGER_ARROW_WIDTH, PAGER_ARROW_HEIGHT);
	}
}
