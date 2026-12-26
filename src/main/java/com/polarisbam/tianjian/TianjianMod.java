package com.polarisbam.tianjian;

import com.mojang.logging.LogUtils;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

/**
 * 模组主入口。
 * <p>
 * 注意：MODID 必须与三处保持一致——
 * {@code gradle.properties} 的 {@code mod_id}、
 * {@code src/main/templates/META-INF/neoforge.mods.toml} 的 {@code modId}、
 * 以及这里的 {@link #MODID} 常量。
 */
@Mod(TianjianMod.MODID)
public class TianjianMod {

    public static final String MODID = "tianjian";

    public static final Logger LOGGER = LogUtils.getLogger();

    /** 物品注册表：统一登记本模组的物品。 / Item registry: central registration point for this mod's items. */
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    /** 断剑：MVP 的第一件可持有物品，暂无自定义组件与数值。 / Broken sword: the MVP's first holdable item, with no custom components or stats yet. */
    public static final DeferredItem<Item> BROKEN_SWORD = ITEMS.registerSimpleItem("broken_sword");

    public TianjianMod(IEventBus modEventBus, ModContainer modContainer) {
        // 把物品注册表挂到模组事件总线，并把断剑放进原版“战斗”创造模式页签。
        // Attach the item registry to the mod event bus and add the broken sword to the vanilla Combat creative tab.
        ITEMS.register(modEventBus);
        modEventBus.addListener(TianjianMod::onBuildCreativeModeTabContents);

        // 通用配置文件（config/<modid>-common.toml）
        modContainer.registerConfig(ModConfig.Type.COMMON, TianjianConfig.SPEC);

        LOGGER.info("[{}] common setup done", MODID);
    }

    /**
     * 构建创造模式页签内容时调用：只在原版“战斗”页签放入断剑。
     * Called when creative tab contents are built: add the broken sword to the vanilla Combat tab only.
     */
    private static void onBuildCreativeModeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (CreativeModeTabs.COMBAT.equals(event.getTabKey())) {
            event.accept(BROKEN_SWORD.get());
        }
    }
}
