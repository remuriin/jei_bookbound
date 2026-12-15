package io.github.remuriin.bookbound.ui.widgets;

import io.github.remuriin.bookbound.Bookbound;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;

public final class PanelToggleButton extends ImageButton {
	public static final int WIDTH = 20;
	public static final int HEIGHT = 18;

	public static final WidgetSprites SPRITES = new WidgetSprites(
		Bookbound.id("toggle_button"),
		Bookbound.id("toggle_button_highlighted")
	);

	public PanelToggleButton(int x, int y, Button.OnPress onPress) {
		super(x, y, WIDTH, HEIGHT, SPRITES, onPress, Component.translatable("jei_bookbound.toggle"));
		this.setTooltip(Tooltip.create(Component.translatable("jei_bookbound.toggle")));
	}
}
