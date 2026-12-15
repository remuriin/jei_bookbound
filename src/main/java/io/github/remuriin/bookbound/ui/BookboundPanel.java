package io.github.remuriin.bookbound.ui;

import io.github.remuriin.bookbound.Bookbound;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class BookboundPanel {
	public static final int BODY_WIDTH = 147;
	public static final int DEFAULT_BODY_HEIGHT = 166;
	public static final int GAP = 2;

	private int bodyX;
	private int bodyY;
	private int bodyWidth = BODY_WIDTH;
	private int bodyHeight = DEFAULT_BODY_HEIGHT;

	public void attach(AbstractContainerScreen<?> screen) {
		this.bodyWidth = BODY_WIDTH;
		this.bodyHeight = Math.min(DEFAULT_BODY_HEIGHT, Math.max(120, screen.height - 16));
		this.bodyX = Math.max(4, screen.leftPos - this.bodyWidth - GAP);
		this.bodyY = screen.topPos + (screen.imageHeight - this.bodyHeight) / 2;
	}

	public boolean isVisible() {
		return Bookbound.get().isPanelOpen();
	}

	public boolean contains(double mouseX, double mouseY) {
		if (!this.isVisible()) {
			return false;
		}
		return mouseX >= this.bodyX
			&& mouseX < this.bodyX + this.bodyWidth
			&& mouseY >= this.bodyY
			&& mouseY < this.bodyY + this.bodyHeight;
	}

	public void extract(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tickDelta) {
		if (!this.isVisible()) {
			return;
		}
		graphics.fill(this.bodyX - 1, this.bodyY - 1, this.bodyX + this.bodyWidth + 1, this.bodyY + this.bodyHeight + 1, 0xFF000000);
		graphics.fill(this.bodyX, this.bodyY, this.bodyX + this.bodyWidth, this.bodyY + this.bodyHeight, 0xFFC6C6C6);
		graphics.fill(this.bodyX + 6, this.bodyY + 6, this.bodyX + this.bodyWidth - 6, this.bodyY + this.bodyHeight - 6, 0xFF373737);
		graphics.centeredText(
			Minecraft.getInstance().font,
			Component.translatable("jei_bookbound.title"),
			this.bodyX + this.bodyWidth / 2,
			this.bodyY + 12,
			0xFFFFFFFF
		);
	}

	public boolean onMouseClicked(MouseButtonEvent event) {
		return this.contains(event.x(), event.y());
	}
}
