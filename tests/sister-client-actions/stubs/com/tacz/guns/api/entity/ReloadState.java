package com.tacz.guns.api.entity;
public class ReloadState {
    public boolean reloading;
    public Type getStateType() { return new Type(reloading); }
    public record Type(boolean reloading) { public boolean isReloading() { return reloading; } }
}
