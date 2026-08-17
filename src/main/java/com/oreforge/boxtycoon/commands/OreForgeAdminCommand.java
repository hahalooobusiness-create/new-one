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

import java.util.ArrayList;
import java.util.List;

public class OreForgeAdminCommand implements CommandExecutor {

    private final OreForgePlugin plugin;

    public OreForgeAdminCommand(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("oreforge.admin")) {
            Msg.send(sender, "&cYou don't have permission for that.");
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> {
                plugin.reloadConfig();
                plugin.getRankManager().reload();
                plugin.getGeneratorManager().reload();
                plugin.getCosmeticManager().reload();
                plugin.getBattlePassManager().reload();
                plugin.getCrateManager().reload();
                plugin.getWeeklyCrateManager().reapplyAfterCrateManagerReload(); // must run right after crate reload, see its javadoc
                plugin.getBoxManager().reload();
                Msg.send(sender, "&aConfig reloaded - ranks, generators, cosmetics, battle pass, crates, and ore values all applied live. "
                        + "&eNote: box size/gap/origin changes still need a restart (they'd desync existing box ownership math).");
            }
            case "give" -> handleGive(sender, args, true);
            case "take" -> handleGive(sender, args, false);
            case "givegems" -> handleGiveGems(sender, args, true);
            case "takegems" -> handleGiveGems(sender, args, false);
            case "setlevel" -> handleSetLevel(sender, args);
            case "rebuildbox" -> handleRebuild(sender, args);
            case "event" -> handleEvent(sender, args);
            case "voted" -> handleVoted(sender, args);
            case "sethalloffame" -> handleSetHallOfFame(sender);
            case "season" -> handleSeason(sender, args);
            case "rankpurchased" -> handleRankPurchased(sender, args);
            case "givecrate" -> handleGiveCrate(sender, args);
            case "subscription" -> handleSubscription(sender, args);
            default -> sendHelp(sender);
        }
        return true;
    }

    /**
     * OreForge+ subscription (Tebex recurring billing). Tebex fires this
     * SAME delivery command on every successful renewal, not just the first
     * purchase - so each call just extends expiry by another billing period
     * from whichever is later (now, or their current expiry if still active),
     * which naturally handles renewals arriving early/on-time/slightly late
     * without ever double-stacking or leaving a gap. If a renewal fails and
     * this never fires again, the subscription simply lapses at its existing
     * expiry - no separate "cancel" command needed.
     */
    private void handleSubscription(CommandSender sender, String[] args) {
        if (args.length < 3 || !"grant".equalsIgnoreCase(args[1])) {
            Msg.send(sender, "&cUsage: /oreforge subscription grant <player> [days]");
            return;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[2]);
        int days = args.length >= 4 ? Math.max(1, parseIntOr(args[3], 30)) : 30;

        PlayerData data = plugin.getDataManager().get(target.getUniqueId());
        long now = System.currentTimeMillis();
        long base = Math.max(now, data.getSubscriptionExpiresAt());
        data.setSubscriptionExpiresAt(base + (days * 86_400_000L));

        Player online = Bukkit.getPlayerExact(args[2]);
        if (online != null) {
            online.sendTitle(Msg.color("&b&lOreForge+ Active!"), Msg.color("&7Thank you for subscribing"), 10, 60, 15);
            online.playSound(online.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1.1f);
            Msg.send(online, "&b&lOreForge+ &7renewed! Active until a new payment is due.");
        }
        Msg.send(sender, "&aGranted/extended OreForge+ for " + args[2] + " by " + days + " day(s).");
    }

    /**
     * Add this as a SECOND delivery command on every rank's Tebex package,
     * alongside "lp user {player} parent add <rank>". Buying a rank currently
     * just silently grants a LuckPerms group with zero in-game acknowledgment -
     * this gives the purchase an actual celebratory moment (title, sound,
     * server-wide announcement), the same way every other purchase in this
     * plugin already does.
     */
    private void handleRankPurchased(CommandSender sender, String[] args) {
        if (args.length < 3) {
            Msg.send(sender, "&cUsage: /oreforge rankpurchased <player> <rank display name>");
            return;
        }
        String rankName = String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length));
        Player online = Bukkit.getPlayerExact(args[1]);

        if (online != null) {
            online.sendTitle(Msg.color("&6&lRANK UNLOCKED!"), Msg.color("&e" + rankName), 10, 60, 15);
            online.playSound(online.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            online.playSound(online.getLocation(), org.bukkit.Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1f, 1.2f);
            online.getWorld().spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, online.getLocation().add(0, 1, 0), 30, 0.5, 0.5, 0.5, 0.15);
            Bukkit.broadcastMessage(Msg.color("&6&l* &e" + online.getName() + " &6just became &e" + rankName + "&6! Thanks for supporting the server! &6&l*"));
        }
        Msg.send(sender, "&aCelebrated rank purchase for " + args[1] + ".");
    }

    /**
     * Grants a crate key directly, bypassing Gems entirely - the hook for a
     * Tebex package sold purely with real money (e.g. a premium "Mythic
     * Crate" bundle). Same online-required constraint as every other
     * physical-item grant in this plugin, for the same reason (no NBT-file
     * editing for offline inventories) - see handleVoted()'s javadoc.
     */
    private void handleGiveCrate(CommandSender sender, String[] args) {
        if (args.length < 3) {
            Msg.send(sender, "&cUsage: /oreforge givecrate <player> <crateId> [amount]");
            return;
        }
        String crateId = args[2];
        if (plugin.getCrateManager().getCrateType(crateId) == null) {
            Msg.send(sender, "&cUnknown crate type '" + crateId + "'. Check the 'crates' section in config.yml.");
            return;
        }
        int amount = args.length >= 4 ? Math.max(1, parseIntOr(args[3], 1)) : 1;

        Player online = Bukkit.getPlayerExact(args[1]);
        if (online == null) {
            Msg.send(sender, "&cThat player must be online to receive a crate key.");
            return;
        }

        var overflow = online.getInventory().addItem(plugin.getCrateManager().createCrateKeyItem(crateId, amount));
        overflow.values().forEach(leftover -> online.getWorld().dropItemNaturally(online.getLocation(), leftover));

        online.playSound(online.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.3f);
        Msg.send(online, "&d&lThank you for your purchase! &7You received " + amount + "x crate key(s).");
        Msg.send(sender, "&aGave " + amount + "x '" + crateId + "' crate key(s) to " + args[1] + ".");
    }

    /** Captures the sender's current standing location as the Hall of Fame podium spot, persisted to config.yml. */
    private void handleSetHallOfFame(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            Msg.send(sender, "&cThis command needs a location - run it in-game, not from console.");
            return;
        }
        org.bukkit.Location loc = player.getLocation();
        plugin.getConfig().set("hall-of-fame.x", loc.getBlockX());
        plugin.getConfig().set("hall-of-fame.y", loc.getBlockY());
        plugin.getConfig().set("hall-of-fame.z", loc.getBlockZ());
        plugin.saveConfig();

        // Refresh immediately at the new spot instead of waiting for the next scheduled cycle.
        var topNetWorth = plugin.computeTopNetWorth(3);
        plugin.getPodiumManager().refresh(topNetWorth);

        Msg.send(sender, "&aHall of Fame podium set to your current location and refreshed.");
    }

    private void handleSeason(CommandSender sender, String[] args) {
        if (args.length < 2 || !"reset".equalsIgnoreCase(args[1])) {
            Msg.send(sender, "&cUsage: /oreforge season reset");
            return;
        }

        int count = plugin.getBattlePassManager().resetSeason();
        Bukkit.broadcastMessage(Msg.color("&b&l* A NEW BATTLE PASS SEASON HAS BEGUN! &7Progress has reset - start climbing again! &b&l*"));
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.playSound(online.getLocation(), org.bukkit.Sound.ENTITY_ENDER_DRAGON_GROWL, 0.5f, 1.5f);
        }
        Msg.send(sender, "&aBattle Pass season reset for " + count + " player(s).");
    }

    /**
     * Hooked up the same way Tebex is: a vote-listener plugin (Votifier is the
     * standard) is configured to run "oreforge voted {username}" whenever a
     * player votes, instead of OreForge depending on Votifier's API directly.
     * Zero new dependency, zero extra compile risk - same integration pattern
     * already proven with Tebex's Gems delivery command.
     *
     * If the player is online, they get a Vote Crate key (variable reward,
     * more exciting) instead of a flat amount. If they're offline, a physical
     * item can't be delivered to their inventory without NBT file editing, so
     * it falls back to the flat currency reward, which works regardless of
     * online status - reliability for the common "voted while offline" case
     * over excitement for a case that can't be delivered anyway.
     */
    private void handleVoted(CommandSender sender, String[] args) {
        if (args.length < 2) {
            Msg.send(sender, "&cUsage: /oreforge voted <player>");
            return;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        Player online = Bukkit.getPlayerExact(args[1]);

        if (online != null && plugin.getCrateManager().getCrateType("vote") != null) {
            var overflow = online.getInventory().addItem(plugin.getCrateManager().createCrateKeyItem("vote", 1));
            overflow.values().forEach(leftover -> online.getWorld().dropItemNaturally(online.getLocation(), leftover));
            Msg.send(online, "&b&lTHANKS FOR VOTING! &7You received a Vote Crate key - right-click it to open!");
            online.playSound(online.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
        } else {
            double coinReward = plugin.getConfig().getDouble("vote-rewards.coins", 1000);
            double gemReward = plugin.getConfig().getDouble("vote-rewards.gems", 20);
            if (coinReward > 0) plugin.getEconomyManager().deposit(target.getUniqueId(), coinReward);
            if (gemReward > 0) plugin.getEconomyManager().depositGems(target.getUniqueId(), gemReward);
        }

        Msg.send(sender, "&aGave vote rewards to " + args[1] + ".");
    }

    private void handleEvent(CommandSender sender, String[] args) {
        if (args.length < 2) {
            Msg.send(sender, "&cUsage: /oreforge event <start-double-sell|stop|orerain|status> [hours]");
            return;
        }

        switch (args[1].toLowerCase()) {
            case "start-double-sell" -> {
                int hours = args.length >= 3 ? parseIntOr(args[2], plugin.getConfig().getInt("events.double-sell.default-duration-hours", 48))
                        : plugin.getConfig().getInt("events.double-sell.default-duration-hours", 48);
                double bonus = plugin.getConfig().getDouble("events.double-sell.default-bonus", 1.0);
                plugin.getEventManager().startDoubleSell(hours * 3_600_000L, bonus);

                int percent = (int) Math.round(bonus * 100);
                Bukkit.broadcastMessage(Msg.color(
                        "&6&l* DOUBLE SELL EVENT STARTED! &e+" + percent + "% sell bonus for the next " + hours + " hours! &6&l*"
                ));
            }
            case "stop" -> {
                plugin.getEventManager().stop();
                Bukkit.broadcastMessage(Msg.color("&7The current server event has ended."));
            }
            case "orerain" -> {
                String materialName = plugin.getConfig().getString("events.ore-rain.material", "EMERALD_ORE");
                int count = plugin.getConfig().getInt("events.ore-rain.count-per-box", 3);
                org.bukkit.Material material = org.bukkit.Material.matchMaterial(materialName);
                if (material == null) {
                    Msg.send(sender, "&cInvalid material in config: events.ore-rain.material");
                    return;
                }
                plugin.getBoxManager().seedBonusOre(material, count);
                Bukkit.broadcastMessage(Msg.color(
                        "&b&l* ORE RAIN! &bBonus ore has appeared in every box - go check yours! &b&l*"
                ));
            }
            case "status" -> Msg.send(sender, "&7" + plugin.getEventManager().getStatusMessage());
            default -> Msg.send(sender, "&cUsage: /oreforge event <start-double-sell|stop|orerain|status> [hours]");
        }
    }

    private int parseIntOr(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void handleGiveGems(CommandSender sender, String[] args, boolean give) {
        if (args.length < 3) {
            Msg.send(sender, "&cUsage: /oreforge " + (give ? "givegems" : "takegems") + " <player> <amount>");
            return;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        double amount;
        try {
            amount = Double.parseDouble(args[2]);
        } catch (NumberFormatException e) {
            Msg.send(sender, "&cInvalid amount.");
            return;
        }

        if (give) {
            plugin.getEconomyManager().depositGems(target.getUniqueId(), amount);
        } else {
            plugin.getEconomyManager().withdrawGems(target.getUniqueId(), amount);
        }
        Msg.send(sender, "&a" + (give ? "Gave" : "Took") + " " + String.format("%,.0f", amount) + " Gems &a"
                + (give ? "to" : "from") + " " + args[1] + ".");
    }

    private void handleGive(CommandSender sender, String[] args, boolean give) {
        if (args.length < 3) {
            Msg.send(sender, "&cUsage: /oreforge " + (give ? "give" : "take") + " <player> <amount>");
            return;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        double amount;
        try {
            amount = Double.parseDouble(args[2]);
        } catch (NumberFormatException e) {
            Msg.send(sender, "&cInvalid amount.");
            return;
        }

        if (give) {
            plugin.getEconomyManager().deposit(target.getUniqueId(), amount);
        } else {
            plugin.getEconomyManager().withdraw(target.getUniqueId(), amount);
        }
        Msg.send(sender, "&a" + (give ? "Gave" : "Took") + " " + Msg.money(amount) + " &a" + (give ? "to" : "from") + " " + args[1] + ".");
    }

    private void handleSetLevel(CommandSender sender, String[] args) {
        if (args.length < 3) {
            Msg.send(sender, "&cUsage: /oreforge setlevel <player> <level>");
            return;
        }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        int level;
        try {
            level = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            Msg.send(sender, "&cInvalid level.");
            return;
        }
        PlayerData data = plugin.getDataManager().get(target.getUniqueId());
        data.setPickaxeLevel(level);
        Msg.send(sender, "&aSet " + args[1] + "'s pickaxe level to " + level + ".");
    }

    private void handleRebuild(CommandSender sender, String[] args) {
        if (args.length < 2) {
            Msg.send(sender, "&cUsage: /oreforge rebuildbox <player>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            Msg.send(sender, "&cThat player must be online to rebuild their box.");
            return;
        }
        plugin.getBoxManager().assignAndBuild(target);
        Msg.send(sender, "&aRebuilt " + target.getName() + "'s box.");
    }

    private void sendHelp(CommandSender sender) {
        List<String> lines = new ArrayList<>();
        lines.add("&6&lOreForge Admin Commands");
        lines.add("&e/oreforge reload &7- reload config.yml");
        lines.add("&e/oreforge give <player> <amount> &7- add balance");
        lines.add("&e/oreforge take <player> <amount> &7- remove balance");
        lines.add("&e/oreforge givegems <player> <amount> &7- add Gems (used by Tebex on purchase)");
        lines.add("&e/oreforge takegems <player> <amount> &7- remove Gems");
        lines.add("&e/oreforge setlevel <player> <level> &7- set pickaxe level");
        lines.add("&e/oreforge rebuildbox <player> &7- force-rebuild an online player's box");
        lines.add("&e/oreforge event start-double-sell [hours] &7- start a Double Sell event");
        lines.add("&e/oreforge event orerain &7- seed bonus ore into every box");
        lines.add("&e/oreforge event stop &7- end the current event early");
        lines.add("&e/oreforge event status &7- check the active event");
        lines.add("&e/oreforge voted <player> &7- grant vote rewards (hook up a vote plugin to run this)");
        lines.add("&e/oreforge sethalloffame &7- set the podium to your current location");
        lines.add("&e/oreforge season reset &7- start a new Battle Pass season for everyone");
        lines.add("&e/oreforge rankpurchased <player> <rank name> &7- celebrate a Tebex rank purchase");
        lines.add("&e/oreforge givecrate <player> <crateId> [amount] &7- grant a crate key directly (real-money Tebex hook)");
        lines.add("&e/oreforge subscription grant <player> [days] &7- grant/renew OreForge+ (Tebex recurring billing hook)");
        lines.forEach(line -> sender.sendMessage(Msg.color(line)));
    }
}
