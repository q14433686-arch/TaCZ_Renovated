package net.neoforged.api.distmarker; import java.lang.annotation.*; @Retention(RetentionPolicy.CLASS) public @interface OnlyIn { Dist value(); }
