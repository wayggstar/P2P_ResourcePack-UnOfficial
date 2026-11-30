package dev.p2p.resourcepack;

import java.util.UUID;

import kfc.udp.client.KfcudpClient;
import kfc.udp.client.moderation.AdmitGate;
import kfc.udp.client.quic.QuicBridge;
import dev.architectury.platform.Platform;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.status.ServerStatus;

final class P2PPlatform {
    static final String LOADER = "neoforge";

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
        return Platform.getModIds().stream().anyMatch(RoomStatus::countsAsAdditionalMod);
    }

    static ServerStatus withDescription(ServerStatus status, Component description) {
        return new ServerStatus(description, status.players(), status.version(), status.favicon(),
                status.enforcesSecureChat(), status.isModded());
    }
}
