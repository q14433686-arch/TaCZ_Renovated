package com.tacz.guns;
public final class GunMod {
    public static final Logger LOGGER = new Logger();
    public static final class Logger {
        public void error(String message, Throwable cause) { throw new AssertionError(message, cause); }
    }
}
