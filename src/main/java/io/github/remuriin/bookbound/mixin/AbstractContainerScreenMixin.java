package io.github.remuriin.bookbound.mixin;

import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.ui.ScreenHooks;
import io.github.remuriin.bookbound.ui.ScreenShift;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin extends Screen {
	protected AbstractContainerScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
	private void bookbound$protectPanelClicks(double mouseX, double mouseY, int leftPos, int topPos, CallbackInfoReturnable<Boolean> cir) {
		AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
		double realMouseX = mouseX + ScreenShift.getShiftX(self);
		if (ScreenHooks.isSupportedScreen(self) && Bookbound.get().panel().isBlockingMouse(self, realMouseX, mouseY)) {
			cir.setReturnValue(false);
		}
	}
}
