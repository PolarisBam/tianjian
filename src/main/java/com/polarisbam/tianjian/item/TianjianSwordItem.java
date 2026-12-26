package com.polarisbam.tianjian.item;

import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * 天剑通用剑物品类：可附魔，1.21.1 没有 Item.Properties#enchantable，因此覆写 Item 的附魔钩子。
 * Generic Tianjian sword item: enchantable through Item's hooks because 1.21.1 has no Item.Properties#enchantable.
 */
@SuppressWarnings("deprecation") // 1.21.1 的 getEnchantmentValue() 虽已过时，仍被附魔台/附魔逻辑读取。 / Deprecated in 1.21.1 but still read by enchanting logic.
public final class TianjianSwordItem extends Item {
    private static final int ENCHANTMENT_VALUE = 10;

    public TianjianSwordItem(Properties properties) {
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
        // 1.21.1 的 /enchant 还要过 supported_items 标签；剑尚无剑类标签，用原版铁剑作为“剑类可附魔集合”的判据。
        // 1.21.1 /enchant also checks supported_items tags; the custom swords have no sword tag yet,
        // so use a vanilla iron sword as the probe for the set of enchantments a sword can accept.
        return Items.IRON_SWORD.getDefaultInstance().supportsEnchantment(enchantment);
    }
}
