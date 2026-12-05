package com.tacz.guns.api.entity;
public record ReloadState(long value) { public long getCountDown(){return value;} }
