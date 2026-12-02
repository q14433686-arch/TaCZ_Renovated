package net.neoforged.api.distmarker; import java.lang.annotation.*;
@Target({ElementType.TYPE,ElementType.METHOD,ElementType.FIELD,ElementType.CONSTRUCTOR}) public @interface OnlyIn { Dist value(); }
