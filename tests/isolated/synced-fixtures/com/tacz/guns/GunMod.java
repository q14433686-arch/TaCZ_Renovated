package com.tacz.guns;
import java.util.ArrayList;
import java.util.List;
public final class GunMod {
    public static final String MOD_ID = "tacz";
    public static final Logger LOGGER = new Logger();
    public static final class Logger {
        public final List<String> warnings = new ArrayList<>();
        public void warn(String message, Object... args) { warnings.add(message); }
        public void info(Object marker, String message, Object... args) { }
        public void debug(String message, Object... args) { }
        public void error(String message, Object... args) { }
    }
}
