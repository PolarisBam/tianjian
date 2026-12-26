package com.polarisbam.tianjian.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.polarisbam.tianjian.TianjianConfig;
import com.polarisbam.tianjian.TianjianMod;
import com.polarisbam.tianjian.api.TianjianAPI;
import com.polarisbam.tianjian.combat.DamagePreview;
import com.polarisbam.tianjian.combat.DefaultDamageFormula;
import com.polarisbam.tianjian.data.BladeType;
import com.polarisbam.tianjian.data.SwordAttributes;
import com.polarisbam.tianjian.data.SwordData;
import com.polarisbam.tianjian.data.SwordGrades;
import com.polarisbam.tianjian.data.SwordTier;
import com.polarisbam.tianjian.state.ModAttachments;
import com.polarisbam.tianjian.state.MeritScale;
import com.polarisbam.tianjian.state.PlayerStats;
import com.polarisbam.tianjian.state.SwordPath;
import com.polarisbam.tianjian.util.Fmt;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * /tianjian 命令树：stats 只读查看，path 查询/设定道途。
 * The /tianjian command tree: read-only stats and path query/set.
 */
public final class TianjianCommands {

    private TianjianCommands() {
        // 工具类，不允许实例化。 / Utility class; not instantiable.
    }

    /**
     * 注册 stats 与 path；literal 子命令会自动提供 TAB 补全。
     * Registers stats and path; literal subcommands automatically provide tab completion.
     */
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("tianjian");
        root.then(Commands.literal("stats")
                .requires(source -> source.hasPermission(2))
                .executes(TianjianCommands::stats));

        LiteralArgumentBuilder<CommandSourceStack> path = Commands.literal("path")
                .executes(TianjianCommands::pathQuery);
        path.then(Commands.literal("righteous")
                .executes(context -> setPath(context, SwordPath.RIGHTEOUS)));
        path.then(Commands.literal("demonic")
                .executes(context -> setPath(context, SwordPath.DEMONIC)));
        root.then(path);

        LiteralArgumentBuilder<CommandSourceStack> set = Commands.literal("set")
                .requires(source -> source.hasPermission(2));
        set.then(Commands.literal("tier")
                .then(Commands.argument("value", IntegerArgumentType.integer(0, SwordTier.count() - 1))
                        .executes(context -> setTier(context, IntegerArgumentType.getInteger(context, "value")))));
        set.then(intSetCommand("spirit", 0, 100, IntField.SPIRIT));
        set.then(intSetCommand("spiritFloor", 0, 100, IntField.SPIRIT_FLOOR));
        set.then(intSetCommand("dmgMin", 1, 1000, IntField.DMG_MIN));
        set.then(intSetCommand("dmgMax", 1, 1000, IntField.DMG_MAX));
        LiteralArgumentBuilder<CommandSourceStack> damage = Commands.literal("damage");
        damage.then(Commands.argument("min", IntegerArgumentType.integer(1, 1000))
                .then(Commands.argument("max", IntegerArgumentType.integer(1, 1000))
                        .executes(context -> setDamage(context,
                                IntegerArgumentType.getInteger(context, "min"),
                                IntegerArgumentType.getInteger(context, "max")))));
        set.then(damage);
        set.then(intSetCommand("swift", 0, 100, IntField.SWIFT));
        set.then(intSetCommand("swordHeart", 0, 100, IntField.SWORD_HEART));
        set.then(intSetCommand("spiritRhyme", 0, 100, IntField.SPIRIT_RHYME));
        set.then(intSetCommand("edge", 0, 100, IntField.EDGE));
        set.then(intSetCommand("guard", 0, 100, IntField.GUARD));
        LiteralArgumentBuilder<CommandSourceStack> bladeType = Commands.literal("bladeType");
        bladeType.then(Commands.literal("tian").executes(context -> setBladeType(context, BladeType.TIAN)));
        bladeType.then(Commands.literal("xian").executes(context -> setBladeType(context, BladeType.XIAN)));
        bladeType.then(Commands.literal("mo").executes(context -> setBladeType(context, BladeType.MO)));
        set.then(bladeType);
        root.then(set);

        LiteralArgumentBuilder<CommandSourceStack> kit = Commands.literal("kit")
                .requires(source -> source.hasPermission(2))
                .executes(context -> TianjianDebugTools.giveKit(context.getSource(), false));
        kit.then(Commands.literal("--clear")
                .executes(context -> TianjianDebugTools.giveKit(context.getSource(), true)));
        root.then(kit);

