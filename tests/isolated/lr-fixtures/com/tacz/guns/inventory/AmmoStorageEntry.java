package com.tacz.guns.inventory;

/** Client-side entry shape only; no ItemStack codec or server storage is modeled. */
public record AmmoStorageEntry(int id, String sample) { }
