package dev.p2p.resourcepack;

import net.fabricmc.api.ClientModInitializer;

public final class ResourcePackFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        P2PResourcePack.initialize();
    }
}
