package net.minecraft.world.item;
import net.minecraft.resources.Identifier;
import net.minecraft.core.component.*;
import java.util.Map;
import java.util.Objects;
public class ItemStack {
 public static final ItemStack EMPTY=new ItemStack(null,0);
 public Item item; public int count; private final PatchedDataComponentMap components = new PatchedDataComponentMap(); public Identifier ammoId; public int boxAmmo,boxLevel; public boolean creative,all;
 public int magazine,dummy,maxDummy; public int capacity=-1,magLevel; public com.tacz.guns.resource.index.CommonGunIndex index; public boolean barrel,useDummy,hasMaxDummy,useInventory;
 public ItemStack(Item item){this(item,1);} public ItemStack(Item item,int count){this.item=item;this.count=count;}
 public boolean is(Item i){return item==i&&!isEmpty();} public void setCount(int n){count=n;} public Item getItem(){return item;} public int getCount(){return count;} public int getMaxStackSize(){return item==null?0:item.max;}
 public boolean isEmpty(){return item==null||count<=0;}
 public ItemStack copy(){return copyWithCount(count);}
 public PatchedDataComponentMap getComponents(){return components;} public Map<Object,Object> getComponentsPatch(){return components.asPatch();}
 @SuppressWarnings("unchecked") public <T> T get(DataComponentType<T> key){return (T)components.data.get(key);} public <T> T set(DataComponentType<T> key,T value){components.data.put(key,value);return value;} public <T> void remove(DataComponentType<T> key){components.data.remove(key);}
 public static boolean matches(ItemStack a,ItemStack b){return a.count==b.count && a.item==b.item && a.components.data.equals(b.components.data) && Objects.equals(a.ammoId,b.ammoId) && a.boxAmmo==b.boxAmmo && a.boxLevel==b.boxLevel && a.creative==b.creative && a.all==b.all && a.magazine==b.magazine && a.dummy==b.dummy && a.maxDummy==b.maxDummy && a.barrel==b.barrel && a.useDummy==b.useDummy && a.hasMaxDummy==b.hasMaxDummy && a.useInventory==b.useInventory;}
 public ItemStack copyWithCount(int n){var s=new ItemStack(item,n);s.ammoId=ammoId;s.boxAmmo=boxAmmo;s.boxLevel=boxLevel;s.creative=creative;s.all=all;s.magazine=magazine;s.capacity=capacity;s.magLevel=magLevel;s.index=index;s.dummy=dummy;s.maxDummy=maxDummy;s.barrel=barrel;s.useDummy=useDummy;s.hasMaxDummy=hasMaxDummy;s.useInventory=useInventory;s.components.restorePatch(components.asPatch());return s;}
}
