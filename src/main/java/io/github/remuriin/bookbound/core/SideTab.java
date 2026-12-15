package io.github.remuriin.bookbound.core;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public record SideTab(
	String id,
	Component title,
	ItemStack primaryIcon,
	ItemStack secondaryIcon,
	boolean vanillaPinned
) {
	public SideTab(String id, Component title, ItemStack primaryIcon, boolean vanillaPinned) {
		this(id, title, primaryIcon, ItemStack.EMPTY, vanillaPinned);
	}
}
