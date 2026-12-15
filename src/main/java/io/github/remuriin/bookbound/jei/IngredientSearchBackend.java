package io.github.remuriin.bookbound.jei;

import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.runtime.IIngredientFilter;

import java.util.List;

public interface IngredientSearchBackend extends IIngredientFilter {
	List<ITypedIngredient<?>> getMatchingIngredients();

	void rebuild();
}
