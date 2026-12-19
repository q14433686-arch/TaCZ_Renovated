package me.xjqsh.lrtactical.network;
public record ServerMessageShieldFeedback(Kind kind) {
    public enum Kind { BLOCKED, DISABLED }
}
