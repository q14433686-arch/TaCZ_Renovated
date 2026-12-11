package com.tacz.guns.network.message;
import java.util.List;
/** 替身：生产 record 的访问器表面（containerId/capacityStacks/usedStacks/entries）。 */
public class ServerMessageAmmoStorageContents {
    public int containerId() { return 0; }
    public int capacityStacks() { return 0; }
    public long usedStacks() { return 0; }
    public List<Object> entries() { return List.of(); }
}
