package com.tacz.guns.client.network;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ClientPacketSessionTest {
    @Test void socketReuseIsNotPlayListenerIdentity() {
        var current = new Object();
        assertTrue(ClientPacketSession.accepts(current, current, true, false));
        assertFalse(ClientPacketSession.accepts(current, new Object(), true, false));
        assertFalse(ClientPacketSession.accepts(current, current, true, true));
        assertFalse(ClientPacketSession.accepts(current, current, false, false));
        assertFalse(ClientPacketSession.accepts(null, null, true, false));
    }
}
