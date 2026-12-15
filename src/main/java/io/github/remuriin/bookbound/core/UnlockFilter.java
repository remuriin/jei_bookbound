package io.github.remuriin.bookbound.core;

import io.github.remuriin.bookbound.config.BookboundConfig;
import mezz.jei.api.ingredients.ITypedIngredient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

import java.util.HashSet;
import java.util.Set;

public final class UnlockFilter {
	private UnlockFilter() {}

	public static Set<Item> collectUnlockedItems() {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.level == null) return Set.of();

		LocalPlayer player = mc.player;
		Set<Item> unlocked = new HashSet<>();

		Inventory inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (!stack.isEmpty()) unlocked.add(stack.getItem());
		}

		ContextMap ctx = SlotDisplayContext.fromLevel(mc.level);
		for (RecipeCollection collection : player.getRecipeBook().getCollections()) {
			for (RecipeDisplayEntry entry : collection.getRecipes()) {
				for (ItemStack result : entry.resultItems(ctx)) {
					if (!result.isEmpty()) unlocked.add(result.getItem());
				}
			}
		}
		return unlocked;
	}

	public static boolean isAllowed(ITypedIngredient<?> ingredient, BookboundConfig config, Set<Item> unlockedItems) {
		if (config.unlockMode == BookboundConfig.UnlockMode.SHOW_ALL) return true;
		return ingredient.getItemStack()
			.map(stack -> isItemUnlocked(stack.getItem(), unlockedItems))
			.orElse(false);
	}

	public static boolean isItemUnlocked(Item item, Set<Item> unlockedItems) {
		return item != null && unlockedItems.contains(item);
	}
}
