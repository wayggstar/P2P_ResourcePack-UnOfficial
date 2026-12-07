package dev.p2p.resourcepack;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.status.ServerStatus;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModEnvironment;

final class FabricP2PLoaderAccess extends P2PLoaderAccess {
    FabricP2PLoaderAccess() {
        super("fabric", "", Set.of("g6", "g7", "g8"), true);
    }

    @Override Optional<InstantP2PCompatibility.ModFiles> modFiles() {
        return FabricLoader.getInstance().getModContainer("instant-p2p").map(mod -> name -> {
            var path = mod.findPath(name);
            return path.isPresent() ? Files.readAllBytes(path.orElseThrow()) : null;
        });
    }

    @Override String minecraftVersion() {
        return FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString();
    }

    @Override Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override ServerStatus withDescription(ServerStatus status, Component description) {
        return new ServerStatus(description, status.players(), status.version(), status.favicon(), status.enforcesSecureChat());
    }

    @Override boolean hasAdditionalMods() {
        return FabricLoader.getInstance().getAllMods().stream().map(mod -> mod.getMetadata())
                .anyMatch(metadata -> RoomStatus.countsAsAdditionalMod(metadata.getId(),
                        metadata.getEnvironment() == ModEnvironment.CLIENT));
    }
}
