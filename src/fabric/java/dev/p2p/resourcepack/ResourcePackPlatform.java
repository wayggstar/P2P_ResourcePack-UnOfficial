package dev.p2p.resourcepack;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.file.Path;
import java.util.UUID;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModEnvironment;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.status.ServerStatus;

/** Fabric hooks for the shared room and pack logic. */
public final class ResourcePackPlatform {
    static final String LOADER = "fabric";

    private ResourcePackPlatform() {}

    static Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    public static Object hostToken() {
        if (InstantP2PCompatibility.clientPackage().isEmpty()) return null;
        try { return (Object) RoomHooks.HOST_TOKEN.invokeExact(); }
        catch (Throwable e) { throw hookFailure(e); }
    }

    static boolean hostActive() {
        if (InstantP2PCompatibility.clientPackage().isEmpty()) return false;
        try { return (boolean) RoomHooks.HOST_ACTIVE.invokeExact(); }
        catch (Throwable e) { throw hookFailure(e); }
    }

    public static boolean publicRoom() {
        try { return (boolean) RoomHooks.PUBLIC_ROOM.invokeExact(); }
        catch (Throwable e) { throw hookFailure(e); }
    }

    static boolean admissionPending(UUID player) {
        try { return (boolean) RoomHooks.ADMISSION_PENDING.invokeExact(player); }
        catch (Throwable e) { throw hookFailure(e); }
    }

    private static RuntimeException hookFailure(Throwable cause) {
        if (cause instanceof RuntimeException error) return error;
        if (cause instanceof Error error) throw error;
        return new IllegalStateException("Instant P2P room hook failed.", cause);
    }

    private static final class RoomHooks {
        private static final String CLIENT = InstantP2PCompatibility.clientPackage().orElseThrow();
        private static final MethodHandle HOST_TOKEN = link(".quic.QuicBridge", "currentHostToken", Object.class);
        private static final MethodHandle HOST_ACTIVE = link(".quic.QuicBridge", "isHostActive", boolean.class);
        private static final MethodHandle PUBLIC_ROOM = link(".KfcudpClient", "isActivePublicRoom", boolean.class);
        private static final MethodHandle ADMISSION_PENDING = link(".moderation.AdmitGate", "isPending", boolean.class, UUID.class);

        private static MethodHandle link(String owner, String name, Class<?> result, Class<?>... arguments) {
            try {
                var type = Class.forName(CLIENT + owner, false, ResourcePackPlatform.class.getClassLoader());
                return MethodHandles.publicLookup().findStatic(type, name, MethodType.methodType(result, arguments));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Could not link Instant P2P room hook: " + name, e);
            }
        }
    }

    static boolean hasAdditionalMods() {
        return InstalledMods.HAS_ADDITIONAL_MODS;
    }

    private static final class InstalledMods {
        private static final boolean HAS_ADDITIONAL_MODS = FabricLoader.getInstance().getAllMods().stream()
                .map(mod -> mod.getMetadata())
                .anyMatch(metadata -> RoomStatus.countsAsAdditionalMod(metadata.getId(),
                        metadata.getEnvironment() == ModEnvironment.CLIENT));
    }

    static ServerStatus withDescription(ServerStatus status, Component description) {
        return new ServerStatus(description, status.players(), status.version(), status.favicon(), status.enforcesSecureChat());
    }
}
