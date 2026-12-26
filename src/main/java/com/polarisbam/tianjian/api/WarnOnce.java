package com.polarisbam.tianjian.api;

import com.mojang.logging.LogUtils;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;

/**
 * 同一 key 的 WARN 只输出一次，避免配置写错时刷满日志。
 * Emits each WARN key only once, avoiding log spam when a config value is wrong.
 */
public final class WarnOnce {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<String> WARNED_KEYS = ConcurrentHashMap.newKeySet();

    private WarnOnce() {
        // 工具类，不允许实例化。 / Utility class; not instantiable.
    }

    /**
     * 同一 key 只打一次 WARN。
     * Logs a WARN only once for the same key.
     */
    public static void warnOnce(String key, String message) {
        if (WARNED_KEYS.add(key)) {
            LOGGER.warn(message);
        }
    }

    /**
     * 同一 key 只打一次 INFO。
     * Logs an INFO only once for the same key.
     */
    public static void infoOnce(String key, String message) {
        if (WARNED_KEYS.add(key)) {
            LOGGER.info(message);
        }
    }
}
