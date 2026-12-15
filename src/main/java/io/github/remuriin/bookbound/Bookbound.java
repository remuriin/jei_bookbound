package io.github.remuriin.bookbound;

import mezz.jei.api.registration.IRuntimeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

public final class Bookbound {
	public static final String MOD_ID = "jei_bookbound";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final Bookbound INSTANCE = new Bookbound();

	private IRuntimeRegistration runtimeRegistration;
	private IJeiRuntime runtime;
	private boolean panelOpen = false;

	private Bookbound() {
	}

	public static Bookbound get() {
		return INSTANCE;
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public void onClientInit() {
		LOGGER.info("Initializing JEI Bookbound");
	}

	public void start(IRuntimeRegistration registration) {
		this.runtimeRegistration = registration;
	}

	public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
		this.runtime = jeiRuntime;
		LOGGER.info("JEI Bookbound attached to JEI runtime");
	}

	public void onRuntimeRefreshed() {
		LOGGER.debug("JEI Bookbound runtime refreshed");
	}

	public void stop() {
		this.runtime = null;
		this.runtimeRegistration = null;
	}

	public Optional<IJeiRuntime> runtime() {
		return Optional.ofNullable(this.runtime);
	}

	public Optional<IRuntimeRegistration> runtimeRegistration() {
		return Optional.ofNullable(this.runtimeRegistration);
	}

	public boolean isPanelOpen() {
		return this.panelOpen;
	}

	public void setPanelOpen(boolean open) {
		this.panelOpen = open;
	}

	public void togglePanel() {
		this.panelOpen = !this.panelOpen;
	}
}
