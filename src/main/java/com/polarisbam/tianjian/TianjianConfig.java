package com.polarisbam.tianjian;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * 通用配置（common）。
 * 生成的配置文件路径：{@code run/config/tianjian-common.toml}
 */
public final class TianjianConfig {

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLE_DEBUG_LOG = BUILDER
            .comment("是否输出调试日志 / Whether to output debug logs")
            .define("enableDebugLog", false);

    public static final ModConfigSpec.ConfigValue<Double> SPIRIT_EXPONENT_SCALE;
    public static final ModConfigSpec.ConfigValue<String> DAMAGE_FORMULA_ID;
    public static final ModConfigSpec.BooleanValue CLAMP_ENABLED;
    public static final ModConfigSpec.ConfigValue<Double> CLAMP_MIN;
    public static final ModConfigSpec.ConfigValue<Double> CLAMP_MAX;
    public static final ModConfigSpec.DoubleValue SPEED_PER_SWIFT;
    public static final ModConfigSpec.DoubleValue MAX_ATTACK_SPEED;
    public static final ModConfigSpec.IntValue INITIAL_MERIT;
    public static final ModConfigSpec.IntValue GAIN_TIER_1;
    public static final ModConfigSpec.IntValue GAIN_TIER_2;
    public static final ModConfigSpec.IntValue GAIN_TIER_3;
    public static final ModConfigSpec.IntValue GAIN_TIER_4;
    public static final ModConfigSpec.IntValue LOSS_PER_TAGGED_KILL;
    public static final ModConfigSpec.BooleanValue ALLOW_PATH_CHANGE;

    static {
        BUILDER.push("spirit");
        SPIRIT_EXPONENT_SCALE = BUILDER
                .comment("灵性指数分母：exponent = 1 + S / scale。 / Spirit exponent denominator: exponent = 1 + S / scale.")
                .define("exponentScale", 50.0);
        BUILDER.pop();

        BUILDER.push("damage");
        DAMAGE_FORMULA_ID = BUILDER
                .comment("当前生效的伤害公式 id。 / Active damage formula id.")
                .define("formulaId", "tianjian:default");
        CLAMP_ENABLED = BUILDER
                .comment("是否把伤害比值夹到 [clampMin, clampMax]。 / Whether to clamp the damage ratio to [clampMin, clampMax].")
                .define("clampEnabled", false);
        CLAMP_MIN = BUILDER
                .comment("伤害比值夹取下限。 / Lower clamp bound for the damage ratio.")
                .define("clampMin", 0.5);
        CLAMP_MAX = BUILDER
                .comment("伤害比值夹取上限。 / Upper clamp bound for the damage ratio.")
                .define("clampMax", 1.3);
        BUILDER.pop();

        BUILDER.push("combat");
        SPEED_PER_SWIFT = BUILDER
                .comment("每点 swift 增加的攻速（次/秒）。 / Attack speed gained per swift point (attacks/sec).")
                .defineInRange("speedPerSwift", 0.05, 0.0, 1.0);
        MAX_ATTACK_SPEED = BUILDER
                .comment("攻速上限（次/秒）；默认 2.0 受原版 invulnerableTime 约束，6.0 为以后自管无敌帧留口。 / Attack speed cap (attacks/sec); default 2.0 is bounded by vanilla invulnerableTime, 6.0 leaves room for future custom i-frames.")
                .defineInRange("maxAttackSpeed", 2.0, 1.6, 6.0);
        BUILDER.pop();

        BUILDER.push("merit");
        INITIAL_MERIT = BUILDER
                .comment("定道时初始功德的绝对值（内部刻度，10 = 显示 1.0；默认 100 = 显示 +10.0；正道加、魔道减）。 / Absolute initial merit when a path is chosen (internal scale, 10 = 1.0 displayed; default 100 = +10.0 displayed; righteous adds, demonic subtracts).")
                .defineInRange("initialMerit", 100, -1000, 1000);
        GAIN_TIER_1 = BUILDER
                .comment("敌对生物分档 1 的功德值（内部刻度，10 = 显示 1.0；默认 2 = 显示 +0.2）。 / Merit value for hostile tier 1 (internal scale, 10 = 1.0 displayed; default 2 = +0.2 displayed).")
                .defineInRange("gainTier1", 2, -1000, 1000);
        GAIN_TIER_2 = BUILDER
                .comment("敌对生物分档 2 的功德值（内部刻度，10 = 显示 1.0；默认 3 = 显示 +0.3）。 / Merit value for hostile tier 2 (internal scale, 10 = 1.0 displayed; default 3 = +0.3 displayed).")
                .defineInRange("gainTier2", 3, -1000, 1000);
        GAIN_TIER_3 = BUILDER
                .comment("敌对生物分档 3 的功德值（内部刻度，10 = 显示 1.0；默认 6 = 显示 +0.6）。 / Merit value for hostile tier 3 (internal scale, 10 = 1.0 displayed; default 6 = +0.6 displayed).")
                .defineInRange("gainTier3", 6, -1000, 1000);
        GAIN_TIER_4 = BUILDER
                .comment("敌对生物分档 4 的功德值（内部刻度，10 = 显示 1.0；默认 10 = 显示 +1.0）。 / Merit value for hostile tier 4 (internal scale, 10 = 1.0 displayed; default 10 = +1.0 displayed).")
                .defineInRange("gainTier4", 10, -1000, 1000);
        LOSS_PER_TAGGED_KILL = BUILDER
                .comment("击杀 merit_loss 标签实体的功德扣除（内部刻度，10 = 显示 1.0；默认 150 = 显示 -15.0）。 / Merit loss per kill of a merit_loss-tagged entity (internal scale, 10 = 1.0 displayed; default 150 = -15.0 displayed).")
                .defineInRange("lossPerTaggedKill", 150, -1000, 1000);
        ALLOW_PATH_CHANGE = BUILDER
                .comment("是否允许已经定道的玩家更改道途（整合包作者开关）。 / Whether players may change an already chosen path (pack-author switch).")
                .define("allowPathChange", false);
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private TianjianConfig() {
    }
}
