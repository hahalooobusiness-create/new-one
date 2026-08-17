package com.oreforge.boxtycoon.gui;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.data.PlayerData;
import com.oreforge.boxtycoon.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class MainMenuGUI implements InventoryHolder {

    private final OreForgePlugin plugin;
    private final Inventory inventory;

    public MainMenuGUI(OreForgePlugin plugin, Player player) {
        this.plugin = plugin;
        this.inventory = plugin.getServer().createInventory(this, 27, "OreForge - Menu");
        build(player);
    }

    private void build(Player player) {
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());

        inventory.setItem(10, new ItemBuilder(Material.COMPASS)
                .name("&6Teleport to Your Box")
                .lore("&7Click to warp to your", "&7personal mining box.",
                      "&7Depth: &f" + plugin.getBoxManager().getHeightForTier(data.getBoxHeightTier()) + " layers &8(/box expand)")
                .build());

        inventory.setItem(12, new ItemBuilder(Material.DIAMOND_PICKAXE)
                .name("&bUpgrade Pickaxe")
                .lore("&7Current level: &f" + data.getPickaxeLevel(),
                      "&7Click to open the upgrade shop.")
                .build());

        inventory.setItem(14, new ItemBuilder(Material.GOLD_INGOT)
                .name("&eGenerator Shop")
                .lore("&7Buy passive-income generators", "&7for your box.")
                .build());

        inventory.setItem(15, new ItemBuilder(Material.AMETHYST_SHARD)
                .name("&d&lGem Shop")
                .lore("&7Spend Gems on Crystal Ore", "&7and crate keys.",
                      "&7Your Gems: &d" + String.format("%,.0f", data.getGems()))
                .build());

        inventory.setItem(16, new ItemBuilder(Material.NETHER_STAR)
                .name("&dPrestige")
                .lore("&7Current prestige: &f" + data.getPrestige(),
                      data.getAscensionLevel() > 0 ? "&5Ascension: &d" + data.getAscensionLevel() : "&7Reset your pickaxe for a",
                      "&7permanent multiplier boost.",
                      "&8At max Prestige, this Ascends instead.")
                .build());

        var nextRank = plugin.getRankManager().getNextRankUp(player);
        java.util.List<String> rankLore = new java.util.ArrayList<>();
        rankLore.add("&7Current rank: " + plugin.getRankManager().getDisplayName(player));
        rankLore.add("&7Ranks give a permanent sell bonus");
        rankLore.add("&7and extra generator slots.");
        if (nextRank != null) {
            int nextPercent = (int) Math.round(nextRank.sellBonus() * 100);
            rankLore.add("");
            rankLore.add("&e&lNext: " + nextRank.displayName() + " &e- &a+" + nextPercent + "% sell&e, &b+" + nextRank.slotBonus() + " slots");
            rankLore.add("&f" + nextRank.price() + " &7- run &f/ranks &7to upgrade!");
        }

        inventory.setItem(20, new ItemBuilder(Material.NAME_TAG)
                .name("&6Your Rank")
                .lore(rankLore.toArray(new String[0]))
                .build());

        inventory.setItem(22, new ItemBuilder(Material.EMERALD)
                .name("&aYour Stats")
                .lore("&7Balance: &f$" + String.format("%,.2f", data.getBalance()),
                      "&7Gems: &d" + String.format("%,.0f", data.getGems()),
                      "&7Pickaxe Level: &f" + data.getPickaxeLevel(),
                      "&7Prestige: &f" + data.getPrestige())
                .build());
    }

    @Override
    public Inventory getInventory() { return inventory; }
}
