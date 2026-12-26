package com.polarisbam.tianjian.combat;

import com.polarisbam.tianjian.api.TianjianAPI;
import com.polarisbam.tianjian.data.SwordData;

/**
 * 满蓄伤害预览：最小、最大、区间中点与真实期望四值（均已乘 base、已过 clamp）。
 * Full-charge damage preview: minimum, maximum, interval midpoint and true expectation (all multiplied by base and clamped).
 */
public record DamagePreview(double min, double max, double midpoint, double expected) {

    /**
     * 按当前默认公式与夹取配置计算预览；base<=0 或伤害均值<=0 时返回全 0。
     * Computes the preview from the default formula and clamp config; returns all zeros when base<=0 or mean<=0.
     */
    public static DamagePreview of(SwordData data, double base) {
        if (data == null || !(base > 0.0)) {
            return new DamagePreview(0.0, 0.0, 0.0, 0.0);
        }
        double dmgMin = data.dmgMin();
        double dmgMax = data.dmgMax();
        double mean = (dmgMin + dmgMax) / 2.0;
        if (!(mean > 0.0)) {
            return new DamagePreview(0.0, 0.0, 0.0, 0.0);
        }

        double rollMin = dmgMin;
        double rollMax = dmgMax;
        double grade = data.gradeMultiplier();
        float ratioMin = TianjianAPI.applyClamp((float) (rollMin * grade / mean));
        float ratioMax = TianjianAPI.applyClamp((float) (rollMax * grade / mean));
        // 中点：区间中点 × 倍率（R-015 的 399.00）；期望：与随机公式共用 DefaultDamageFormula.expectedRatio（438.90）。
        // Midpoint: interval middle × grade (the old 399.00); expectation: DefaultDamageFormula.expectedRatio (438.90).
        float ratioMidpoint = TianjianAPI.applyClamp((float) (mean * grade / mean));
        double expectedRatio = DefaultDamageFormula.expectedRatio(data);
        return new DamagePreview(base * ratioMin, base * ratioMax, base * ratioMidpoint, base * expectedRatio);
    }
}
