package com.polarisbam.tianjian.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.polarisbam.tianjian.registry.SwordItems;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * 调试三件套中的 kit 与 dummy（换剑、靶子）；命令注册仍在 TianjianCommands。
 * Kit and dummy debug helpers (sword kits and target dummies); command registration stays in TianjianCommands.
 */
public final class TianjianDebugTools {
    private static final double DUMMY_HEALTH = 1024.0;
    private static final double DUMMY_RADIUS = 16.0;

    private TianjianDebugTools() {
        // 工具类，不允许实例化。 / Utility class; not instantiable.
    }

    /**
     * 按 SwordItems.DEFS 顺序发放 12 把剑；--clear 只清 36 格主背包，不碰护甲/副手。
     * Gives all twelve swords in SwordItems.DEFS order; --clear empties only the 36 main-inventory slots.
     */
    public static int giveKit(CommandSourceStack source, boolean clear) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (clear) {
            for (int i = 0; i < 36; i++) {
                player.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }

        int dropped = 0;
        for (SwordItems.SwordDef def : SwordItems.DEFS) {
            DeferredItem<Item> item = SwordItems.BY_ID.get(def.id());
            if (item == null) {
                continue;
            }
            ItemStack stack = new ItemStack(item.get(), 1);
            // 创造模式的 Inventory.add 在无空位时会返回 true 但把 stack 清零（静默销毁）；先查空位，
            // 无空位则按“背包已满”处理并掉到脚下，生存/创造行为一致。
            // In creative mode Inventory.add returns true and zeroes the stack when no slot is free; check the free slot first
            // so both survival and creative drop leftover swords instead of deleting them.
            if (player.getInventory().getFreeSlot() < 0) {
                player.drop(stack, false);
                dropped++;
                continue;
            }
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
                dropped++;
            }
        }

        int total = SwordItems.DEFS.size();
        source.sendSuccess(() -> Component.literal("已发放 " + total + " 把（断锋 → 天剑）"), false);
        if (dropped > 0) {
            final int droppedCount = dropped;
            source.sendSuccess(() -> Component.literal("背包已满，" + droppedCount + " 把掉在脚下"), false);
        }
        return total;
    }

    /**
     * 按玩家前方落点生成 1–8 只 1024 血木桩（NoAI、静音、持久、空死亡战利品、不可拾取、无增援）。
     * Spawns 1–8 1024-HP target dummies ahead of the player (NoAI, silent, persistent, empty death loot, no pickup, no reinforcements).
     */
    public static int spawnDummies(CommandSourceStack source, int count) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = (ServerLevel) player.level();
        Vec3 look = player.getLookAngle();
        HitResult hit = player.pick(3.0, 1.0f, false);
        Vec3 center = hit.getType() == HitResult.Type.MISS
                ? player.position().add(look.scale(3.0))
                : hit.getLocation();
        Vec3 right = new Vec3(-look.z, 0.0, look.x);
        right = right.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : right.normalize();

        int spawned = 0;
        for (int i = 0; i < count; i++) {
            double side = (i - (count - 1) / 2.0) * 1.25;
            Vec3 pos = center.add(right.scale(side));
            Zombie zombie = EntityType.ZOMBIE.create(level);
            if (zombie == null) {
                continue;
            }
            zombie.setPos(pos.x, pos.y, pos.z);
            zombie.setYRot(player.getYRot());
            zombie.setXRot(0.0f);
            zombie.setNoAi(true);
            zombie.setSilent(true);
            // 僵尸在白天会燃烧掉血，木桩必须“打得动但不被日光偷走血量”；无粒子隐藏的永久防火。
            // Zombies burn in daylight; keep the target from losing health to sunlight (hidden, infinite fire resistance).
            zombie.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, Integer.MAX_VALUE, 0, false, false, false));
            zombie.setPersistenceRequired();
            zombie.setInvulnerable(false);
            zombie.setCustomName(Component.literal(TianjianTags.DUMMY_NAME));
            zombie.setCustomNameVisible(true);
            zombie.addTag(TianjianTags.DUMMY);
            zombie.setCanPickUpLoot(false);
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                zombie.setItemSlot(slot, ItemStack.EMPTY);
                zombie.setDropChance(slot, 0.0f);
            }

            AttributeInstance maxHealth = zombie.getAttribute(Attributes.MAX_HEALTH);
            AttributeInstance armor = zombie.getAttribute(Attributes.ARMOR);
            AttributeInstance reinforcements = zombie.getAttribute(Attributes.SPAWN_REINFORCEMENTS_CHANCE);
            if (maxHealth != null) {
                maxHealth.setBaseValue(DUMMY_HEALTH);
            }
            if (armor != null) {
                armor.setBaseValue(0.0);
            }
            if (reinforcements != null) {
                reinforcements.setBaseValue(0.0);
            }
            zombie.setHealth((float) DUMMY_HEALTH);

            // 1.21.1: Mob's death loot is a private lootTable; write it through a full save/load round-trip using
            // the verified NBT key "DeathLootTable" with BuiltInLootTables.EMPTY ("minecraft:empty").
            CompoundTag saved = zombie.saveWithoutId(new CompoundTag());
            saved.putString("DeathLootTable", BuiltInLootTables.EMPTY.location().toString());
            saved.putLong("DeathLootTableSeed", 0L);
            zombie.load(saved);

            if (level.addFreshEntity(zombie)) {
                spawned++;
            }
        }
        final int spawnCount = spawned;
        source.sendSuccess(() -> Component.literal("已生成 " + spawnCount + " 只训练木桩（每只 1024 血）"), false);
        return spawned;
    }

    /** 清掉半径16格内所有木桩：tag 优先，名字兜底兼容 R-017 之前的旧木桩。 / Clears dummies within 16 blocks, by tag with a legacy-name fallback. */
    public static int clearDummies(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = (ServerLevel) player.level();
        AABB area = player.getBoundingBox().inflate(DUMMY_RADIUS);
        List<Zombie> dummies = level.getEntitiesOfClass(Zombie.class, area,
                zombie -> zombie.getTags().contains(TianjianTags.DUMMY)
                        || (zombie.getCustomName() != null
                        && TianjianTags.DUMMY_NAME.equals(zombie.getCustomName().getString())));
        int legacy = 0;
        for (Zombie zombie : dummies) {
            if (!zombie.getTags().contains(TianjianTags.DUMMY)) {
                legacy++;
            }
            zombie.discard();
        }
        final int cleared = dummies.size();
        final int legacyCount = legacy;
        source.sendSuccess(() -> Component.literal(
                "已清除 " + cleared + " 只训练木桩（其中 " + legacyCount + " 只为旧版无标签）"), false);
        return cleared;
    }
}
