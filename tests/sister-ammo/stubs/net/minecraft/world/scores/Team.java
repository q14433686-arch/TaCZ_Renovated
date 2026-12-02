package net.minecraft.world.scores;
public final class Team {
    public boolean friendlyFire;
    public Team(boolean enabled) { friendlyFire = enabled; }
    public boolean isAlliedTo(Team other) { return this == other; }
    public boolean isAllowFriendlyFire() { return friendlyFire; }
}
