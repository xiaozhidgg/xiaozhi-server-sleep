package com.xiaozhiserversleep.config;

public final class SleepConfig {
    public static SkipMode mode = SkipMode.INSTANT;
    public static int speed = 5;

    public static SkipMode getSkipMode() { return mode; }
    public static int getAccelerateSpeed() { return speed; }
}
