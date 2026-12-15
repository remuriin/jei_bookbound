package io.github.remuriin.bookbound.jei;

import io.github.remuriin.bookbound.Bookbound;
import io.github.remuriin.bookbound.jei.fallback.ApiSearch;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.registration.IRuntimeRegistration;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.common.Internal;
import mezz.jei.common.config.GiveMode;
import mezz.jei.common.config.IClientConfig;
import mezz.jei.common.config.IClientConfigs;
import mezz.jei.common.config.IClientToggleState;
import mezz.jei.common.config.IIngredientFilterConfig;
import mezz.jei.common.network.IConnectionToServer;
import mezz.jei.common.network.packets.PacketGiveItemStack;
import mezz.jei.gui.config.IngredientTypeSortingConfig;
import mezz.jei.gui.config.JeiGuiSortingConfigData;
import mezz.jei.gui.config.JeiGuiSortingConfigRegistration;
import mezz.jei.gui.config.ModNameSortingConfig;
import mezz.jei.gui.filter.FilterTextSource;
import mezz.jei.gui.ingredients.IListElementInfo;
import mezz.jei.gui.ingredients.IngredientFilter;
import mezz.jei.gui.ingredients.IngredientListElementFactory;
import mezz.jei.gui.ingredients.IngredientSorter;
import mezz.jei.gui.overlay.elements.IElement;
import mezz.jei.gui.util.CheatModeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Single adapter isolating all touches on non-API {@code mezz.jei.common.*} / {@code mezz.jei.gui.*} classes.
 * Every entrypoint falls back to pure JEI public API implementations on {@link LinkageError} or runtime mismatch.
 */
public final class JeiInternals {
	private static boolean degraded = false;
	private static boolean fallbackCheatMode = false;
	private static boolean fallbackEditMode = false;

	private JeiInternals() {
	}

	public static boolean isDegraded() {
		return degraded;
	}

	public static IngredientSearchBackend createSearchBackend(IRuntimeRegistration registration) {
		IJeiHelpers helpers = registration.getJeiHelpers();
		if (!degraded) {
			try {
				return createInternalIngredientFilter(registration, helpers);
			} catch (Throwable t) {
				degraded = true;
				Bookbound.LOGGER.warn("JEI internal IngredientFilter unavailable; falling back to pure API search", t);
			}
		}
		return new ApiSearch(helpers);
	}

	private static IngredientSearchBackend createInternalIngredientFilter(
		IRuntimeRegistration registration,
		IJeiHelpers helpers
	) {
		IClientConfigs clientConfigs = Internal.getClientConfigs();
		IClientConfig clientConfig = clientConfigs.getClientConfig();
		IIngredientFilterConfig filterConfig = clientConfigs.getIngredientFilterConfig();
		IClientToggleState toggleState = Internal.getClientToggleState();
		IIngredientManager ingredientManager = registration.getIngredientManager();

		JeiGuiSortingConfigData sortingData = JeiGuiSortingConfigRegistration.get();
		ModNameSortingConfig modNameSorting = new ModNameSortingConfig(sortingData.ingredientModNameSortingConfig());
		IngredientTypeSortingConfig typeSorting = new IngredientTypeSortingConfig(sortingData.ingredientTypeSortingConfig());

		FilterTextSource filterTextSource = new FilterTextSource();
		List<IListElementInfo<?>> baseList = IngredientListElementFactory.createBaseList(
			ingredientManager,
			filterConfig,
			helpers.getModIdHelper()
		);

		IngredientFilter filter = new IngredientFilter(
			filterTextSource,
			clientConfig,
			filterConfig,
			ingredientManager,
			list -> IngredientSorter.sortIngredients(clientConfig, modNameSorting, typeSorting, ingredientManager, list),
			baseList,
			helpers.getModIdHelper(),
			helpers.getIngredientVisibility(),
			typeSorting,
			helpers.getColorHelper(),
			registration.getSearchStorageBuilderFactory(),
			toggleState
		);
		ingredientManager.registerIngredientListener(filter);
		helpers.getIngredientVisibility().registerListener(filter);
		toggleState.addEditModeToggleListener(filter);

		return new IngredientSearchBackend() {
			@Override
			public List<ITypedIngredient<?>> getMatchingIngredients() {
				List<IElement<?>> elements = filter.getElements();
				List<ITypedIngredient<?>> out = new ArrayList<>(elements.size());
				for (IElement<?> element : elements) {
					if (element.isVisible()) {
						out.add(element.getTypedIngredient());
					}
				}
				return out;
			}

			@Override
			public void rebuild() {
				filter.invalidateCache();
			}

			@Override
			public void setFilterText(String text) {
				filterTextSource.setFilterText(text == null ? "" : text);
			}

			@Override
			public String getFilterText() {
				return filterTextSource.getFilterText();
			}

			@Override
			public <T> List<T> getFilteredIngredients(IIngredientType<T> ingredientType) {
				return filter.getFilteredIngredients(ingredientType);
			}
		};
	}

	public static boolean isCheatModeEnabled() {
		if (!degraded) {
			try {
				return Internal.getClientToggleState().isCheatItemsEnabled();
			} catch (Throwable t) {
				degraded = true;
			}
		}
		return fallbackCheatMode;
	}

	public static void toggleCheatMode() {
		if (!degraded) {
			try {
				IClientToggleState toggleState = Internal.getClientToggleState();
				CheatModeUtil.toggleCheatMode(toggleState);
				return;
			} catch (Throwable t) {
				degraded = true;
			}
		}
		fallbackCheatMode = !fallbackCheatMode;
	}

	public static void setCheatModeEnabled(boolean enabled) {
		if (!degraded) {
			try {
				IClientToggleState toggleState = Internal.getClientToggleState();
				CheatModeUtil.setCheatModeEnabled(toggleState, enabled);
				return;
			} catch (Throwable t) {
				degraded = true;
			}
		}
		fallbackCheatMode = enabled;
	}

	public static boolean isEditModeEnabled() {
		if (!degraded) {
			try {
				return Internal.getClientToggleState().isEditModeEnabled();
			} catch (Throwable t) {
				degraded = true;
			}
		}
		return fallbackEditMode;
	}

	public static void toggleEditMode() {
		if (!degraded) {
			try {
				Internal.getClientToggleState().toggleEditModeEnabled();
				return;
			} catch (Throwable t) {
				degraded = true;
			}
		}
		fallbackEditMode = !fallbackEditMode;
	}

	public static void giveItemStack(ItemStack stack, int count) {
		if (stack == null || stack.isEmpty() || count <= 0) {
			return;
		}
		ItemStack copy = stack.copyWithCount(Math.min(count, stack.getMaxStackSize()));
		if (!degraded) {
			try {
				IConnectionToServer conn = Internal.getServerConnection();
				if (conn.isJeiOnServer() && conn.canSendPacket(PacketGiveItemStack.TYPE)) {
					GiveMode mode = Internal.getClientConfigs().getClientConfig().giveMode().get();
					conn.sendPacketToServer(new PacketGiveItemStack(copy, mode));
					return;
				}
			} catch (Throwable t) {
				degraded = true;
			}
		}

		// Fallback to vanilla /give command if player has permission
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && mc.getConnection() != null) {
			Identifier itemId = BuiltInRegistries.ITEM.getKey(copy.getItem());
			mc.getConnection().sendCommand("give @s " + itemId + " " + copy.getCount());
		}
	}
}
