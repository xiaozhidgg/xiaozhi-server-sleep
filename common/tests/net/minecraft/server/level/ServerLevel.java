package net.minecraft.server.level;

import net.minecraft.world.level.GameRules;

public final class ServerLevel {
    private final GameRules rules = new GameRules();
    private long time = 14000;

    public GameRules getGameRules() { return rules; }
    public long getDayTime() { return time; }
    public void setDayTime(long time) { this.time = time; }
}
