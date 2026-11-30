package dev.p2p.resourcepack;

import java.util.Set;

import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.status.ServerStatus;

public final class RoomStatus {
    private static final String PREFIX = "p2p_addon.status.v1.";

    private static final Set<String> INFRASTRUCTURE = Set.of("minecraft", "java", "fabricloader", "fabric-api",
            "mixinextras", "architectury", "instant-p2p", "instant_p2p_neoforge", "neoforge", "forge", "fml",
            "p2p_resourcepack", "p2p_addon");

    private RoomStatus() {}

    public static ServerStatus publish(IntegratedServer server, ServerStatus status) {
        if (status == null || !server.isPublished() || !P2PPlatform.hostActive()) return status;
        Component description = status.description();
        if (description.getContents() instanceof TranslatableContents contents
                && contents.getKey().startsWith(PREFIX)) return status;

        PackSettings settings = P2PResourcePack.SETTINGS.get();
        String mode = marker(!settings.offers().isEmpty(), settings.required(), P2PPlatform.publicRoom());
        String mods = P2PPlatform.hasExtraMods() ? "modded" : "none_detected";
        Component loader = Component.translatableWithFallback("p2p_addon.loader." + P2PPlatform.LOADER, "%s", description);
        Component annotated = Component.translatableWithFallback(PREFIX + mods + "." + mode, "%s", loader);
        return P2PPlatform.withDescription(status, annotated);
    }

    static boolean countsAsAdditionalMod(String id) {
        return !INFRASTRUCTURE.contains(id) && !id.startsWith("fabric-") && !id.startsWith("neoforge_")
                && !id.startsWith("forgeconfigapiport");
    }

    static String marker(boolean sharesPack, boolean required, boolean publicRoom) {
        if (!sharesPack) return "none";
        return required && !publicRoom ? "required" : "optional";
    }
}
