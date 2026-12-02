package com.tacz.guns.client.network;

/** Identity policy for play payloads; a connection can contain several play listeners. */
public final class ClientPacketSession {
    private ClientPacketSession() {
    }

    /** Called on the client thread after resolving the currently installed play listener. */
    public static boolean accepts(Object currentPlayListener, Object payloadListener,
                                  boolean connected, boolean worldEnding) {
        return currentPlayListener != null && currentPlayListener == payloadListener
                && connected && !worldEnding;
    }
}
