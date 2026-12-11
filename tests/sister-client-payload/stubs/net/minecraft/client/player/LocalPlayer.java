package net.minecraft.client.player;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
public class LocalPlayer extends LivingEntity {
 public ClientPacketListener connection;
 /** 替身仅覆盖 ClientPacketHandlers 用到的表面：容器菜单以 Object 承载，模式匹配 AmmoStorageMenu。 */
 public Object containerMenu;
 public LocalPlayer(ClientPacketListener listener) { connection = listener; }
 public boolean isCreative() { return false; }
 /** 26.2：该类权限判定读权限集（不再是 Abilities#instabuild），镜像创造屏时必须一致。 */
 public boolean canUseGameMasterBlocks() { return false; }
 public ItemStack getMainHandItem() { return new ItemStack(); }
}
