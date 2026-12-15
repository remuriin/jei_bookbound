package io.github.remuriin.bookbound.jei;

import io.github.remuriin.bookbound.Bookbound;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGlobalGuiHandler;
import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRuntimeRegistration;
import mezz.jei.api.runtime.IJeiFeatures;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.Identifier;

import java.util.Collection;

@JeiPlugin
public final class BookboundJeiPlugin implements IModPlugin {
	private static final Identifier PLUGIN_UID = Bookbound.id("main");

	private record ContainerGuiProperties(
		Class<? extends Screen> screenClass,
		int guiLeft,
		int guiTop,
		int guiXSize,
		int guiYSize,
		int screenWidth,
		int screenHeight
	) implements IGuiProperties {}

	@Override
	public Identifier getPluginUid() {
		return PLUGIN_UID;
	}

	@Override
	public void configureJei(IJeiFeatures features) {
		features.disableJeiGui();
	}

	@Override
	public void registerGuiHandlers(IGuiHandlerRegistration registration) {
		// Re-register AbstractContainerScreen handler skipped when JEI GUI is disabled
		registration.addGenericGuiScreenHandler(AbstractContainerScreen.class, (mezz.jei.api.gui.handlers.IScreenHandler<AbstractContainerScreen<?>>) screen -> {
			if (screen.width <= 0 || screen.height <= 0 || screen.imageWidth <= 0 || screen.imageHeight <= 0) {
				return null;
			}
			int x = Math.max(0, screen.leftPos);
			int y = Math.max(0, screen.topPos);
			int w = screen.leftPos < 0 ? screen.imageWidth + screen.leftPos : screen.imageWidth;
			int h = screen.topPos < 0 ? screen.imageHeight + screen.topPos : screen.imageHeight;
			if (w <= 0 || h <= 0) return null;
			return new ContainerGuiProperties(screen.getClass(), x, y, w, h, screen.width, screen.height);
		});
		registration.addGlobalGuiHandler(new IGlobalGuiHandler() {
			@Override
			public Collection<Rect2i> getGuiExtraAreas() {
				return Bookbound.get().panel().getExtraGuiAreas();
			}
		});
	}

	@Override
	public void registerRuntime(IRuntimeRegistration registration) {
		Bookbound.get().start(registration);
	}

	@Override
	public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
		Bookbound.get().onRuntimeAvailable(jeiRuntime);
	}

	@Override
	public void onRuntimeRefreshed() {
		Bookbound.get().onRuntimeRefreshed();
	}

	@Override
	public void onRuntimeUnavailable() {
		Bookbound.get().stop();
	}
}
