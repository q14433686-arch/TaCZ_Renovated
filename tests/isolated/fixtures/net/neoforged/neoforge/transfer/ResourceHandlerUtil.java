package net.neoforged.neoforge.transfer;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
/** Test double: models stacking-first insertion, not the full NeoForge utility. */
public class ResourceHandlerUtil {
 public static <T> int insertStacking(ResourceHandler<T> handler,T resource,int count,TransactionContext parent) {
  if(handler==null || count==0) return 0;
  try(var tx=Transaction.open(parent)) {
   int inserted=0;
   for(int pass=0;pass<2;pass++) for(int i=0;i<handler.size();i++) {
    boolean empty=handler.getAmountAsLong(i)==0;
    if(empty!=(pass==1)) continue;
    inserted+=handler.insert(i,resource,count-inserted,tx);
    if(inserted==count){tx.commit();return inserted;}
   }
   tx.commit();return inserted;
  }
 }
}
