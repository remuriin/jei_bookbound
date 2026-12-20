package io.github.remuriin.bookbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnchantmentScreen.class)
public abstract class EnchantmentScreenMixin extends AbstractContainerScreen<EnchantmentMenu> {
	protected EnchantmentScreenMixin(EnchantmentMenu menu, Inventory playerInventory, Component title) {
		super(menu, playerInventory, title);
	}

	@ModifyExpressionValue(
		method = "mouseClicked",
		at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/inventory/EnchantmentScreen;width:I", opcode = Opcodes.GETFIELD)
	)
	private int bookbound$useLeftPosInMouseClicked(int original) {
		return this.leftPos * 2 + this.imageWidth;
	}
}
