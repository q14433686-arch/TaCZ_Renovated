package com.tacz.guns;
public class GunMod {
    public static final Logger LOGGER = new Logger();
    public static class Logger {
        public void warn(String format, Object... arguments) {}
        public void info(String format, Object... arguments) {}
    }
}
