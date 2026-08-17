package com.oreforge.boxtycoon.commands;

import com.oreforge.boxtycoon.OreForgePlugin;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class OreForgeTabCompleter implements TabCompleter {

    private final OreForgePlugin plugin;

    private static final List<String> BOX_SUBCOMMANDS = List.of("create", "tp", "reset", "expand");
    private static final List<String> ADMIN_SUBCOMMANDS = List.of("reload", "give", "take", "givegems", "takegems", "setlevel", "rebuildbox", "event", "voted", "sethalloffame", "season", "rankpurchased", "givecrate", "subscription");
    private static final List<String> TOP_SUBCOMMANDS = List.of("prestige", "networth", "playtime");
    private static final List<String> EVENT_SUBCOMMANDS = List.of("start-double-sell", "stop", "orerain", "status");
    private static final List<String> QUEST_KEYS = List.of("mine", "collect", "earn");
    private static final List<String> COSMETIC_TYPES = List.of("trail", "tag", "theme", "customtag", "pickaxeskin");
    private static final List<String> BATTLEPASS_SUBCOMMANDS = List.of("buy", "claim");
    private static final List<String> BATTLEPASS_TRACKS = List.of("free", "premium");
    private static final List<String> AH_SUBCOMMANDS = List.of("sell", "list", "buy", "cancel", "mylistings");
    private static final List<String> AH_CURRENCIES = List.of("coins", "gems");

    public OreForgeTabCompleter(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String name = command.getName().toLowerCase();

        if (name.equals("box") && args.length == 1) {
            return filter(BOX_SUBCOMMANDS, args[0]);
        }

        if (name.equals("top") && args.length == 1) {
            return filter(TOP_SUBCOMMANDS, args[0]);
        }

        if (name.equals("cosmetics") && args.length == 1) {
            return filter(COSMETIC_TYPES, args[0]);
        }

        if (name.equals("visit") && args.length == 1) {
            return filter(onlinePlayerNames(), args[0]);
        }

        if (name.equals("stats") && args.length == 1) {
            return filter(onlinePlayerNames(), args[0]);
        }

        if (name.equals("battlepass") && args.length == 1) {
            return filter(BATTLEPASS_SUBCOMMANDS, args[0]);
        }
        if (name.equals("battlepass") && args.length == 3 && "claim".equalsIgnoreCase(args[0])) {
            return filter(BATTLEPASS_TRACKS, args[2]);
        }

        if (name.equals("quests")) {
            if (args.length == 1) return filter(List.of("claim"), args[0]);
            if (args.length == 2 && "claim".equalsIgnoreCase(args[0])) return filter(QUEST_KEYS, args[1]);
        }

        if (name.equals("sponsor") && args.length == 1) {
            return filter(List.of("doublesell"), args[0]);
        }

        if (name.equals("ah")) {
            if (args.length == 1) return filter(AH_SUBCOMMANDS, args[0]);
            if (args.length == 3 && "sell".equalsIgnoreCase(args[0])) return filter(AH_CURRENCIES, args[2]);
        }

        if (name.equals("oreforge")) {
            if (args.length == 1) return filter(ADMIN_SUBCOMMANDS, args[0]);
            if (args.length == 2 && "event".equalsIgnoreCase(args[0])) {
                return filter(EVENT_SUBCOMMANDS, args[1]);
            }
            if (args.length == 2 && "season".equalsIgnoreCase(args[0])) {
                return filter(List.of("reset"), args[1]);
            }
            if (args.length == 2 && "subscription".equalsIgnoreCase(args[0])) {
                return filter(List.of("grant"), args[1]);
            }
            if (args.length == 3 && "subscription".equalsIgnoreCase(args[0]) && "grant".equalsIgnoreCase(args[1])) {
                return filter(onlinePlayerNames(), args[2]);
            }
            if (args.length == 2 && List.of("give", "take", "givegems", "takegems", "setlevel", "rebuildbox", "voted", "rankpurchased", "givecrate").contains(args[0].toLowerCase())) {
                return filter(onlinePlayerNames(), args[1]);
            }
            if (args.length == 3 && "givecrate".equalsIgnoreCase(args[0])) {
                return filter(new ArrayList<>(plugin.getCrateManager().getCrateTypes().keySet()), args[2]);
            }
        }

        return new ArrayList<>();
    }

    private List<String> onlinePlayerNames() {
        return Bukkit.getOnlinePlayers().stream().map(p -> p.getName()).collect(Collectors.toList());
    }

    private List<String> filter(List<String> options, String prefix) {
        return options.stream()
                .filter(o -> o.toLowerCase().startsWith(prefix.toLowerCase()))
                .collect(Collectors.toList());
    }
}
