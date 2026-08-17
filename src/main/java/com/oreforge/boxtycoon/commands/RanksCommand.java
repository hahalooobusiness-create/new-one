package com.oreforge.boxtycoon.commands;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.rank.RankManager;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class RanksCommand implements CommandExecutor {

    private final OreForgePlugin plugin;

    public RanksCommand(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }

        String currentDisplay = plugin.getRankManager().getDisplayName(player);

        player.sendMessage(Msg.color("&6&l--- OreForge Ranks ---"));
        player.sendMessage(Msg.color("&7Your current rank: " + currentDisplay));
        player.sendMessage("");

        // Ladder is highest-first internally; print lowest-first so it reads
        // as a climb, with each rank's bonus visibly bigger than the last.
        var tiers = new java.util.ArrayList<>(plugin.getRankManager().getAllTiersHighestFirst());
        java.util.Collections.reverse(tiers);

        for (RankManager.RankTier tier : tiers) {
            boolean owned = player.hasPermission(tier.permission());
            int sellPercent = (int) Math.round(tier.sellBonus() * 100);
            String marker = owned ? "&a\u2713 " : "&7";
            String priceTag = owned ? "&a(Owned)" : "&f" + tier.price();

            player.sendMessage(Msg.color(marker + tier.displayName()
                    + " &7- &a+" + sellPercent + "% sell &7| &b+" + tier.slotBonus() + " slots &7- " + priceTag));
        }

        player.sendMessage("");
        RankManager.RankTier next = plugin.getRankManager().getNextRankUp(player);
        if (next != null) {
            int nextPercent = (int) Math.round(next.sellBonus() * 100);
            player.sendMessage(Msg.color("&e&lUpgrade to " + next.displayName() + "&e&l for +" + nextPercent
                    + "% sell and +" + next.slotBonus() + " generator slots!"));
        } else {
            player.sendMessage(Msg.color("&d&lYou have the highest rank. Thanks for supporting the server!"));
        }
        player.sendMessage(Msg.color("&7Purchase at: &f" + plugin.getConfig().getString("store-url", "your Tebex store")));
        return true;
    }
}
