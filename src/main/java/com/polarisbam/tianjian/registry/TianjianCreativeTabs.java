package com.polarisbam.tianjian.registry;

import com.polarisbam.tianjian.TianjianMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 独立的“天剑”创造页签：按 SwordItems.DEFS 顺序放 12 把剑，图标用天剑物品。
 * Dedicated Tianjian creative tab: all twelve swords in SwordItems.DEFS order, with the Heavenly Sword as its icon.
 */
public final class TianjianCreativeTabs {
    /** 创造页签注册表。 / Creative-mode tab registry. */
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TianjianMod.MODID);

    /** 天剑主页签，registry key 为 tianjian:main。 / Main Tianjian tab, registry key tianjian:main. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = CREATIVE_TABS.register("main", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.tianjian.main"))
                    .icon(() -> new ItemStack(SwordItems.TIAN_SWORD.get()))
                    .displayItems((parameters, output) -> {
                        for (SwordItems.SwordDef def : SwordItems.DEFS) {
                            DeferredItem<Item> item = SwordItems.BY_ID.get(def.id());
                            if (item != null) {
                                output.accept(item.get());
                            }
                        }
                    })
                    .build());

    private TianjianCreativeTabs() {
        // 静态注册表类，不允许实例化。 / Static registry holder; not instantiable.
    }

    /** 把页签注册表挂到模组事件总线。 / Attach the tab registry to the mod event bus. */
    public static void register(IEventBus modEventBus) {
        CREATIVE_TABS.register(modEventBus);
    }
}
