package io.github.remuriin.bookbound.mixin;

import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.core.LayoutCalculator;
import io.github.remuriin.bookbound.ui.ScreenHooks;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.RecipeBookMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractRecipeBookScreen.class)
public abstract class AbstractRecipeBookScreenMixin<T extends RecipeBookMenu> extends AbstractContainerScreen<T> {
	@Shadow
	@Final
	private RecipeBookComponent<?> recipeBookComponent;

	protected AbstractRecipeBookScreenMixin(T menu, Inventory playerInventory, Component title) {
		super(menu, playerInventory, title);
	}

	@Inject(
		method = "init",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractRecipeBookScreen;initButton()V"
		)
	)
	private void bookbound$applyShiftBeforeRecipeButton(CallbackInfo ci) {
		if (Bookbound.get().config().replaceVanillaRecipeButton && this.recipeBookComponent.isVisible()) {
			this.recipeBookComponent.setVisible(false);
		}
		if (ScreenHooks.isSupportedScreen(this) && !this.recipeBookComponent.isVisible()) {
			this.leftPos = LayoutCalculator.computeShiftedLeftPos(
				this.width,
				this.imageWidth,
				Bookbound.get().isPanelOpen(),
				Bookbound.get().config()
			);
		}
	}
}
