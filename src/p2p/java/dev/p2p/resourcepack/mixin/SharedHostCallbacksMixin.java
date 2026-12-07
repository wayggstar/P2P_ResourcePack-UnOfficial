package dev.p2p.resourcepack.mixin;

import dev.p2p.resourcepack.PackDelivery;
import dev.p2p.resourcepack.ResourcePackPlatform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
        "kfc.udp.g6.client.room.HostCallbacks",
        "kfc.udp.g7.client.room.HostCallbacks",
        "kfc.udp.g8.client.room.HostCallbacks",
        "kfc.udp.n10.client.room.HostCallbacks"
}, remap = false)
abstract class SharedHostCallbacksMixin {
    @Inject(method = "forcePublicOff", at = @At("RETURN"))
    private static void p2pResourcePack$madePrivate(CallbackInfo ci) {
        PackDelivery.updateVisibility(ResourcePackPlatform.hostToken(), ResourcePackPlatform.publicRoom());
    }
}