        LiteralArgumentBuilder<CommandSourceStack> dummy = Commands.literal("dummy")
                .requires(source -> source.hasPermission(2))
                .executes(context -> TianjianDebugTools.spawnDummies(context.getSource(), 2));
        dummy.then(Commands.literal("clear")
                .executes(context -> TianjianDebugTools.clearDummies(context.getSource())));
        dummy.then(Commands.argument("count", IntegerArgumentType.integer(1, 8))
                .executes(context -> TianjianDebugTools.spawnDummies(context.getSource(),
                        IntegerArgumentType.getInteger(context, "count"))));
        root.then(dummy);

        event.getDispatcher().register(root);
        TianjianMod.LOGGER.info("[tianjian] command /tianjian registered");
    }

    private static LiteralArgumentBuilder<CommandSourceStack> intSetCommand(
            String name, int min, int max, IntField field) {
        return Commands.literal(name)
                .then(Commands.argument("value", IntegerArgumentType.integer(min, max))
                        .executes(context -> setInt(context, field, IntegerArgumentType.getInteger(context, "value"))));
    }

    private static int setInt(CommandContext<CommandSourceStack> context, IntField field, int value)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        SwordData data = TianjianAPI.getSwordData(stack);
        if (data == null) {
            source.sendFailure(Component.literal("主手没有剑数据"));
            return 0;
        }
        if (field == IntField.DMG_MIN && value > data.dmgMax()) {
            source.sendFailure(Component.literal("dmgMin 必须 <= dmgMax（当前 " + data.dmgMax() + "）"));
            return 0;
        }
        if (field == IntField.DMG_MAX && value < data.dmgMin()) {
            source.sendFailure(Component.literal("dmgMax 必须 >= dmgMin（当前 " + data.dmgMin() + "）"));
            return 0;
        }
        int oldValue = field.get(data);
        SwordData updated;
        if (field == IntField.DMG_MIN || field == IntField.DMG_MAX) {
            int newMin = field == IntField.DMG_MIN ? value : data.dmgMin();
            int newMax = field == IntField.DMG_MAX ? value : data.dmgMax();
            updated = data.withBase(data.tier(), newMin, newMax, data.spirit(), data.swift());
        } else {
            updated = field.with(data, value);
        }
        if (!TianjianAPI.setSwordData(stack, updated)) {
            source.sendFailure(Component.literal("无法更新主手物品"));
            return 0;
        }
        if (field == IntField.SPIRIT_FLOOR && updated.spiritFloor() != value) {
            final int actual = updated.spiritFloor();
            final int requested = value;
            final int currentSpirit = data.spirit();
            source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                    "已更新 spiritFloor：%d → %d（请求 %d，已按当前灵性 %d 夹取）",
                    oldValue, actual, requested, currentSpirit)), false);
            return 1;
        }
        source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                "已更新 %s：%d → %d", field.label, oldValue, value)), false);
        return 1;
    }

    private static int setTier(CommandContext<CommandSourceStack> context, int newTier)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        SwordData data = TianjianAPI.getSwordData(stack);
        if (data == null) {
            source.sendFailure(Component.literal("主手没有剑数据"));
            return 0;
        }
        if (data.bladeType() == BladeType.TIAN && newTier >= 1 && newTier <= 3) {
            source.sendFailure(Component.literal("天剑只有两态：断锋(0) 与 天剑(4)"));
            return 0;
        }
        SwordData grade = SwordGrades.of(newTier, data.bladeType());
        SwordData updated = data.withBase(newTier, grade.dmgMin(), grade.dmgMax(), grade.spirit(), grade.swift());
        double oldSpeed = SwordAttributes.attackSpeed(data);
        double newSpeed = SwordAttributes.attackSpeed(updated);
        if (!TianjianAPI.setSwordData(stack, updated)) {
            source.sendFailure(Component.literal("无法更新主手物品"));
            return 0;
        }
        String oldGrade = SwordTier.fromIndex(data.tier()).displayName();
        String newGrade = SwordTier.fromIndex(newTier).displayName();
        String message = String.format(Locale.ROOT,
                "已更新 品级：%s → %s（%d–%d → %d–%d，灵性 %d → %d，攻速 %s → %s）（成长字段已保留）",
                oldGrade, newGrade, data.dmgMin(), data.dmgMax(), updated.dmgMin(), updated.dmgMax(),
                data.spirit(), updated.spirit(), Fmt.two(oldSpeed), Fmt.two(newSpeed));
        if (updated.spiritFloor() != data.spiritFloor()) {
            message += String.format(Locale.ROOT, "（灵性下限 %d → %d，已随灵性下调）",
                    data.spiritFloor(), updated.spiritFloor());
        }
        final String finalMessage = message;
        source.sendSuccess(() -> Component.literal(finalMessage), false);
        return 1;
    }

    private static int setDamage(CommandContext<CommandSourceStack> context, int min, int max)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        SwordData data = TianjianAPI.getSwordData(stack);
        if (data == null) {
            source.sendFailure(Component.literal("主手没有剑数据"));
            return 0;
        }
        if (min > max) {
            source.sendFailure(Component.literal("dmgMin 必须 <= dmgMax"));
            return 0;
        }
        SwordData updated = data.withBase(data.tier(), min, max, data.spirit(), data.swift());
        if (!TianjianAPI.setSwordData(stack, updated)) {
            source.sendFailure(Component.literal("无法更新主手物品"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                "已更新 伤害区间：%d–%d → %d–%d", data.dmgMin(), data.dmgMax(), min, max)), false);
        return 1;
    }

    private static int setBladeType(CommandContext<CommandSourceStack> context, BladeType newBlade)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        SwordData data = TianjianAPI.getSwordData(stack);
        if (data == null) {
            source.sendFailure(Component.literal("主手没有剑数据"));
            return 0;
        }
        BladeType oldBlade = data.bladeType();
        SwordData retyped = new SwordData(data.tier(), data.spirit(), data.spiritFloor(), newBlade,
                data.swordLevel(), data.swordHeart(), data.spiritRhyme(), data.edge(), data.swift(), data.guard(),
                data.minForgeTimes(), data.speedForgeTimes(), data.dmgMin(), data.dmgMax()).clampSpirit();
        SwordData updated = newBlade == BladeType.TIAN
                ? retyped.withBase(0, 6, 10, 0, 0)
                : retyped;
        if (!TianjianAPI.setSwordData(stack, updated)) {
            source.sendFailure(Component.literal("无法更新主手物品"));
            return 0;
        }
        String message = String.format(Locale.ROOT, "已更新 bladeType：%s → %s",
                oldBlade.displayName(), newBlade.displayName());
        if (newBlade == BladeType.TIAN) {
            message += "（已设为断锋 0 档数值；再 /tianjian set tier 4 可变天剑）";
        }
        final String finalMessage = message;
        source.sendSuccess(() -> Component.literal(finalMessage), false);
        return 1;
    }

    private enum IntField {
        TIER("tier"),
        SPIRIT("spirit"),
        SPIRIT_FLOOR("spiritFloor"),
        DMG_MIN("dmgMin"),
        DMG_MAX("dmgMax"),
        SWIFT("swift"),
        SWORD_HEART("swordHeart"),
        SPIRIT_RHYME("spiritRhyme"),
        EDGE("edge"),
        GUARD("guard");

        private final String label;

        IntField(String label) {
            this.label = label;
        }

        private int get(SwordData data) {
            return switch (this) {
                case TIER -> data.tier();
                case SPIRIT -> data.spirit();
                case SPIRIT_FLOOR -> data.spiritFloor();
                case DMG_MIN -> data.dmgMin();
                case DMG_MAX -> data.dmgMax();
                case SWIFT -> data.swift();
                case SWORD_HEART -> data.swordHeart();
                case SPIRIT_RHYME -> data.spiritRhyme();
                case EDGE -> data.edge();
                case GUARD -> data.guard();
            };
        }

        private SwordData with(SwordData data, int value) {
            if (this == SPIRIT_FLOOR) {
                return data.withSpiritFloor(value);
            }
            if (this == SPIRIT || this == SWIFT) {
                int spirit = this == SPIRIT ? value : data.spirit();
                int swift = this == SWIFT ? value : data.swift();
                return data.withBase(data.tier(), data.dmgMin(), data.dmgMax(), spirit, swift);
            }
            int tier = this == TIER ? value : data.tier();
            int spirit = this == SPIRIT ? value : data.spirit();
            int dmgMin = this == DMG_MIN ? value : data.dmgMin();
            int dmgMax = this == DMG_MAX ? value : data.dmgMax();
            int swift = this == SWIFT ? value : data.swift();
            int swordHeart = this == SWORD_HEART ? value : data.swordHeart();
            int spiritRhyme = this == SPIRIT_RHYME ? value : data.spiritRhyme();
            int edge = this == EDGE ? value : data.edge();
            int guard = this == GUARD ? value : data.guard();
            return new SwordData(tier, spirit, data.spiritFloor(), data.bladeType(), data.swordLevel(), swordHeart,
                    spiritRhyme, edge, swift, guard, data.minForgeTimes(), data.speedForgeTimes(), dmgMin, dmgMax)
                    .clampSpirit();
        }
    }

    private static int pathQuery(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        SwordPath path = ModAttachments.getPath(player);
        source.sendSuccess(() -> Component.literal("道途：" + path.displayName()), false);
        return 1;
    }

    private static int setPath(CommandContext<CommandSourceStack> context, SwordPath path) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ModAttachments.PathSetResult result = ModAttachments.setPath(player, path);
        switch (result) {
            case INITIALIZED -> {
                int initial = TianjianConfig.INITIAL_MERIT.get();
                int signed = path == SwordPath.RIGHTEOUS ? initial : -initial;
                source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                        "道途已定：%s（功德 %s）", path.displayName(), MeritScale.format(signed))), false);
            }
            case CHANGED -> source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                    "道途已改：%s（功德不变）", path.displayName())), false);
            case ALREADY_SET -> source.sendFailure(Component.literal("道途已定，不能更改"));
            case CHANGE_DISABLED -> source.sendFailure(Component.literal("配置禁止更改道途"));
            case INVALID -> source.sendFailure(Component.literal("无法设定该道途"));
        }
        return result.success() ? 1 : 0;
    }

    private static int stats(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        SwordData data = TianjianAPI.getSwordData(stack);
        if (data == null) {
            source.sendSuccess(() -> Component.literal("主手没有剑数据"), false);
            return 1;
        }

        float p = data.gradeMultiplier();
        double scale = DefaultDamageFormula.effectiveExponentScale();
        int spiritForMath = Math.max(0, data.spirit());
        double exponent = 1.0 + spiritForMath / scale;
        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        String line1 = String.format(Locale.ROOT, "%s (%d/%d, 倍率 ×%s) · 物品 %s",
                data.displayName(), data.tier(), SwordTier.count(), Fmt.two(p), itemId);
        double base = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        DamagePreview preview = DamagePreview.of(data, base);
        String line2 = String.format(Locale.ROOT, "伤害区间 %d–%d → 满蓄 %s–%s（中点 %s · 期望 %s）",
                data.dmgMin(), data.dmgMax(), Fmt.two(preview.min()), Fmt.two(preview.max()),
                Fmt.two(preview.midpoint()), Fmt.two(preview.expected()));
        String line3 = data.spirit() < 0
                ? String.format(Locale.ROOT, "灵性 %d（负值按 0 计算，指数 %s）", data.spirit(), Fmt.two(exponent))
                : String.format(Locale.ROOT, "灵性 %d（指数 1+S/%s = %s）",
                        data.spirit(), Fmt.one(scale), Fmt.two(exponent));
        String line4 = String.format(Locale.ROOT, "剑心 %d · 灵韵 %d · 锋锐 %d · 轻盈 %d · 护手 %d",
                data.swordHeart(), data.spiritRhyme(), data.edge(), data.swift(), data.guard());
        String line5 = String.format(Locale.ROOT, "锻造 普通×%d · 攻速×%d · 剑等级 %d · 最低灵性 %d",
                data.minForgeTimes(), data.speedForgeTimes(), data.swordLevel(), data.spiritFloor());
        String clampText = switch (TianjianAPI.clampState()) {
            case ON -> String.format(Locale.ROOT, "开启(%s~%s)",
                    Fmt.two(TianjianConfig.CLAMP_MIN.get()), Fmt.two(TianjianConfig.CLAMP_MAX.get()));
            case INVALID -> "配置非法已忽略";
            case OFF -> "关闭";
        };
        double attackSpeed = player.getAttributeValue(Attributes.ATTACK_SPEED);
        String line6 = String.format(Locale.ROOT, "剑型 %s · 当前公式 %s · 夹取 %s · 攻速 %s",
                bladeName(data.bladeType()), TianjianAPI.currentFormula().id(), clampText,
                Fmt.two(attackSpeed));
        PlayerStats playerStats = ModAttachments.getStats(player);
        String line7 = String.format(Locale.ROOT, "功德 %s（%s）· 累计击杀 %d",
                MeritScale.format(playerStats.merit()),
                MeritScale.bandOf(playerStats.merit()).displayName(), playerStats.kills());
        String line8 = "道途：" + playerStats.path().displayName();

        source.sendSuccess(() -> Component.literal(line1), false);
        source.sendSuccess(() -> Component.literal(line2), false);
        source.sendSuccess(() -> Component.literal(line3), false);
        source.sendSuccess(() -> Component.literal(line4), false);
        source.sendSuccess(() -> Component.literal(line5), false);
        source.sendSuccess(() -> Component.literal(line6), false);
        source.sendSuccess(() -> Component.literal(line7), false);
        source.sendSuccess(() -> Component.literal(line8), false);
        String line9 = String.format(Locale.ROOT, "理论 DPS（期望值）≈ %s · 攻速 %s",
                Fmt.two(preview.expected() * attackSpeed), Fmt.two(attackSpeed));
        source.sendSuccess(() -> Component.literal(line9), false);
        source.sendSuccess(() -> Component.translatable("tianjian.stats.high_damage_note"), false);
        return 10;
    }

    private static String bladeName(BladeType bladeType) {
        if (bladeType == null) {
            return "未知";
        }
        return switch (bladeType) {
            case TIAN -> "天剑";
            case XIAN -> "仙剑";
            case MO -> "魔剑";
        };
    }
}
