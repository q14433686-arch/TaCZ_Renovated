package net.minecraft.world.item;
import net.minecraft.resources.Identifier;
public class ItemStack {
 public static final ItemStack EMPTY=new ItemStack(null,0);
 private final Object item; private int count;
 public int ammoCount, ammoLevel; public Identifier ammoId, attachmentId; public boolean creativeBox, allCreativeBox, borrowed, virtualOem;
 // Simulates an attachment serialized into the gun's components rather than a field on the Item.
 public ItemStack mounted;
 public ItemStack(Object item) { this(item,1); }
 public ItemStack(Object item,int count) { this.item=item; this.count=count; }
 public Object getItem() { return item; } public int getCount() { return item==null?0:Math.max(0,count); }
 public void setCount(int count) { if (borrowed) throw new AssertionError("mutated handler-owned stack"); this.count=count; }
 public boolean isEmpty() { return item==null || count<=0; }
 public int getMaxStackSize() { return 64; }
 public ItemStack copy() { if(isEmpty())return EMPTY; ItemStack copy=new ItemStack(item,count); copy.ammoCount=ammoCount; copy.ammoLevel=ammoLevel;
  copy.ammoId=ammoId; copy.attachmentId=attachmentId; copy.creativeBox=creativeBox; copy.allCreativeBox=allCreativeBox; copy.virtualOem=virtualOem;
  copy.mounted=mounted==null?null:mounted.copy(); return copy; }
 public ItemStack copyWithCount(int count) { if(isEmpty())return EMPTY; ItemStack copy=copy(); copy.setCount(count); return copy; }
 public static boolean matches(ItemStack a,ItemStack b) { if(a.isEmpty() && b.isEmpty())return true; return a.item==b.item && a.count==b.count
  && a.ammoCount==b.ammoCount && a.ammoLevel==b.ammoLevel && java.util.Objects.equals(a.ammoId,b.ammoId)
  && java.util.Objects.equals(a.attachmentId,b.attachmentId) && a.creativeBox==b.creativeBox && a.allCreativeBox==b.allCreativeBox && a.virtualOem==b.virtualOem
  && (a.mounted==null?b.mounted==null:b.mounted!=null && matches(a.mounted,b.mounted)); }
}
