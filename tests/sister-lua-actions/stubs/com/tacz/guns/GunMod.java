package com.tacz.guns; public class GunMod { public static final String MOD_ID="tacz"; public static final Logger LOGGER = new Logger();
 public static class Logger { public void error(String fmt, Object... args) {} public void warn(String fmt, Object... args) {} public void warn(Object marker,String fmt,Object... args) {} } }
