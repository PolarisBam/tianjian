package com.polarisbam.tianjian.command;

/**
 * 训练木桩的共享标识：tag 是新建木桩的唯一判据，名字只为兼容 R-017 之前的旧木桩。
 * Shared dummy identifiers: the tag is authoritative for new dummies; the name is only a legacy fallback for pre-R-017 dummies.
 */
public final class TianjianTags {
    /** 新建训练木桩的持久化 tag。 / Persistent tag for newly spawned training dummies. */
    public static final String DUMMY = "tianjian_dummy";
    /** 旧版无 tag 木桩的名字兜底。 / Legacy name fallback for old untagged dummies. */
    public static final String DUMMY_NAME = "训练木桩";

    private TianjianTags() {
        // 常量类，不允许实例化。 / Constant holder; not instantiable.
    }
}
