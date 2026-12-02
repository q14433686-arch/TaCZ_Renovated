package net.minecraft.world.item;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.gun.FireMode;
import net.minecraft.resources.Identifier;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
public class ItemStack {
    public static final ItemStack EMPTY = new ItemStack(null, 0);
    private final Object item;
    private int count;
    public Identifier gunId, partId;
    public FireMode mode;
    public int ammo;
    public boolean chamber, virtualOem;
    public float heat;
    public final Map<AttachmentType, ItemStack> parts = new EnumMap<>(AttachmentType.class);
    public ItemStack(Object item) { this(item, 1); }
    public ItemStack(Object item, int count) { this.item = item; this.count = count; }
    public Object getItem() { return item; }
    public int getCount() { return isEmpty() ? 0 : count; }
    public void setCount(int value) { count = value; }
    public boolean isEmpty() { return item == null || count <= 0; }
    public ItemStack copy() {
        if (isEmpty()) return EMPTY;
        ItemStack copy = new ItemStack(item, count);
        copy.gunId=gunId; copy.partId=partId; copy.mode=mode; copy.ammo=ammo;
        copy.chamber=chamber; copy.virtualOem=virtualOem; copy.heat=heat;
        parts.forEach((type, part) -> copy.parts.put(type, part.copy()));
        return copy;
    }
    public static boolean matches(ItemStack a, ItemStack b) {
        if (a.isEmpty() && b.isEmpty()) return true;
        if (a.item!=b.item || a.count!=b.count || !Objects.equals(a.gunId,b.gunId)
                || !Objects.equals(a.partId,b.partId) || a.mode!=b.mode || a.ammo!=b.ammo
                || a.chamber!=b.chamber || a.virtualOem!=b.virtualOem || a.heat!=b.heat
                || !a.parts.keySet().equals(b.parts.keySet())) return false;
        for (var type : a.parts.keySet()) if (!matches(a.parts.get(type), b.parts.get(type))) return false;
        return true;
    }
}
