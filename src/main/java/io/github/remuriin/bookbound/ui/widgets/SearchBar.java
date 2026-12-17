package io.github.remuriin.bookbound.ui.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.remuriin.bookbound.core.PanelLayout;
import io.github.remuriin.bookbound.core.PanelState;
import io.github.remuriin.bookbound.core.Rect;
import io.github.remuriin.bookbound.ui.BookboundSprites;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

public final class SearchBar {
	private EditBox editBox;
	private boolean swallowNextChar = false;
	private final Consumer<String> onQueryChanged;

	public SearchBar(Consumer<String> onQueryChanged) {
		this.onQueryChanged = onQueryChanged;
	}

	public void attach(PanelLayout layout, PanelState state) {
		Rect field = layout.searchField();
		EditBox previous = this.editBox;
		boolean wasFocused = previous != null && previous.isFocused();
		this.editBox = new EditBox(
			Minecraft.getInstance().font,
			field.x() + 4,
			field.y() + 5,
			field.width() - 8,
			10,
			Component.translatable("jei_bookbound.search.hint")
		);
		this.editBox.setBordered(false);
		this.editBox.setMaxLength(128);
		this.editBox.setTextColor(0xFFFFFFFF);
		this.editBox.setCanLoseFocus(true);
		this.editBox.setHint(Component.translatable("jei_bookbound.search.hint").withStyle(s -> s.withColor(0x8B8B8B)));
		this.editBox.setValue(state.searchQuery());
		this.editBox.setResponder(this.onQueryChanged);
		this.editBox.setFocused(wasFocused && state.hasSearchBar());
	}

	public boolean isFocused(PanelState state) {
		return state.hasSearchBar() && this.editBox != null && this.editBox.isFocused();
	}

	public boolean focusByHotkey(PanelState state) {
		if (!state.hasSearchBar() || this.editBox == null || this.editBox.isFocused()) {
			return false;
		}
		this.editBox.setFocused(true);
		this.swallowNextChar = true;
		return true;
	}

	public void unfocus() {
		this.swallowNextChar = false;
		if (this.editBox != null) {
			this.editBox.setFocused(false);
		}
	}

	public void syncText(String query) {
		if (this.editBox != null && !this.editBox.getValue().equals(query)) {
			this.editBox.setValue(query);
		}
	}

	public void extract(
		GuiGraphicsExtractor graphics,
		PanelLayout layout,
		PanelState state,
		int mouseX,
		int mouseY,
		float tickDelta
	) {
		if (!state.hasSearchBar() || this.editBox == null) {
			return;
		}
		BookboundSprites.draw(graphics, BookboundSprites.SEARCH_ICON, layout.searchIcon());
		BookboundSprites.draw(graphics, BookboundSprites.SEARCH_FIELD, layout.searchField());
		this.editBox.extractRenderState(graphics, mouseX, mouseY, tickDelta);
	}

	public boolean onMouseClicked(MouseButtonEvent event, PanelLayout layout, PanelState state) {
		this.swallowNextChar = false;
		if (!state.hasSearchBar() || this.editBox == null) {
			return false;
		}
		if (layout.searchField().contains(event.x(), event.y())) {
			if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
				this.editBox.setValue("");
				this.editBox.setFocused(true);
				return true;
			}
			this.editBox.setFocused(true);
			this.editBox.mouseClicked(event, false);
			return true;
		}
		this.editBox.setFocused(false);
		return false;
	}

	public boolean onKeyPressed(KeyEvent event, PanelState state) {
		this.swallowNextChar = false;
		if (!this.isFocused(state)) {
			return false;
		}
		if (event.key() == InputConstants.KEY_ESCAPE) {
			this.editBox.setFocused(false);
			return true;
		}
		if (this.editBox.keyPressed(event)) {
			return true;
		}
		// Prevent inventory hotkey (e.g. 'E') from closing screen while typing in search field
		return this.editBox.canConsumeInput();
	}

	public boolean onCharTyped(CharacterEvent event, PanelState state) {
		if (this.swallowNextChar) {
			this.swallowNextChar = false;
			return true;
		}
		if (!this.isFocused(state)) {
			return false;
		}
		return this.editBox.charTyped(event);
	}
}
