package com.polarisbam.tianjian.state;

import com.polarisbam.tianjian.TianjianMod;
import com.polarisbam.tianjian.TianjianConfig;
import java.util.Locale;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * 玩家状态 Attachment 注册与读写便捷方法。
 * Registry and convenience accessors for player-state attachments.
 */
public final class ModAttachments {

    /** Attachment 类型注册表。 / Registry for attachment types. */
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, TianjianMod.MODID);

    /** 玩家功德/击杀数据：可序列化并跨死亡保留。 / Player merit/kills data: serializable and copied on death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PlayerStats>> PLAYER_STATS =
            ATTACHMENT_TYPES.register("player_stats", () -> AttachmentType.builder(() -> PlayerStats.DEFAULT)
                    .serialize(PlayerStats.CODEC)
                    .sync(PlayerStats.STREAM_CODEC)
                    .copyOnDeath()
                    .build());

    private ModAttachments() {
        // 工具类，不允许实例化。 / Utility class; not instantiable.
    }

    /** 读取玩家状态；客户端读取服务端同步来的副本，无数据时返回默认值。 / Returns player stats; the client reads the synced copy, or the default when absent. */
    public static PlayerStats getStats(Player player) {
        if (player == null) {
            return PlayerStats.DEFAULT;
        }
        return player.getData(PLAYER_STATS.get());
    }

    /** 读取功德；客户端读同步副本，无数据为默认值。 / Returns merit; the client reads the synced copy, or the default when absent. */
    public static int getMerit(Player player) {
        return getStats(player).merit();
    }

    /** 读取道途；客户端读同步副本，无数据为未定。 / Returns the path; the client reads the synced copy, or NONE when absent. */
    public static SwordPath getPath(Player player) {
        return getStats(player).path();
    }

    /** 设定道途的结果，由命令层转换为提示。 / Result of setting a path, mapped to messages by the command layer. */
    public enum PathSetResult {
        INITIALIZED(true),
        CHANGED(true),
        ALREADY_SET(false),
        CHANGE_DISABLED(false),
        INVALID(false);

        private final boolean success;

        PathSetResult(boolean success) {
            this.success = success;
        }

        /** 是否成功。 / Whether the path was set successfully. */
        public boolean success() {
            return success;
        }
    }

    /**
     * 道途只可设一次；allowPathChange 打开时允许改道，且只在原 path 为 NONE 时初始化功德。
     * Path can be set once; allowPathChange permits changes, and merit is initialized only when the old path was NONE.
     */
    public static PathSetResult setPath(Player player, SwordPath path) {
        if (player == null || path == null || path == SwordPath.NONE || player.level().isClientSide()) {
            return PathSetResult.INVALID;
        }
        PlayerStats stats = getStats(player);
        SwordPath oldPath = stats.path();
        if (oldPath == path) {
            return PathSetResult.ALREADY_SET;
        }
        if (oldPath != SwordPath.NONE && !TianjianConfig.ALLOW_PATH_CHANGE.get()) {
            return PathSetResult.CHANGE_DISABLED;
        }

        PlayerStats updated;
        if (oldPath == SwordPath.NONE) {
            int oldMerit = stats.merit();
            int initial = path == SwordPath.RIGHTEOUS
                    ? TianjianConfig.INITIAL_MERIT.get()
                    : -TianjianConfig.INITIAL_MERIT.get();
            updated = stats.withMerit(0).addMerit(initial).withPath(path);
            if (oldMerit != 0) {
                TianjianMod.LOGGER.info(String.format(Locale.ROOT,
                        "[tianjian] path set to %s, merit reset %d -> %d (%s -> %s)",
                        path.name(), oldMerit, updated.merit(),
                        MeritScale.format(oldMerit), MeritScale.format(updated.merit())));
            }
        } else {
            updated = stats.withPath(path);
        }
        player.setData(PLAYER_STATS.get(), updated);
        return oldPath == SwordPath.NONE ? PathSetResult.INITIALIZED : PathSetResult.CHANGED;
    }

    /** 服务端给玩家加功德（就近夹取）；客户端调用直接忽略。 / Adds merit server-side (clamped); no-op on the client. */
    public static void addMerit(Player player, int delta) {
        if (player == null || player.level().isClientSide()) {
            return;
        }
        player.setData(PLAYER_STATS.get(), getStats(player).addMerit(delta));
    }

    /** 服务端给玩家累计击杀 +1；客户端调用直接忽略。 / Increments kills server-side; no-op on the client. */
    public static void addKill(Player player) {
        if (player == null || player.level().isClientSide()) {
            return;
        }
        player.setData(PLAYER_STATS.get(), getStats(player).addKill());
    }

    /** 服务端一次 setData 同时完成 merit + delta 与 kills +1；客户端调用忽略。 / Applies merit delta and kills +1 with one server-side setData; no-op on the client. */
    public static void addMeritAndKill(Player player, int delta) {
        if (player == null || player.level().isClientSide()) {
            return;
        }
        player.setData(PLAYER_STATS.get(), getStats(player).addMeritAndKill(delta));
    }
}
