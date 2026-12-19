package com.tacz.guns.api;

import com.tacz.guns.client.resource.index.ClientGunIndex;
import net.minecraft.resources.Identifier;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** A test-controlled index; it does not load or validate a gun pack. */
public final class TimelessAPI {
    private static final Map<Identifier, ClientGunIndex> GUNS = new LinkedHashMap<>();
    public static void resetTestGuns() { GUNS.clear(); }
    public static void putTestGun(String id, String type, String name) {
        GUNS.put(Identifier.parse(id), new ClientGunIndex(type, name));
    }
    public static Set<Map.Entry<Identifier, ClientGunIndex>> getAllClientGunIndex() { return GUNS.entrySet(); }
    public static Optional<ClientGunIndex> getClientGunIndex(Identifier gun) { return Optional.ofNullable(GUNS.get(gun)); }
}
