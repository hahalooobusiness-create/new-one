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

public class TopCommand implements CommandExecutor {

    private final OreForgePlugin plugin;

    public TopCommand(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String type = args.length > 0 ? args[0].toLowerCase() : "networth";

        switch (type) {
            case "prestige" -> showBoard(sender, "Prestige", plugin.getDataManager().getTopPrestige(10), v -> String.valueOf(v.intValue()));
            case "playtime" -> showBoard(sender, "Playtime", plugin.getDataManager().getTopPlaytime(10), this::formatPlaytime);
            case "networth" -> showNetworth(sender);
            default -> Msg.send(sender, "&cUsage: /top <prestige|networth|playtime>");
        }
        return true;
    }

    private void showBoard(CommandSender sender, String title, List<Map.Entry<UUID, Double>> entries, java.util.function.Function<Double, String> formatter) {
        if (entries.isEmpty()) {
            Msg.send(sender, "&7No data recorded yet.");
            return;
        }
        sender.sendMessage(Msg.color("&6&l--- OreForge Top " + title + " ---"));
        int rank = 1;
        for (Map.Entry<UUID, Double> entry : entries) {
            String name = nameOf(entry.getKey());
            sender.sendMessage(Msg.color("&e#" + rank + " &f" + name + " &7- &f" + formatter.apply(entry.getValue())));
            rank++;
        }
    }

    private void showNetworth(CommandSender sender) {
        List<Map.Entry<UUID, Double>> ranked = plugin.computeTopNetWorth(10);

        if (ranked.isEmpty()) {
            Msg.send(sender, "&7No data recorded yet.");
            return;
        }

        sender.sendMessage(Msg.color("&6&l--- OreForge Top Net Worth ---"));
        int rank = 1;
        for (Map.Entry<UUID, Double> entry : ranked) {
            sender.sendMessage(Msg.color("&e#" + rank + " &f" + nameOf(entry.getKey()) + " &7- &a$" + String.format("%,.0f", entry.getValue())));
            rank++;
        }
    }

    private String nameOf(UUID uuid) {
        OfflinePlayer player = Bukkit.getOfflinePlayer(uuid);
        return player.getName() != null ? player.getName() : "Unknown";
    }

    private String formatPlaytime(double totalSeconds) {
        long hours = (long) totalSeconds / 3600;
        long minutes = ((long) totalSeconds % 3600) / 60;
        return hours + "h " + minutes + "m";
    }
}
