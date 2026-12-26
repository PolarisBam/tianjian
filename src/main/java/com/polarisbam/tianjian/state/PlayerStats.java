package com.polarisbam.tianjian.state;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * 玩家的功德、累计击杀数与道途。
 * A player's merit, cumulative kill count, and path.
 */
public record PlayerStats(int merit, int kills, SwordPath path) {
    public static final PlayerStats DEFAULT = new PlayerStats(0, 0, SwordPath.NONE);
    public static final Codec<PlayerStats> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("merit").forGetter(PlayerStats::merit),
            Codec.INT.fieldOf("kills").forGetter(PlayerStats::kills),
            SwordPath.CODEC.optionalFieldOf("path", SwordPath.NONE).forGetter(PlayerStats::path)
    ).apply(instance, PlayerStats::new));

    /** 只同步 merit、kills、path 三个值。 / Stream codec for syncing only merit, kills and path. */
    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerStats> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PlayerStats::merit,
            ByteBufCodecs.VAR_INT, PlayerStats::kills,
            SwordPath.STREAM_CODEC, PlayerStats::path,
            PlayerStats::new);

    /** 构造时也夹取功德并保护空道途，保证旧存档/直接构造都安全。 / Clamps merit and guards a null path so old saves and direct construction stay safe. */
    public PlayerStats {
        merit = Math.max(-1000, Math.min(1000, merit));
        path = path == null ? SwordPath.NONE : path;
    }

    /** 设置功德并夹到 [-1000, 1000]。 / Sets merit, clamped to [-1000, 1000]. */
    public PlayerStats withMerit(int v) {
        return new PlayerStats(Math.max(-1000, Math.min(1000, v)), kills, path);
    }

    /** 设置累计击杀数。 / Sets the cumulative kill count. */
    public PlayerStats withKills(int v) {
        return new PlayerStats(merit, v, path);
    }

    /** 只替换道途，功德与击杀数不变。 / Replaces only the path, keeping merit and kills. */
    public PlayerStats withPath(SwordPath newPath) {
        return new PlayerStats(merit, kills, newPath);
    }

    /** 加上功德增量并就近夹到 [-1000, 1000]。 / Adds merit delta and clamps it to [-1000, 1000]. */
    public PlayerStats addMerit(int delta) {
        long sum = (long) merit + delta;
        long clamped = Math.max(-1000L, Math.min(1000L, sum));
        return withMerit((int) clamped);
    }

    /** 累计击杀数 +1。 / Increments the cumulative kill count by one. */
    public PlayerStats addKill() {
        return withKills(kills == Integer.MAX_VALUE ? Integer.MAX_VALUE : kills + 1);
    }

    /** 一次记录功德增量与累计击杀 +1，供击杀路径合并同步。 / Records a merit delta and +1 kill together for a single kill-path sync. */
    public PlayerStats addMeritAndKill(int delta) {
        return addMerit(delta).addKill();
    }
}
