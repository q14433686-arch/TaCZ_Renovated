package net.neoforged.neoforge.network.handling;
import net.minecraft.network.Connection;
public interface IPayloadContext { Connection connection(); void enqueueWork(Runnable task); }
