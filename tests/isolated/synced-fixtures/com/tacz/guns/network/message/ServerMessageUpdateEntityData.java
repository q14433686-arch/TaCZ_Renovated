package com.tacz.guns.network.message;
import com.tacz.guns.entity.sync.core.DataEntry;
import java.util.List;
public record ServerMessageUpdateEntityData(int entityId, List<DataEntry<?, ?>> entries) {
    public ServerMessageUpdateEntityData { entries = List.copyOf(entries); }
}
