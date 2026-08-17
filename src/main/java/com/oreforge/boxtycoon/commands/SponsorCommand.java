package com.oreforge.boxtycoon.commands;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SponsorCommand implements CommandExecutor {

    private final OreForgePlugin plugin;

    public SponsorCommand(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }

        double cost = plugin.getConfig().getDouble("sponsor-event.gem-cost", 2000);

        if (plugin.getEventManager().isActive()) {
            Msg.send(player, "&cAn event is already running - " + plugin.getEventManager().getStatusMessage());
            return true;
        }

        if (args.length == 0) {
            Msg.send(player, "&eUsage: /sponsor doublesell &7- costs &d" + String.format("%,.0f", cost)
                    + " Gems&7, triggers a sell bonus for the &fwhole server&7, not just you.");
            return true;
        }

        if (!"doublesell".equalsIgnoreCase(args[0])) {
            Msg.send(player, "&cUnknown event type. Usage: /sponsor doublesell");
            return true;
        }

        if (!plugin.getEconomyManager().withdrawGems(player.getUniqueId(), cost)) {
            Msg.send(player, "&cYou need &d" + String.format("%,.0f", cost) + " Gems &cto sponsor this event.");
            return true;
        }

        int hours = plugin.getConfig().getInt("sponsor-event.duration-hours", 2);
        double bonus = plugin.getConfig().getDouble("sponsor-event.bonus", 0.5);
        plugin.getEventManager().startDoubleSell(hours * 3_600_000L, bonus);

        int percent = (int) Math.round(bonus * 100);
        Bukkit.broadcastMessage(Msg.color("&6&l* &e" + player.getName() + " &6sponsored a Double Sell Event! &e+" + percent
                + "% sell bonus for everyone, &ffor the next " + hours + " hours&e! Thanks " + player.getName() + "! &6&l*"));
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.playSound(online.getLocation(), org.bukkit.Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1f, 1f);
        }
        return true;
    }
}
