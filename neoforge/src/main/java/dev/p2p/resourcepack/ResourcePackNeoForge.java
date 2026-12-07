package dev.p2p.resourcepack;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod(value = "p2p_resourcepack", dist = Dist.CLIENT)
public final class ResourcePackNeoForge {
    public ResourcePackNeoForge() {
        if (InstantP2PCompatibility.clientPackage().isEmpty()) {
            P2PResourcePack.LOG.warn("Instant P2P room hooks were not recognized. Resource-pack sharing is disabled.");
            return;
        }
        P2PResourcePack.initialize();
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> PackDelivery.tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) PackDelivery.remove(player.connection);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> PackDelivery.clear());
    }
}
