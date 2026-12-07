package dev.p2p.resourcepack;

import java.nio.file.Path;
import java.util.Optional;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.status.ServerStatus;

abstract class P2PLoaderAccess {
    final String loader;
    final String variantPrefix;
    final Set<String> groups;
    final boolean legacyStandalone;

    P2PLoaderAccess(String loader, String variantPrefix, Set<String> groups, boolean legacyStandalone) {
        this.loader = loader;
        this.variantPrefix = variantPrefix;
        this.groups = groups;
        this.legacyStandalone = legacyStandalone;
    }

    static P2PLoaderAccess current() {
        return Active.INSTANCE;
    }

    abstract Optional<InstantP2PCompatibility.ModFiles> modFiles();
    abstract String minecraftVersion();
    abstract Path configDir();
    abstract boolean hasAdditionalMods();
    abstract ServerStatus withDescription(ServerStatus status, Component description);

    private static final class Active {
        private static final P2PLoaderAccess INSTANCE = load();

        private static P2PLoaderAccess load() {
            var classLoader = P2PLoaderAccess.class.getClassLoader();
            String name;
            try {
                Class.forName("net.neoforged.fml.loading.FMLLoader", false, classLoader);
                name = "NeoForgeP2PLoaderAccess";
            } catch (ClassNotFoundException ignored) {
                name = "FabricP2PLoaderAccess";
            }

            try {
                var type = Class.forName("dev.p2p.resourcepack." + name, true, classLoader);
                return type.asSubclass(P2PLoaderAccess.class).getDeclaredConstructor().newInstance();
            } catch (ReflectiveOperationException error) {
                throw new IllegalStateException("Could not initialize the P2P ResourcePack loader adapter.", error);
            }
        }
    }
}
