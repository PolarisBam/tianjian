package com.polarisbam.tianjian.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 显示用数字格式化：统一用 HALF_UP，避免二进制浮点把 x.xx5 舍成 x.xx4。
 * Display-number formatting: consistently HALF_UP so binary floating point does not round x.xx5 down.
 */
public final class Fmt {

    private Fmt() {
        // 工具类，不允许实例化。 / Utility class; not instantiable.
    }

    /** 两位小数，HALF_UP。 / Two decimal places, HALF_UP. */
    public static String two(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    /** 一位小数，HALF_UP。 / One decimal place, HALF_UP. */
    public static String one(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).toPlainString();
    }

    /** 一位小数的百分比，整数时去掉 .0（保留既有 tooltip 风格）。 / One-decimal percentage with trailing .0 removed. */
    public static String percent1(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
