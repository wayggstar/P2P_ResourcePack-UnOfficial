package dev.p2p.resourcepack;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PackConsentTest {
    @Test void aChoiceBelongsToOnePlayerAndOnePackRevision() {
        var current = new PackConsent();
        var older = new PackConsent();
        var otherPlayer = new PackConsent();

        assertFalse(current.choose(older.id()));
        assertFalse(current.choose(otherPlayer.id()));
        assertTrue(current.pending());
        assertTrue(current.choose(current.id()));
        assertFalse(current.choose(current.id()));
    }

    @Test void onlyPrivateRoomsCanRequirePacksFromGuests() {
        assertFalse(PackConsent.required(false, true, false));
        assertFalse(PackConsent.required(true, false, false));
        assertFalse(PackConsent.required(true, true, true));
        assertTrue(PackConsent.required(true, true, false));
    }
}
