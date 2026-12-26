package com.polarisbam.tianjian.data;

import com.polarisbam.tianjian.TianjianConfig;
import com.polarisbam.tianjian.TianjianMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.util.Mth;

/**
 * 由剑数据生成主手属性修饰。
 * Generates main-hand attribute modifiers from sword data.
 * <p>
 * 默认 maxAttackSpeed=2.0：原版 invulnerableTime 下限约 0.5 s，超过 2 次/秒的攻击会打空（知识库 C-023 / C-020）；
 * 上限配置到 6.0 是给以后自管无敌帧留口。
 * The default maxAttackSpeed=2.0 matches vanilla invulnerableTime (~0.5 s); attacks faster than 2 hits/s whiff (knowledge base C-023 / C-020);
 * the configurable cap up to 6.0 leaves room for future custom i-frame handling.
 */
public final class SwordAttributes {
    private static final ResourceLocation DAMAGE_ID =
            ResourceLocation.fromNamespaceAndPath(TianjianMod.MODID, "sword_damage");
    private static final ResourceLocation SPEED_ID =
            ResourceLocation.fromNamespaceAndPath(TianjianMod.MODID, "sword_speed");

    private SwordAttributes() {
        // 工具类，不允许实例化。 / Utility class; not instantiable.
    }

    /**
     * 由剑数据生成完整主手修饰集合：攻击力修饰 = 伤害均值 - 1，攻速修饰 = 攻速 - 4。
     * Builds the full main-hand modifier set: damage modifier = mean damage - 1, speed modifier = attack speed - 4.
     */
    public static ItemAttributeModifiers build(SwordData data) {
        double meanDamage = (data.dmgMin() + data.dmgMax()) / 2.0;
        double attackSpeed = attackSpeed(data);
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(DAMAGE_ID, meanDamage - 1.0, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(SPEED_ID, attackSpeed - 4.0, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    /**
     * 攻速 = clamp(1.6 + max(0, swift) * speedPerSwift, 1.6, maxAttackSpeed)。
     * Attack speed = clamp(1.6 + max(0, swift) * speedPerSwift, 1.6, maxAttackSpeed).
     */
    public static double attackSpeed(SwordData data) {
        double swift = Math.max(0, data.swift());
        double raw = 1.6 + swift * speedPerSwift();
        return Mth.clamp(raw, 1.6, maxAttackSpeed());
    }

    /**
     * 每点 swift 的攻速增益；物品注册期配置可能尚未加载，退化到与默认值一致的编译期常量。
     * Attack-speed gain per swift point; during item registration config may not be loaded, so fall back to the compile-time default.
     */
    public static double speedPerSwift() {
        try {
            return TianjianConfig.SPEED_PER_SWIFT.get();
        } catch (IllegalStateException e) {
            return 0.05;
        }
    }

    /**
     * 攻速上限；物品注册期配置可能尚未加载，退化到默认 2.0。
     * Attack-speed cap; during item registration config may not be loaded, so fall back to the default 2.0.
     */
    public static double maxAttackSpeed() {
        try {
            return TianjianConfig.MAX_ATTACK_SPEED.get();
        } catch (IllegalStateException e) {
            return 2.0;
        }
    }
}
