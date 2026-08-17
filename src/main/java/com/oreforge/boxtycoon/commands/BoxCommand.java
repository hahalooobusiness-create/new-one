package com.oreforge.boxtycoon.commands;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.data.PlayerData;
import com.oreforge.boxtycoon.gui.MainMenuGUI;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class BoxCommand implements CommandExecutor {

    private final OreForgePlugin plugin;

    public BoxCommand(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }

        if (args.length == 0) {
            player.openInventory(new MainMenuGUI(plugin, player).getInventory());
            plugin.getTutorialManager().onMenuOpened(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "create" -> {
                plugin.getBoxManager().assignAndBuild(player);
                Msg.send(player, "&aYour box has been (re)built.");
            }
            case "tp", "warp" -> {
                plugin.getBoxManager().teleport(player);
                Msg.send(player, "&aTeleported to your box.");
            }
            case "reset" -> {
                plugin.getBoxManager().resetBox(player);
                Msg.send(player, "&aYour box has been fully refilled.");
            }
            case "expand" -> handleExpand(player, args);
            default -> Msg.send(player, "&cUsage: /box [create|tp|reset|expand]");
        }
        return true;
    }

    private void handleExpand(Player player, String[] args) {
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        int nextTier = data.getBoxHeightTier() + 1;

        ConfigurationSection tiers = plugin.getConfig().getConfigurationSection("box-expansion.tiers");
        if (tiers == null || !tiers.contains(String.valueOf(nextTier))) {
            Msg.send(player, "&eYour box is already at max depth!");
            return;
        }

        int newHeight = tiers.getInt(nextTier + ".height");
        double cost = tiers.getDouble(nextTier + ".cost");

        if (args.length >= 2 && "confirm".equalsIgnoreCase(args[1])) {
            if (!plugin.getEconomyManager().withdraw(player.getUniqueId(), cost)) {
                Msg.send(player, "&cYou need &f$" + String.format("%,.2f", cost) + " &cto expand your box.");
                return;
            }
            data.setBoxHeightTier(nextTier);
            plugin.getBoxManager().assignAndBuild(player); // rebuilds with the new depth, reapplies theme border
            Msg.send(player, "&a&lBOX EXPANDED! &aYour box is now &f" + newHeight + " layers &adeep.");
            player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_GENERIC_EXPLODE, 0.6f, 1.4f);
            player.sendTitle(Msg.color("&a&lBOX EXPANDED!"), Msg.color("&7Now " + newHeight + " layers deep"), 10, 50, 15);
        } else {
            int currentHeight = plugin.getBoxManager().getHeightForTier(data.getBoxHeightTier());
            Msg.send(player, "&eCurrent depth: &f" + currentHeight + " layers&e. Expand to &f" + newHeight
                    + " layers &efor &f$" + String.format("%,.2f", cost) + "&e. Run &f/box expand confirm &eto buy.");
        }
    }
}
