package net.minecraft.world.entity.player;
import net.minecraft.world.entity.LivingEntity;
public class Player extends LivingEntity {
    public final Inventory inventory = new Inventory();
    public final net.minecraft.world.level.Level world = new net.minecraft.world.level.Level();
    public int tickCount; public boolean alive=true, spectator, sprinting;
    public Inventory getInventory() { return inventory; }
    public net.minecraft.world.level.Level level() { return world; }
    public boolean isAlive() { return alive; } public boolean isSpectator() { return spectator; }
    public boolean isSprinting() { return sprinting; }
    /** 26.2：本地玩家的系统消息走 sendSystemMessage(Component)（单参，无 actionbar 重载）。 */
    public final java.util.List<String> messages = new java.util.ArrayList<>();
    public void sendSystemMessage(net.minecraft.network.chat.Component message) { messages.add(message.value()); }
    public void sendSystemMessage(net.minecraft.network.chat.Component message, boolean overlay) { messages.add(message.value()); }
}
