package probe;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

@SuppressWarnings("deprecation")
public final class TransactionProbe {
 static class Loose implements IAmmo { public boolean isAmmoOfGun(ItemStack gun,ItemStack ammo){return true;} }
 static class Slots implements ResourceHandler<ItemResource> {
  ItemStack stack = new ItemStack(new Loose(),3);
  boolean readOnly, explode;
  final SnapshotJournal<ItemStack> journal=new SnapshotJournal<>() {
   protected ItemStack createSnapshot(){return stack.copy();}
   protected void revertToSnapshot(ItemStack snap){stack=snap;}
  };
  public int size(){return 1;}
  public ItemResource getResource(int i){return ItemResource.of(stack);}
  public int getAmountAsInt(int i){return stack.getCount();}
  public int extract(int i,ItemResource r,int n,TransactionContext t){
   if(readOnly)return 0;
   int x=Math.min(n,stack.getCount());
   journal.updateSnapshots(t); stack=stack.copyWithCount(stack.getCount()-x);
   if(explode) throw new IllegalArgumentException("simulated handler failure after journaling");
   return x;
  }
  public int insert(int i,ItemResource r,int n,TransactionContext t){return 0;}
 }
 static void test(boolean readOnly,boolean explode) {
  Slots slots=new Slots();slots.readOnly=readOnly;slots.explode=explode;
  boolean result=false,thrown=false,anotherRoot=false;
  try {
   try { result=AmmoSourceRegistry.hasAmmo(slots,new ItemStack(new Object())); }
   catch(IllegalArgumentException expected){thrown=true;}
   var lifecycle=Transaction.getLifecycle();
   try (Transaction ignored=Transaction.openRoot()){anotherRoot=true;}
   catch(IllegalStateException expected){/* record */}
   System.out.println("readonly="+readOnly+" explode="+explode+" result="+result+" thrown="+thrown+" count="+slots.stack.getCount()+" lifecycle="+lifecycle+" nextRoot="+anotherRoot);
   if ((readOnly || explode) && result || !readOnly && !explode && !result || thrown != explode || slots.stack.getCount()!=3 || lifecycle!=Transaction.Lifecycle.NONE || !anotherRoot) {
    throw new AssertionError("read-only ammo probe mutated inventory or leaked thread transaction");
   }
  } finally {
   if(Transaction.getLifecycle()==Transaction.Lifecycle.OPEN) ((Transaction)Transaction.getCurrentOpenedTransaction()).close();
  }
 }
 static void nested() {
  Slots slots=new Slots();
  try (Transaction outer=Transaction.openRoot()) {
   if (slots.extract(0,slots.getResource(0),1,outer)!=1) throw new AssertionError("outer extraction");
   if (!AmmoSourceRegistry.hasAmmo(slots,new ItemStack(new Object()))) throw new AssertionError("nested query result");
   if (slots.stack.getCount()!=2 || Transaction.getCurrentOpenedTransaction()!=outer) throw new AssertionError("nested query touched parent");
   outer.commit();
  }
  if (slots.stack.getCount()!=2 || Transaction.getLifecycle()!=Transaction.Lifecycle.NONE) throw new AssertionError("outer transaction failed");
  System.out.println("nested parent retained and committed its own mutation");
 }
 static void repeatThenConsume() {
  Slots slots=new Slots(); ItemStack gun=new ItemStack(new Object());
  if (!AmmoSourceRegistry.hasAmmo(slots,gun) || !AmmoSourceRegistry.hasAmmo(slots,gun)) throw new AssertionError("repeat queries");
  int paid=AmmoSourceRegistry.consumeAmmo(slots,gun,2);
  if (paid!=2 || slots.stack.getCount()!=1 || Transaction.getLifecycle()!=Transaction.Lifecycle.NONE) throw new AssertionError("query must not consume or poison following debit");
  System.out.println("repeated queries then debit: remaining="+slots.stack.getCount());
 }
 public static void main(String[] args){test(false,false);test(true,false);test(false,true);nested();repeatThenConsume();System.out.println("PASS: transaction read probe");}
}
