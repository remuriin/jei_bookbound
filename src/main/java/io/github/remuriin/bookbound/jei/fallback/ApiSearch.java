package io.github.remuriin.bookbound.jei.fallback;

import io.github.remuriin.bookbound.jei.IngredientSearchBackend;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.helpers.IModIdHelper;
import mezz.jei.api.ingredients.IIngredientHelper;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IIngredientVisibility;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class ApiSearch implements IngredientSearchBackend {
	private record IndexedEntry(
		ITypedIngredient<?> typed,
		String nameLower,
		String modIdLower,
		String modNameLower,
		List<String> tagsLower
	) {
	}

	private final IIngredientManager ingredientManager;
	private final IModIdHelper modIdHelper;
	private final IIngredientVisibility visibility;

	private final List<IndexedEntry> allEntries = new ArrayList<>();
	private List<ITypedIngredient<?>> cachedMatches = List.of();
	private String filterText = "";

	public ApiSearch(IJeiHelpers jeiHelpers) {
		this.ingredientManager = jeiHelpers.getIngredientManager();
		this.modIdHelper = jeiHelpers.getModIdHelper();
		this.visibility = jeiHelpers.getIngredientVisibility();
		this.rebuild();
	}

	@Override
	public void rebuild() {
		this.allEntries.clear();
		for (IIngredientType<?> type : this.ingredientManager.getRegisteredIngredientTypes()) {
			indexType(type);
		}
		recomputeMatches();
	}

	private <V> void indexType(IIngredientType<V> type) {
		IIngredientHelper<V> helper = this.ingredientManager.getIngredientHelper(type);
		Collection<ITypedIngredient<V>> ingredients = this.ingredientManager.getAllTypedIngredients(type);
		for (ITypedIngredient<V> typed : ingredients) {
			V value = typed.getIngredient();
			String display = helper.getDisplayName(value).toLowerCase(Locale.ROOT);
			String modId = helper.getDisplayModId(value).toLowerCase(Locale.ROOT);
			String modName = this.modIdHelper.getModNameForModId(modId).toLowerCase(Locale.ROOT);
			List<String> tags = helper.getTagStream(value)
				.map(Identifier::toString)
				.map(s -> s.toLowerCase(Locale.ROOT))
				.toList();
			this.allEntries.add(new IndexedEntry(typed, display, modId, modName, tags));
		}
	}

	@Override
	public void setFilterText(String filterText) {
		String next = filterText == null ? "" : filterText;
		if (!next.equals(this.filterText)) {
			this.filterText = next;
			recomputeMatches();
		}
	}

	@Override
	public String getFilterText() {
		return this.filterText;
	}

	@Override
	public List<ITypedIngredient<?>> getMatchingIngredients() {
		return this.cachedMatches;
	}

	@Override
	public <T> List<T> getFilteredIngredients(IIngredientType<T> ingredientType) {
		List<T> out = new ArrayList<>();
		for (ITypedIngredient<?> typed : this.cachedMatches) {
			typed.getIngredient(ingredientType).ifPresent(out::add);
		}
		return out;
	}

	private void recomputeMatches() {
		String trimmed = this.filterText.trim().toLowerCase(Locale.ROOT);
		String[] orGroups = trimmed.isEmpty() ? new String[0] : trimmed.split("\\|");
		List<ITypedIngredient<?>> matches = new ArrayList<>(this.allEntries.size());
		for (IndexedEntry entry : this.allEntries) {
			if (!this.visibility.isIngredientVisible(entry.typed())) {
				continue;
			}
			if (orGroups.length == 0 || matchesAnyClause(entry, orGroups)) {
				matches.add(entry.typed());
			}
		}
		this.cachedMatches = Collections.unmodifiableList(matches);
	}

	private static boolean matchesAnyClause(IndexedEntry entry, String[] orGroups) {
		for (String group : orGroups) {
			String g = group.trim();
			if (g.isEmpty()) {
				continue;
			}
			String[] tokens = g.split("\\s+");
			boolean allMatch = true;
			for (String token : tokens) {
				if (!matchesToken(entry, token)) {
					allMatch = false;
					break;
				}
			}
			if (allMatch) {
				return true;
			}
		}
		return false;
	}

	private static boolean matchesToken(IndexedEntry entry, String token) {
		if (token.isEmpty()) {
			return true;
		}
		if (token.startsWith("@")) {
			String sub = token.substring(1);
			return sub.isEmpty() || entry.modIdLower().contains(sub) || entry.modNameLower().contains(sub);
		}
		if (token.startsWith("#")) {
			String sub = token.substring(1);
			if (sub.isEmpty()) {
				return !entry.tagsLower().isEmpty();
			}
			for (String tag : entry.tagsLower()) {
				if (tag.contains(sub)) {
					return true;
				}
			}
			return false;
		}
		return entry.nameLower().contains(token);
	}
}
