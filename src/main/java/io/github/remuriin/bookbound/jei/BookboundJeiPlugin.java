package io.github.remuriin.bookbound.jei;

import io.github.remuriin.bookbound.Bookbound;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGlobalGuiHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRuntimeRegistration;
import mezz.jei.api.runtime.IJeiFeatures;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.Identifier;

import java.util.Collection;

@JeiPlugin
public final class BookboundJeiPlugin implements IModPlugin {
	private static final Identifier PLUGIN_UID = Bookbound.id("main");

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
