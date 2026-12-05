package com.tacz.guns.api;
import com.tacz.guns.resource.index.CommonGunIndex;
import net.minecraft.resources.Identifier;
import java.util.*;
public class TimelessAPI { public static final Map<Identifier,CommonGunIndex> INDICES=new HashMap<>(); public static Optional<CommonGunIndex> getCommonGunIndex(Identifier id){return Optional.ofNullable(INDICES.get(id));} }
