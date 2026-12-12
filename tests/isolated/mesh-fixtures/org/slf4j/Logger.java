package org.slf4j;
public interface Logger {
    default void info(String message,Object... args) {}
    default void debug(String message,Object... args) {}
    default void warn(String message,Object... args) {}
    default void error(String message,Object... args) {}
}
