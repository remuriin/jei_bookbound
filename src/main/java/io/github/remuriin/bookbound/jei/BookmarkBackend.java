package io.github.remuriin.bookbound.jei;

import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.runtime.IBookmarkManager;

public interface BookmarkBackend extends IBookmarkManager {
	boolean isIngredientOrRecipeOutputBookmarked(ITypedIngredient<?> ingredient);
}
