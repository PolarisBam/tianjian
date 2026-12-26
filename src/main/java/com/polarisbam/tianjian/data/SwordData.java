package com.polarisbam.tianjian.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * 剑的成长数据，也是 {@code tianjian:sword_data} 组件的值。
 * Growth data of a sword and the value of the {@code tianjian:sword_data} component.
 */
public record SwordData(
        int tier,
        int spirit,
        int spiritFloor,
        BladeType bladeType,
        int swordLevel,
        int swordHeart,
        int spiritRhyme,
        int edge,
        int swift,
        int guard,
        int minForgeTimes,
        int speedForgeTimes,
        int dmgMin,
        int dmgMax) {

    /** 全部 14 个字段均持久化的 Codec；dmgMin/dmgMax 缺省时补 6/10 兼容 R-003 存档。 / Codec that persists all 14 fields; dmgMin/dmgMax default to 6/10 so R-003 saves still decode. */
    public static final Codec<SwordData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            // R-016 旧 15 档等距映射（0–2→0 / 3–5→1 / 6–8→2 / 9–11→3 / 12–14→4）；
            // 新写入使用旧刻度代表值 0,3,6,9,12，decode 才能无损回到 0–4。（若 encode 原样写 0–4，重载会被再次映射）
            // R-016 equidistant 15→5 mapping; new writes store canonical old-scale representatives (0,3,6,9,12)
            // so decode round-trips losslessly (identity encode would remap new 0–4 values on reload).
            Codec.INT.xmap(t -> Mth.clamp(t * SwordTier.count() / 15, 0, SwordTier.count() - 1),
                            t -> t * 15 / SwordTier.count())
                    .fieldOf("tier").forGetter(SwordData::tier),
            Codec.intRange(0, 100).fieldOf("spirit").forGetter(SwordData::spirit),
            Codec.intRange(0, 100).fieldOf("spiritFloor").forGetter(SwordData::spiritFloor),
            BladeType.CODEC.fieldOf("bladeType").forGetter(SwordData::bladeType),
            Codec.intRange(0, 50).fieldOf("swordLevel").forGetter(SwordData::swordLevel),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("swordHeart").forGetter(SwordData::swordHeart),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("spiritRhyme").forGetter(SwordData::spiritRhyme),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("edge").forGetter(SwordData::edge),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("swift").forGetter(SwordData::swift),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("guard").forGetter(SwordData::guard),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("minForgeTimes").forGetter(SwordData::minForgeTimes),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("speedForgeTimes").forGetter(SwordData::speedForgeTimes),
            Codec.intRange(1, 1000).optionalFieldOf("dmgMin", 6).forGetter(SwordData::dmgMin),
            Codec.intRange(1, 1000).optionalFieldOf("dmgMax", 10).forGetter(SwordData::dmgMax)
    ).apply(instance, SwordData::new));

    /** 默认断剑：除伤害区间 6/10 外全 0，剑型为天剑。 / Default broken sword: all zeros except damage range 6/10, blade type TIAN. */
    public static final SwordData DEFAULT_BROKEN = new SwordData(0, 0, 0, BladeType.TIAN, 0, 0, 0, 0, 0, 0, 0, 0, 6, 10);

    // 1.21.1 的 StreamCodec.composite 最多 6 个字段，用前段、后段与区间段拼出 14 字段；
    // 网络字段顺序仍与 record 参数顺序逐项一致。
    // 1.21.1's StreamCodec.composite supports up to 6 fields, so use a head, a tail and a damage-range part for all 14;
    // the network field order still matches the record component order exactly.
    private static final StreamCodec<RegistryFriendlyByteBuf, Head> HEAD_STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Head::tier,
            ByteBufCodecs.VAR_INT, Head::spirit,
            ByteBufCodecs.VAR_INT, Head::spiritFloor,
            BladeType.STREAM_CODEC, Head::bladeType,
            ByteBufCodecs.VAR_INT, Head::swordLevel,
            ByteBufCodecs.VAR_INT, Head::swordHeart,
            Head::new);

    private static final StreamCodec<RegistryFriendlyByteBuf, Tail> TAIL_STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Tail::spiritRhyme,
            ByteBufCodecs.VAR_INT, Tail::edge,
            ByteBufCodecs.VAR_INT, Tail::swift,
            ByteBufCodecs.VAR_INT, Tail::guard,
            ByteBufCodecs.VAR_INT, Tail::minForgeTimes,
            ByteBufCodecs.VAR_INT, Tail::speedForgeTimes,
            Tail::new);

    private static final StreamCodec<RegistryFriendlyByteBuf, Damage> DAMAGE_STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Damage::dmgMin,
            ByteBufCodecs.VAR_INT, Damage::dmgMax,
            Damage::new);

    /** 网络同步用：按 record 参数顺序写完全部 14 个字段。 / Network sync: all 14 fields in record-component order. */
    public static final StreamCodec<RegistryFriendlyByteBuf, SwordData> STREAM_CODEC = StreamCodec.composite(
            HEAD_STREAM_CODEC, SwordData::head,
            TAIL_STREAM_CODEC, SwordData::tail,
            DAMAGE_STREAM_CODEC, SwordData::damage,
            SwordData::fromParts);

    /**
     * 按 tier 取品阶倍率；tier 越界夹到 0–4，不把倍率持久化进组件。
     * Grade multiplier derived from tier; out-of-range tiers clamp to 0–4 and no multiplier is stored in the component.
     */
    public float gradeMultiplier() {
        return SwordTier.fromIndex(tier).multiplier();
    }

    /** 品阶中文名，仅用于日志/调试。 / Chinese tier name for logs/debugging only. */
    public String displayName() {
        return SwordTier.fromIndex(tier).displayName();
    }

    /**
     * 返回把灵性夹到 {@code [spiritFloor, 100]} 的新实例。
     * Returns a new instance with spirit clamped to {@code [spiritFloor, 100]}.
     */
    public SwordData clampSpirit() {
        int clampedSpirit = Math.max(spiritFloor, Math.min(spirit, 100));
        return new SwordData(tier, clampedSpirit, spiritFloor, bladeType, swordLevel, swordHeart,
                spiritRhyme, edge, swift, guard, minForgeTimes, speedForgeTimes, dmgMin, dmgMax);
    }

    /**
     * R-016：只替换基础五项（tier / dmgMin / dmgMax / spirit / swift），其余成长字段原样保留。
     * R-016: replaces only the five base fields (tier / dmgMin / dmgMax / spirit / swift); growth fields stay untouched.
     */
    public SwordData withBase(int tier, int dmgMin, int dmgMax, int spirit, int swift) {
        int floor = Math.min(spiritFloor, spirit);
        return new SwordData(tier, spirit, floor, bladeType, swordLevel, swordHeart,
                spiritRhyme, edge, swift, guard, minForgeTimes, speedForgeTimes, dmgMin, dmgMax);
    }

    /** R-017：设置灵性下限并把下限夹到当前 spirit，始终维持 spiritFloor <= spirit。 / Sets the spirit floor, clamped to current spirit so the invariant always holds. */
    public SwordData withSpiritFloor(int newFloor) {
        int floor = Math.max(0, Math.min(newFloor, spirit));
        return new SwordData(tier, spirit, floor, bladeType, swordLevel, swordHeart,
                spiritRhyme, edge, swift, guard, minForgeTimes, speedForgeTimes, dmgMin, dmgMax).clampSpirit();
    }

    /**
     * 任一字越界返回 false；{@code spirit < spiritFloor} 也视为越界。
     * Returns false if any field is out of range; {@code spirit < spiritFloor} is also invalid.
     */
    public boolean isValid() {
        return tier >= 0 && tier <= SwordTier.count() - 1
                && spirit >= 0 && spirit <= 100
                && spiritFloor >= 0 && spiritFloor <= 100
                && bladeType != null
                && swordLevel >= 0 && swordLevel <= 50
                && swordHeart >= 0
                && spiritRhyme >= 0
                && edge >= 0
                && swift >= 0
                && guard >= 0
                && minForgeTimes >= 0
                && speedForgeTimes >= 0
                && dmgMin >= 1 && dmgMin <= 1000
                && dmgMax >= 1 && dmgMax <= 1000
                && dmgMin <= dmgMax
                && spirit >= spiritFloor;
    }

    private Head head() {
        return new Head(tier, spirit, spiritFloor, bladeType, swordLevel, swordHeart);
    }

    private Tail tail() {
        return new Tail(spiritRhyme, edge, swift, guard, minForgeTimes, speedForgeTimes);
    }

    private Damage damage() {
        return new Damage(dmgMin, dmgMax);
    }

    private static SwordData fromParts(Head head, Tail tail, Damage damage) {
        return new SwordData(
                head.tier(), head.spirit(), head.spiritFloor(), head.bladeType(), head.swordLevel(), head.swordHeart(),
                tail.spiritRhyme(), tail.edge(), tail.swift(), tail.guard(), tail.minForgeTimes(), tail.speedForgeTimes(),
                damage.dmgMin(), damage.dmgMax()).clampSpirit();
    }

    /** 前 6 个字段的传输中间体。 / Transport carrier for the first 6 fields. */
    private record Head(int tier, int spirit, int spiritFloor, BladeType bladeType, int swordLevel, int swordHeart) {}

    /** 后 6 个字段的传输中间体。 / Transport carrier for the last 6 fields. */
    private record Tail(int spiritRhyme, int edge, int swift, int guard, int minForgeTimes, int speedForgeTimes) {}

    /** 伤害区间两字段的传输中间体。 / Transport carrier for the two damage range fields. */
    private record Damage(int dmgMin, int dmgMax) {}
}
