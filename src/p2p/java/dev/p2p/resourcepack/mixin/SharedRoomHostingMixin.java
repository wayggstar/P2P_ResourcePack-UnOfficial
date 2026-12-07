package dev.p2p.resourcepack.mixin;

import dev.p2p.resourcepack.PackDelivery;
import dev.p2p.resourcepack.ResourcePackPlatform;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.GameType;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {
        "kfc.udp.g6.client.room.RoomHosting",
        "kfc.udp.g7.client.room.RoomHosting",
        "kfc.udp.g8.client.room.RoomHosting",
        "kfc.udp.n10.client.room.RoomHosting"
}, remap = false)
abstract class SharedRoomHostingMixin {
    @Inject(method = "finishOpening", at = @At(value = "FIELD", target = "Lkfc/udp/core/room/HostRoom;activePublicRoom:Z",
            opcode = Opcodes.PUTSTATIC, shift = At.Shift.AFTER))
    private static void p2pResourcePack$opened(CallbackInfo ci) {
        PackDelivery.updateVisibility(ResourcePackPlatform.hostToken(), ResourcePackPlatform.publicRoom());
    }

    @Inject(method = "applyRoomSettings", at = @At("HEAD"))
    private static void p2pResourcePack$beforeChange(Minecraft client, GameType mode, int players,
            boolean cheats, boolean publicRoom, String title, boolean broadcast, CallbackInfoReturnable<Boolean> cir) {
        if (publicRoom) PackDelivery.updateVisibility(ResourcePackPlatform.hostToken(), true);
    }

    @Inject(method = "applyRoomSettings", at = @At("RETURN"))
    private static void p2pResourcePack$afterChange(CallbackInfoReturnable<Boolean> cir) {
        PackDelivery.updateVisibility(ResourcePackPlatform.hostToken(), ResourcePackPlatform.publicRoom());
    }
}
