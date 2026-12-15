package com.google.common.base;

/** Throw-on-violation double of Guava's precondition helpers. */
public final class Preconditions {
    private Preconditions() {
    }

    public static void checkArgument(boolean condition, Object message) {
        if (!condition) throw new IllegalArgumentException(String.valueOf(message));
    }

    public static void checkArgument(boolean condition, String template, Object... args) {
        if (!condition) throw new IllegalArgumentException(String.format(template, args));
    }
}
