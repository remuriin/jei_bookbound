package io.github.remuriin.bookbound.ui;

import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.config.BookboundConfig;
import io.github.remuriin.bookbound.core.Rect;
import io.github.remuriin.bookbound.ui.widgets.PanelToggleButton;
import mezz.jei.api.runtime.IJeiRuntime;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;

import java.util.List;

public final class ScreenHooks {
	private ScreenHooks() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register(ScreenHooks::onAfterInit);
	}

	private static void onAfterInit(Minecraft client, Screen screen, int scaledWidth, int scaledHeight) {
		if (!(screen instanceof AbstractContainerScreen<?> containerScreen) || client.gui.screen() != screen) {
			return;
		}
		if (!isSupportedScreen(containerScreen)) {
			return;
		}

		BookboundPanel panel = Bookbound.get().panel();
		panel.attach(containerScreen, collectExclusionAreas(containerScreen, panel));

		installToggleButton(containerScreen);

		ScreenEvents.afterExtract(screen).register((scr, graphics, mouseX, mouseY, tickDelta) ->
			panel.extract(containerScreen, graphics, mouseX, mouseY, tickDelta)
		);
		ScreenEvents.afterTick(screen).register(scr -> panel.tick());
		ScreenMouseEvents.allowMouseClick(screen).register((scr, event) -> {
			if (panel.onMouseClicked(containerScreen, event)) return false;
			if (event.button() == 0 && handleClickableRecipeArea(containerScreen, event.x(), event.y())) return false;
			return true;
		});
		ScreenMouseEvents.allowMouseScroll(screen).register((scr, mouseX, mouseY, horizontalAmount, verticalAmount) ->
			!panel.onMouseScrolled(containerScreen, mouseX, mouseY, verticalAmount)
		);
		ScreenKeyboardEvents.allowKeyPress(screen).register((scr, event) ->
			!panel.onKeyPressed(containerScreen, event)
		);
		ScreenKeyboardEvents.allowCharType(screen).register((scr, event) ->
			!panel.onCharTyped(containerScreen, event)
		);
		ScreenEvents.remove(screen).register(panel::detach);
	}

	private static boolean handleClickableRecipeArea(AbstractContainerScreen<?> screen, double mx, double my) {
		return Bookbound.get().runtime().map(rt -> {
			double relX = (mx - ScreenShift.getShiftX(screen)) - screen.leftPos;
			double relY = my - screen.topPos;
			var area = rt.getScreenHelper().getGuiClickableArea(screen, relX, relY).findFirst();
			if (area.isPresent()) {
				area.get().onClick(rt.getJeiHelpers().getFocusFactory(), rt.getGuiRuntime().getRecipesGui());
				return true;
			}
			return false;
		}).orElse(false);
	}

	private static List<Rect> collectExclusionAreas(AbstractContainerScreen<?> screen, BookboundPanel panel) {
		int dx = ScreenShift.getShiftX(screen);
		return Bookbound.get().runtime()
			.map(IJeiRuntime::getScreenHelper)
			.map(helper -> helper.getGuiExclusionAreas(screen)
				.filter(r -> !isOwnArea(r, panel))
				.map(r -> new Rect(r.getX() + dx, r.getY(), r.getWidth(), r.getHeight()))
				.toList()
			)
			.orElse(List.of());
	}

	private static boolean isOwnArea(net.minecraft.client.renderer.Rect2i rect, BookboundPanel panel) {
		for (net.minecraft.client.renderer.Rect2i own : panel.getExtraGuiAreas()) {
			if (own.getX() == rect.getX()
				&& own.getY() == rect.getY()
				&& own.getWidth() == rect.getWidth()
				&& own.getHeight() == rect.getHeight()) {
				return true;
			}
		}
		return false;
	}

	public static boolean isSupportedScreen(AbstractContainerScreen<?> screen) {
		return screen != null && screen.width > 0 && screen.height > 0 && screen.imageWidth > 0 && screen.imageHeight > 0;
	}

	private static void installToggleButton(AbstractContainerScreen<?> screen) {
		List<AbstractWidget> widgets = Screens.getWidgets(screen);
		BookboundConfig config = Bookbound.get().config();
		int buttonX;
		int buttonY;

		if (screen instanceof AbstractRecipeBookScreen<?> recipeScreen && config.replaceVanillaRecipeButton) {
			if (recipeScreen.recipeBookComponent.isVisible()) {
				recipeScreen.recipeBookComponent.setVisible(false);
			}
			widgets.removeIf(w -> w instanceof ImageButton img
				&& img.sprites != null
				&& img.sprites.equals(RecipeBookComponent.RECIPE_BUTTON_SPRITES));
			ScreenPosition pos = recipeScreen.getRecipeBookButtonPosition();
			buttonX = pos.x();
			buttonY = pos.y();
		} else {
			int dx = ScreenShift.getShiftX(screen);
			int effectiveWidth = ScreenShift.effectiveWidth(screen);
			if (config.panelSide == BookboundConfig.PanelSide.RIGHT) {
				buttonX = Math.max(2 - dx, screen.leftPos - PanelToggleButton.WIDTH - 3);
				buttonY = screen.topPos + 4;
			} else {
				buttonX = Math.min(screen.width - dx - PanelToggleButton.WIDTH - 2, screen.leftPos + effectiveWidth + 3);
				buttonY = screen.topPos + 4 + toggleButtonTopOffset(screen);
			}
		}

		widgets.removeIf(w -> w instanceof PanelToggleButton);
		widgets.add(new PanelToggleButton(buttonX, buttonY, btn -> {
			Bookbound.get().togglePanel();
			screen.init(screen.width, screen.height);
		}));
	}

	private static int toggleButtonTopOffset(AbstractContainerScreen<?> screen) {
		return screen.getClass().getName().startsWith("net.p3pp3rf1y.sophisticatedbackpacks.") ? 27 : 0;
	}
}
