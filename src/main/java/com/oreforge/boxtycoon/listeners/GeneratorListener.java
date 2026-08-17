package com.oreforge.boxtycoon.listeners;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.generator.Generator;
import com.oreforge.boxtycoon.generator.GeneratorManager;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;

public class GeneratorListener implements Listener {

    private final OreForgePlugin plugin;

    public GeneratorListener(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        GeneratorManager gm = plugin.getGeneratorManager();
        Integer tier = gm.tierFromItem(event.getItemInHand());
        if (tier == null) return;

        Player player = event.getPlayer();
        // Only allow generators inside the player's own box footprint to keep the world tidy.
        if (!plugin.getBoxManager().isInsideBuildableArea(event.getBlock().getLocation())) {
            event.setCancelled(true);
            Msg.send(player, "&cGenerators can only be placed at your box's surface level, not underground.");
            return;
        }

        int freeBase = plugin.getConfig().getInt("generator-slots.free-base", 4);
        int cap = freeBase + plugin.getRankManager().getSlotBonus(player);
        long owned = gm.countOwned(player.getUniqueId());
        if (owned >= cap) {
            event.setCancelled(true);
            Msg.send(player, "&cYou're at your generator slot limit (&f" + owned + "/" + cap + "&c)!");
            Msg.send(player, "&e&lWant more slots? &7Run &f/ranks &7to see how much extra space each rank unlocks.");
            player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_BASS, 1f, 0.6f);
            return;
        }

        gm.place(event.getBlock().getLocation(), player.getUniqueId(), tier);
        Msg.send(player, "&aGenerator placed! It will start producing income immediately.");
        plugin.getTutorialManager().onGeneratorPlaced(player);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        GeneratorManager gm = plugin.getGeneratorManager();
        Generator gen = gm.get(event.getBlock().getLocation());
        if (gen == null) return;

        Player player = event.getPlayer();
        if (!gen.getOwner().equals(player.getUniqueId()) && !player.hasPermission("oreforge.admin")) {
            event.setCancelled(true);
            Msg.send(player, "&cThat generator belongs to someone else.");
            return;
        }

        double remaining = gm.collect(gen);
        if (remaining > 0) {
            plugin.getEconomyManager().deposit(player.getUniqueId(), remaining);
            Msg.send(player, "&aCollected &f$" + String.format("%,.2f", remaining) + " &abefore breaking the generator.");
        }

        event.setDropItems(false);
        event.getBlock().getWorld().dropItemNaturally(
                event.getBlock().getLocation(),
                gm.createGeneratorItem(gen.getTier())
        );
        gm.remove(event.getBlock().getLocation());
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;

        GeneratorManager gm = plugin.getGeneratorManager();
        Generator gen = gm.get(event.getClickedBlock().getLocation());
        if (gen == null) return;

        Player player = event.getPlayer();
        if (!gen.getOwner().equals(player.getUniqueId())) {
            Msg.send(player, "&cYou don't own this generator.");
            return;
        }

        double amount = gm.collect(gen);
        if (amount <= 0) {
            Msg.send(player, "&7Nothing to collect yet — check back soon.");
            return;
        }

        plugin.getEconomyManager().deposit(player.getUniqueId(), amount);
        Msg.send(player, "&aCollected &f$" + String.format("%,.2f", amount) + " &afrom your generator.");
        plugin.getQuestManager().onGeneratorCollected(player);
        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_ITEM_PICKUP, 0.8f, 1f);
    }
}
