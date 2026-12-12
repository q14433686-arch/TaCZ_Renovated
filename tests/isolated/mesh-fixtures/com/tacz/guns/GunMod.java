package com.tacz.guns;
import org.slf4j.Logger;
import java.util.*;
public class GunMod {
    public static final String MOD_ID = "tacz";
    public static final RecordingLogger LOGGER = new RecordingLogger();
    public static class RecordingLogger implements Logger {
        public final List<String> messages = new ArrayList<>(); public final List<Object[]> args = new ArrayList<>();
        public boolean throwOnInfo;
        @Override public void info(String message,Object... values){if(throwOnInfo)throw new IllegalStateException("fixture logger");messages.add(message);args.add(values);}
        @Override public void warn(String message,Object... values){messages.add(message);args.add(values);}
        @Override public void error(String message,Object... values){messages.add(message);args.add(values);}
        public void reset(){messages.clear();args.clear();throwOnInfo=false;}
    }
}
