package com.polarisbam.tianjian.state;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * 玩家道途：未定、正道、魔道。
 * A player's path: undecided, righteous, or demonic.
 */
public enum SwordPath implements StringRepresentable {
    NONE("none", "未定", "Undecided"),
    RIGHTEOUS("righteous", "正道", "Righteous"),
    DEMONIC("demonic", "魔道", "Demonic");

    /** 以稳定字符串名序列化的 Codec（使用 StringRepresentable）。 / Codec using stable string names (StringRepresentable). */
    public static final Codec<SwordPath> CODEC = StringRepresentable.fromEnum(SwordPath::values);

    /** 网络同步用序号编解码，越界拒绝。 / Ordinal stream codec for syncing; out-of-range ids are rejected. */
    public static final StreamCodec<ByteBuf, SwordPath> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(SwordPath::fromId, SwordPath::ordinal);

    private final String serializedName;
    private final String displayName;
    private final String displayNameEn;

    SwordPath(String serializedName, String displayName, String displayNameEn) {
        this.serializedName = serializedName;
        this.displayName = displayName;
        this.displayNameEn = displayNameEn;
    }

    /** 保存与命令使用的稳定名称。 / Stable name used for saving and commands. */
    @Override
    public String getSerializedName() {
        return serializedName;
    }

    /** 中文显示名（未定 / 正道 / 魔道）。 / Chinese display name (未定 / 正道 / 魔道). */
    public String displayName() {
        return displayName;
    }

    /** English display name. / 英文显示名。 */
    public String displayNameEn() {
        return displayNameEn;
    }

    private static SwordPath fromId(int id) {
        SwordPath[] values = values();
        if (id < 0 || id >= values.length) {
            throw new IllegalArgumentException("Unknown SwordPath id: " + id);
        }
        return values[id];
    }
}
