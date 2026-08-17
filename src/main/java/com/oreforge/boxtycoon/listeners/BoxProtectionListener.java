package com.oreforge.boxtycoon.listeners;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;

import java.util.UUID;

/**
 * General-purpose box griefing guard. GeneratorListener and CrystalListener
 * only check ownership for their own tagged items - without this, any player
 * could walk into someone else's box and place ordinary blocks (obsidian,
 * water, lava, etc.) with nothing stopping them. This runs first (HIGH
 * priority) and blocks any placement by a non-owner before it reaches the
 * more specific listeners.
 */
public class BoxProtectionListener implements Listener {

    private final OreForgePlugin plugin;

    public BoxProtectionListener(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        UUID ownerId = plugin.getBoxManager().getOwnerAt(event.getBlock().getLocation());
        if (ownerId == null) return; // not inside any box

        if (!ownerId.equals(player.getUniqueId()) && !player.hasPermission("oreforge.admin")) {
            event.setCancelled(true);
            Msg.send(player, "&cYou can't build inside someone else's box.");
        }
    }
}
