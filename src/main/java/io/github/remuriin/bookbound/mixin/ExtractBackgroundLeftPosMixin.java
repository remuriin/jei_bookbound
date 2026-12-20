package io.github.remuriin.bookbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractMountInventoryScreen;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.client.gui.screens.inventory.BrewingStandScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CrafterScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.gui.screens.inventory.GrindstoneScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({
	AbstractMountInventoryScreen.class,
	BeaconScreen.class,
	BrewingStandScreen.class,
	ContainerScreen.class,
	CrafterScreen.class,
	DispenserScreen.class,
	EnchantmentScreen.class,
	GrindstoneScreen.class,
	HopperScreen.class,
	MerchantScreen.class,
	ShulkerBoxScreen.class
})
public abstract class ExtractBackgroundLeftPosMixin<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
	protected ExtractBackgroundLeftPosMixin(T menu, Inventory playerInventory, Component title) {
		super(menu, playerInventory, title);
	}

	@ModifyExpressionValue(
		method = "extractBackground",
		at = @At(value = "FIELD", target = "width:I", opcode = Opcodes.GETFIELD)
	)
	private int bookbound$useLeftPosInExtractBackground(int original) {
		return this.leftPos * 2 + this.imageWidth;
	}
}
