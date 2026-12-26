package com.polarisbam.tianjian.data;

/**
 * 五个品级及其伤害倍率、swift 基准（tier 0–4）。
 * The five sword grades with their damage multipliers and base swift values (tier 0–4).
 */
public enum SwordTier {
    MORTAL("凡品", "Mortal", 1.00f, 0),
    FINE("良品", "Fine", 1.15f, 2),
    SPIRIT("灵品", "Spirit", 1.35f, 4),
    TREASURE("宝品", "Treasure", 1.60f, 5),
    DIVINE("神品", "Divine", 1.90f, 7);

    private static final SwordTier[] VALUES = values();

    private final String displayName;
    private final String displayNameEn;
    private final float multiplier;
    private final int swift;

    SwordTier(String displayName, String displayNameEn, float multiplier, int swift) {
        this.displayName = displayName;
        this.displayNameEn = displayNameEn;
        this.multiplier = multiplier;
        this.swift = swift;
    }

    /** 中文品级名（凡品/良品/灵品/宝品/神品）。 / Chinese grade name. */
    public String displayName() {
        return displayName;
    }

    /** 英文品级名（Mortal/Fine/Spirit/Treasure/Divine）。 / English grade name. */
    public String displayNameEn() {
        return displayNameEn;
    }

    /** 品级伤害倍率。 / Grade damage multiplier. */
    public float multiplier() {
        return multiplier;
    }

    /** 该品级仙剑/魔剑的基础 swift（天剑固定 8，不取此列）。 / Base swift for immortal/demonic swords; the heavenly sword uses fixed 8 instead. */
    public int swift() {
        return swift;
    }

    /** 品级数量（5）。 / Number of grades (5). */
    public static int count() {
        return VALUES.length;
    }

    /**
     * 按 tier 取品阶；越界夹到 0–4。
     * Looks up a grade by index, clamping out-of-range values to 0–4.
     */
    public static SwordTier fromIndex(int tier) {
        int clamped = Math.max(0, Math.min(tier, VALUES.length - 1));
        return VALUES[clamped];
    }
}
