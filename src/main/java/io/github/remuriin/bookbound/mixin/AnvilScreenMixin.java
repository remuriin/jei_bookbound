package io.github.remuriin.bookbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AnvilScreen.class)
public abstract class AnvilScreenMixin extends AbstractContainerScreen<AnvilMenu> {
	protected AnvilScreenMixin(AnvilMenu menu, Inventory playerInventory, Component title) {
		super(menu, playerInventory, title);
	}

	@ModifyExpressionValue(
		method = "subInit",
		at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/inventory/AnvilScreen;width:I", opcode = Opcodes.GETFIELD)
	)
	private int bookbound$useLeftPosInSubInit(int original) {
		return this.leftPos * 2 + this.imageWidth;
	}
}
