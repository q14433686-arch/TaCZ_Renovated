package net.neoforged.neoforge.transfer;
import net.neoforged.neoforge.transfer.transaction.Transaction; import net.neoforged.neoforge.transfer.transaction.TransactionContext;
public class EmptyResourceHandler<T> implements ResourceHandler<T> {public static <T> EmptyResourceHandler<T> instance(){return new EmptyResourceHandler<>();}
 public long getCapacityAsLong(int i,T r){return 0;} public boolean isValid(int i,T r){return false;} public int size(){return 0;} public T getResource(int i){throw new IndexOutOfBoundsException();} public long getAmountAsLong(int i){return 0;}
 public int extract(int i,T r,int n,TransactionContext t){return 0;} public int insert(int i,T r,int n,TransactionContext t){return 0;} }
