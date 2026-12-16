package com.tacz.guns;
public class GunMod {
    public static final FakeLogger LOGGER = new FakeLogger();
    public static final class FakeLogger {
        public int errors;
        public void error(String message, Throwable error) { errors++; }
    }
}
