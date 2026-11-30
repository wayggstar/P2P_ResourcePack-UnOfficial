package dev.p2p.resourcepack;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@Mod(value = "p2p_resourcepack", dist = Dist.CLIENT)
public final class ResourcePackNeoForge {
    public ResourcePackNeoForge(IEventBus modBus) {
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(P2PResourcePack::initialize));
    }
}
