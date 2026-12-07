package dev.p2p.resourcepack;

import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.util.Optional;
import java.util.Properties;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;

public final class InstantP2PCompatibility {
    static final String STANDALONE = "kfc.udp.client";
    static final String OPEN_ROOM_ARGS = "(Lnet/minecraft/client/Minecraft;Lnet/minecraft/world/level/GameType;IZZLjava/lang/String;";
    static final String OPEN_ROOM = OPEN_ROOM_ARGS + ")V";
    static final String APPLY_SETTINGS = OPEN_ROOM_ARGS + "Z)Z";

    static final String CORE_ROOM = "kfc.udp.core.room.HostRoom";
    static final String CORE_QUIC = "kfc.udp.core.quic.QuicBridge";
    static final String CORE_ADMIT = "kfc.udp.core.moderation.AdmitList";
    static final String FINISH_OPENING = "(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/server/IntegratedServer;"
            + "Ljava/lang/String;Lnet/minecraft/world/level/GameType;IZZLjava/lang/String;)V";

    @FunctionalInterface
    interface ModFiles {
        byte[] read(String entry) throws IOException;
    }

    private record Hooks(String client, boolean sharedCore) {}
    private static final Optional<Hooks> HOOKS = findHooks();

    private InstantP2PCompatibility() {}

    public static Optional<String> clientPackage() {
        return HOOKS.map(Hooks::client);
    }

    public static boolean usesSharedRoomCore() {
        return HOOKS.map(Hooks::sharedCore).orElse(false);
    }

    private static Optional<Hooks> findHooks() {
        var files = P2PLoaderAccess.current().modFiles();
        if (files.isEmpty()) return Optional.empty();
        try {
            var read = files.orElseThrow();
            String prefix = activeClientPackage(read);
            if (prefix == null || !supportsScreen(read, prefix)) return Optional.empty();
            if (supportsSharedCore(read, prefix)) return Optional.of(new Hooks(prefix, true));
            return supportsLegacy(read, prefix) ? Optional.of(new Hooks(prefix, false)) : Optional.empty();
        } catch (IOException | IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }

    private static String activeClientPackage(ModFiles files) throws IOException {
        byte[] variants = files.read("instant-p2p-variants.properties");
        if (variants == null) return P2PLoaderAccess.current().legacyStandalone ? STANDALONE : null;
        var properties = new Properties();
        try (var input = new ByteArrayInputStream(variants)) {
            properties.load(input);
        }
        String group = properties.getProperty(P2PLoaderAccess.current().variantPrefix + P2PLoaderAccess.current().minecraftVersion());
        if (group == null || !P2PLoaderAccess.current().groups.contains(group)) return null;
        return "kfc.udp." + group + ".client";
    }

    private static boolean supportsScreen(ModFiles files, String prefix) throws IOException {
        ClassNode screen = readClass(files, prefix + ".gui.room.CustomRoomScreen");
        return screen != null && hasMethod(screen, "init", "()V", 0)
                && screen.fields.stream().anyMatch(f -> f.name.equals("titleField")
                        && f.desc.equals("Lnet/minecraft/client/gui/components/EditBox;"))
                && screen.fields.stream().anyMatch(f -> f.name.equals("publicRoom") && f.desc.equals("Z"));
    }

    private static boolean supportsLegacy(ModFiles files, String prefix) throws IOException {
        ClassNode client = readClass(files, prefix + ".KfcudpClient");
        return P2PLoaderAccess.current().legacyStandalone && client != null
                && writesVisibility(client, "openRoomNow", OPEN_ROOM, client.name)
                && hasMethod(client, "applyRoomSettings", APPLY_SETTINGS, Opcodes.ACC_STATIC)
                && hasMethod(client, "forcePublicOff", "()V", Opcodes.ACC_STATIC)
                && publicStatic(client, "isActivePublicRoom", "()Z")
                && supportsTransport(files, prefix + ".quic.QuicBridge", prefix + ".moderation.AdmitGate");
    }

    private static boolean supportsSharedCore(ModFiles files, String prefix) throws IOException {
        ClassNode host = readClass(files, prefix + ".room.RoomHosting");
        ClassNode callbacks = readClass(files, prefix + ".room.HostCallbacks");
        ClassNode room = readClass(files, CORE_ROOM);
        ClassNode wizard = readClass(files, prefix + ".gui.room.RoomWizardScreen");
        ClassNode form = readClass(files, "kfc.udp.core.room.WizardForm");
        return host != null && callbacks != null && room != null && wizard != null && form != null
                && writesVisibility(host, "finishOpening", FINISH_OPENING, room.name)
                && writesVisibility(host, "applyRoomSettings", APPLY_SETTINGS, room.name)
                && writesVisibility(callbacks, "forcePublicOff", "()V", room.name)
                && publicStatic(room, "isActivePublicRoom", "()Z") && hasMethod(wizard, "init", "()V", 0)
                && wizard.fields.stream().anyMatch(f -> f.name.equals("form") && f.desc.equals("Lkfc/udp/core/room/WizardForm;"))
                && form.fields.stream().anyMatch(f -> f.name.equals("publicRoom") && f.desc.equals("Z")
                        && (f.access & Opcodes.ACC_PUBLIC) != 0)
                && supportsTransport(files, CORE_QUIC, CORE_ADMIT);
    }

    private static boolean supportsTransport(ModFiles files, String transport, String admission) throws IOException {
        ClassNode quic = readClass(files, transport);
        ClassNode admit = readClass(files, admission);
        return quic != null && admit != null && publicStatic(quic, "isHostActive", "()Z")
                && publicStatic(quic, "currentHostToken", "()Ljava/lang/Object;")
                && publicStatic(admit, "isPending", "(Ljava/util/UUID;)Z");
    }

    private static boolean writesVisibility(ClassNode node, String name, String descriptor, String owner) {
        for (var method : node.methods) {
            if (!method.name.equals(name) || !method.desc.equals(descriptor)
                    || (method.access & Opcodes.ACC_STATIC) == 0) continue;
            for (var instruction : method.instructions) {
                if (instruction instanceof FieldInsnNode field && field.getOpcode() == Opcodes.PUTSTATIC
                        && field.owner.equals(owner) && field.name.equals("activePublicRoom") && field.desc.equals("Z")) return true;
            }
        }
        return false;
    }

    private static boolean publicStatic(ClassNode node, String name, String descriptor) {
        return hasMethod(node, name, descriptor, Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC);
    }

    private static boolean hasMethod(ClassNode node, String name, String descriptor, int access) {
        return node.methods.stream().anyMatch(method -> method.name.equals(name)
                && method.desc.equals(descriptor) && (method.access & access) == access);
    }

    private static ClassNode readClass(ModFiles files, String name) throws IOException {
        byte[] bytes = files.read(name.replace('.', '/') + ".class");
        if (bytes == null) return null;
        var node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return node;
    }
}
