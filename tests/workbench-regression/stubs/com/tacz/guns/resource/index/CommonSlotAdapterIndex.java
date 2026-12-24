package com.tacz.guns.resource.index;

import com.tacz.guns.resource.ICommonResourceProvider;
import com.tacz.guns.resource.pojo.SlotAdapterIndexPOJO;

public class CommonSlotAdapterIndex {
    public static CommonSlotAdapterIndex getInstance(SlotAdapterIndexPOJO pojo, ICommonResourceProvider resources) {
        return new CommonSlotAdapterIndex();
    }

    public SlotAdapterIndexPOJO getPojo() {
        return null;
    }
}