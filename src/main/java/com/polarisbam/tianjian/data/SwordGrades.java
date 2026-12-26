package com.polarisbam.tianjian.data;

import java.util.Objects;

/**
 * 五品级 × 仙/魔的数值表；断锋为凡品档 6–10 / 灵性 0，天剑为神品档专属 168–252 / 灵性 100 / swift 8。
 * Grade-by-grade number table for immortal/demonic swords; Broken Edge is the mortal 6–10 / spirit 0 starter
 * and the Heavenly Sword has the unique divine 168–252 / spirit 100 / swift 8 row.
 */
public final class SwordGrades {
    private static final SwordData[] XIAN = {
            grade(0, BladeType.XIAN, 14, 22, 25),
            grade(1, BladeType.XIAN, 33, 51, 45),
            grade(2, BladeType.XIAN, 56, 84, 60),
            grade(3, BladeType.XIAN, 88, 132, 70),
            grade(4, BladeType.XIAN, 140, 210, 85)
    };

    private static final SwordData[] MO = {
            grade(0, BladeType.MO, 17, 27, 0),
            grade(1, BladeType.MO, 38, 58, 10),
            grade(2, BladeType.MO, 63, 100, 20),
            grade(3, BladeType.MO, 100, 150, 30),
            grade(4, BladeType.MO, 152, 228, 45)
    };

    private static final SwordData TIAN_TOP = new SwordData(4, 100, 0, BladeType.TIAN, 0, 0, 0, 0, 8, 0, 0, 0, 168, 252);

    private SwordGrades() {
        // 工具类，不允许实例化。 / Utility class; not instantiable.
    }

    private static SwordData grade(int tier, BladeType bladeType, int dmgMin, int dmgMax, int spirit) {
        return new SwordData(tier, spirit, 0, bladeType, 0, 0, 0, 0,
                SwordTier.fromIndex(tier).swift(), 0, 0, 0, dmgMin, dmgMax).clampSpirit();
    }

    /**
     * 按品级和剑型重算整个 SwordData（区间/灵性/swift 一起重算）。
     * Rebuilds a full SwordData for a grade and blade type, including range, spirit and swift.
     * 天剑（TIAN）在 1–4 档使用天剑专属 168–252 / 灵性 100 / swift 8；0 档返回断锋。
     * Heavenly sword (TIAN) uses its unique 168–252 / spirit 100 / swift 8 row for tiers 1–4; tier 0 is Broken Edge.
     */
    public static SwordData of(int tier, BladeType bladeType) {
        Objects.requireNonNull(bladeType, "bladeType");
        int clampedTier = Math.max(0, Math.min(tier, SwordTier.count() - 1));
        if (bladeType == BladeType.TIAN) {
            if (clampedTier == 0) {
                return SwordData.DEFAULT_BROKEN;
            }
            return withTier(TIAN_TOP, clampedTier);
        }
        return (bladeType == BladeType.XIAN ? XIAN : MO)[clampedTier];
    }

    private static SwordData withTier(SwordData data, int tier) {
        return new SwordData(tier, data.spirit(), data.spiritFloor(), data.bladeType(), data.swordLevel(),
                data.swordHeart(), data.spiritRhyme(), data.edge(), data.swift(), data.guard(),
                data.minForgeTimes(), data.speedForgeTimes(), data.dmgMin(), data.dmgMax()).clampSpirit();
    }
}
