package com.oreforge.boxtycoon.commands;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.auction.AuctionManager;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;

public class AuctionCommand implements CommandExecutor {

    private final OreForgePlugin plugin;

    public AuctionCommand(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }

        if (args.length == 0) {
            sendUsage(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "sell" -> handleSell(player, args);
            case "list" -> handleList(player);
            case "buy" -> handleBuy(player, args);
            case "cancel" -> handleCancel(player, args);
            case "mylistings" -> handleMyListings(player);
            default -> sendUsage(player);
        }
        return true;
    }

    private void sendUsage(Player player) {
        player.sendMessage(Msg.color("&6&l--- Auction House ---"));
        player.sendMessage(Msg.color("&e/ah sell <price> <coins|gems> [amount] &7- list the item in your hand"));
        player.sendMessage(Msg.color("&e/ah list &7- browse active listings"));
        player.sendMessage(Msg.color("&e/ah buy <id> &7- purchase a listing"));
        player.sendMessage(Msg.color("&e/ah cancel <id> &7- cancel your own listing"));
        player.sendMessage(Msg.color("&e/ah mylistings &7- see only your own listings"));
    }

    private void handleSell(Player player, String[] args) {
        if (args.length < 3) {
            Msg.send(player, "&cUsage: /ah sell <price> <coins|gems> [amount]");
            return;
        }

        ItemStack held = player.getInventory().getItemInMainHand();
        if (held == null || held.getType() == Material.AIR) {
            Msg.send(player, "&cHold the item you want to sell in your hand first.");
            return;
        }
        if (plugin.getPickaxeManager().isOreForgePickaxe(held)) {
            Msg.send(player, "&cYour OreForge Pickaxe can't be traded - it's tied to your own progression.");
            return;
        }

        int maxListings = plugin.getConfig().getInt("auction-house.max-listings-per-player", 5);
        if (plugin.getAuctionManager().countListingsBySeller(player.getUniqueId()) >= maxListings) {
            Msg.send(player, "&cYou already have " + maxListings + " active listings - cancel or wait for one to sell first.");
            return;
        }

        double price;
        try {
            price = Double.parseDouble(args[1]);
        } catch (NumberFormatException e) {
            Msg.send(player, "&cInvalid price.");
            return;
        }
        if (price <= 0) {
            Msg.send(player, "&cPrice must be positive.");
            return;
        }

        String currency = args[2].equalsIgnoreCase("gems") ? "gems" : "coins";

        int sellAmount = held.getAmount();
        if (args.length >= 4) {
            try {
                sellAmount = Integer.parseInt(args[3]);
            } catch (NumberFormatException e) {
                Msg.send(player, "&cInvalid amount.");
                return;
            }
        }
        if (sellAmount <= 0 || sellAmount > held.getAmount()) {
            Msg.send(player, "&cInvalid amount - you're holding " + held.getAmount() + ".");
            return;
        }

        // Build the exact item being listed, then remove it from the seller's
        // hand FIRST, before the listing exists anywhere - there is never a
        // moment where the item is both in their inventory and in a listing.
        ItemStack listingItem = held.clone();
        listingItem.setAmount(sellAmount);

        if (sellAmount >= held.getAmount()) {
            player.getInventory().setItemInMainHand(null);
        } else {
            held.setAmount(held.getAmount() - sellAmount);
        }

        int id = plugin.getAuctionManager().createListing(player.getUniqueId(), listingItem, price, currency);
        String currencyLabel = currency.equals("gems") ? "&d" + String.format("%,.0f", price) + " Gems" : "&a$" + String.format("%,.2f", price);
        Msg.send(player, "&aListed &f" + sellAmount + "x " + itemName(listingItem) + " &afor " + Msg.color(currencyLabel) + " &a(ID: &f" + id + "&a).");
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_TRADE, 1f, 1.2f);
    }

    private void handleBuy(Player player, String[] args) {
        if (args.length < 2) {
            Msg.send(player, "&cUsage: /ah buy <id>");
            return;
        }
        int id;
        try {
            id = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            Msg.send(player, "&cInvalid listing ID.");
            return;
        }

        AuctionManager.Listing listing = plugin.getAuctionManager().getListing(id);
        if (listing == null) {
            Msg.send(player, "&cThat listing doesn't exist (already sold or cancelled?).");
            return;
        }

        // Block self-purchase. Not an exploit in the player's favour (the fee
        // means they'd LOSE money), but it's a confusing trap that would
        // silently cost someone 5% for no reason - /ah cancel is what they
        // actually want, so point them there instead.
        if (listing.seller().equals(player.getUniqueId())) {
            Msg.send(player, "&cThat's your own listing - use &f/ah cancel " + id + " &cto take it back for free.");
            return;
        }

        double feePercent = plugin.getConfig().getDouble("auction-house.fee-percent", 5) / 100.0;
        double sellerReceives = listing.price() * (1 - feePercent);
        boolean isGems = "gems".equals(listing.currency());

        // Withdraw from the buyer FIRST. If this fails, nothing else happens -
        // the listing stays exactly as it was, no partial state anywhere.
        boolean paid = isGems
                ? plugin.getEconomyManager().withdrawGems(player.getUniqueId(), listing.price())
                : plugin.getEconomyManager().withdraw(player.getUniqueId(), listing.price());

        if (!paid) {
            String currencyLabel = isGems ? String.format("%,.0f", listing.price()) + " Gems" : "$" + String.format("%,.2f", listing.price());
            Msg.send(player, "&cYou need " + currencyLabel + " for that.");
            return;
        }

        if (isGems) {
            plugin.getEconomyManager().depositGems(listing.seller(), sellerReceives);
        } else {
            plugin.getEconomyManager().deposit(listing.seller(), sellerReceives);
        }

        Map<Integer, ItemStack> overflow = player.getInventory().addItem(listing.item());
        overflow.values().forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));

        plugin.getAuctionManager().removeListing(id);

        Msg.send(player, "&aPurchased &f" + listing.item().getAmount() + "x " + itemName(listing.item()) + "&a!");
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.3f);

        Player seller = Bukkit.getPlayer(listing.seller());
        if (seller != null) {
            Msg.send(seller, "&aYour listing (&f#" + id + "&a) sold to &f" + player.getName() + "&a!");
            seller.playSound(seller.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
        }
    }

    private void handleCancel(Player player, String[] args) {
        if (args.length < 2) {
            Msg.send(player, "&cUsage: /ah cancel <id>");
            return;
        }
        int id;
        try {
            id = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            Msg.send(player, "&cInvalid listing ID.");
            return;
        }

        AuctionManager.Listing listing = plugin.getAuctionManager().getListing(id);
        if (listing == null) {
            Msg.send(player, "&cThat listing doesn't exist.");
            return;
        }
        if (!listing.seller().equals(player.getUniqueId()) && !player.hasPermission("oreforge.admin")) {
            Msg.send(player, "&cThat's not your listing.");
            return;
        }

        Map<Integer, ItemStack> overflow = player.getInventory().addItem(listing.item());
        overflow.values().forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));

        plugin.getAuctionManager().removeListing(id);
        Msg.send(player, "&aListing cancelled - your item has been returned.");
    }

    private void handleList(Player player) {
        List<AuctionManager.Listing> all = plugin.getAuctionManager().getAllListings();
        showListings(player, all, "&6&l--- Auction House Listings ---");
    }

    private void handleMyListings(Player player) {
        List<AuctionManager.Listing> mine = plugin.getAuctionManager().getListingsBySeller(player.getUniqueId());
        showListings(player, mine, "&6&l--- Your Listings ---");
    }

    private void showListings(Player player, List<AuctionManager.Listing> listings, String header) {
        player.sendMessage(Msg.color(header));
        if (listings.isEmpty()) {
            player.sendMessage(Msg.color("&7No listings found."));
            return;
        }

        int shown = 0;
        for (AuctionManager.Listing listing : listings) {
            if (shown >= 10) {
                player.sendMessage(Msg.color("&7...and " + (listings.size() - shown) + " more."));
                break;
            }
            String sellerName = Bukkit.getOfflinePlayer(listing.seller()).getName();
            String currencyLabel = "gems".equals(listing.currency())
                    ? "&d" + String.format("%,.0f", listing.price()) + " Gems"
                    : "&a$" + String.format("%,.2f", listing.price());
            player.sendMessage(Msg.color("&f#" + listing.id() + " &7" + listing.item().getAmount() + "x " + itemName(listing.item())
                    + " &7- " + currencyLabel + " &7(" + (sellerName != null ? sellerName : "Unknown") + ") &8- /ah buy " + listing.id()));
            shown++;
        }
    }

    private String itemName(ItemStack item) {
        if (item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            return item.getItemMeta().getDisplayName();
        }
        return item.getType().name();
    }
}
