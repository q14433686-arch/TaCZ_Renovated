package com.tacz.guns.resource.network;
import com.mojang.serialization.Codec;
public enum DataType { GUN_DATA; public static final Codec<DataType> CODEC = new Codec<>(); }
