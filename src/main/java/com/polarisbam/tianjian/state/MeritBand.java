package com.polarisbam.tianjian.state;

/**
 * 功德区间：按设计库阈值把内部功德映射到显示用的区间名。
 * Merit band: maps internal merit to the display-only band names from the design thresholds.
 */
public enum MeritBand {
    SWORD_SAINT("剑圣"),
    DECENT("尚可"),
    NEUTRAL("中立"),
    FLAWED("有失"),
    DEMONIZED("入魔");

    private final String displayName;

    MeritBand(String displayName) {
        this.displayName = displayName;
    }

    /** 中文区间名。 / Chinese band name. */
    public String displayName() {
        return displayName;
    }

    /**
     * 按写死的世界观阈值判定区间：到点即算外侧档。
     * Classifies by the hard-coded world thresholds: boundary values belong to the outer band.
     */
    public static MeritBand fromInternal(int internal) {
        if (internal >= 600) {
            return SWORD_SAINT;
        }
        if (internal >= 100) {
            return DECENT;
        }
        if (internal > -100) {
            return NEUTRAL;
        }
        if (internal > -600) {
            return FLAWED;
        }
        return DEMONIZED;
    }
}
