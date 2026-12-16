package org.jetbrains.annotations;
import java.lang.annotation.*;
public @interface ApiStatus {
 @Target({ElementType.TYPE,ElementType.METHOD,ElementType.FIELD,ElementType.CONSTRUCTOR}) @interface Internal {}
 @Target({ElementType.TYPE,ElementType.METHOD}) @interface NonExtendable {}
}
