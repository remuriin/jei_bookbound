package io.github.remuriin.bookbound.mixin;

import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.core.LayoutCalculator;
import io.github.remuriin.bookbound.ui.ScreenHooks;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin extends Screen {
	@Shadow
	@Final
	protected int imageWidth;

	@Shadow
	protected int leftPos;

	protected AbstractContainerScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void bookbound$shiftLeftPos(CallbackInfo ci) {
		AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
		if (ScreenHooks.isSupportedScreen(self)) {
			this.leftPos = LayoutCalculator.computeShiftedLeftPos(
				this.width,
				this.imageWidth,
				Bookbound.get().isPanelOpen(),
				Bookbound.get().config()
			);
		}
	}

	@Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
	private void bookbound$protectPanelClicks(double mouseX, double mouseY, int leftPos, int topPos, CallbackInfoReturnable<Boolean> cir) {
		AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
		if (ScreenHooks.isSupportedScreen(self) && Bookbound.get().panel().isBlockingMouse(self, mouseX, mouseY)) {
			cir.setReturnValue(false);
		}
	}
}
