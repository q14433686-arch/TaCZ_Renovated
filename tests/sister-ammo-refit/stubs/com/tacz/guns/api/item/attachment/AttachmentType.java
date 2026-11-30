package com.tacz.guns.api.item.attachment; import com.mojang.serialization.Codec;
public enum AttachmentType { NONE, EXTENDED_MAG, SCOPE; public static final Codec<AttachmentType> CODEC=new Codec<>(); }
