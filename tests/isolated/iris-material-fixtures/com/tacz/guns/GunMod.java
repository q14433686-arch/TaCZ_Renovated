package com.tacz.guns;
public final class GunMod {
    public static final String MOD_ID = "tacz";
    public static final Logger LOGGER = new Logger();
    public static class Logger {
        public void warn(String format, Object... args) {}
        public void info(String format, Object... args) {}
    }
}
