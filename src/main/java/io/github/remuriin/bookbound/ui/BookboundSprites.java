package io.github.remuriin.bookbound.ui;

import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.core.Rect;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class BookboundSprites {
	public static final Identifier PANEL_BACKGROUND = Bookbound.id("panel/background");
	public static final Identifier PANEL_INNER_BOX = Bookbound.id("panel/inner_box");

	public static final Identifier TAB_SIDE = Bookbound.id("tab/side");
	public static final Identifier TAB_SIDE_SELECTED = Bookbound.id("tab/side_selected");
	public static final Identifier TAB_TOP = Bookbound.id("tab/top");
	public static final Identifier TAB_TOP_SELECTED = Bookbound.id("tab/top_selected");
	public static final Identifier TAB_SCROLL_UP = Bookbound.id("tab/scroll_up");
	public static final Identifier TAB_SCROLL_UP_HIGHLIGHTED = Bookbound.id("tab/scroll_up_highlighted");
	public static final Identifier TAB_SCROLL_UP_DISABLED = Bookbound.id("tab/scroll_up_disabled");
	public static final Identifier TAB_SCROLL_DOWN = Bookbound.id("tab/scroll_down");
	public static final Identifier TAB_SCROLL_DOWN_HIGHLIGHTED = Bookbound.id("tab/scroll_down_highlighted");
	public static final Identifier TAB_SCROLL_DOWN_DISABLED = Bookbound.id("tab/scroll_down_disabled");

	public static final Identifier SLOT_CRAFTABLE = Bookbound.id("slot/craftable");
	public static final Identifier SLOT_UNCRAFTABLE = Bookbound.id("slot/uncraftable");

	public static final Identifier SEARCH_ICON = Bookbound.id("search/icon");
	public static final Identifier SEARCH_FIELD = Bookbound.id("search/field");

	public static final Identifier CRAFTABLES_OFF = Bookbound.id("toggle/craftables_off");
	public static final Identifier CRAFTABLES_ON = Bookbound.id("toggle/craftables_on");
	public static final Identifier INDICATOR_OFF = Bookbound.id("toggle/indicator_off");
	public static final Identifier INDICATOR_ON = Bookbound.id("toggle/indicator_on");

	public static final Identifier HEADER_BAR = Bookbound.id("header/bar");
	public static final Identifier HEADER_ARROW_LEFT = Bookbound.id("header/arrow_left");
	public static final Identifier HEADER_ARROW_LEFT_HIGHLIGHTED = Bookbound.id("header/arrow_left_highlighted");
	public static final Identifier HEADER_ARROW_RIGHT = Bookbound.id("header/arrow_right");
	public static final Identifier HEADER_ARROW_RIGHT_HIGHLIGHTED = Bookbound.id("header/arrow_right_highlighted");

	public static final Identifier PAGE_BACKWARD = Bookbound.id("pager/page_backward");
	public static final Identifier PAGE_BACKWARD_HIGHLIGHTED = Bookbound.id("pager/page_backward_highlighted");
	public static final Identifier PAGE_FORWARD = Bookbound.id("pager/page_forward");
	public static final Identifier PAGE_FORWARD_HIGHLIGHTED = Bookbound.id("pager/page_forward_highlighted");

	public static final Identifier RECIPE_CARD = Bookbound.id("recipe/card");
	public static final Identifier RECIPE_PLUS = Bookbound.id("recipe/plus");
	public static final Identifier RECIPE_PLUS_HIGHLIGHTED = Bookbound.id("recipe/plus_highlighted");
	public static final Identifier RECIPE_PLUS_DISABLED = Bookbound.id("recipe/plus_disabled");
	public static final Identifier RECIPE_BOOKMARK = Bookbound.id("recipe/bookmark");
	public static final Identifier RECIPE_BOOKMARK_HIGHLIGHTED = Bookbound.id("recipe/bookmark_highlighted");
	public static final Identifier RECIPE_BOOKMARK_ACTIVE = Bookbound.id("recipe/bookmark_active");

	public static final Identifier BOTTOM_WRENCH = Bookbound.id("bottom/wrench");
	public static final Identifier BOTTOM_WRENCH_CHEAT = Bookbound.id("bottom/wrench_cheat");
	public static final Identifier BOTTOM_BOOKMARK = Bookbound.id("bottom/bookmark");
	public static final Identifier BOTTOM_BOOKMARK_ACTIVE = Bookbound.id("bottom/bookmark_active");
	public static final Identifier BOTTOM_HISTORY_TAB = Bookbound.id("bottom/history_tab");
	public static final Identifier BOTTOM_HISTORY_TAB_ACTIVE = Bookbound.id("bottom/history_tab_active");

	public static final Identifier WORKSTATION_BOX = Bookbound.id("workstation/box");
	public static final Identifier WORKSTATION_ARROW_LEFT = Bookbound.id("workstation/arrow_left");
	public static final Identifier WORKSTATION_ARROW_LEFT_HIGHLIGHTED = Bookbound.id("workstation/arrow_left_highlighted");
	public static final Identifier WORKSTATION_ARROW_LEFT_DISABLED = Bookbound.id("workstation/arrow_left_disabled");
	public static final Identifier WORKSTATION_ARROW_RIGHT = Bookbound.id("workstation/arrow_right");
	public static final Identifier WORKSTATION_ARROW_RIGHT_HIGHLIGHTED = Bookbound.id("workstation/arrow_right_highlighted");
	public static final Identifier WORKSTATION_ARROW_RIGHT_DISABLED = Bookbound.id("workstation/arrow_right_disabled");

	public static final Identifier SORT_TAB_FRAME = Bookbound.id("sort/tab_frame");
	public static final Identifier SORT_CRAFTABLE_FIRST_ON = Bookbound.id("sort/craftable_first_on");
	public static final Identifier SORT_CRAFTABLE_FIRST_OFF = Bookbound.id("sort/craftable_first_off");
	public static final Identifier SORT_BOOKMARKS_FIRST_ON = Bookbound.id("sort/bookmarks_first_on");
	public static final Identifier SORT_BOOKMARKS_FIRST_OFF = Bookbound.id("sort/bookmarks_first_off");

	private BookboundSprites() {
	}

	public static void draw(GuiGraphicsExtractor graphics, Identifier sprite, Rect rect) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, rect.x(), rect.y(), rect.width(), rect.height());
	}

	public static void draw(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int width, int height) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height);
	}
}
