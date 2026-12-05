package com.tacz.guns;

/** Minimal logger/mod-id stand-in for isolated production classes. */
public class GunMod {
    public static final String MOD_ID = "tacz";
    public static final Logger LOGGER = new Logger();

    public static class Logger {
        public void warn(String message, Throwable error) {}
    }
}
