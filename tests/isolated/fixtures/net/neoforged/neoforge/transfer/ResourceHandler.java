package net.neoforged.neoforge.transfer;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
public interface ResourceHandler<T> {int size(); T getResource(int i); long getAmountAsLong(int i); default int getAmountAsInt(int i){return (int)getAmountAsLong(i);}
 long getCapacityAsLong(int i,T r); boolean isValid(int i,T r);
 int extract(int i,T r,int n,TransactionContext t); int insert(int i,T r,int n,TransactionContext t); }
