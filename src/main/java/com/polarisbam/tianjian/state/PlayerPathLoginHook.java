package com.polarisbam.tianjian.state;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 玩家登录时，在服务端对未定道的玩家发送一行提示。
 * Sends a one-line reminder server-side to players with no path yet.
 */
public final class PlayerPathLoginHook {

    private PlayerPathLoginHook() {
        // 工具类，不允许实例化。 / Utility class; not instantiable.
    }

    /**
     * 只处理服务端玩家，客户端不读取 Attachment。
     * Handles only server-side players; the client never reads the attachment.
     */
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (ModAttachments.getPath(player) == SwordPath.NONE) {
            player.sendSystemMessage(Component.literal("你尚未定道：/tianjian path righteous 或 demonic"));
        }
    }
}
