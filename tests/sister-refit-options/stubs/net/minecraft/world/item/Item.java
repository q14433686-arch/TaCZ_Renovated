package net.minecraft.world.item;

import java.util.concurrent.atomic.AtomicInteger;

public class Item {
    private static final AtomicInteger IDS = new AtomicInteger();
    private final int id = IDS.incrementAndGet();

    public String getDescriptionId() {
        return "item.fixture." + id;
    }
}
