package com.tacz.guns;
public final class GunMod {
    public static final String MOD_ID = "tacz";
    public static final Logger LOGGER = new Logger();
    public static final class Logger {
        public void info(Object... args) {}
        public void warn(Object... args) {}
        public void error(Object... args) {}
        public void debug(Object... args) {}
    }
}
