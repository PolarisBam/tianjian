package com.polarisbam.tianjian.registry;

import com.polarisbam.tianjian.TianjianMod;
import com.polarisbam.tianjian.data.SwordData;
import net.minecraft.core.component.DataComponentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 本模组的数据组件注册入口。
 * Data component registration entry point for this mod.
 */
public final class ModComponents {

    /** 数据组件统一注册表。 / Central registry for data component types. */
    @SuppressWarnings({"deprecation", "removal"}) // 1.21.1 任务指定的 String 重载；资源键重载是后续版本的迁移路径。 / String overload specified for 1.21.1; the resource-key overload is the later migration path.
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(TianjianMod.MODID);

    /** 剑数据组件：同时持久化并网络同步。 / Sword data component: both persistent and network-synchronized. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SwordData>> SWORD_DATA =
            COMPONENTS.registerComponentType("sword_data", builder -> builder
                    .persistent(SwordData.CODEC)
                    .networkSynchronized(SwordData.STREAM_CODEC));

    private ModComponents() {
        // 静态注册表类，不允许实例化。 / Static registry holder; not instantiable.
    }
}
