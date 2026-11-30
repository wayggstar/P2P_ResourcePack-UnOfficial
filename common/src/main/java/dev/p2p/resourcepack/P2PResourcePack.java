package dev.p2p.resourcepack;

import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import dev.architectury.platform.Platform;
import net.minecraft.client.server.IntegratedServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class P2PResourcePack {
    public static final Logger LOG = LoggerFactory.getLogger("P2P_ResourcePack");
    public static final SettingsStore SETTINGS = new SettingsStore(
            Platform.getConfigFolder().resolve("p2p_resourcepack.json"));

    private P2PResourcePack() {}

    public static void initialize() {
        try { SETTINGS.load(); }
        catch (Exception e) { LOG.error("Cannot load settings; resource packs remain disabled", e); }
        TickEvent.SERVER_POST.register(PackDelivery::tick);
        PlayerEvent.PLAYER_QUIT.register(player -> PackDelivery.remove(player.connection));
        LifecycleEvent.SERVER_STOPPED.register(server -> {
            if (server instanceof IntegratedServer) PackDelivery.clear();
        });
        LOG.info("P2P_ResourcePack loaded. Unofficial addon. Instant P2P by 카이트 (KITE2459): https://github.com/KITE2459/kfcudp-instant-p2p");
    }
}
