package com.oreforge.boxtycoon.booster;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.ItemBuilder;
import com.oreforge.boxtycoon.util.Keys;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public class BoosterManager {

    private final OreForgePlugin plugin;

    public BoosterManager(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    public double getBonus() { return plugin.getConfig().getDouble("booster.bonus", 1.0); }
    public int getDurationMinutes() { return plugin.getConfig().getInt("booster.duration-minutes", 15); }
    public double getGemCost() { return plugin.getConfig().getDouble("booster.gem-cost", 250); }

    public ItemStack createBoosterItem(int amount) {
        int totalPercent = (int) Math.round(getBonus() * 100);
        return new ItemBuilder(Material.POTION)
                .name("&b&lSell Booster &7(+" + totalPercent + "%)")
                .lore(
                        "&7Purchased with Gems.",
                        "&7Right-click to activate a",
                        "&7temporary &a+" + totalPercent + "% &7sell bonus",
                        "&7lasting &f" + getDurationMinutes() + " minutes.",
                        "",
                        "&eRight-click to activate."
                )
                .amount(amount)
                .tag(Keys.BOOSTER_ITEM, "true")
                .build();
    }

    public boolean isBoosterItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        String value = item.getItemMeta().getPersistentDataContainer().get(Keys.BOOSTER_ITEM, PersistentDataType.STRING);
        return "true".equals(value);
    }
}
