package com.polarisbam.tianjian.combat;

import com.polarisbam.tianjian.data.SwordData;
import net.minecraft.util.RandomSource;

/**
 * 可替换的伤害公式。
 * Replaceable damage formula.
 */
public interface DamageFormula {
    /** 公式 id，用于 /reload 后的日志与注册覆盖。 / Formula id, used for logging and override. */
    String id();

    /**
     * 计算"目标伤害 / 引擎基准"的比值，并带回本次随机数 u。
     * Computes the ratio of target damage to the engine baseline damage and returns the random roll u.
     *
     * @param data   剑数据组件 / sword data component
     * @param random 随机源（服务端）/ random source (server side)
     * @return ratio（未乘 base 的系数）与 u / ratio before multiplying by base, plus u
     */
    Result ratio(SwordData data, RandomSource random);

    /** 公式返回的比值与随机数。 / Ratio and random roll returned by a formula. */
    record Result(float ratio, float u) {
    }
}
