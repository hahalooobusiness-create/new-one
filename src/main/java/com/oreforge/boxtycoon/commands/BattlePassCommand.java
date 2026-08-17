package com.oreforge.boxtycoon.commands;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.battlepass.BattlePassManager;
import com.oreforge.boxtycoon.data.PlayerData;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class BattlePassCommand implements CommandExecutor {

    private final OreForgePlugin plugin;

    public BattlePassCommand(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }

        BattlePassManager bp = plugin.getBattlePassManager();
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());

        if (args.length >= 1 && "buy".equalsIgnoreCase(args[0])) {
            if (bp.buyPremium(player)) {
                Msg.send(player, "&b&lPREMIUM PASS UNLOCKED! &7You can now claim the premium reward track.");
                player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
                player.sendTitle(Msg.color("&b&lPREMIUM PASS!"), Msg.color("&7Premium rewards unlocked"), 10, 50, 15);
            } else if (data.hasBattlePassPremium()) {
                Msg.send(player, "&cYou already have the Premium Pass.");
            } else {
                Msg.send(player, "&cYou need &d" + String.format("%,.0f", bp.premiumCostGems()) + " Gems &cfor the Premium Pass.");
            }
            return true;
        }

        if (args.length >= 2 && "claim".equalsIgnoreCase(args[0])) {
            try {
                int tier = Integer.parseInt(args[1]);
                String track = args.length >= 3 ? args[2] : "free";
                Msg.send(player, bp.claim(player, tier, track));
            } catch (NumberFormatException e) {
                Msg.send(player, "&cUsage: /battlepass claim <tier> <free|premium>");
            }
            return true;
        }

        int tier = bp.currentTier(data);
        int xpInto = bp.xpIntoCurrentTier(data);
        int xpPerTier = plugin.getConfig().getInt("battle-pass.xp-per-tier", 200);

        player.sendMessage(Msg.color("&b&l--- Battle Pass ---"));
        player.sendMessage(Msg.color("&7Tier: &f" + tier + "/" + bp.maxTier() + " &7(" + xpInto + "/" + xpPerTier + " XP to next tier)"));
        player.sendMessage(Msg.color("&7Premium: " + (data.hasBattlePassPremium() ? "&aUnlocked" : "&cLocked &7(/battlepass buy)")));
        player.sendMessage(Msg.color("&7Use &f/battlepass claim <tier> <free|premium> &7to claim a reward you've reached."));
        return true;
    }
}
