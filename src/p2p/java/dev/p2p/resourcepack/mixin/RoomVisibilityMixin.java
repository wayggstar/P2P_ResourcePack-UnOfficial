package dev.p2p.resourcepack.mixin;

import dev.p2p.resourcepack.PackDelivery;
import dev.p2p.resourcepack.ResourcePackPlatform;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.objectweb.asm.Opcodes;

@Pseudo
@Mixin(targets = {
        "kfc.udp.g6.client.KfcudpClient", "kfc.udp.g7.client.KfcudpClient",
        "kfc.udp.g8.client.KfcudpClient", "kfc.udp.client.KfcudpClient"
}, remap = false)
abstract class RoomVisibilityMixin {
    @Inject(method = "openRoomNow(Lnet/minecraft/client/Minecraft;Lnet/minecraft/world/level/GameType;IZZLjava/lang/String;)V", at = {
            @At(value = "FIELD", target = "Lkfc/udp/g6/client/KfcudpClient;activePublicRoom:Z",
                    opcode = Opcodes.PUTSTATIC, shift = At.Shift.AFTER),
            @At(value = "FIELD", target = "Lkfc/udp/g7/client/KfcudpClient;activePublicRoom:Z",
                    opcode = Opcodes.PUTSTATIC, shift = At.Shift.AFTER),
            @At(value = "FIELD", target = "Lkfc/udp/g8/client/KfcudpClient;activePublicRoom:Z",
                    opcode = Opcodes.PUTSTATIC, shift = At.Shift.AFTER),
            @At(value = "FIELD", target = "Lkfc/udp/client/KfcudpClient;activePublicRoom:Z",
                    opcode = Opcodes.PUTSTATIC, shift = At.Shift.AFTER)
    })
    private static void p2pResourcePack$roomOpened(CallbackInfo ci) {
        PackDelivery.updateVisibility(ResourcePackPlatform.hostToken(), ResourcePackPlatform.publicRoom());
    }

    @Inject(method = "applyRoomSettings(Lnet/minecraft/client/Minecraft;Lnet/minecraft/world/level/GameType;IZZLjava/lang/String;Z)Z", at = @At("HEAD"))
    private static void p2pResourcePack$beforeRoomSettings(Minecraft client, GameType gameMode, int maxPlayers,
            boolean allowCheats, boolean publicRoom, String title, boolean allowBroadcast, CallbackInfoReturnable<Boolean> cir) {
        if (publicRoom) PackDelivery.updateVisibility(ResourcePackPlatform.hostToken(), true);
    }

    @Inject(method = "applyRoomSettings(Lnet/minecraft/client/Minecraft;Lnet/minecraft/world/level/GameType;IZZLjava/lang/String;Z)Z", at = @At("RETURN"))
    private static void p2pResourcePack$afterRoomSettings(CallbackInfoReturnable<Boolean> cir) {
        PackDelivery.updateVisibility(ResourcePackPlatform.hostToken(), ResourcePackPlatform.publicRoom());
    }

    @Inject(method = "forcePublicOff()V", at = @At("RETURN"))
    private static void p2pResourcePack$roomMadePrivate(CallbackInfo ci) {
        PackDelivery.updateVisibility(ResourcePackPlatform.hostToken(), ResourcePackPlatform.publicRoom());
    }
}
