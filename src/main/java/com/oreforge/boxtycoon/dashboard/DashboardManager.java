package com.oreforge.boxtycoon.dashboard;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.data.PlayerData;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A persistent sidebar scoreboard ("the dashboard") so players always see
 * their balance, Gems, pickaxe level, prestige, and rank without opening a
 * menu or typing a command. Uses the classic unique-invisible-entry-per-line
 * trick since Scoreboard lines must be unique strings across the whole board.
 *
 * Two fixes applied here after review:
 * 1. The original version iterated board.getEntries()/team.getEntries() and
 *    mutated (resetScores/removeEntry) inside the same loop. Whether that
 *    throws ConcurrentModificationException depends on whether the Bukkit
 *    implementation returns a live view or a snapshot - not worth trusting
 *    either way on something that runs every few seconds for every online
 *    player, so both loops now iterate a defensive copy.
 * 2. The full rebuild (6 resetScores + 6 team lookups + 6 prefix sets) ran
 *    every single call regardless of whether anything changed. With a
 *    periodic task hitting every online player, that's real avoidable load
 *    on a busy server. A cached "last rendered" signature now skips the
 *    rebuild entirely when nothing actually changed since last time.
 */
public class DashboardManager {

    private final OreForgePlugin plugin;
    private final Map<UUID, Scoreboard> boards = new HashMap<>();
    private final Map<UUID, List<String>> lastRendered = new HashMap<>();

    public DashboardManager(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    public void showFor(Player player) {
        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective objective = board.registerNewObjective("oreforge_dash", "dummy", Msg.color("&6&lOreForge"));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        player.setScoreboard(board);
        boards.put(player.getUniqueId(), board);
        lastRendered.remove(player.getUniqueId()); // force a full render on first show
        update(player);
    }

    public void update(Player player) {
        Scoreboard board = boards.get(player.getUniqueId());
        if (board == null) return;
        Objective objective = board.getObjective("oreforge_dash");
        if (objective == null) return;

        PlayerData data = plugin.getDataManager().get(player.getUniqueId());

        List<String> lines = List.of(
                "&7Balance: &a$" + shortFormat(data.getBalance()),
                "&7Gems: &d" + shortFormat(data.getGems()),
                "&7Pickaxe: &fLv." + data.getPickaxeLevel(),
                "&7Prestige: &f" + data.getPrestige(),
                "&7Rank: " + plugin.getRankManager().getDisplayName(player),
                "&8&m----------------"
        );

        // Skip the whole rebuild if nothing actually changed since last render.
        if (lines.equals(lastRendered.get(player.getUniqueId()))) {
            return;
        }
        lastRendered.put(player.getUniqueId(), lines);

        // Defensive copy - never mutate a Bukkit collection while iterating it.
        for (String entry : new HashSet<>(board.getEntries())) {
            board.resetScores(entry);
        }

        int score = lines.size();
        for (String line : lines) {
            String entryKey = ChatColor.values()[score % ChatColor.values().length].toString() + ChatColor.RESET;
            Team team = board.getTeam("ln" + score);
            if (team == null) team = board.registerNewTeam("ln" + score);
            for (String member : new ArrayList<>(team.getEntries())) team.removeEntry(member);
            team.addEntry(entryKey);
            team.setPrefix(Msg.color(line));
            objective.getScore(entryKey).setScore(score);
            score--;
        }
    }

    public void updateAllOnline() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            update(player);
        }
    }

    public void remove(Player player) {
        boards.remove(player.getUniqueId());
        lastRendered.remove(player.getUniqueId());
    }

    private String shortFormat(double value) {
        if (value >= 1_000_000_000) return String.format("%.1fB", value / 1_000_000_000);
        if (value >= 1_000_000) return String.format("%.1fM", value / 1_000_000);
        if (value >= 1_000) return String.format("%.1fK", value / 1_000);
        return String.format("%,.0f", value);
    }
}
