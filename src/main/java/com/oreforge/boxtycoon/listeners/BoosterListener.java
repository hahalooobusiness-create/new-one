package com.oreforge.boxtycoon.listeners;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.data.PlayerData;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public class BoosterListener implements Listener {

    private final OreForgePlugin plugin;

    public BoosterListener(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        ItemStack item = event.getItem();
        if (!plugin.getBoosterManager().isBoosterItem(item)) return;

        event.setCancelled(true);
        Player player = event.getPlayer();
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());

        if (data.isBoosterActive()) {
            Msg.send(player, "&cYou already have an active booster. Wait for it to expire before using another.");
            return;
        }

        if (item.getAmount() <= 1) {
            player.getInventory().setItemInMainHand(null);
        } else {
            item.setAmount(item.getAmount() - 1);
        }

        long durationMillis = plugin.getBoosterManager().getDurationMinutes() * 60_000L;
        data.setBoosterExpiresAt(System.currentTimeMillis() + durationMillis);

        int percent = (int) Math.round(plugin.getBoosterManager().getBonus() * 100);
        Msg.send(player, "&b&lBOOSTER ACTIVATED! &b+" + percent + "% sell bonus for "
                + plugin.getBoosterManager().getDurationMinutes() + " minutes.");
    }
}
