package com.polarisbam.tianjian.client;

import com.polarisbam.tianjian.TianjianMod;
import com.polarisbam.tianjian.api.TianjianAPI;
import com.polarisbam.tianjian.combat.DamagePreview;
import com.polarisbam.tianjian.data.SwordData;
import com.polarisbam.tianjian.data.SwordTier;
import com.polarisbam.tianjian.state.MeritBand;
import com.polarisbam.tianjian.state.MeritScale;
import com.polarisbam.tianjian.state.ModAttachments;
import com.polarisbam.tianjian.state.PlayerStats;
import com.polarisbam.tianjian.state.SwordPath;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * 客户端剑 tooltip：只对带剑数据组件的物品追加满蓄伤害预览。
 * Client sword tooltip: appends the full-charge damage preview only to items carrying sword data.
 */
@EventBusSubscriber(modid = TianjianMod.MODID, value = Dist.CLIENT)
public final class SwordTooltip {

    private SwordTooltip() {
        // 工具类，不允许实例化。 / Utility class; not instantiable.
    }

    /**
     * 监听物品 tooltip；无实体上下文时只显示品阶与基础字段。
     * Listens to item tooltips; without an entity context only the grade and base fields are shown.
     */
    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        SwordData data = TianjianAPI.getSwordData(event.getItemStack());
        if (data == null) {
            return;
        }

        Player player = event.getEntity();
        var tooltip = event.getToolTip();
        tooltip.add(Component.translatable("tooltip.tianjian.grade",
                        Component.translatable(tierKey(data)),
                        Component.translatable(bladeKey(data)))
                .withStyle(ChatFormatting.WHITE));

        if (player != null) {
            double base = tooltipBase(player, event.getItemStack());
            DamagePreview preview = DamagePreview.of(data, base);
            tooltip.add(Component.translatable("tooltip.tianjian.damage",
                            format(preview.min()), format(preview.max()), format(preview.expected()))
                    .withStyle(ChatFormatting.WHITE));
            String percent = preview.max() > 0.0
                    ? formatPercent(preview.expected() / preview.max() * 100.0)
                    : "-";
            tooltip.add(Component.translatable("tooltip.tianjian.spirit", data.spirit(), percent)
                    .withStyle(ChatFormatting.GRAY));
        }

        tooltip.add(Component.translatable("tooltip.tianjian.stats",
                        data.swordHeart(), data.spiritRhyme(), data.edge(), data.swift(), data.guard())
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.tianjian.forged",
                        data.minForgeTimes(), data.speedForgeTimes())
                .withStyle(ChatFormatting.GRAY));

        if (player != null) {
            PlayerStats stats = ModAttachments.getStats(player);
            if (!PlayerStats.DEFAULT.equals(stats)) {
                tooltip.add(Component.translatable("tooltip.tianjian.merit",
                                MeritScale.format(stats.merit()),
                                Component.translatable(bandKey(MeritScale.bandOf(stats.merit()))),
                                Component.translatable(pathKey(stats.path())))
                        .withStyle(ChatFormatting.GRAY));
            }
            tooltip.add(Component.translatable("tooltip.tianjian.note")
                    .withStyle(style -> style.withColor(ChatFormatting.DARK_GRAY).withItalic(true)));
            if (!event.getItemStack().getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty()) {
                tooltip.add(Component.translatable("tooltip.tianjian.enchant_note")
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
        }
    }

    private static String tierKey(SwordData data) {
        return "tooltip.tianjian.tier." + SwordTier.fromIndex(data.tier()).name().toLowerCase(Locale.ROOT);
    }

    private static String bladeKey(SwordData data) {
        return "tooltip.tianjian.blade." + data.bladeType().getSerializedName();
    }

    private static String bandKey(MeritBand band) {
        return "tooltip.tianjian.band." + band.name().toLowerCase(Locale.ROOT);
    }

    private static String pathKey(SwordPath path) {
        return "tooltip.tianjian.path." + path.getSerializedName();
    }

    /**
     * 客户端属性不含待查看物品的主手修饰，按原版 AttributeInstance 顺序补 ADD_VALUE、MULTIPLIED_BASE、MULTIPLIED_TOTAL。
     * The client attribute omits the hovered item's mainhand modifiers; add ADD_VALUE, MULTIPLIED_BASE and MULTIPLIED_TOTAL in vanilla order.
     */
    private static double tooltipBase(Player player, ItemStack stack) {
        double base = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        final double[] additive = {0.0};
        final double[] multipliedBase = {0.0};
        final double[] multipliedTotal = {1.0};
        stack.forEachModifier(EquipmentSlotGroup.MAINHAND, (attribute, modifier) -> {
            if (attribute.value() != Attributes.ATTACK_DAMAGE.value()) {
                return;
            }
            switch (modifier.operation()) {
                case ADD_VALUE -> additive[0] += modifier.amount();
                case ADD_MULTIPLIED_BASE -> multipliedBase[0] += modifier.amount();
                case ADD_MULTIPLIED_TOTAL -> multipliedTotal[0] *= 1.0 + modifier.amount();
            }
        });
        double afterAdd = base + additive[0];
        double afterBase = afterAdd + afterAdd * multipliedBase[0];
        return afterBase * multipliedTotal[0];
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String formatPercent(double percent) {
        String text = String.format(Locale.ROOT, "%.1f", percent);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }
}
