package com.tacz.guns;
public final class GunMod {
    public static final String MOD_ID = "tacz";
    public static final Logger LOGGER = new Logger();
    public static final class Logger { public int warnings; public void warn(String text, Object... args) { warnings++; } }
}
