package com.oreforge.boxtycoon.commands;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class VisitCommand implements CommandExecutor {

    private final OreForgePlugin plugin;

    public VisitCommand(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }
        if (args.length < 1) {
            Msg.send(player, "&cUsage: /visit <player>");
            return true;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (target.getUniqueId().equals(player.getUniqueId())) {
            plugin.getBoxManager().teleport(player);
            Msg.send(player, "&aThat's your own box - teleported you there.");
            return true;
        }

        Location boxLocation = plugin.getBoxManager().getBoxCenterFor(target.getUniqueId());
        if (boxLocation == null) {
            Msg.send(player, "&cThat player doesn't have a box yet.");
            return true;
        }

        player.teleport(boxLocation);
        String name = target.getName() != null ? target.getName() : "that player";
        Msg.send(player, "&aVisiting &f" + name + "&a's box. &7(You can look, but you can't mine or build here.) &7Run &f/box tp &7to return home.");
        return true;
    }
}
