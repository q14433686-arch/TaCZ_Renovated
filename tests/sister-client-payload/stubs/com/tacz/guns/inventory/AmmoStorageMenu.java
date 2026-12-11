package com.tacz.guns.inventory;
import java.util.List;
/** 替身：仅覆盖 ClientPacketHandlers#onAmmoStorageContents 的表面（field containerId + setContents）。 */
public class AmmoStorageMenu {
    public int containerId;
    public void setContents(int capacityStacks, long usedStacks, List<Object> entries) { }
}
