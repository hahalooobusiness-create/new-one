package com.oreforge.boxtycoon.listeners;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.crate.CrateManager;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

public class CrateListener implements Listener {

    private final OreForgePlugin plugin;

    public CrateListener(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        // Only handle the main-hand event to avoid firing twice per click.
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        ItemStack item = event.getItem();
        String crateId = plugin.getCrateManager().crateIdOf(item);
        if (crateId == null) return;

        CrateManager.RewardEntry reward = plugin.getCrateManager().rollReward(crateId);
        if (reward == null) {
            Msg.send(event.getPlayer(), "&cThat crate has no configured rewards - contact an admin.");
            return;
        }

        event.setCancelled(true);
        Player player = event.getPlayer();

        // Explicitly clear the slot instead of setAmount(0) - some client/version
        // combinations don't reliably treat a 0-amount stack as an empty slot.
        if (item.getAmount() <= 1) {
            player.getInventory().setItemInMainHand(null);
        } else {
            item.setAmount(item.getAmount() - 1);
        }

        StringBuilder wonText = new StringBuilder();
        if (reward.coins() > 0) {
            plugin.getEconomyManager().deposit(player.getUniqueId(), reward.coins());
            wonText.append("&a$").append(String.format("%,.0f", reward.coins())).append(" ");
        }
        if (reward.gems() > 0) {
            plugin.getEconomyManager().depositGems(player.getUniqueId(), reward.gems());
            wonText.append("&d").append(String.format("%,.0f", reward.gems())).append(" Gems ");
        }
        if (reward.crystals() > 0) {
            Map<Integer, ItemStack> overflow = player.getInventory().addItem(plugin.getCrystalManager().createCrystalItem(reward.crystals()));
            if (!overflow.isEmpty()) {
                overflow.values().forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));
            }
            wonText.append("&d").append(reward.crystals()).append(" Crystal Ore ");
        }

        CrateManager.CrateType crate = plugin.getCrateManager().getCrateType(crateId);
        String crateName = crate != null ? crate.displayName() : "&7Crate";

        Msg.send(player, "&6&lCRATE OPENED! &eYou won " + wonText + "&efrom the " + Msg.color(crateName) + "&e!");
        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_ENDER_DRAGON_FLAP, 0.6f, 1.5f);
        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1f, 1f);

        if (reward.jackpot()) {
            player.sendTitle(Msg.color("&6&lJACKPOT!"), Msg.color(wonText.toString()), 10, 60, 15);
            Bukkit.broadcastMessage(Msg.color(
                    "&6&l* &e" + player.getName() + " &6just hit the JACKPOT on a " + crateName + "&6! &6&l*"
            ));
            for (Player online : Bukkit.getOnlinePlayers()) {
                online.playSound(online.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            }
        }
    }
}
