package com.tacz.guns.api;
import java.util.Optional; import net.minecraft.resources.Identifier; import com.tacz.guns.resource.index.CommonGunIndex;
public class TimelessAPI { public static final CommonGunIndex INDEX=new CommonGunIndex(); public static Optional<CommonGunIndex> getCommonGunIndex(Identifier id) { return Optional.of(INDEX); } }
