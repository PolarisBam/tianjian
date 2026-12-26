package com.polarisbam.tianjian.state;

import java.util.Locale;

/**
 * 功德刻度：内部整数按 10 倍存，显示时除以 10 保留一位小数。
 * Merit scale: internal integers use tenths; display divides by ten and keeps one decimal.
 */
public final class MeritScale {
    public static final int INTERNAL_MAX = 1000;
    public static final int PER_DISPLAY = 10;

    private MeritScale() {
        // 工具类，不允许实例化。 / Utility class; not instantiable.
    }

    /** 内部整数转显示值。 / Converts an internal integer to its display value. */
    public static double toDisplay(int internal) {
        return internal / (double) PER_DISPLAY;
    }

    /** 显示值转内部整数（四舍五入后夹到 ±1000）。 / Converts a display value to an internal integer (rounded, then clamped to ±1000). */
    public static int toInternal(double display) {
        long rounded = Math.round(display * PER_DISPLAY);
        long clamped = Math.max(-INTERNAL_MAX, Math.min(INTERNAL_MAX, rounded));
        return (int) clamped;
    }

    /** 带符号一位小数的显示文本。 / Signed one-decimal display text. */
    public static String format(int internal) {
        return String.format(Locale.ROOT, "%+.1f", toDisplay(internal));
    }

    /** 内部功德所属区间。 / Band for the given internal merit value. */
    public static MeritBand bandOf(int internal) {
        return MeritBand.fromInternal(internal);
    }
}
