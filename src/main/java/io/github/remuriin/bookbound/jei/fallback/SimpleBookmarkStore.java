package io.github.remuriin.bookbound.jei.fallback;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.jei.BookmarkBackend;
import mezz.jei.api.ingredients.IIngredientHelper;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.runtime.IIngredientManager;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class SimpleBookmarkStore implements BookmarkBackend {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Type STRING_LIST = new TypeToken<List<String>>() {}.getType();

	private final IIngredientManager ingredientManager;
	private final Set<String> ingredientKeys = new LinkedHashSet<>();
	private final Set<String> recipeKeys = new HashSet<>();

	public SimpleBookmarkStore(IIngredientManager ingredientManager) {
		this.ingredientManager = ingredientManager;
		load();
	}

	@Override
	public boolean isIngredientOrRecipeOutputBookmarked(ITypedIngredient<?> ingredient) {
		return contains(ingredient);
	}

	@Override
	public boolean contains(ITypedIngredient<?> ingredient) {
		return this.ingredientKeys.contains(keyOf(ingredient));
	}

	@Override
	public boolean add(ITypedIngredient<?> ingredient) {
		boolean added = this.ingredientKeys.add(keyOf(ingredient));
		if (added) save();
		return added;
	}

	@Override
	public boolean remove(ITypedIngredient<?> ingredient) {
		boolean removed = this.ingredientKeys.remove(keyOf(ingredient));
		if (removed) save();
		return removed;
	}

	@Override
	public <R> boolean contains(IRecipeType<R> recipeType, R recipe) {
		return this.recipeKeys.contains(recipeKey(recipeType, recipe));
	}

	@Override
	public <R> boolean add(IRecipeType<R> recipeType, R recipe) {
		return this.recipeKeys.add(recipeKey(recipeType, recipe));
	}

	@Override
	public <R> boolean remove(IRecipeType<R> recipeType, R recipe) {
		return this.recipeKeys.remove(recipeKey(recipeType, recipe));
	}

	private <V> String keyOf(ITypedIngredient<V> typed) {
		IIngredientHelper<V> helper = this.ingredientManager.getIngredientHelper(typed.getType());
		return typed.getType().getUid() + ":" + helper.getUid(typed, UidContext.Ingredient);
	}

	private static <R> String recipeKey(IRecipeType<R> type, R recipe) {
		return type.getUid() + ":" + System.identityHashCode(recipe);
	}

	private void load() {
		Path path = file();
		if (!Files.isRegularFile(path)) return;
		try (Reader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			List<String> keys = GSON.fromJson(r, STRING_LIST);
			if (keys != null) this.ingredientKeys.addAll(keys);
		} catch (Exception e) {
			Bookbound.LOGGER.debug("Failed to load fallback bookmarks", e);
		}
	}

	private void save() {
		Path path = file();
		try {
			Files.createDirectories(path.getParent());
			try (Writer w = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(this.ingredientKeys, w);
			}
		} catch (Exception e) {
			Bookbound.LOGGER.debug("Failed to save fallback bookmarks", e);
		}
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("jei_bookbound").resolve("bookmarks.json");
	}
}
