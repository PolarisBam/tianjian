package com.polarisbam.tianjian.combat;

import com.polarisbam.tianjian.TianjianConfig;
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
        double scale = effectiveExponentScale();
        int spirit = Math.max(0, data.spirit());
        float roll = data.dmgMin() + (data.dmgMax() - data.dmgMin())
                * (1.0f - (float) Math.pow(1.0 - u, 1.0 + spirit / scale));
        float mean = (data.dmgMin() + data.dmgMax()) / 2.0f;
        if (mean <= 0.0f) {
            return new Result(0.0f, u);
        }
        float ratio = roll * data.gradeMultiplier() / mean;
        return new Result(ratio, u);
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
