package com.tacz.guns.resource.network;
import com.mojang.serialization.Codec;
public enum DataType {
 GUN_DATA, ATTACHMENT_DATA, AMMO_INDEX, GUN_INDEX, ATTACHMENT_INDEX, RECIPES,
 RECIPE_FILTER, ATTACHMENT_TAGS, ALLOW_ATTACHMENT_TAGS, BLOCK_DATA, BLOCK_INDEX,
 ATTACHMENT_VARIANT_DATA, ATTACHMENT_VARIANT_INDEX, SLOT_ADAPTER_DATA, SLOT_ADAPTER_INDEX;
 public static final Codec<DataType> CODEC = new Codec<>();

 /** Extended types sit after BLOCK_INDEX, exactly like the production enum. */
 public boolean needsExtendedSchema() {
  return ordinal() > BLOCK_INDEX.ordinal();
 }
}
