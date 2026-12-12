package com.tacz.guns;
import java.util.ArrayList;
import java.util.List;
public final class GunMod {
    public static final Log LOGGER = new Log();
    public static final class Log {
        public final List<String> warnings = new ArrayList<>();
        public void warn(String message) { warnings.add(message); }
        public void warn(String message, Throwable ex) { warnings.add(message); }
    }
}
