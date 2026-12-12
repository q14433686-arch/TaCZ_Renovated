package com.tacz.guns.resource;
import com.tacz.guns.resource.pojo.data.loot.LootTableInjection;
import net.minecraft.resources.Identifier;
import java.util.*;
public class CommonAssetsManager {
    public static CommonAssetsManager INSTANCE;
    public final Map<Identifier, List<LootTableInjection>> injections = new HashMap<>();
    public static CommonAssetsManager getInstance() { return INSTANCE; }
    public List<LootTableInjection> getLootTableInjections(Identifier id) { return injections.getOrDefault(id, List.of()); }
}
