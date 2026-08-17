package com.oreforge.boxtycoon.commands;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class QuestsCommand implements CommandExecutor {

    private final OreForgePlugin plugin;

    public QuestsCommand(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }

        if (args.length >= 2 && "claim".equalsIgnoreCase(args[0])) {
            Msg.send(player, plugin.getQuestManager().claim(player, args[1].toLowerCase()));
            return true;
        }

        player.sendMessage(Msg.color("&6&l--- Today's Quests ---"));
        for (String line : plugin.getQuestManager().getStatusLines(player)) {
            player.sendMessage(line);
        }
        player.sendMessage(Msg.color("&7Resets daily. Use &f/quests claim <mine|collect|earn> &7once a quest is ready."));
        return true;
    }
}
