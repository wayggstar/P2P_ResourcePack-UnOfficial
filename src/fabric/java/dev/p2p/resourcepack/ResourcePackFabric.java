package dev.p2p.resourcepack;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

public final class ResourcePackFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (InstantP2PCompatibility.clientPackage().isEmpty()) {
            P2PResourcePack.LOG.warn("Instant P2P room hooks were not recognized. Resource-pack sharing is disabled.");
            return;
        }
        P2PResourcePack.initialize();
        ServerTickEvents.END_SERVER_TICK.register(PackDelivery::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> PackDelivery.remove(handler));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> PackDelivery.clear());
    }
}
