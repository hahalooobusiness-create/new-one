package com.oreforge.boxtycoon.listeners;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.data.PlayerData;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public class ProgressionBoostListener implements Listener {

    private final OreForgePlugin plugin;

    public ProgressionBoostListener(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        ItemStack item = event.getItem();
        Player player = event.getPlayer();

        if (plugin.getProgressionBoostManager().isLevelSkipItem(item)) {
            event.setCancelled(true);
            consumeOne(player, item);

            PlayerData data = plugin.getDataManager().get(player.getUniqueId());
            int maxLevel = plugin.getConfig().getInt("pickaxe-upgrade.max-level", 50);
            int newLevel = Math.min(maxLevel, data.getPickaxeLevel() + plugin.getProgressionBoostManager().levelSkipLevels());
            data.setPickaxeLevel(newLevel);
            plugin.getPickaxeManager().refresh(player);

            player.sendTitle(Msg.color("&e&lLEVEL SKIP!"), Msg.color("&7Now level " + newLevel), 5, 40, 10);
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 0.7f);

        } else if (plugin.getProgressionBoostManager().isXpSurgeItem(item)) {
            event.setCancelled(true);
            consumeOne(player, item);

            plugin.getBattlePassManager().addXpAmount(player, plugin.getProgressionBoostManager().xpSurgeAmount());
            player.sendTitle(Msg.color("&b&lXP SURGE!"), Msg.color("&7+" + plugin.getProgressionBoostManager().xpSurgeAmount() + " Battle Pass XP"), 5, 40, 10);
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.5f);
        }
    }

    private void consumeOne(Player player, ItemStack item) {
        if (item.getAmount() <= 1) {
            player.getInventory().setItemInMainHand(null);
        } else {
            item.setAmount(item.getAmount() - 1);
        }
    }
}
