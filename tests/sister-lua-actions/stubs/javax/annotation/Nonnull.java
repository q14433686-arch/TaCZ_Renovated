package javax.annotation; import java.lang.annotation.*; @Target({ElementType.FIELD,ElementType.METHOD,ElementType.PARAMETER}) @Retention(RetentionPolicy.CLASS) public @interface Nonnull {}
