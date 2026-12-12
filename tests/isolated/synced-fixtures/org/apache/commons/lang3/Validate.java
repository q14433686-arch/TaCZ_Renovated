package org.apache.commons.lang3;
public final class Validate {
    public static <T> T notNull(T value, String message) {
        if (value == null) throw new NullPointerException(message);
        return value;
    }
}
