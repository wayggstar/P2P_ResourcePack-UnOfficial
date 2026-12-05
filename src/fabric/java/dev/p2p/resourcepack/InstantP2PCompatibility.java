package dev.p2p.resourcepack;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Optional;
import java.util.Properties;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;

public final class InstantP2PCompatibility {
    static final String STANDALONE = "kfc.udp.client";
    static final String OPEN_ROOM_ARGS = "(Lnet/minecraft/client/Minecraft;Lnet/minecraft/world/level/GameType;IZZLjava/lang/String;";
    static final String OPEN_ROOM = OPEN_ROOM_ARGS + ")V";
    static final String APPLY_SETTINGS = OPEN_ROOM_ARGS + "Z)Z";

    private static final Optional<String> CLIENT_PACKAGE = findClientPackage();

    private InstantP2PCompatibility() {}

    public static Optional<String> clientPackage() {
        return CLIENT_PACKAGE;
    }

    private static Optional<String> findClientPackage() {
        var mod = FabricLoader.getInstance().getModContainer("instant-p2p").orElse(null);
        if (mod == null) return Optional.empty();
        try {
            String prefix = activeClientPackage(mod);
            return prefix != null && supports(mod, prefix) ? Optional.of(prefix) : Optional.empty();
        } catch (IOException | IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }

    private static String activeClientPackage(ModContainer mod) throws IOException {
        var variants = mod.findPath("instant-p2p-variants.properties");
        if (variants.isEmpty()) return STANDALONE;
        var properties = new Properties();
        try (var input = Files.newInputStream(variants.get())) {
            properties.load(input);
        }
        var minecraft = FabricLoader.getInstance().getModContainer("minecraft").orElseThrow();
        String group = properties.getProperty(minecraft.getMetadata().getVersion().getFriendlyString());
        if (!java.util.Set.of("g6", "g7", "g8").contains(group == null ? "" : group)) return null;
        return "kfc.udp." + group + ".client";
    }

    private static boolean supports(ModContainer mod, String prefix) throws IOException {
        ClassNode client = readClass(mod, prefix + ".KfcudpClient");
        ClassNode screen = readClass(mod, prefix + ".gui.room.CustomRoomScreen");
        ClassNode quic = readClass(mod, prefix + ".quic.QuicBridge");
        ClassNode admit = readClass(mod, prefix + ".moderation.AdmitGate");
        if (client == null || screen == null || quic == null || admit == null) return false;
        return hasOpenRoomWrite(client)
                && hasMethod(client, "applyRoomSettings", APPLY_SETTINGS, Opcodes.ACC_STATIC)
                && hasMethod(client, "forcePublicOff", "()V", Opcodes.ACC_STATIC)
                && hasMethod(client, "isActivePublicRoom", "()Z", Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC)
                && hasMethod(screen, "init", "()V", 0)
                && screen.fields.stream().anyMatch(f -> f.name.equals("titleField")
                        && f.desc.equals("Lnet/minecraft/client/gui/components/EditBox;"))
                && screen.fields.stream().anyMatch(f -> f.name.equals("publicRoom") && f.desc.equals("Z"))
                && hasMethod(quic, "isHostActive", "()Z", Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC)
                && hasMethod(quic, "currentHostToken", "()Ljava/lang/Object;", Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC)
                && hasMethod(admit, "isPending", "(Ljava/util/UUID;)Z", Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC);
    }

    private static boolean hasOpenRoomWrite(ClassNode client) {
        for (var method : client.methods) {
            if (!method.name.equals("openRoomNow") || !method.desc.equals(OPEN_ROOM)
                    || (method.access & Opcodes.ACC_STATIC) == 0) continue;
            for (var instruction : method.instructions) {
                if (instruction instanceof FieldInsnNode field && field.getOpcode() == Opcodes.PUTSTATIC
                        && field.owner.equals(client.name) && field.name.equals("activePublicRoom") && field.desc.equals("Z")) return true;
            }
        }
        return false;
    }

    private static boolean hasMethod(ClassNode node, String name, String descriptor, int access) {
        return node.methods.stream().anyMatch(method -> method.name.equals(name)
                && method.desc.equals(descriptor) && (method.access & access) == access);
    }

    private static ClassNode readClass(ModContainer mod, String name) throws IOException {
        var path = mod.findPath(name.replace('.', '/') + ".class");
        if (path.isEmpty()) return null;
        var node = new ClassNode();
        new ClassReader(Files.readAllBytes(path.get())).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return node;
    }
}
