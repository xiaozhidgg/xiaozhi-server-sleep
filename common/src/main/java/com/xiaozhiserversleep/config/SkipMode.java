package com.xiaozhiserversleep.config;

public enum SkipMode {
    INSTANT,
    ACCELERATE;

    public static SkipMode byName(String name) {
        for (SkipMode m : values()) {
            if (m.name().equalsIgnoreCase(name)) {
                return m;
            }
        }
        return null;
    }
}
