package io.github.remuriin.bookbound.ui;

import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.core.LayoutCalculator;
import io.github.remuriin.bookbound.core.Rect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Hosts the Bookbound panel centered on its own when another mod requests a recipe view with no container screen open.
 */
public final class StandalonePanelScreen extends Screen {
	private final Screen parent;

	public StandalonePanelScreen(Screen parent) {
		super(Component.translatable("jei_bookbound.title"));
		this.parent = parent;
	}

	public Screen parent() {
		return this.parent;
	}

	@Override
	protected void init() {
		super.init();
		// Anchor a synthetic zero-width inventory just right of center so the panel sits centered on screen
		int anchorX = (this.width + LayoutCalculator.BODY_WIDTH) / 2 + LayoutCalculator.PANEL_GAP;
		Rect virtualInv = new Rect(anchorX, (this.height - 166) / 2, 0, 166);
		Bookbound.get().panel().attachStandalone(this, virtualInv, List.of());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tickDelta) {
		graphics.fill(0, 0, this.width, this.height, 0x90101010);
		super.extractRenderState(graphics, mouseX, mouseY, tickDelta);
		Bookbound.get().panel().extractStandalone(this, graphics, mouseX, mouseY, tickDelta);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
		if (Bookbound.get().panel().onStandaloneMouseClicked(this, event)) return true;
		return super.mouseClicked(event, isDoubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (Bookbound.get().panel().onStandaloneMouseScrolled(this, mouseX, mouseY, scrollY)) return true;
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (Bookbound.get().panel().onStandaloneKeyPressed(this, event)) return true;
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (Bookbound.get().panel().onStandaloneCharTyped(this, event)) return true;
		return super.charTyped(event);
	}

	@Override
	public void tick() {
		super.tick();
		Bookbound.get().panel().tick();
	}

	@Override
	public void onClose() {
		Bookbound.get().panel().detach(this);
		Minecraft.getInstance().gui.setScreen(this.parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
