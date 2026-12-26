package com.polarisbam.tianjian.api;

import com.mojang.logging.LogUtils;
import com.polarisbam.tianjian.TianjianConfig;
import com.polarisbam.tianjian.combat.DamageFormula;
import com.polarisbam.tianjian.combat.DefaultDamageFormula;
import com.polarisbam.tianjian.data.SwordAttributes;
import com.polarisbam.tianjian.data.SwordData;
import com.polarisbam.tianjian.data.SwordTier;
import com.polarisbam.tianjian.registry.ModComponents;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

/**
 * 天剑对外的服务端 API；不依赖客户端类。
 * Public server-safe API of Tianjian; does not depend on client classes.
 */
public final class TianjianAPI {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** 默认伤害公式 id。 / Default damage formula id. */
    public static final String DEFAULT_FORMULA_ID = DefaultDamageFormula.ID;

    private static final Map<String, DamageFormula> FORMULAS = new LinkedHashMap<>();

    static {
        FORMULAS.put(DEFAULT_FORMULA_ID, new DefaultDamageFormula());
    }

    private TianjianAPI() {
        // 工具类，不允许实例化。 / Utility class; not instantiable.
    }

    /** 读取剑数据组件；无组件返回 null。 / Returns sword data, or null when the component is absent. */
    public static SwordData getSwordData(ItemStack stack) {
        if (stack == null) {
            return null;
        }
        return stack.get(ModComponents.SWORD_DATA.get());
    }

    /** 物品栈是否带剑数据组件。 / Whether the stack carries sword data. */
    public static boolean isSword(ItemStack stack) {
        return getSwordData(stack) != null;
    }

    /**
     * 写入剑数据并按新数据重写属性修饰；只对带剑数据组件的物品栈生效。
     * Writes sword data and rebuilds its attribute modifiers; only works for stacks carrying the sword-data component.
     */
    public static boolean setSwordData(ItemStack stack, SwordData data) {
        if (stack == null || stack.isEmpty() || data == null) {
            return false;
        }
        if (!stack.has(ModComponents.SWORD_DATA.get())) {
            return false;
        }
        stack.set(ModComponents.SWORD_DATA.get(), data);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, SwordAttributes.build(data));
        return true;
    }

    /** 按 tier 取品阶倍率（转发 SwordTier，越界夹到 0–4）。 / Grade multiplier for a tier (forwards to SwordTier, clamped to 0–4). */
    public static float gradeMultiplier(int tier) {
        return SwordTier.fromIndex(tier).multiplier();
    }

    /** 夹取配置的有效状态。 / Effective state of the clamp configuration. */
    public enum ClampState {
        OFF,
        ON,
        INVALID
    }

    /**
     * 校验并返回夹取状态；配置非法时只 WARN 一次。
     * Validates and returns the clamp state; invalid values produce a once-only WARN.
     */
    public static ClampState clampState() {
        if (!TianjianConfig.CLAMP_ENABLED.get()) {
            return ClampState.OFF;
        }
        double lo = TianjianConfig.CLAMP_MIN.get();
        double hi = TianjianConfig.CLAMP_MAX.get();
        if (Double.isNaN(lo) || Double.isNaN(hi) || lo > hi) {
            WarnOnce.warnOnce("damage.clamp", "[tianjian] clampMin/clampMax invalid; clamp disabled");
            return ClampState.INVALID;
        }
        return ClampState.ON;
    }

    /** 夹取当前是否有效。 / Whether clamping is currently effective. */
    public static boolean isClampEffective() {
        return clampState() == ClampState.ON;
    }

    /**
     * 把伤害比值按当前有效的夹取配置夹取；未开启或配置非法时原样返回。
     * Applies the effective clamp configuration to a damage ratio; returns it unchanged when off or invalid.
     */
    public static float applyClamp(float ratio) {
        if (!isClampEffective()) {
            return ratio;
        }
        return (float) Mth.clamp(ratio, TianjianConfig.CLAMP_MIN.get(), TianjianConfig.CLAMP_MAX.get());
    }

    /**
     * 注册（或覆盖同 id 的）伤害公式；null 或空 id 只打 WARN 并忽略。
     * Registers a damage formula, replacing the same id; null or blank ids only WARN and are ignored.
     */
    public static void registerFormula(DamageFormula formula) {
        if (formula == null) {
            LOGGER.warn("[tianjian] ignored formula registration: formula is null");
            return;
        }
        String id = formula.id();
        if (id == null || id.isBlank()) {
            LOGGER.warn("[tianjian] ignored formula registration: formula id is null or blank");
            return;
        }
        synchronized (FORMULAS) {
            DamageFormula previous = FORMULAS.put(id, formula);
            if (previous == null) {
                LOGGER.info("[tianjian] registered damage formula '{}'", id);
            } else {
                LOGGER.info("[tianjian] overrode damage formula '{}'", id);
            }
        }
    }

    /**
     * 返回当前生效的公式；配置缺失或 id 找不到时回落 tianjian:default 并打 WARN。
     * Returns the active formula; falls back to tianjian:default with a WARN when config is missing or the id is unknown.
     */
    public static DamageFormula currentFormula() {
        String id;
        try {
            id = TianjianConfig.DAMAGE_FORMULA_ID.get();
        } catch (RuntimeException e) {
            WarnOnce.warnOnce("formula:read-failed", "[tianjian] failed to read damage.formulaId; falling back to '"
                    + DEFAULT_FORMULA_ID + "'");
            return defaultFormula();
        }
        if (id != null && !id.isBlank()) {
            synchronized (FORMULAS) {
                DamageFormula formula = FORMULAS.get(id);
                if (formula != null) {
                    return formula;
                }
            }
        }
        WarnOnce.warnOnce("formula:not-found:" + String.valueOf(id),
                "[tianjian] damage formula '" + id + "' not found; falling back to '" + DEFAULT_FORMULA_ID + "'");
        return defaultFormula();
    }

    private static DamageFormula defaultFormula() {
        synchronized (FORMULAS) {
            return FORMULAS.get(DEFAULT_FORMULA_ID);
        }
    }
}
