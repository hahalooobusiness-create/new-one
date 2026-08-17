package com.oreforge.boxtycoon.util;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;

public class Msg {

    public static final String PREFIX = ChatColor.GOLD + "" + ChatColor.BOLD + "OreForge " + ChatColor.DARK_GRAY + "» " + ChatColor.RESET;

    public static void send(CommandSender to, String message) {
        to.sendMessage(PREFIX + ChatColor.translateAlternateColorCodes('&', message));
    }

    public static String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    public static String money(double amount) {
        return ChatColor.GREEN + "$" + String.format("%,.2f", amount);
    }
}
