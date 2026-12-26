package com.polarisbam.tianjian.combat;

import com.polarisbam.tianjian.TianjianConfig;
import com.polarisbam.tianjian.TianjianMod;
import com.polarisbam.tianjian.api.WarnOnce;
import com.polarisbam.tianjian.command.TianjianTags;
import com.polarisbam.tianjian.state.ModAttachments;
import com.polarisbam.tianjian.state.MeritBand;
import com.polarisbam.tianjian.state.MeritScale;
import com.polarisbam.tianjian.state.PlayerStats;
import com.polarisbam.tianjian.state.SwordPath;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * 击杀记账：道途决定方向，实体标签决定分档；当前不参与任何伤害或判定。
 * Kill bookkeeping: path decides direction and entity tags decide the tier; nothing affects damage or judgments yet.
 */
public final class KillMeritHook {

    private static final TagKey<EntityType<?>> MERIT_LOSS = createTag("merit_loss");
    private static final TagKey<EntityType<?>> MERIT_TIER_4 = createTag("merit_tier_4");
    private static final TagKey<EntityType<?>> MERIT_TIER_3 = createTag("merit_tier_3");
    private static final TagKey<EntityType<?>> MERIT_TIER_2 = createTag("merit_tier_2");
    private static final TagKey<EntityType<?>> MERIT_TIER_1 = createTag("merit_tier_1");

    private KillMeritHook() {
        // 工具类，不允许实例化。 / Utility class; not instantiable.
    }

    private static TagKey<EntityType<?>> createTag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(TianjianMod.MODID, name));
    }

    /**
     * 玩家击杀非玩家生物时，按道途与标签计算功德，并始终累计击杀数。
     * On a player kill of a non-player living entity, computes merit from path and tags and always increments kills.
     */
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        // 最前面的短路：新木桩按 tianjian_dummy tag；名字兜底只为兼容 R-017 之前的旧木桩，新建木桩一律以 tag 为准。
        // First short-circuit: new dummies use the tianjian_dummy tag; the name fallback is only for pre-R-017 dummies.
        String customName = victim.getCustomName() == null ? null : victim.getCustomName().getString();
        if (victim.getTags().contains(TianjianTags.DUMMY) || TianjianTags.DUMMY_NAME.equals(customName)) {
            return;
        }
        if (victim instanceof Player) {
            return;
        }
        if (victim.level().isClientSide()) {
            return;
        }

        // 结算前先读一次 path 与 merit，整个结算只使用这个快照。
        // Read path and merit once before settlement; the settlement uses this snapshot.
        PlayerStats before = ModAttachments.getStats(player);
        SwordPath path = before.path();
        EntityType<?> type = victim.getType();
        int tier = 0;
        int delta = 0;

        if (path == SwordPath.NONE) {
            WarnOnce.infoOnce("merit.path-unset:" + player.getUUID(),
                    "[tianjian] path=path-unset; merit unchanged (use /tianjian path righteous|demonic)");
        } else if (type.is(MERIT_LOSS)) {
            // 作恶永远更恶：两条道都扣，优先于敌对分档。
            // Evil is always worse: both paths lose merit, and this takes priority over hostile tiers.
            delta = -TianjianConfig.LOSS_PER_TAGGED_KILL.get();
        } else {
            tier = tierOf(type);
            if (tier == 0 && type.getCategory() == MobCategory.MONSTER) {
                tier = 1;
            }
            if (tier > 0) {
                int gain = gainForTier(tier);
                delta = path == SwordPath.RIGHTEOUS ? gain : -gain;
            }
        }

        ModAttachments.addMeritAndKill(player, delta);
        PlayerStats after = ModAttachments.getStats(player);

        if (delta != 0) {
            MeritBand beforeBand = MeritScale.bandOf(before.merit());
            MeritBand afterBand = MeritScale.bandOf(after.merit());
            if (TianjianConfig.ENABLE_DEBUG_LOG.get()) {
                String typeId = EntityType.getKey(type).toString();
                TianjianMod.LOGGER.info(String.format(Locale.ROOT,
                        "[tianjian] merit %+d -> %d (%s, %s) (path=%s, tier=%d, kills=%d, type=%s)",
                        delta, after.merit(), MeritScale.format(after.merit()), afterBand.displayName(),
                        path.name(), tier, after.kills(), typeId));
            }
            if (beforeBand != afterBand) {
                TianjianMod.LOGGER.info(String.format(Locale.ROOT,
                        "[tianjian] merit band %s -> %s (%s)",
                        beforeBand.displayName(), afterBand.displayName(), MeritScale.format(after.merit())));
            }
        }
    }

    private static int tierOf(EntityType<?> type) {
        if (type.is(MERIT_TIER_4)) {
            return 4;
        }
        if (type.is(MERIT_TIER_3)) {
            return 3;
        }
        if (type.is(MERIT_TIER_2)) {
            return 2;
        }
        if (type.is(MERIT_TIER_1)) {
            return 1;
        }
        return 0;
    }

    private static int gainForTier(int tier) {
        return switch (tier) {
            case 4 -> TianjianConfig.GAIN_TIER_4.get();
            case 3 -> TianjianConfig.GAIN_TIER_3.get();
            case 2 -> TianjianConfig.GAIN_TIER_2.get();
            case 1 -> TianjianConfig.GAIN_TIER_1.get();
            default -> 0;
        };
    }
}
