package dev.p2p.resourcepack;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.file.Path;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.status.ServerStatus;

/** Fabric hooks for the shared room and pack logic. */
public final class ResourcePackPlatform {
    static final String LOADER = P2PLoaderAccess.current().loader;

    private ResourcePackPlatform() {}

    static Path configDir() {
        return P2PLoaderAccess.current().configDir();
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
        private static final boolean SHARED = InstantP2PCompatibility.usesSharedRoomCore();
        private static final String QUIC = SHARED ? InstantP2PCompatibility.CORE_QUIC : CLIENT + ".quic.QuicBridge";
        private static final String ROOM = SHARED ? InstantP2PCompatibility.CORE_ROOM : CLIENT + ".KfcudpClient";
        private static final String ADMIT = SHARED ? InstantP2PCompatibility.CORE_ADMIT : CLIENT + ".moderation.AdmitGate";
        private static final MethodHandle HOST_TOKEN = link(QUIC, "currentHostToken", Object.class);
        private static final MethodHandle HOST_ACTIVE = link(QUIC, "isHostActive", boolean.class);
        private static final MethodHandle PUBLIC_ROOM = link(ROOM, "isActivePublicRoom", boolean.class);
        private static final MethodHandle ADMISSION_PENDING = link(ADMIT, "isPending", boolean.class, UUID.class);

        private static MethodHandle link(String owner, String name, Class<?> result, Class<?>... arguments) {
            try {
                var type = Class.forName(owner, false, ResourcePackPlatform.class.getClassLoader());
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
        private static final boolean HAS_ADDITIONAL_MODS = P2PLoaderAccess.current().hasAdditionalMods();
    }

    static ServerStatus withDescription(ServerStatus status, Component description) {
        return P2PLoaderAccess.current().withDescription(status, description);
    }
}
