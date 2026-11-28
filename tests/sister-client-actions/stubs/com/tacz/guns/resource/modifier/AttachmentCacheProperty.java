package com.tacz.guns.resource.modifier;
import it.unimi.dsi.fastutil.Pair;
import com.tacz.guns.resource.modifier.custom.AdsModifier;
public class AttachmentCacheProperty {
    @SuppressWarnings("unchecked")
    public <T> T getCache(Object id) { return (T) (id == AdsModifier.ID ? Float.valueOf(0.2f) : new Pair<>(0, false)); }
}
