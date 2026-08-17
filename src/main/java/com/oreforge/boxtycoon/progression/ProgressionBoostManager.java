package com.oreforge.boxtycoon.progression;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.ItemBuilder;
import com.oreforge.boxtycoon.util.Keys;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/**
 * Two Gem-purchased consumables that let a player pay to progress faster
 * instead of grinding: Level Skip (instant pickaxe levels) and XP Surge
 * (instant Battle Pass tier progress). This is the most direct pay-for-power
 * lever in the whole economy - see the config comments for the same tradeoff
 * note that applies to every P2W system in this plugin.
 */
public class ProgressionBoostManager {

    private final OreForgePlugin plugin;

    public ProgressionBoostManager(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    public int levelSkipLevels() { return plugin.getConfig().getInt("progression-boosts.level-skip.levels", 5); }
    public double levelSkipGemCost() { return plugin.getConfig().getDouble("progression-boosts.level-skip.gem-cost", 400); }

    public int xpSurgeAmount() { return plugin.getConfig().getInt("progression-boosts.xp-surge.xp", 500); }
    public double xpSurgeGemCost() { return plugin.getConfig().getDouble("progression-boosts.xp-surge.gem-cost", 250); }

    public ItemStack createLevelSkipItem(int amount) {
        return new ItemBuilder(Material.NETHER_STAR)
                .name("&e&lLevel Skip Token &7(+" + levelSkipLevels() + " Levels)")
                .lore(
                        "&7Right-click to instantly gain",
                        "&7&f" + levelSkipLevels() + " pickaxe levels&7.",
                        "",
                        "&eRight-click to use."
                )
                .amount(amount)
                .tag(Keys.LEVEL_SKIP_ITEM, "true")
                .build();
    }

    public boolean isLevelSkipItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return "true".equals(item.getItemMeta().getPersistentDataContainer().get(Keys.LEVEL_SKIP_ITEM, PersistentDataType.STRING));
    }

    public ItemStack createXpSurgeItem(int amount) {
        return new ItemBuilder(Material.EXPERIENCE_BOTTLE)
                .name("&b&lXP Surge &7(+" + xpSurgeAmount() + " Battle Pass XP)")
                .lore(
                        "&7Right-click to instantly gain",
                        "&7&f" + xpSurgeAmount() + " Battle Pass XP&7.",
                        "",
                        "&eRight-click to use."
                )
                .amount(amount)
                .tag(Keys.XP_SURGE_ITEM, "true")
                .build();
    }

    public boolean isXpSurgeItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return "true".equals(item.getItemMeta().getPersistentDataContainer().get(Keys.XP_SURGE_ITEM, PersistentDataType.STRING));
    }
}
