package com.polarisbam.tianjian;

import com.mojang.logging.LogUtils;
import com.polarisbam.tianjian.combat.DamageChain;
import com.polarisbam.tianjian.combat.KillMeritHook;
import com.polarisbam.tianjian.command.TianjianCommands;
import com.polarisbam.tianjian.data.SwordData;
import com.polarisbam.tianjian.registry.ModComponents;
import com.polarisbam.tianjian.state.ModAttachments;
import com.polarisbam.tianjian.state.PlayerPathLoginHook;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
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

    /** 断剑攻击力修饰符的固定 ID（1.21.1 的 AttributeModifier 使用 ResourceLocation，不是 UUID）。 / Fixed modifier id for the broken sword (1.21.1 uses ResourceLocation, not UUID). */
    private static final ResourceLocation BROKEN_SWORD_ATTACK_DAMAGE_ID =
            ResourceLocation.fromNamespaceAndPath(MODID, "broken_sword_attack_damage");

    /** 断剑攻速修饰符的固定 ID。 / Fixed modifier id for the broken sword's attack speed. */
    private static final ResourceLocation BROKEN_SWORD_ATTACK_SPEED_ID =
            ResourceLocation.fromNamespaceAndPath(MODID, "broken_sword_attack_speed");

    /**
     * 玩家基础攻击力 1.0 + 断剑修饰符 7.0 = 8.0 引擎基准；最终伤害 = 8.0 × (roll×P/8.0)，满蓄无附魔时正好落回 4.20~7.00。
     * Player base attack damage 1.0 + broken sword modifier 7.0 = 8.0 engine baseline;
     * final damage = 8.0 × (roll×P/8.0), which lands back in 4.20~7.00 at full charge with no enchantments.
     * 用乘算倍率而不是覆盖，是为了不丢掉原版/BC 已算好的伤害，保证兼容。
     * Scaling by a ratio instead of overwriting keeps vanilla/BC-computed damage and preserves compatibility.
     * 本轮先固定攻速 1.6（玩家基础 4.0 − 2.4）；swift（攻速成长）留到后续轮次动态重算。
     * This round pins attack speed to 1.6 (player base 4.0 − 2.4); swift growth will be dynamic in a later round.
     */
    private static final ItemAttributeModifiers BROKEN_SWORD_ATTRIBUTES = ItemAttributeModifiers.builder()
            .add(Attributes.ATTACK_DAMAGE,
                    new AttributeModifier(BROKEN_SWORD_ATTACK_DAMAGE_ID, 7.0, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND)
            .add(Attributes.ATTACK_SPEED,
                    new AttributeModifier(BROKEN_SWORD_ATTACK_SPEED_ID, -2.4, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND)
            .build();
    // TODO(r7+): swift 变化时重算 ATTACK_SPEED 修饰符；dmgMin/dmgMax 变化时重算 ATTACK_DAMAGE 修饰符
    // TODO(r7+): recompute the ATTACK_SPEED modifier when swift changes; recompute the ATTACK_DAMAGE modifier when dmgMin/dmgMax change

    /** 断剑：创建时即带默认剑数据组件；1.21.1 没有 Properties#enchantable，用 BrokenSwordItem 覆写可附魔钩子。 / Broken sword: default sword data attached; 1.21.1 lacks Properties#enchantable, so BrokenSwordItem overrides the enchantability hooks. */
    public static final DeferredItem<Item> BROKEN_SWORD = ITEMS.registerItem(
            "broken_sword",
            properties -> new BrokenSwordItem(properties
                    .stacksTo(1)
                    .component(ModComponents.SWORD_DATA.get(), SwordData.DEFAULT_BROKEN)
                    .attributes(BROKEN_SWORD_ATTRIBUTES)));

    public TianjianMod(IEventBus modEventBus, ModContainer modContainer) {
        // 数据组件注册表先于物品挂到事件总线（注册事件顺序也保证组件先于物品）。
        // Attach the data component registry before items (registry event order also guarantees components before items).
        ModComponents.COMPONENTS.register(modEventBus);
        // 玩家状态 Attachment 注册表（组件之后、物品之前）。
        // Player-state attachment registry (after components, before items).
        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);
        // 把物品注册表挂到模组事件总线，并把断剑放进原版“战斗”创造模式页签。
        // Attach the item registry to the mod event bus and add the broken sword to the vanilla Combat creative tab.
        ITEMS.register(modEventBus);
        modEventBus.addListener(TianjianMod::onBuildCreativeModeTabContents);

        // 游戏总线的受伤前事件：接上第一条伤害链。
        // Pre-damage event on the game bus: hook up the first damage chain.
        NeoForge.EVENT_BUS.addListener(DamageChain::onLivingIncomingDamage);
        // 游戏总线死亡事件：击杀功德/累计击杀记账。
        // Game-bus death event: kill merit and cumulative kill bookkeeping.
        NeoForge.EVENT_BUS.addListener(KillMeritHook::onLivingDeath);
        // 游戏总线命令注册事件：注册 /tianjian stats 与 /tianjian path。
        // Game-bus command registration event: register /tianjian stats and /tianjian path.
        NeoForge.EVENT_BUS.addListener(TianjianCommands::onRegisterCommands);
        // 游戏总线登录事件：未定道时发送服务端聊天提示。
        // Game-bus login event: send the server-side path reminder when no path is set.
        NeoForge.EVENT_BUS.addListener(PlayerPathLoginHook::onPlayerLoggedIn);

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

    /**
     * 断剑物品类。1.21.1 没有 Item.Properties#enchantable / Enchantable 组件，故覆写 Item 的可附魔钩子。
     * Broken sword item. 1.21.1 has no Item.Properties#enchantable / Enchantable component, so override Item's enchantability hooks.
     */
    @SuppressWarnings("deprecation") // 1.21.1 的 getEnchantmentValue() 已过时，但仍被附魔台/附魔逻辑读取。 / Deprecated in 1.21.1 but still read by enchanting logic.
    private static final class BrokenSwordItem extends Item {
        private static final int ENCHANTMENT_VALUE = 10;

        private BrokenSwordItem(Properties properties) {
            super(properties);
        }

        @Override
        public boolean isEnchantable(ItemStack stack) {
            return true;
        }

        @Override
        public int getEnchantmentValue() {
            return ENCHANTMENT_VALUE;
        }

        @Override
        public int getEnchantmentValue(ItemStack stack) {
            return ENCHANTMENT_VALUE;
        }

        @Override
        public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
            // 1.21.1 的 /enchant 还要过 supported_items 标签；断剑尚无剑类标签，用原版铁剑作为“剑类可附魔集合”的判据。
            // The 1.21.1 /enchant command also checks supported_items tags; the broken sword has no sword tag yet,
            // so use a vanilla iron sword as the probe for the set of enchantments a sword can accept.
            return Items.IRON_SWORD.getDefaultInstance().supportsEnchantment(enchantment);
        }
    }
}
