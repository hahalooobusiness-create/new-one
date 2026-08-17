package com.oreforge.boxtycoon.listeners;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.gui.MainMenuGUI;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;

public class NpcInteractListener implements Listener {

    private final OreForgePlugin plugin;

    public NpcInteractListener(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        String role = plugin.getNpcManager().roleOf(event.getRightClicked());
        if (role == null) return;

        event.setCancelled(true);
        Player player = event.getPlayer();
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_YES, 1f, 1.2f);

        switch (role) {
            case "menu" -> {
                player.openInventory(new MainMenuGUI(plugin, player).getInventory());
                plugin.getTutorialManager().onMenuOpened(player);
            }
            case "reset" -> {
                plugin.getBoxManager().resetBox(player);
                Msg.send(player, "&aYour box has been fully refilled.");
                player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 1f, 1.5f);
            }
            case "prestige" -> plugin.attemptPrestige(player);
            default -> {}
        }
    }
}
