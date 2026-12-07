package dev.p2p.resourcepack;

import java.nio.file.Path;
import java.util.Optional;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.status.ServerStatus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.fml.loading.LoadingModList;

final class NeoForgeP2PLoaderAccess extends P2PLoaderAccess {
    NeoForgeP2PLoaderAccess() {
        super("neoforge", "neo.", Set.of("n10"), false);
    }

    @Override Optional<InstantP2PCompatibility.ModFiles> modFiles() {
        var file = LoadingModList.get().getModFileById("instant_p2p");
        if (file == null) return Optional.empty();
        var contents = file.getFile().getContents();
        return Optional.of(name -> {
            if (!contents.containsFile(name)) return null;
            try (var input = contents.openFile(name)) { return input.readAllBytes(); }
        });
    }

    @Override String minecraftVersion() { return "26.3"; }

    @Override Path configDir() { return FMLPaths.CONFIGDIR.get(); }

    @Override boolean hasAdditionalMods() {
        return ModList.get().getMods().stream().anyMatch(mod -> RoomStatus.countsAsAdditionalMod(mod.getModId(), false));
    }

    @Override ServerStatus withDescription(ServerStatus status, Component description) {
        return new ServerStatus(description, status.players(), status.version(), status.favicon(),
                status.enforcesSecureChat(), status.isModded());
    }
}
