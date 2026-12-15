package io.github.remuriin.bookbound;

import net.fabricmc.api.ClientModInitializer;

public final class BookboundClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		Bookbound.get().onClientInit();
	}
}
