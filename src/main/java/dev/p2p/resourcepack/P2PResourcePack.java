package dev.p2p.resourcepack;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class P2PResourcePack {
    public static final Logger LOG = LoggerFactory.getLogger("P2P_ResourcePack");
    public static final SettingsStore SETTINGS = new SettingsStore(
            ResourcePackPlatform.configDir().resolve("p2p_resourcepack.json"));

    private P2PResourcePack() {}

    static void initialize() {
        try { SETTINGS.load(); }
        catch (Exception e) { LOG.error("Cannot load settings; resource packs remain disabled", e); }
        LOG.info("P2P_ResourcePack loaded. Unofficial addon. Instant P2P by 카이트 (KITE2459): https://github.com/KITE2459/kfcudp-instant-p2p");
    }
}
