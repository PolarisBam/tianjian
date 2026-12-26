package com.polarisbam.tianjian.combat;

import com.polarisbam.tianjian.api.TianjianAPI;
import com.polarisbam.tianjian.data.SwordData;

/**
 * 满蓄伤害预览：最小、最大与期望的最终伤害（已乘 base、已过夹取）。
 * Full-charge damage preview: minimum, maximum and expected final damage (already multiplied by base and clamped).
 */
public record DamagePreview(double min, double max, double expected) {

    /**
     * 按当前默认公式与夹取配置计算预览；base<=0 或伤害均值<=0 时返回全 0。
     * Computes the preview from the default formula and clamp config; returns all zeros when base<=0 or mean<=0.
     */
    public static DamagePreview of(SwordData data, double base) {
        if (data == null || !(base > 0.0)) {
            return new DamagePreview(0.0, 0.0, 0.0);
        }
        double dmgMin = data.dmgMin();
        double dmgMax = data.dmgMax();
        double mean = (dmgMin + dmgMax) / 2.0;
        if (!(mean > 0.0)) {
            return new DamagePreview(0.0, 0.0, 0.0);
        }

        double rollMin = dmgMin;
        double rollMax = dmgMax;
        // R-015 口径：期望按区间均值 × 倍率展示（不随灵性重加权）；实际随机 roll 仍由 DefaultDamageFormula 的灵性指数塑形。
        // R-015 expectation display: midpoint × grade (not spirit-reweighted); the actual roll stays spirit-shaped in DefaultDamageFormula.
        double grade = data.gradeMultiplier();

        float ratioMin = TianjianAPI.applyClamp((float) (rollMin * grade / mean));
        float ratioMax = TianjianAPI.applyClamp((float) (rollMax * grade / mean));
        float ratioMean = TianjianAPI.applyClamp((float) (mean * grade / mean));
        return new DamagePreview(base * ratioMin, base * ratioMax, base * ratioMean);
    }
}
