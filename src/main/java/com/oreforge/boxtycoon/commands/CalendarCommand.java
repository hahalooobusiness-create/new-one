package com.oreforge.boxtycoon.commands;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.data.PlayerData;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CalendarCommand implements CommandExecutor {

    private final OreForgePlugin plugin;

    public CalendarCommand(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }

        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        int currentStreak = data.getLoginStreak();

        ConfigurationSection section = plugin.getConfig().getConfigurationSection("login-streak.rewards");
        player.sendMessage(Msg.color("&6&l--- Login Streak Calendar ---"));
        player.sendMessage(Msg.color("&7Current streak: &f" + currentStreak + " day(s)"));
        player.sendMessage("");

        if (section == null) {
            player.sendMessage(Msg.color("&7No streak rewards configured."));
            return true;
        }

        List<Integer> days = new ArrayList<>();
        for (String key : section.getKeys(false)) {
            try {
                days.add(Integer.parseInt(key));
            } catch (NumberFormatException ignored) {
                // non-numeric key, skip
            }
        }
        Collections.sort(days);

        for (int day : days) {
            double coins = section.getDouble(day + ".coins", 0);
            double gems = section.getDouble(day + ".gems", 0);

            StringBuilder reward = new StringBuilder();
            if (coins > 0) reward.append("&a$").append(String.format("%,.0f", coins)).append(" ");
            if (gems > 0) reward.append("&d").append(String.format("%,.0f", gems)).append(" Gems");

            String marker = day == currentStreak ? " &e\u2190 today"
                    : day < currentStreak ? " &7(passed)"
                    : "";

            player.sendMessage(Msg.color("&7Day " + day + ": &f" + reward + marker));
        }

        player.sendMessage("");
        player.sendMessage(Msg.color("&7The streak holds at the last configured day if you keep logging in beyond it."));
        return true;
    }
}
