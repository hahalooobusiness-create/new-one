package com.oreforge.boxtycoon.gui;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.data.PlayerData;
import com.oreforge.boxtycoon.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class UpgradeGUI implements InventoryHolder {

    private final Inventory inventory;

    public UpgradeGUI(OreForgePlugin plugin, Player player) {
        this.inventory = plugin.getServer().createInventory(this, 27, "OreForge - Pickaxe Upgrade");
        build(plugin, player);
    }

    private void build(OreForgePlugin plugin, Player player) {
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        int level = data.getPickaxeLevel();
        int maxLevel = plugin.getConfig().getInt("pickaxe-upgrade.max-level", 50);
        double baseCost = plugin.getConfig().getDouble("pickaxe-upgrade.base-cost", 500);
        double growth = plugin.getConfig().getDouble("pickaxe-upgrade.cost-growth", 1.35);

        double cost = baseCost * Math.pow(growth, level - 1);
        boolean maxed = level >= maxLevel;

        inventory.setItem(13, new ItemBuilder(Material.DIAMOND_PICKAXE)
                .name(maxed ? "&cMax Level Reached" : "&bUpgrade to Level " + (level + 1))
                .lore(
                        "&7Current level: &f" + level,
                        maxed ? "&7You've hit the level cap." : "&7Cost: &f$" + String.format("%,.2f", cost),
                        "&7Your balance: &f$" + String.format("%,.2f", data.getBalance()),
                        maxed ? "" : "&eClick to purchase!"
                )
                .build());
    }

    @Override
    public Inventory getInventory() { return inventory; }
}
