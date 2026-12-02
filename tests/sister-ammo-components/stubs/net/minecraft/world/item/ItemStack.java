package net.minecraft.world.item;
import com.mojang.serialization.Codec; import net.minecraft.core.component.DataComponentType; import net.minecraft.world.item.component.CustomData;
public class ItemStack {
 public static final ItemStack EMPTY=new ItemStack(null); public static final Codec<ItemStack> OPTIONAL_CODEC=new Codec<>();
 private final Object item; private int count=1; private CustomData data; public boolean borrowed;
 public ItemStack(Object item){this(item,1);} public ItemStack(Object item,int count){this.item=item;this.count=count;}
 public Object getItem(){return item;} public int getCount(){return item==null?0:count;}
 public boolean isEmpty(){return item==null || count<=0;}
 @SuppressWarnings("unchecked") public <T> T get(DataComponentType<T> type){return (T)data;}
 public <T> void set(DataComponentType<T> type,T value){if(borrowed)throw new AssertionError("modified a handler-owned stack");data=(CustomData)value;}
 public <T> void remove(DataComponentType<T> type){if(borrowed)throw new AssertionError("modified a handler-owned stack");data=null;}
 public ItemStack copy(){ItemStack c=new ItemStack(item);c.count=count;c.data=data;return c;}
 public ItemStack copyWithCount(int newCount){if(isEmpty())return EMPTY;ItemStack c=copy();c.count=newCount;return c;}
 public static boolean matches(ItemStack a,ItemStack b){return a.item==b.item && a.count==b.count && java.util.Objects.equals(a.data,b.data);}
}
