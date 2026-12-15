package io.github.remuriin.bookbound.ui.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.remuriin.bookbound.core.MethodTabs;
import io.github.remuriin.bookbound.core.PanelLayout;
import io.github.remuriin.bookbound.core.PanelState;
import io.github.remuriin.bookbound.core.Rect;
import io.github.remuriin.bookbound.ui.BookboundSounds;
import io.github.remuriin.bookbound.ui.BookboundSprites;
import io.github.remuriin.bookbound.ui.IngredientTooltipHelper;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.function.IntConsumer;

public final class TopTabStrip {
	private static final int TAB_W = 24;
	private static final int TAB_H_SEL = 24;
	private static final int TAB_H_UNSEL = 22;
	private static final int TAB_PITCH = 25;
	private static final int NAV_W = 11;
	private static final int NAV_H = 13;

	public void extractUnselected(
		GuiGraphicsExtractor graphics, PanelLayout layout, PanelState state,
		List<IRecipeCategory<?>> categories, IRecipeManager recipeManager, int mouseX, int mouseY
	) {
		extractLayer(graphics, layout, state, categories, recipeManager, mouseX, mouseY, false);
	}

	public void extractSelected(
		GuiGraphicsExtractor graphics, PanelLayout layout, PanelState state,
		List<IRecipeCategory<?>> categories, IRecipeManager recipeManager, int mouseX, int mouseY
	) {
		extractLayer(graphics, layout, state, categories, recipeManager, mouseX, mouseY, true);
	}

	private void extractLayer(
		GuiGraphicsExtractor graphics,
		PanelLayout layout,
		PanelState state,
		List<IRecipeCategory<?>> categories,
		IRecipeManager recipeManager,
		int mouseX,
		int mouseY,
		boolean selectedPass
	) {
		if (categories.isEmpty()) return;

		int window = PanelState.TOP_TAB_WINDOW;
		boolean paged = categories.size() > window;
		int maxPage = Math.max(0, (categories.size() - 1) / window);
		int page = Math.max(0, Math.min(maxPage, state.methodTabPage()));
		int startIdx = page * window;
		int endIdx = Math.min(categories.size(), startIdx + window);

		int baseX = layout.body().x() + (paged ? 14 : 3);
		int baseY = layout.body().y() - 21;

		if (!selectedPass && paged) {
			Rect left = leftArrowRect(layout);
			if (page > 0) {
				BookboundSprites.draw(graphics, left.contains(mouseX, mouseY)
					? BookboundSprites.HEADER_ARROW_LEFT_HIGHLIGHTED : BookboundSprites.HEADER_ARROW_LEFT, left);
			}
			Rect right = rightArrowRect(layout);
			if (page < maxPage) {
				BookboundSprites.draw(graphics, right.contains(mouseX, mouseY)
					? BookboundSprites.HEADER_ARROW_RIGHT_HIGHLIGHTED : BookboundSprites.HEADER_ARROW_RIGHT, right);
			}
		}

		IRecipeCategory<?> hovered = null;
		for (int i = startIdx; i < endIdx; i++) {
			IRecipeCategory<?> cat = categories.get(i);
			boolean selected = i == state.methodTabIndex();
			if (selected != selectedPass) continue;

			int tx = baseX + (i - startIdx) * TAB_PITCH;
			int th = selected ? TAB_H_SEL : TAB_H_UNSEL;
			Identifier sprite = selected ? BookboundSprites.TAB_TOP_SELECTED : BookboundSprites.TAB_TOP;
			BookboundSprites.draw(graphics, sprite, tx, baseY, TAB_W, th);

			IDrawable icon = cat.getIcon();
			if (icon != null) {
				int ix = tx + (TAB_W - icon.getWidth()) / 2;
				int iy = baseY + 3 + (16 - icon.getHeight()) / 2;
				icon.draw(graphics, ix, iy);
			} else {
				List<ITypedIngredient<?>> stations = MethodTabs.lookupWorkstations(recipeManager, cat.getRecipeType());
				if (!stations.isEmpty()) {
					IngredientTooltipHelper.renderIngredient(graphics, stations.getFirst(), tx + 4, baseY + 3);
				}
			}

			if (new Rect(tx, baseY, TAB_W, TAB_H_UNSEL).contains(mouseX, mouseY)) {
				hovered = cat;
			}
		}

		if (hovered != null) {
			graphics.setTooltipForNextFrame(Minecraft.getInstance().font, hovered.getTitle(), mouseX, mouseY);
		}
	}

	public boolean onMouseClicked(
		MouseButtonEvent event,
		PanelLayout layout,
		PanelState state,
		List<IRecipeCategory<?>> categories,
		IntConsumer onSelectCategory
	) {
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT || categories.isEmpty()) return false;
		double mx = event.x(), my = event.y();

		int window = PanelState.TOP_TAB_WINDOW;
		boolean paged = categories.size() > window;
		int maxPage = Math.max(0, (categories.size() - 1) / window);
		int page = Math.max(0, Math.min(maxPage, state.methodTabPage()));

		if (paged) {
			if (page > 0 && leftArrowRect(layout).contains(mx, my)) {
				state.setMethodTabPage(page - 1, categories.size());
				BookboundSounds.playClick();
				return true;
			}
			if (page < maxPage && rightArrowRect(layout).contains(mx, my)) {
				state.setMethodTabPage(page + 1, categories.size());
				BookboundSounds.playClick();
				return true;
			}
		}

		int baseX = layout.body().x() + (paged ? 14 : 3);
		int baseY = layout.body().y() - 21;
		int startIdx = page * window;
		int endIdx = Math.min(categories.size(), startIdx + window);
		for (int i = startIdx; i < endIdx; i++) {
			int tx = baseX + (i - startIdx) * TAB_PITCH;
			if (new Rect(tx, baseY, TAB_W, TAB_H_UNSEL).contains(mx, my)) {
				BookboundSounds.playClick();
				onSelectCategory.accept(i);
				return true;
			}
		}
		return false;
	}

	private static Rect leftArrowRect(PanelLayout layout) {
		return new Rect(layout.body().x() + 1, layout.body().y() - 17, NAV_W, NAV_H);
	}

	private static Rect rightArrowRect(PanelLayout layout) {
		return new Rect(layout.body().right() - NAV_W - 1, layout.body().y() - 17, NAV_W, NAV_H);
	}
}
