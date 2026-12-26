package com.polarisbam.tianjian.compat;

import net.neoforged.fml.ModList;

/**
 * 外部战斗模组探测。
 * Detection helpers for external combat mods.
 */
public final class CombatMods {
    private CombatMods() {
    }

    /** 是否装了 Better Combat（更好的战斗）。 / Whether Better Combat is loaded. */
    public static boolean betterCombat() {
        return ModList.get().isLoaded("bettercombat");
    }
}
