package com.oreforge.boxtycoon.util;

import com.oreforge.boxtycoon.OreForgePlugin;
import org.bukkit.NamespacedKey;

public class Keys {

    public static NamespacedKey GENERATOR_TIER;
    public static NamespacedKey GUI_ACTION;
    public static NamespacedKey CRYSTAL_ITEM;
    public static NamespacedKey CRATE_KEY_ITEM;
    public static NamespacedKey BOOSTER_ITEM;
    public static NamespacedKey PICKAXE_ITEM;
    public static NamespacedKey LEVEL_SKIP_ITEM;
    public static NamespacedKey XP_SURGE_ITEM;

    public static void init(OreForgePlugin plugin) {
        GENERATOR_TIER = new NamespacedKey(plugin, "generator-tier");
        GUI_ACTION = new NamespacedKey(plugin, "gui-action");
        CRYSTAL_ITEM = new NamespacedKey(plugin, "crystal-item");
        CRATE_KEY_ITEM = new NamespacedKey(plugin, "crate-key-item");
        BOOSTER_ITEM = new NamespacedKey(plugin, "booster-item");
        PICKAXE_ITEM = new NamespacedKey(plugin, "pickaxe-item");
        LEVEL_SKIP_ITEM = new NamespacedKey(plugin, "level-skip-item");
        XP_SURGE_ITEM = new NamespacedKey(plugin, "xp-surge-item");
    }
}
