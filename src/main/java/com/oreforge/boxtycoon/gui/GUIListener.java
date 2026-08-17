package com.oreforge.boxtycoon.gui;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.data.PlayerData;
import com.oreforge.boxtycoon.generator.GeneratorManager;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

public class GUIListener implements Listener {

    private final OreForgePlugin plugin;

    public GUIListener(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof MainMenuGUI) && !(holder instanceof UpgradeGUI)
                && !(holder instanceof GeneratorShopGUI) && !(holder instanceof GemShopGUI)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        int slot = event.getRawSlot();

        if (holder instanceof MainMenuGUI) {
            handleMainMenu(player, slot);
        } else if (holder instanceof UpgradeGUI) {
            handleUpgrade(player, slot);
        } else if (holder instanceof GeneratorShopGUI shop) {
            handleShop(player, shop, slot);
        } else if (holder instanceof GemShopGUI shop) {
            handleGemShop(player, shop, slot);
        }
    }

    private void handleMainMenu(Player player, int slot) {
        switch (slot) {
            case 10 -> {
                player.closeInventory();
                plugin.getBoxManager().teleport(player);
            }
            case 12 -> player.openInventory(new UpgradeGUI(plugin, player).getInventory());
            case 14 -> player.openInventory(new GeneratorShopGUI(plugin, player).getInventory());
            case 15 -> player.openInventory(new GemShopGUI(plugin, player).getInventory());
            case 16 -> {
                player.closeInventory();
                plugin.attemptPrestige(player);
            }
            case 20 -> {
                player.closeInventory();
                new com.oreforge.boxtycoon.commands.RanksCommand(plugin).onCommand(player, null, "ranks", new String[0]);
            }
            default -> {}
        }
    }

    private void handleUpgrade(Player player, int slot) {
        if (slot != 13) return;

        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        int maxLevel = plugin.getConfig().getInt("pickaxe-upgrade.max-level", 50);
        if (data.getPickaxeLevel() >= maxLevel) {
            Msg.send(player, "&cYou're already at the max pickaxe level.");
            return;
        }

        double baseCost = plugin.getConfig().getDouble("pickaxe-upgrade.base-cost", 500);
        double growth = plugin.getConfig().getDouble("pickaxe-upgrade.cost-growth", 1.35);
        double cost = baseCost * Math.pow(growth, data.getPickaxeLevel() - 1);

        if (!plugin.getEconomyManager().withdraw(player.getUniqueId(), cost)) {
            Msg.send(player, "&cYou need &f$" + String.format("%,.2f", cost) + " &cfor this upgrade.");
            return;
        }

        data.setPickaxeLevel(data.getPickaxeLevel() + 1);
        Msg.send(player, "&aPickaxe upgraded to level &f" + data.getPickaxeLevel() + "&a!");
        plugin.getTutorialManager().onUpgradePurchased(player);
        plugin.getPickaxeManager().refresh(player);
        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
        player.sendTitle(Msg.color("&b&lLEVEL UP!"), Msg.color("&7Pickaxe Level " + data.getPickaxeLevel()), 5, 40, 10);
        player.closeInventory();
        player.openInventory(new UpgradeGUI(plugin, player).getInventory());
    }

    private void handleShop(Player player, GeneratorShopGUI shop, int slot) {
        Integer tier = shop.tierAt(slot);
        if (tier == null) return;

        GeneratorManager gm = plugin.getGeneratorManager();
        GeneratorManager.TierInfo info = gm.getTier(tier);
        if (info == null) return;

        boolean isGem = info.currency() == GeneratorManager.Currency.GEMS;
        boolean success = isGem
                ? plugin.getEconomyManager().withdrawGems(player.getUniqueId(), info.cost())
                : plugin.getEconomyManager().withdraw(player.getUniqueId(), info.cost());

        if (!success) {
            String need = isGem
                    ? String.format("%,.0f Gems", info.cost())
                    : "$" + String.format("%,.2f", info.cost());
            Msg.send(player, "&cYou need &f" + need + " &cfor this generator.");
            return;
        }

        giveOrDrop(player, gm.createGeneratorItem(tier));
        Msg.send(player, "&aPurchased a " + Msg.color(info.displayName()) + "&a! Place it inside your box.");
        player.closeInventory();
    }

    private void handleGemShop(Player player, GemShopGUI shop, int slot) {
        String action = shop.actionAt(slot);
        if (action == null) return;

        if (action.equals(GemShopGUI.ACTION_CRYSTAL)) {
            double cost = plugin.getConfig().getDouble("crystal.gem-cost", 150);
            if (!plugin.getEconomyManager().withdrawGems(player.getUniqueId(), cost)) {
                Msg.send(player, "&cYou need &d" + String.format("%,.0f", cost) + " Gems &cfor Crystal Ore.");
                return;
            }
            giveOrDrop(player, plugin.getCrystalManager().createCrystalItem(1));
            Msg.send(player, "&dPurchased Crystal Ore! Place it inside your box.");
            player.closeInventory();

        } else if (action.equals(GemShopGUI.ACTION_BOOSTER)) {
            double cost = plugin.getBoosterManager().getGemCost();
            if (!plugin.getEconomyManager().withdrawGems(player.getUniqueId(), cost)) {
                Msg.send(player, "&cYou need &d" + String.format("%,.0f", cost) + " Gems &cfor a Sell Booster.");
                return;
            }
            giveOrDrop(player, plugin.getBoosterManager().createBoosterItem(1));
            Msg.send(player, "&bPurchased a Sell Booster! Right-click it to activate.");
            player.closeInventory();

        } else if (action.equals(GemShopGUI.ACTION_LEVEL_SKIP)) {
            double cost = plugin.getProgressionBoostManager().levelSkipGemCost();
            if (!plugin.getEconomyManager().withdrawGems(player.getUniqueId(), cost)) {
                Msg.send(player, "&cYou need &d" + String.format("%,.0f", cost) + " Gems &cfor a Level Skip.");
                return;
            }
            giveOrDrop(player, plugin.getProgressionBoostManager().createLevelSkipItem(1));
            Msg.send(player, "&ePurchased a Level Skip Token! Right-click it to use.");
            player.closeInventory();

        } else if (action.equals(GemShopGUI.ACTION_XP_SURGE)) {
            double cost = plugin.getProgressionBoostManager().xpSurgeGemCost();
            if (!plugin.getEconomyManager().withdrawGems(player.getUniqueId(), cost)) {
                Msg.send(player, "&cYou need &d" + String.format("%,.0f", cost) + " Gems &cfor an XP Surge.");
                return;
            }
            giveOrDrop(player, plugin.getProgressionBoostManager().createXpSurgeItem(1));
            Msg.send(player, "&bPurchased an XP Surge! Right-click it to use.");
            player.closeInventory();

        } else if (action.equals(GemShopGUI.ACTION_AUTO_COLLECTOR)) {
            com.oreforge.boxtycoon.data.PlayerData data = plugin.getDataManager().get(player.getUniqueId());
            if (data.hasAutoCollector()) {
                Msg.send(player, "&cYou already own the Auto-Collector.");
                return;
            }
            double cost = plugin.getConfig().getDouble("auto-collector.gem-cost", 1000);
            if (!plugin.getEconomyManager().withdrawGems(player.getUniqueId(), cost)) {
                Msg.send(player, "&cYou need &d" + String.format("%,.0f", cost) + " Gems &cfor the Auto-Collector.");
                return;
            }
            data.setAutoCollector(true);
            player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.2f);
            Msg.send(player, "&6&lAUTO-COLLECTOR UNLOCKED! &7All your generators now deposit automatically.");
            player.closeInventory();

        } else if (action.startsWith(GemShopGUI.ACTION_CRATE_PREFIX)) {
            String crateId = action.substring(GemShopGUI.ACTION_CRATE_PREFIX.length());
            var crate = plugin.getCrateManager().getCrateType(crateId);
            if (crate == null) return;

            if (!plugin.getEconomyManager().withdrawGems(player.getUniqueId(), crate.gemCost())) {
                Msg.send(player, "&cYou need &d" + String.format("%,.0f", crate.gemCost()) + " Gems &cfor a " + Msg.color(crate.displayName()) + " &ckey.");
                return;
            }
            giveOrDrop(player, plugin.getCrateManager().createCrateKeyItem(crateId, 1));
            Msg.send(player, "&6Purchased a " + Msg.color(crate.displayName()) + " &6key! Right-click it to open.");
            player.closeInventory();
        }
    }

    /**
     * Adds a purchased item to the player's inventory, or drops it at their
     * feet if there's no room. Without this, a full inventory at the moment
     * of purchase would silently swallow the item while the currency was
     * already spent - paying for nothing. Every purchase path in this class
     * routes through here instead of calling addItem() directly.
     *
     * Also plays a satisfying "purchase confirmed" sound here rather than
     * duplicating a playSound() call in every branch above - since every
     * purchase already routes through this one method, this single spot
     * covers all of them (and any future purchase type added later) for free.
     */
    private void giveOrDrop(Player player, ItemStack item) {
        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1f);

        Map<Integer, ItemStack> overflow = player.getInventory().addItem(item);
        if (!overflow.isEmpty()) {
            for (ItemStack leftover : overflow.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover);
            }
            Msg.send(player, "&eYour inventory was full, so your purchase was dropped at your feet.");
        }
    }
}
