package dev.p2p.resourcepack;

import java.util.Set;

import kfc.udp.g8.client.KfcudpClient;
import kfc.udp.g8.client.quic.QuicBridge;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModEnvironment;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.status.ServerStatus;

public final class RoomStatus {
    private static final String PREFIX = "p2p_addon.status.v1.";
    private static final Set<String> INFRASTRUCTURE = Set.of("minecraft", "java", "fabricloader", "fabric-api",
            "mixinextras", "architectury", "instant-p2p", "p2p_resourcepack", "p2p_addon");

    private RoomStatus() {}

    public static ServerStatus publish(IntegratedServer server, ServerStatus status) {
        if (status == null || !server.isPublished() || !QuicBridge.isHostActive()) return status;
        Component description = status.description();
        if (description.getContents() instanceof TranslatableContents contents
                && contents.getKey().startsWith(PREFIX)) return status;

        PackSettings settings = P2PResourcePack.SETTINGS.get();
        String mode = marker(!settings.offers().isEmpty(), settings.required(), KfcudpClient.isActivePublicRoom());
        String mods = FabricLoader.getInstance().getAllMods().stream().map(mod -> mod.getMetadata())
                .anyMatch(metadata -> countsAsAdditionalMod(metadata.getId(), metadata.getEnvironment() == ModEnvironment.CLIENT))
                ? "modded" : "none_detected";
        Component loader = Component.translatableWithFallback("p2p_addon.loader.fabric", "%s", description);
        Component annotated = Component.translatableWithFallback(PREFIX + mods + "." + mode, "%s", loader);
        return new ServerStatus(annotated, status.players(), status.version(), status.favicon(), status.enforcesSecureChat());
    }

    static boolean countsAsAdditionalMod(String id, boolean clientOnly) {
        return !clientOnly && !INFRASTRUCTURE.contains(id) && !id.startsWith("fabric-")
                && !id.startsWith("forgeconfigapiport");
    }

    static String marker(boolean sharesPack, boolean required, boolean publicRoom) {
        if (!sharesPack) return "none";
        return required && !publicRoom ? "required" : "optional";
    }
}
