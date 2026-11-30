package dev.p2p.resourcepack.mixin;

import dev.p2p.resourcepack.RoomStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.status.ClientboundStatusResponsePacket;
import net.minecraft.server.network.ServerStatusPacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ServerStatusPacketListenerImpl.class)
abstract class RoomStatusMixin {
    @ModifyArg(method = "handleStatusRequest", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/Connection;send(Lnet/minecraft/network/protocol/Packet;)V"), index = 0)
    private Packet<?> p2pResourcePack$publishStatus(Packet<?> packet) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null || !(packet instanceof ClientboundStatusResponsePacket response)) return packet;
        var status = response.status();
        var decorated = RoomStatus.publish(server, status);
        return decorated == status ? packet : new ClientboundStatusResponsePacket(decorated);
    }
}
