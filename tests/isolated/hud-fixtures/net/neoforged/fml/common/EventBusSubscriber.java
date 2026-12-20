package net.neoforged.fml.common;
import java.lang.annotation.*;
import net.neoforged.api.distmarker.Dist;
@Target(ElementType.TYPE) public @interface EventBusSubscriber { String modid(); Dist[] value(); }
