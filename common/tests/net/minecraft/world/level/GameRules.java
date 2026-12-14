package net.minecraft.world.level;

public final class GameRules {
    public static final String RULE_DAYLIGHT = "doDaylightCycle";
    public boolean daylight = true;

    public boolean getBoolean(String rule) {
        assert RULE_DAYLIGHT.equals(rule);
        return daylight;
    }
}
