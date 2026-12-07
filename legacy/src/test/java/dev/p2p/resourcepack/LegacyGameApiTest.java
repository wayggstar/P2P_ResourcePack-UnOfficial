package dev.p2p.resourcepack;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.protocol.common.ClientboundResourcePackPopPacket;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import org.junit.jupiter.api.Test;

final class LegacyGameApiTest {
    @Test
    void resourcePackPacketsAreAvailable() {
        UUID id = UUID.randomUUID();
        var push = new ClientboundResourcePackPushPacket(id, "https://example.com/pack.zip",
                "0".repeat(40), false, Optional.empty());
        var pop = new ClientboundResourcePackPopPacket(Optional.of(id));
        var response = new ServerboundResourcePackPacket(id, ServerboundResourcePackPacket.Action.SUCCESSFULLY_LOADED);
        assertEquals(push.id(), pop.id().orElseThrow());
        assertEquals(push.id(), response.id());
        assertEquals(ServerboundResourcePackPacket.Action.SUCCESSFULLY_LOADED, response.action());
    }

    @Test
    void vanillaDialogPacketsStartWithMinecraft1216() {
        String version = System.getProperty("p2p.legacyMinecraft");
        int patch = version.equals("1.21") ? 0 : Integer.parseInt(version.substring("1.21.".length()));
        boolean expected = patch >= 6;
        assertEquals(expected, hasGameClass("net.minecraft.network.protocol.common.ClientboundShowDialogPacket"));
        assertEquals(expected, hasGameClass("net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket"));
    }

    private static boolean hasGameClass(String name) {
        try {
            Class.forName(name, false, LegacyGameApiTest.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
