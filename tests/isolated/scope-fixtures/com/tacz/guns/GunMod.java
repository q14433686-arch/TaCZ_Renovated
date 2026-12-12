package com.tacz.guns;
public final class GunMod {
    public static final String MOD_ID = "tacz";
    public static final Logger LOGGER = new Logger();
    public static final class Logger {
        public void error(String message, Throwable failure) {}
        public void warn(String message, Throwable failure) {}
    }
}
