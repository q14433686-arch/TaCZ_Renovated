package com.tacz.guns.client.event;
import com.tacz.guns.client.gameplay.LocalPlayerDataHolder;
public class CommonNetworkCacheEvent {
    public static int resets;
    public static void clearClientCaches() { resets++; LocalPlayerDataHolder.clientBaseTimestamp = -1; }
}
