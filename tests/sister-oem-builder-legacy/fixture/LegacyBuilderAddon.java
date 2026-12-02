package fixture;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.api.item.gun.GunItemManager;
import com.tacz.guns.init.ModItems;
import com.tacz.guns.resource.index.CommonGunIndex;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import java.util.EnumMap;

/** Compiled against the frozen pre-OEM builder; run with the production builder first. */
public final class LegacyBuilderAddon {
    private static final Identifier GUN = Identifier.parse("fixture:legacy_gun");
    private static final Identifier SCOPE = Identifier.parse("fixture:legacy_scope");
    private static final class Part implements IAttachment {
        @Override public void setAttachmentId(ItemStack stack, Identifier id) { stack.partId = id; }
        @Override public Identifier getAttachmentId(ItemStack stack) { return stack.partId; }
        @Override public AttachmentType getType(ItemStack stack) { return AttachmentType.SCOPE; }
    }
    private static final class Gun extends AbstractGunItem {
        @Override public void setGunId(ItemStack stack, Identifier id) { stack.gunId = id; }
        @Override public void setFireMode(ItemStack stack, FireMode mode) { stack.mode = mode; }
        @Override public void setCurrentAmmoCount(ItemStack stack, int count) { stack.ammo = count; }
        @Override public void setBulletInBarrel(ItemStack stack, boolean value) { stack.chamber = value; }
        @Override public void setHeatAmount(ItemStack stack, float heat) { stack.heat = heat; }
        @Override public boolean allowAttachmentType(ItemStack stack, AttachmentType type) { return true; }
        @Override public boolean allowAttachment(ItemStack stack, ItemStack part) { return true; }
        @Override public ItemStack getAttachment(ItemStack stack, AttachmentType type) {
            return stack.parts.getOrDefault(type, ItemStack.EMPTY);
        }
        @Override public void installAttachment(ItemStack stack, ItemStack part) {
            stack.parts.put(AttachmentType.SCOPE, part.copy());
        }
    }
    public static void main(String[] args) {
        Gun gun = new Gun();
        ModItems.MODERN_KINETIC_GUN.item = gun;
        ModItems.ATTACHMENT.item = new Part();
        GunItemManager.gun = gun;
        TimelessAPI.GUNS.put(GUN, new CommonGunIndex());
        EnumMap<AttachmentType, Identifier> parts = new EnumMap<>(AttachmentType.class);
        parts.put(AttachmentType.SCOPE, SCOPE);
        ItemStack result = GunItemBuilder.create().setId(GUN).setCount(2).setAmmoCount(5)
                .setFireMode(FireMode.SEMI).setAmmoInBarrel(true).setHeatData(true)
                .putAllAttachment(parts).putAttachment(AttachmentType.SCOPE, SCOPE).build();
        ItemStack scope = result.parts.get(AttachmentType.SCOPE);
        if (result.getItem() != gun || result.getCount() != 2 || result.ammo != 5
                || !result.chamber || scope == null || !SCOPE.equals(scope.partId) || scope.virtualOem) {
            throw new AssertionError("legacy builder lost its original physical result");
        }
        ItemStack forced = GunItemBuilder.create().setId(GUN).forceBuild();
        if (forced.getItem() != gun) throw new AssertionError("legacy forceBuild did not link");
        System.out.println("Frozen legacy builder addon linked against the production builder");
    }
}
