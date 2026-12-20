package io.github.remuriin.bookbound.mixin;

import io.github.remuriin.bookbound.ui.ScreenShift;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin {
	@ModifyVariable(
		method = "setTooltipForNextFrameInternal(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;ZZ)V",
		at = @At("HEAD"),
		argsOnly = true,
		ordinal = 0
	)
	private int bookbound$restoreShiftedTooltipX(int x) {
		return x + ScreenShift.activeRenderShiftX();
	}

	@ModifyVariable(
		method = { "entity", "skin", "book", "bannerPattern" },
		at = @At("HEAD"),
		argsOnly = true,
		ordinal = 0
	)
	private int bookbound$shiftPictureInPictureX0(int x0) {
		return x0 + ScreenShift.activeRenderShiftX();
	}

	@ModifyVariable(
		method = { "entity", "skin", "book", "bannerPattern" },
		at = @At("HEAD"),
		argsOnly = true,
		ordinal = 2
	)
	private int bookbound$shiftPictureInPictureX1(int x1) {
		return x1 + ScreenShift.activeRenderShiftX();
	}
}
