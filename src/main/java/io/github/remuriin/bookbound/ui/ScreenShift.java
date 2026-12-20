package io.github.remuriin.bookbound.ui;

import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.config.BookboundConfig;
import io.github.remuriin.bookbound.core.LayoutCalculator;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;

/**
 * Computes and tracks the horizontal render/input translation applied to non-recipe-book
 * {@link AbstractContainerScreen} instances (both vanilla and modded) so their backgrounds,
 * slots, scissored panels, widgets, tooltips, and mouse hitboxes move as one unit.
 */
public final class ScreenShift {
	private static int activeRenderShiftX = 0;

	private ScreenShift() {
	}

	public static int getShiftX(Screen screen) {
		if (!(screen instanceof AbstractContainerScreen<?> containerScreen)) {
			return 0;
		}
		if (containerScreen instanceof AbstractRecipeBookScreen<?>) {
			return 0;
		}
		if (!ScreenHooks.isSupportedScreen(containerScreen)) {
			return 0;
		}
		Bookbound bookbound = Bookbound.get();
		return computeShiftX(
			containerScreen.width,
			containerScreen.leftPos,
			containerScreen.imageWidth,
			bookbound.isPanelOpen(),
			bookbound.config()
		);
	}

	public static int effectiveWidth(AbstractContainerScreen<?> screen) {
		return computeEffectiveWidth(screen.width, screen.leftPos, screen.imageWidth);
	}

	public static int computeEffectiveWidth(int screenW, int leftPos, int imageWidth) {
		int centeredSpan = screenW - 2 * leftPos;
		if (leftPos > 0 && centeredSpan > imageWidth && centeredSpan <= screenW) {
			return centeredSpan;
		}
		return imageWidth;
	}

	public static int computeShiftX(
		int screenW,
		int leftPos,
		int imageWidth,
		boolean panelOpen,
		BookboundConfig config
	) {
		if (!panelOpen || !config.shiftInventory || config.panelSide == BookboundConfig.PanelSide.RIGHT) {
			return 0;
		}
		int effWidth = computeEffectiveWidth(screenW, leftPos, imageWidth);
		int targetLeft = LayoutCalculator.computeShiftedLeftPos(screenW, effWidth, true, config);
		return Math.max(0, targetLeft - leftPos);
	}

	public static void beginRenderShift(int dx) {
		activeRenderShiftX = dx;
	}

	public static void endRenderShift() {
		activeRenderShiftX = 0;
	}

	public static int activeRenderShiftX() {
		return activeRenderShiftX;
	}
}
