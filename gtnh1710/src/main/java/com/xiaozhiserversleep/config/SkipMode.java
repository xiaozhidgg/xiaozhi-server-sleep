package com.xiaozhiserversleep.config;

public enum SkipMode {
    /** 达到比例后立刻跳到下一个黎明（与原版一致的收尾：唤醒玩家 + 清雨）。 */
    INSTANT,
    /** 达到比例后把时间一格一格快进到黎明。 */
    ACCELERATE;

    public static SkipMode byName(String name) {
        if (name == null) {
            return null;
        }
        for (SkipMode mode : values()) {
            if (mode.name().equalsIgnoreCase(name)) {
                return mode;
            }
        }
        return null;
    }
}
