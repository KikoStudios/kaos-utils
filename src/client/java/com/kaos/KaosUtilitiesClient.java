package com.kaos;

import net.fabricmc.api.ClientModInitializer;

public class KaosUtilitiesClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Register client packet handler
		com.kaos.client.network.ClientKaosPacketHandler.register();
		
		// Any other client init
	}
}
