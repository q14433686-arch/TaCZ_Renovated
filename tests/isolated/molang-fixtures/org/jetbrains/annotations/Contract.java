package org.jetbrains.annotations;
import java.lang.annotation.*;
@Target({ElementType.METHOD, ElementType.CONSTRUCTOR})
public @interface Contract { String value() default ""; }
