package com.polarisbam.tianjian.combat;

import com.polarisbam.tianjian.TianjianConfig;
import com.polarisbam.tianjian.api.TianjianAPI;
import com.polarisbam.tianjian.api.WarnOnce;
import com.polarisbam.tianjian.data.SwordData;
import net.minecraft.util.RandomSource;

/**
 * 默认伤害公式：灵性控概率的区间随机 × 品阶倍率。
 * Default damage formula: spirit-shaped random interval × grade multiplier.
 */
public final class DefaultDamageFormula implements DamageFormula {
    public static final String ID = "tianjian:default";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Result ratio(SwordData data, RandomSource random) {
        float u = random.nextFloat();
        float roll = data.dmgMin() + (data.dmgMax() - data.dmgMin())
                * (1.0f - (float) Math.pow(1.0 - u, exponentFor(data)));
        float mean = (data.dmgMin() + data.dmgMax()) / 2.0f;
        if (mean <= 0.0f) {
            return new Result(0.0f, u);
        }
        float ratio = roll * data.gradeMultiplier() / mean;
        return new Result(ratio, u);
    }

    /** 灵性指数 k = 1 + max(0, spirit) / exponentScale；ratio() 与 expectedRatio() 共用这一份。 / Shared k for both the random roll and its expected value. */
    private static double exponentFor(SwordData data) {
        return 1.0 + Math.max(0, data.spirit()) / effectiveExponentScale();
    }

    /**
     * 期望比值：与 {@link #ratio(SwordData, RandomSource)} 使用同一个 k 与同一套夹取（先求 E[roll]，再乘品级倍率/中点均值，最后过 applyClamp）。
     * Expected ratio: shares the same k and clamp as {@link #ratio(SwordData, RandomSource)}
     * (E[roll] × grade / midpoint mean, then applyClamp).
     */
    public static double expectedRatio(SwordData data) {
        double min = data.dmgMin();
        double max = data.dmgMax();
        double mean = (min + max) / 2.0;
        if (!(mean > 0.0)) {
            return 0.0;
        }
        double k = exponentFor(data);
        double expectedRoll = min + (max - min) * k / (k + 1.0);
        return TianjianAPI.applyClamp((float) (expectedRoll * data.gradeMultiplier() / mean));
    }

    /**
     * 读取并校验灵性指数分母；0、负数、NaN、Inf 回落到 50.0，同一 key 只 WARN 一次。
     * Reads and validates the spirit exponent scale; 0, negative, NaN or Inf falls back to 50.0 with a once-per-key WARN.
     */
    public static double effectiveExponentScale() {
        double scale = TianjianConfig.SPIRIT_EXPONENT_SCALE.get();
        if (!(scale > 0.0) || Double.isInfinite(scale)) {
            scale = 50.0;
            WarnOnce.warnOnce("spirit.exponentScale", "[tianjian] spirit.exponentScale must be > 0; using 50.0");
        }
        return scale;
    }
}
