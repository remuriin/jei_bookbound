package io.github.remuriin.bookbound.ui;

import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.ui.widgets.PanelToggleButton;
import mezz.jei.api.runtime.IJeiRuntime;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;

import java.util.List;

public final class ScreenHooks {
	private ScreenHooks() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register(ScreenHooks::onAfterInit);
	}

	private static void onAfterInit(Minecraft client, Screen screen, int scaledWidth, int scaledHeight) {
		if (!(screen instanceof AbstractContainerScreen<?> containerScreen)) {
			return;
		}
		if (!isSupportedScreen(containerScreen)) {
			return;
		}

		BookboundPanel panel = Bookbound.get().panel();
		panel.attach(containerScreen);

		installToggleButton(containerScreen);

		ScreenEvents.afterExtract(screen).register((scr, graphics, mouseX, mouseY, tickDelta) ->
			panel.extract(graphics, mouseX, mouseY, tickDelta)
		);
		ScreenMouseEvents.allowMouseClick(screen).register((scr, event) ->
			!panel.onMouseClicked(event)
		);
	}

	public static boolean isSupportedScreen(AbstractContainerScreen<?> screen) {
		if (screen instanceof CreativeModeInventoryScreen) {
			return true;
		}
		return Bookbound.get().runtime()
			.map(IJeiRuntime::getScreenHelper)
			.flatMap(helper -> helper.getGuiProperties(screen))
			.isPresent()
			|| Bookbound.get().runtime().isEmpty();
	}

	private static void installToggleButton(AbstractContainerScreen<?> screen) {
		List<AbstractWidget> widgets = Screens.getWidgets(screen);
		int buttonX;
		int buttonY;

		if (screen instanceof AbstractRecipeBookScreen<?> recipeScreen) {
			if (recipeScreen.recipeBookComponent.isVisible()) {
				recipeScreen.recipeBookComponent.setVisible(false);
			}
			widgets.removeIf(w -> w instanceof ImageButton img && img.sprites == RecipeBookComponent.RECIPE_BUTTON_SPRITES);
			ScreenPosition pos = recipeScreen.getRecipeBookButtonPosition();
			buttonX = pos.x();
			buttonY = pos.y();
		} else {
			buttonX = Math.max(2, screen.leftPos - PanelToggleButton.WIDTH - 3);
			buttonY = screen.topPos + 4;
		}

		widgets.removeIf(w -> w instanceof PanelToggleButton);
		widgets.add(new PanelToggleButton(buttonX, buttonY, btn -> {
			Bookbound.get().togglePanel();
			screen.init(screen.width, screen.height);
		}));
	}
}
