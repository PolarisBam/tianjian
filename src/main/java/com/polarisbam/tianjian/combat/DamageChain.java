package com.polarisbam.tianjian.combat;

import com.polarisbam.tianjian.TianjianConfig;
import com.polarisbam.tianjian.TianjianMod;
import com.polarisbam.tianjian.api.TianjianAPI;
import com.polarisbam.tianjian.compat.CombatMods;
import com.polarisbam.tianjian.data.SwordData;
import com.polarisbam.tianjian.registry.ModComponents;
import java.util.Locale;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * 第一条伤害链：区间随机 × 品阶倍率。
 * First damage chain: random damage interval × grade multiplier.
 */
public final class DamageChain {

    private DamageChain() {
        // 工具类，不允许实例化。 / Utility class; not instantiable.
    }

    /**
     * 玩家主手带剑数据时，把受伤前伤害按链式倍率缩放。
     * When a player's main hand carries sword data, scales the pre-damage amount by the chain ratio.
     * 用乘算是为了不覆盖原版/BC 已算好的伤害，保证兼容。
     * Multiplication avoids overwriting vanilla/BC-computed damage, preserving compatibility.
     */
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player)) {
            return;
        }
        if (player.level().isClientSide()) {
            return;
        }

        ItemStack sword = player.getMainHandItem();
        SwordData data = sword.get(ModComponents.SWORD_DATA.get());
        if (data == null) {
            return;
        }

        // 原版/BC 已经算好的伤害；用乘算而不是覆盖，保证兼容。
        // Damage already computed by vanilla/BC; scale it instead of overwriting to keep compatibility.
        float base = Math.max(0.0f, event.getAmount());
        DamageFormula formula = TianjianAPI.currentFormula();
        DamageFormula.Result result = formula.ratio(data, player.getRandom());
        float u = result.u();
        float ratio = TianjianAPI.applyClamp(result.ratio());
        float finalDamage = base * ratio;

        event.setAmount(finalDamage);

        if (TianjianConfig.ENABLE_DEBUG_LOG.get()) {
            TianjianMod.LOGGER.info(String.format(Locale.ROOT,
                    "[tianjian] hit min=%d max=%d P=%.2f S=%d u=%.4f ratio=%.3f base=%.2f final=%.2f formula=%s bc=%s",
                    data.dmgMin(), data.dmgMax(), data.gradeMultiplier(), data.spirit(), u, ratio, base, finalDamage,
                    formula.id(), CombatMods.betterCombat()));
        }
    }
}
