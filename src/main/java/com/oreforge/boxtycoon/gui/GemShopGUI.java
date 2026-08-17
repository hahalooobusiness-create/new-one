package com.oreforge.boxtycoon.gui;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.crate.CrateManager;
import com.oreforge.boxtycoon.crystal.CrystalManager;
import com.oreforge.boxtycoon.util.ItemBuilder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.Map;

/**
 * Slot layout is built dynamically instead of hardcoded fixed slots, since
 * the crate system now supports an arbitrary number of purchasable crate
 * types (see CrateManager) - same pattern GeneratorShopGUI already uses for
 * its variable tier count.
 */
public class GemShopGUI implements InventoryHolder {

    public static final String ACTION_CRYSTAL = "crystal";
    public static final String ACTION_BOOSTER = "booster";
    public static final String ACTION_LEVEL_SKIP = "level-skip";
    public static final String ACTION_XP_SURGE = "xp-surge";
    public static final String ACTION_CRATE_PREFIX = "crate:";
    public static final String ACTION_AUTO_COLLECTOR = "auto-collector";

    private final Inventory inventory;
    private final Map<Integer, String> slotActions = new HashMap<>();

    public GemShopGUI(OreForgePlugin plugin, Player player) {
        this.inventory = plugin.getServer().createInventory(this, 36, "OreForge - Gem Shop");
        build(plugin, player);
    }

    private void build(OreForgePlugin plugin, Player player) {
        int slot = 9;

        // Auto-Collector - one-time purchase, shows "Owned" instead of a price once bought.
        boolean ownsAutoCollector = plugin.getDataManager().get(player.getUniqueId()).hasAutoCollector();
        double autoCollectorCost = plugin.getConfig().getDouble("auto-collector.gem-cost", 1000);
        inventory.setItem(slot, new ItemBuilder(Material.HOPPER)
                .name("&6&lAuto-Collector " + (ownsAutoCollector ? "&a(Owned)" : "&7- &d" + String.format("%,.0f", autoCollectorCost) + " Gems"))
                .lore(ownsAutoCollector
                        ? new String[] { "&aAll your generators auto-deposit", "&anow - no more manual collecting!" }
                        : new String[] { "&7One-time purchase: all your generators", "&7deposit straight to your balance", "&7automatically, forever - online or off.", "&7Click to purchase." })
                .build());
        if (!ownsAutoCollector) slotActions.put(slot, ACTION_AUTO_COLLECTOR);
        slot++;

        // Crystal Ore
        double crystalCost = plugin.getConfig().getDouble("crystal.gem-cost", 150);
        double crystalValue = plugin.getConfig().getDouble("crystal.sell-value", 2000);
        inventory.setItem(slot, new ItemBuilder(CrystalManager.CRYSTAL_MATERIAL)
                .name("&d&lCrystal Ore &7- &d" + String.format("%,.0f", crystalCost) + " Gems")
                .lore("&7Place inside your box, mine for",
                      "&7a one-time payout of &a$" + String.format("%,.0f", crystalValue),
                      "&7Click to purchase one.")
                .build());
        slotActions.put(slot, ACTION_CRYSTAL);
        slot++;

        // Sell Booster
        double boosterCost = plugin.getBoosterManager().getGemCost();
        int boosterPercent = (int) Math.round(plugin.getBoosterManager().getBonus() * 100);
        int boosterMinutes = plugin.getBoosterManager().getDurationMinutes();
        inventory.setItem(slot, new ItemBuilder(Material.POTION)
                .name("&b&lSell Booster &7- &d" + String.format("%,.0f", boosterCost) + " Gems")
                .lore("&7Right-click to activate a",
                      "&7temporary &a+" + boosterPercent + "% &7sell bonus",
                      "&7lasting &f" + boosterMinutes + " minutes.",
                      "&7Click to purchase one.")
                .build());
        slotActions.put(slot, ACTION_BOOSTER);
        slot++;

        // Level Skip Token
        double levelSkipCost = plugin.getProgressionBoostManager().levelSkipGemCost();
        int levelSkipLevels = plugin.getProgressionBoostManager().levelSkipLevels();
        inventory.setItem(slot, new ItemBuilder(Material.NETHER_STAR)
                .name("&e&lLevel Skip &7- &d" + String.format("%,.0f", levelSkipCost) + " Gems")
                .lore("&7Instantly gain &f" + levelSkipLevels + " pickaxe levels&7.",
                      "&7Click to purchase one.")
                .build());
        slotActions.put(slot, ACTION_LEVEL_SKIP);
        slot++;

        // XP Surge
        double xpSurgeCost = plugin.getProgressionBoostManager().xpSurgeGemCost();
        int xpSurgeAmount = plugin.getProgressionBoostManager().xpSurgeAmount();
        inventory.setItem(slot, new ItemBuilder(Material.EXPERIENCE_BOTTLE)
                .name("&b&lXP Surge &7- &d" + String.format("%,.0f", xpSurgeCost) + " Gems")
                .lore("&7Instantly gain &f" + xpSurgeAmount + " &7Battle Pass XP.",
                      "&7Click to purchase one.")
                .build());
        slotActions.put(slot, ACTION_XP_SURGE);
        slot++;

        // All purchasable crate types (gem-cost > 0; the Vote crate at 0 cost is admin-granted only, not sold here)
        int crateSlot = 18;
        for (CrateManager.CrateType crate : plugin.getCrateManager().getCrateTypes().values()) {
            if (crate.gemCost() <= 0) continue;

            boolean isWeekly = "weekly".equals(crate.id());
            String[] loreLines = isWeekly
                    ? new String[] {
                            "&b&lLIMITED TIME &7- rotates weekly!",
                            "&7Right-click to open for a",
                            "&7random mix of Coins, Gems, and Crystal Ore.",
                            "&7Time left: &f" + plugin.getWeeklyCrateManager().getTimeRemainingText(),
                            "&7Click to purchase one."
                      }
                    : new String[] {
                            "&7Right-click to open for a",
                            "&7random mix of Coins, Gems, and Crystal Ore.",
                            "&7Big wins broadcast server-wide!",
                            "&7Click to purchase one."
                      };

            inventory.setItem(crateSlot, new ItemBuilder(crate.keyMaterial())
                    .name(crate.displayName() + " &7Key - &d" + String.format("%,.0f", crate.gemCost()) + " Gems")
                    .lore(loreLines)
                    .build());
            slotActions.put(crateSlot, ACTION_CRATE_PREFIX + crate.id());
            crateSlot++;
        }
    }

    /** Returns the action string for a clicked slot, or null if the slot isn't one of ours. */
    public String actionAt(int slot) { return slotActions.get(slot); }

    @Override
    public Inventory getInventory() { return inventory; }
}
