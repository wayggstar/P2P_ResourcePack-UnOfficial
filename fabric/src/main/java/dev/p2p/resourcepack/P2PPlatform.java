package dev.p2p.resourcepack;

import java.util.UUID;

import kfc.udp.g8.client.KfcudpClient;
import kfc.udp.g8.client.moderation.AdmitGate;
import kfc.udp.g8.client.quic.QuicBridge;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModEnvironment;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.status.ServerStatus;

final class P2PPlatform {
    static final String LOADER = "fabric";

    private P2PPlatform() {}

    static Object hostToken() {
        return QuicBridge.currentHostToken();
    }

    static boolean hostActive() {
        return QuicBridge.isHostActive();
    }

    static boolean publicRoom() {
        return KfcudpClient.isActivePublicRoom();
    }

    static boolean isPending(UUID player) {
        return AdmitGate.isPending(player);
    }

    static boolean hasExtraMods() {
        return FabricLoader.getInstance().getAllMods().stream().map(mod -> mod.getMetadata())
                .anyMatch(metadata -> metadata.getEnvironment() != ModEnvironment.CLIENT
                        && RoomStatus.countsAsAdditionalMod(metadata.getId()));
    }

    static ServerStatus withDescription(ServerStatus status, Component description) {
        return new ServerStatus(description, status.players(), status.version(), status.favicon(),
                status.enforcesSecureChat());
    }
}
