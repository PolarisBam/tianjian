package com.polarisbam.tianjian.data;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * 剑型：天剑 / 仙剑 / 魔剑。
 * Blade type: heavenly / immortal / demonic sword.
 */
public enum BladeType implements StringRepresentable {
    /** 天剑。 / Heavenly sword. */
    TIAN("tian"),
    /** 仙剑。 / Immortal sword. */
    XIAN("xian"),
    /** 魔剑。 / Demonic sword. */
    MO("mo");

    /** 持久化用的字符串 Codec。 / String codec used for persistence. */
    public static final Codec<BladeType> CODEC = StringRepresentable.fromEnum(BladeType::values);

    /** 网络同步按序号映射，序号越界直接报错。 / Network sync maps by ordinal and rejects out-of-range ids. */
    public static final StreamCodec<ByteBuf, BladeType> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(BladeType::fromId, BladeType::ordinal);

    private final String serializedName;

    BladeType(String serializedName) {
        this.serializedName = serializedName;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }

    /** 中文剑型名（天剑 / 仙剑 / 魔剑）。 / Chinese blade-type name (天剑 / 仙剑 / 魔剑). */
    public String displayName() {
        return switch (this) {
            case TIAN -> "天剑";
            case XIAN -> "仙剑";
            case MO -> "魔剑";
        };
    }

    /**
     * 把网络序号还原成剑型；越界抛出异常，不返回错误的枚举值。
     * Restore a blade type from its network ordinal; out-of-range ids throw instead of returning a wrong enum.
     */
    private static BladeType fromId(int id) {
        BladeType[] values = values();
        if (id < 0 || id >= values.length) {
            throw new IllegalArgumentException("Unknown BladeType id: " + id);
        }
        return values[id];
    }
}
