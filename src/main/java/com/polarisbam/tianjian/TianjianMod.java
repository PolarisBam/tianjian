package com.polarisbam.tianjian;

import com.mojang.logging.LogUtils;
import com.polarisbam.tianjian.combat.DamageChain;
import com.polarisbam.tianjian.combat.KillMeritHook;
import com.polarisbam.tianjian.command.TianjianCommands;
import com.polarisbam.tianjian.registry.ModComponents;
import com.polarisbam.tianjian.registry.SwordItems;
import com.polarisbam.tianjian.state.ModAttachments;
import com.polarisbam.tianjian.state.PlayerPathLoginHook;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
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

    /** 断锋的兼容常量（历史常量名为 BROKEN_SWORD；物品 id 仍是 broken_sword）。 / Compatibility alias for Broken Edge (legacy name BROKEN_SWORD; item id remains broken_sword). */
    public static final DeferredItem<Item> BROKEN_SWORD = SwordItems.BROKEN_SWORD;

    public TianjianMod(IEventBus modEventBus, ModContainer modContainer) {
        // 数据组件注册表先于物品挂到事件总线（注册事件顺序也保证组件先于物品）。
        // Attach the data component registry before items (registry event order also guarantees components before items).
        ModComponents.COMPONENTS.register(modEventBus);
        // 玩家状态 Attachment 注册表（组件之后、物品之前）。
        // Player-state attachment registry (after components, before items).
        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);
        // 十二把剑的物品注册表（一张表镜像注册），并把它们放进原版“战斗”创造模式页签。
        // Attach the twelve-sword item registry and add all of them to the vanilla Combat creative tab.
        SwordItems.register(modEventBus);
        modEventBus.addListener(TianjianMod::onBuildCreativeModeTabContents);

        // 游戏总线的受伤前事件：接上第一条伤害链。
        // Pre-damage event on the game bus: hook up the first damage chain.
        NeoForge.EVENT_BUS.addListener(DamageChain::onLivingIncomingDamage);
        // 游戏总线死亡事件：击杀功德/累计击杀记账。
        // Game-bus death event: kill merit and cumulative kill bookkeeping.
        NeoForge.EVENT_BUS.addListener(KillMeritHook::onLivingDeath);
        // 游戏总线命令注册事件：注册 /tianjian stats、path 与 set。
        // Game-bus command registration event: register /tianjian stats, path and set.
        NeoForge.EVENT_BUS.addListener(TianjianCommands::onRegisterCommands);
        // 游戏总线登录事件：未定道时发送服务端聊天提示。
        // Game-bus login event: send the server-side path reminder when no path is set.
        NeoForge.EVENT_BUS.addListener(PlayerPathLoginHook::onPlayerLoggedIn);

        // 通用配置文件（config/<modid>-common.toml）
        modContainer.registerConfig(ModConfig.Type.COMMON, TianjianConfig.SPEC);

        LOGGER.info("[{}] common setup done", MODID);
    }

    /**
     * 构建创造模式页签内容时调用：把十二把剑全部放入原版“战斗”页签。
     * Called when creative tab contents are built: add all twelve swords to the vanilla Combat tab.
     */
    private static void onBuildCreativeModeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (CreativeModeTabs.COMBAT.equals(event.getTabKey())) {
            for (DeferredItem<Item> item : SwordItems.ALL) {
                event.accept(item.get());
            }
        }
    }
}
