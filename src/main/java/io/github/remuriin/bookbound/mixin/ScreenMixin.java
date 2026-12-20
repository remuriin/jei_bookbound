package io.github.remuriin.bookbound.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.remuriin.bookbound.ui.ScreenShift;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {
	@WrapOperation(
		method = "extractRenderStateWithTooltipAndSubtitles",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/Screen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"
		)
	)
	private void bookbound$shiftExtractBackground(
		Screen instance,
		GuiGraphicsExtractor graphics,
		int mouseX,
		int mouseY,
		float tickDelta,
		Operation<Void> original
	) {
		int dx = ScreenShift.getShiftX(instance);
		if (dx == 0) {
			original.call(instance, graphics, mouseX, mouseY, tickDelta);
			return;
		}
		graphics.pose().pushMatrix();
		graphics.pose().translate(dx, 0);
		ScreenShift.beginRenderShift(dx);
		try {
			original.call(instance, graphics, mouseX - dx, mouseY, tickDelta);
		} finally {
			ScreenShift.endRenderShift();
			graphics.pose().popMatrix();
		}
	}

	@WrapOperation(
		method = "extractRenderStateWithTooltipAndSubtitles",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"
		)
	)
	private void bookbound$shiftExtractRenderState(
		Screen instance,
		GuiGraphicsExtractor graphics,
		int mouseX,
		int mouseY,
		float tickDelta,
		Operation<Void> original
	) {
		int dx = ScreenShift.getShiftX(instance);
		if (dx == 0) {
			original.call(instance, graphics, mouseX, mouseY, tickDelta);
			return;
		}
		graphics.pose().pushMatrix();
		graphics.pose().translate(dx, 0);
		ScreenShift.beginRenderShift(dx);
		try {
			original.call(instance, graphics, mouseX - dx, mouseY, tickDelta);
		} finally {
			ScreenShift.endRenderShift();
			graphics.pose().popMatrix();
		}
	}

	@Inject(method = { "extractTransparentBackground", "extractBlurredBackground" }, at = @At("HEAD"))
	private void bookbound$unshiftFullScreenBackdropHead(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		int dx = ScreenShift.activeRenderShiftX();
		if (dx != 0) {
			graphics.pose().pushMatrix();
			graphics.pose().translate(-dx, 0);
		}
	}

	@Inject(method = { "extractTransparentBackground", "extractBlurredBackground" }, at = @At("RETURN"))
	private void bookbound$unshiftFullScreenBackdropReturn(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (ScreenShift.activeRenderShiftX() != 0) {
			graphics.pose().popMatrix();
		}
	}
}
