package com.oreforge.boxtycoon.commands;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class FusionCommand implements CommandExecutor {

    private final OreForgePlugin plugin;

    public FusionCommand(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }

        int minAmount = plugin.getConfig().getInt("ore-fusion.min-fuse-amount", 3);
        int owned = plugin.getCrystalManager().countCrystalItems(player);

        if (args.length == 0) {
            Msg.send(player, "&eUsage: /fuse <amount> &7- fuse at least &f" + minAmount
                    + " &7Crystal Ore at once for a bonus payout. You have &d" + owned + " &7Crystal Ore.");
            return true;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[0]);
        } catch (NumberFormatException e) {
            Msg.send(player, "&cInvalid amount.");
            return true;
        }

        if (amount < minAmount) {
            Msg.send(player, "&cFuse at least " + minAmount + " Crystal Ore at once to get any bonus.");
            return true;
        }

        if (!plugin.getCrystalManager().removeCrystalItems(player, amount)) {
            Msg.send(player, "&cYou don't have " + amount + " Crystal Ore. You have &d" + owned + "&c.");
            return true;
        }

        double crystalValue = plugin.getConfig().getDouble("crystal.sell-value", 2000);
        double bonusPerItem = plugin.getConfig().getDouble("ore-fusion.bonus-per-item", 0.05);
        double maxBonus = plugin.getConfig().getDouble("ore-fusion.max-bonus", 0.5);
        double bonus = Math.min(maxBonus, (amount - 1) * bonusPerItem);

        double payout = crystalValue * amount * (1 + bonus);
        plugin.getEconomyManager().deposit(player.getUniqueId(), payout);

        // Fusing has to count as real activity, not a way to skip the game.
        // Without this, fusing would be strictly better than placing and
        // mining crystals normally: same (higher, even) payout, but bypassing
        // quests, lifetime stats, and the Community Goal entirely - making the
        // "engage more deeply" bonus actually the optimal way to disengage.
        com.oreforge.boxtycoon.data.PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        for (int i = 0; i < amount; i++) {
            data.incrementLifetimeCrystalsSold();
            plugin.getCommunityGoalManager().onBlockMined();
        }
        data.addLifetimeCoinsEarned(payout);
        plugin.getQuestManager().onOreSaleEarned(player, payout);

        int bonusPercent = (int) Math.round(bonus * 100);
        Msg.send(player, "&d&lFUSION COMPLETE! &7Fused &f" + amount + " &7Crystal Ore for &a$"
                + String.format("%,.2f", payout) + " &7(&a+" + bonusPercent + "% bonus&7).");
        player.playSound(player.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 1f, 1.2f);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.5f);
        player.getWorld().spawnParticle(Particle.DRAGON_BREATH, player.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.05);
        return true;
    }
}
