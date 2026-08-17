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

public class ReferralCommand implements CommandExecutor {

    private final OreForgePlugin plugin;

    public ReferralCommand(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }

        if (args.length < 1) {
            Msg.send(player, "&cUsage: /referral <friend's username>");
            return true;
        }

        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        if (data.getReferredBy() != null) {
            Msg.send(player, "&cYou've already used a referral code.");
            return true;
        }

        OfflinePlayer referrer = Bukkit.getOfflinePlayer(args[0]);
        if (referrer.getUniqueId().equals(player.getUniqueId())) {
            Msg.send(player, "&cYou can't refer yourself.");
            return true;
        }
        if (!referrer.hasPlayedBefore()) {
            Msg.send(player, "&cThat player hasn't played here before.");
            return true;
        }

        data.setReferredBy(referrer.getUniqueId());
        Msg.send(player, "&aReferral accepted! Keep playing - you and " + referrer.getName()
                + " will both earn a Gems bonus once you hit the milestone.");
        return true;
    }
}
