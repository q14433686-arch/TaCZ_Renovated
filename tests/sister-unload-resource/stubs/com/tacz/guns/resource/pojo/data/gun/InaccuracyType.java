package com.tacz.guns.resource.pojo.data.gun;
import java.util.HashMap; import java.util.Map;
public enum InaccuracyType { STAND; public static Map<InaccuracyType,Float> getDefaultInaccuracy(){return new HashMap<>();} }
