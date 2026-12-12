package net.minecraft.world.level.storage.loot;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
public record LootContext(Identifier queried, ServerLevel level) {
    public Identifier getQueriedLootTableId() { return queried; }
    public ServerLevel getLevel() { return level; }
}
