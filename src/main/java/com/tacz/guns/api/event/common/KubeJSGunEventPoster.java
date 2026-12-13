package com.tacz.guns.api.event.common;

import net.neoforged.bus.api.Event;

/**
 * Stable event-poster facade: the optional TaCZ-to-KubeJS event bridge is not implemented
 * on this NeoForge line. Native TaCZ/NeoForge events still run; these mirror calls are no-ops.
 * This says nothing about whether KubeJS itself has a compatible NeoForge release.
 */
public interface KubeJSGunEventPoster<E extends Event> {
    default void postEventToKubeJS(E event) {
    }

    // 客户端事件应调用此方法
    default void postClientEventToKubeJS(E event) {
    }

    // 服务端事件应调用此方法
    default void postServerEventToKubeJS(E event) {
    }
}
