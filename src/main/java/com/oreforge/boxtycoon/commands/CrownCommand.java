package com.oreforge.boxtycoon.commands;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class CrownCommand implements CommandExecutor {

    private final OreForgePlugin plugin;

    public CrownCommand(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = plugin.getCrownManager().getCurrentHolderName();
        if (name == null) {
            Msg.send(sender, "&7No one holds the Richest Player crown yet.");
        } else {
            Msg.send(sender, "&6&l\u265B &e" + name + " &6currently holds the Richest Player crown! &6&l\u265B");
        }
        return true;
    }
}
