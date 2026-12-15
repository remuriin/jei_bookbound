package io.github.remuriin.bookbound.ui;

import io.github.remuriin.bookbound.Bookbound;
import mezz.jei.api.helpers.IModIdHelper;
import mezz.jei.api.ingredients.IIngredientRenderer;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.ingredients.rendering.IIngredientDecorator;
import mezz.jei.api.ingredients.rendering.IIngredientRenderContext;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class IngredientTooltipHelper {
	private IngredientTooltipHelper() {
	}

	public static <T> void renderIngredient(GuiGraphicsExtractor graphics, ITypedIngredient<T> typed, int x, int y) {
		Optional<ItemStack> maybeStack = typed.getItemStack();
		if (maybeStack.isPresent()) {
			ItemStack stack = maybeStack.get();
			graphics.fakeItem(stack, x, y);
			Bookbound.get().runtime().ifPresent(rt ->
				drawDecorators(graphics, rt.getIngredientManager(), typed, x, y)
			);
			return;
		}
		Bookbound.get().runtime().ifPresent(rt -> {
			IIngredientManager manager = rt.getIngredientManager();
			IIngredientRenderer<T> renderer = manager.getIngredientRenderer(typed.getType());
			renderer.render(graphics, typed.getIngredient(), x, y, IIngredientRenderContext.INGREDIENT);
			drawDecorators(graphics, manager, typed, x, y);
		});
	}

	private static <T> void drawDecorators(
		GuiGraphicsExtractor graphics,
		IIngredientManager manager,
		ITypedIngredient<T> typed,
		int x,
		int y
	) {
		IIngredientType<T> type = typed.getType();
		T value = typed.getIngredient();
		for (IIngredientDecorator<T> decorator : manager.getIngredientDecorators(type)) {
			decorator.render(graphics, value, x, y, IIngredientRenderContext.INGREDIENT);
		}
	}

	public static <T> void showIngredientTooltip(GuiGraphicsExtractor graphics, ITypedIngredient<T> typed, int mouseX, int mouseY) {
		Optional<IJeiRuntime> maybeRuntime = Bookbound.get().runtime();
		Minecraft mc = Minecraft.getInstance();
		Font font = mc.font;

		if (maybeRuntime.isEmpty()) {
			typed.getItemStack().ifPresent(stack -> graphics.setTooltipForNextFrame(font, stack, mouseX, mouseY));
			return;
		}

		IJeiRuntime runtime = maybeRuntime.get();
		IIngredientManager manager = runtime.getIngredientManager();
		IModIdHelper modIdHelper = runtime.getJeiHelpers().getModIdHelper();
		IIngredientRenderer<T> renderer = manager.getIngredientRenderer(typed.getType());

		TooltipFlag flag = mc.options.advancedItemTooltips ? TooltipFlag.Default.ADVANCED : TooltipFlag.Default.NORMAL;
		Item.TooltipContext ctx = mc.level != null
			? Item.TooltipContext.of(mc.level)
			: Item.TooltipContext.EMPTY;

		List<Component> lines = new ArrayList<>(renderer.getTooltip(typed.getIngredient(), ctx, mc.player, flag));
		if (modIdHelper.isDisplayingModNameEnabled()) {
			modIdHelper.getModNameForTooltip(typed).ifPresent(modComponent -> {
				String modPlain = modComponent.getString();
				boolean alreadyPresent = lines.stream().anyMatch(c -> c.getString().equals(modPlain));
				if (!alreadyPresent) {
					lines.add(modComponent);
				}
			});
		}

		if (!lines.isEmpty()) {
			Optional<net.minecraft.world.inventory.tooltip.TooltipComponent> imageComponent =
				typed.getItemStack().flatMap(ItemStack::getTooltipImage);
			graphics.setTooltipForNextFrame(font, lines, imageComponent, mouseX, mouseY);
		}
	}
}
