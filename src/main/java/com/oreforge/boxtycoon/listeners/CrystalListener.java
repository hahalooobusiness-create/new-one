package com.oreforge.boxtycoon.listeners;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;

public class CrystalListener implements Listener {

    private final OreForgePlugin plugin;

    public CrystalListener(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!plugin.getCrystalManager().isCrystalItem(event.getItemInHand())) return;

        Player player = event.getPlayer();
        if (!plugin.getBoxManager().isInsideBuildableArea(event.getBlock().getLocation())) {
            event.setCancelled(true);
            Msg.send(player, "&cCrystal Ore can only be placed at your box's surface level, not underground.");
            return;
        }

        plugin.getCrystalManager().register(event.getBlock().getLocation(), player.getUniqueId());
        Msg.send(player, "&dCrystal Ore placed! Mine it for a massive one-time payout.");
    }
}
