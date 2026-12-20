package io.github.remuriin.bookbound.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.remuriin.bookbound.ui.ScreenShift;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = MouseHandler.class, priority = 500)
public abstract class MouseHandlerMixin {
	@WrapOperation(
		method = "onButton",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/Screen;mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z"
		)
	)
	private boolean bookbound$shiftMouseClicked(
		Screen instance,
		MouseButtonEvent event,
		boolean doubleClick,
		Operation<Boolean> original
	) {
		int dx = ScreenShift.getShiftX(instance);
		if (dx != 0) {
			event = new MouseButtonEvent(event.x() - dx, event.y(), event.buttonInfo());
		}
		return original.call(instance, event, doubleClick);
	}

	@WrapOperation(
		method = "onButton",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/Screen;mouseReleased(Lnet/minecraft/client/input/MouseButtonEvent;)Z"
		)
	)
	private boolean bookbound$shiftMouseReleased(
		Screen instance,
		MouseButtonEvent event,
		Operation<Boolean> original
	) {
		int dx = ScreenShift.getShiftX(instance);
		if (dx != 0) {
			event = new MouseButtonEvent(event.x() - dx, event.y(), event.buttonInfo());
		}
		return original.call(instance, event);
	}

	@WrapOperation(
		method = "handleAccumulatedMovement",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/Screen;mouseDragged(Lnet/minecraft/client/input/MouseButtonEvent;DD)Z"
		)
	)
	private boolean bookbound$shiftMouseDragged(
		Screen instance,
		MouseButtonEvent event,
		double dragX,
		double dragY,
		Operation<Boolean> original
	) {
		int dx = ScreenShift.getShiftX(instance);
		if (dx != 0) {
			event = new MouseButtonEvent(event.x() - dx, event.y(), event.buttonInfo());
		}
		return original.call(instance, event, dragX, dragY);
	}

	@WrapOperation(
		method = "onScroll",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/Screen;mouseScrolled(DDDD)Z"
		)
	)
	private boolean bookbound$shiftMouseScrolled(
		Screen instance,
		double mouseX,
		double mouseY,
		double scrollX,
		double scrollY,
		Operation<Boolean> original
	) {
		int dx = ScreenShift.getShiftX(instance);
		return original.call(instance, mouseX - dx, mouseY, scrollX, scrollY);
	}
}
