package net.minecraft.server.level;

public record ServerPlayer(boolean isSpectator, boolean deep) {
    public static int checks;

    public boolean isSleepingLongEnough() {
        if (isSpectator) throw new AssertionError("spectator counted");
        checks++;
        return deep;
    }
}
