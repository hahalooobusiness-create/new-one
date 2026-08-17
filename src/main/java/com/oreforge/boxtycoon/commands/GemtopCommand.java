package com.oreforge.boxtycoon.commands;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class GemtopCommand implements CommandExecutor {

    private final OreForgePlugin plugin;

    public GemtopCommand(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        List<Map.Entry<UUID, Double>> top = plugin.getDataManager().getTopGems(10);

        if (top.isEmpty()) {
            Msg.send(sender, "&7No Gems recorded yet.");
            return true;
        }

        sender.sendMessage(Msg.color("&d&l--- OreForge Top Gems ---"));
        int rank = 1;
        for (Map.Entry<UUID, Double> entry : top) {
            OfflinePlayer player = Bukkit.getOfflinePlayer(entry.getKey());
            String name = player.getName() != null ? player.getName() : "Unknown";
            sender.sendMessage(Msg.color("&e#" + rank + " &f" + name + " &7- &d" + String.format("%,.0f", entry.getValue()) + " Gems"));
            rank++;
        }
        return true;
    }
}
