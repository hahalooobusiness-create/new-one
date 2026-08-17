package com.oreforge.boxtycoon.commands;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.data.PlayerData;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class StatsCommand implements CommandExecutor {

    private final OreForgePlugin plugin;

    public StatsCommand(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }

        java.util.UUID targetId;
        String displayName;
        if (args.length >= 1) {
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
            targetId = target.getUniqueId();
            displayName = target.getName() != null ? target.getName() : args[0];
        } else {
            targetId = player.getUniqueId();
            displayName = player.getName();
        }

        PlayerData data = plugin.getDataManager().get(targetId);

        long hours = data.getTotalPlaytimeSeconds() / 3600;
        long minutes = (data.getTotalPlaytimeSeconds() % 3600) / 60;

        player.sendMessage(Msg.color("&6&l--- " + displayName + "'s Stats ---"));
        player.sendMessage(Msg.color("&7Balance: &a$" + String.format("%,.0f", data.getBalance())));
        player.sendMessage(Msg.color("&7Gems: &d" + String.format("%,.0f", data.getGems())));
        player.sendMessage(Msg.color("&7Pickaxe Level: &f" + data.getPickaxeLevel() + " &7| Prestige: &f" + data.getPrestige() + " &7| Ascension: &d" + data.getAscensionLevel()));
        player.sendMessage(Msg.color("&7Box Depth Tier: &f" + data.getBoxHeightTier()));
        player.sendMessage(Msg.color("&7Lifetime Blocks Mined: &f" + String.format("%,d", data.getLifetimeBlocksMined())));
        player.sendMessage(Msg.color("&7Lifetime Coins Earned: &a$" + String.format("%,.0f", data.getLifetimeCoinsEarned())));
        player.sendMessage(Msg.color("&7Crystals Sold: &d" + data.getLifetimeCrystalsSold()));
        player.sendMessage(Msg.color("&7Login Streak: &f" + data.getLoginStreak() + " days"));
        player.sendMessage(Msg.color("&7Playtime: &f" + hours + "h " + minutes + "m"));
        if (data.isSubscriptionActive()) {
            long daysLeft = Math.max(0, (data.getSubscriptionExpiresAt() - System.currentTimeMillis()) / 86_400_000L);
            player.sendMessage(Msg.color("&b&lOreForge+: &bActive &7(" + daysLeft + "d remaining)"));
        }
        if (data.hasAutoCollector()) {
            player.sendMessage(Msg.color("&6Auto-Collector: &aOwned"));
        }
        return true;
    }
}
