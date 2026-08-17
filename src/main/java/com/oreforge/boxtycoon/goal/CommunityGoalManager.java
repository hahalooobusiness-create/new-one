package com.oreforge.boxtycoon.goal;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;

/**
 * A single shared progress bar (not per-player) that every online player
 * sees, tracking a server-wide contribution total. Reaching the target
 * triggers a real Double Sell event via the existing EventManager rather
 * than a bespoke reward system, then resets for the next cycle - makes the
 * whole server feel like it's working toward something together instead of
 * everyone mining alone in private boxes.
 */
public class CommunityGoalManager {

    private final OreForgePlugin plugin;
    private final File storageFile;
    private final BossBar bar;
    private long progress = 0;
    private int lastMilestoneAnnounced = -1;

    public CommunityGoalManager(OreForgePlugin plugin) {
        this.plugin = plugin;
        this.storageFile = new File(plugin.getDataFolder(), "community-goal.yml");
        this.bar = Bukkit.createBossBar(Msg.color("&aCommunity Goal"), BarColor.GREEN, BarStyle.SOLID);
        load();
        updateBar();
        startBarRefreshTask();
    }

    public void addViewer(Player player) {
        if (isEnabled()) bar.addPlayer(player);
    }

    public void removeViewer(Player player) {
        bar.removePlayer(player);
    }

    public void onBlockMined() {
        if (!isEnabled()) return;
        progress++;
        checkMilestones();

        long target = target();
        if (progress >= target) {
            complete();
            return;
        }

        // Deliberately NOT calling updateBar() here. This method fires on
        // every single block break by every player - refreshing the BossBar
        // title (string formatting + a packet to every online player) that
        // often would be thousands of redundant updates per second on a busy
        // server, for a bar whose visible numbers barely change per block.
        // Same problem class as the dashboard rebuild fixed earlier; same
        // fix: let the periodic task below handle the refresh instead.
    }

    /**
     * Refreshes the shared bar on a timer rather than per-block. Started by
     * the constructor; 1s is frequent enough to feel live while collapsing
     * potentially thousands of per-block updates into one.
     */
    private void startBarRefreshTask() {
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::updateBar, 20L, 20L);
    }

    private void checkMilestones() {
        long target = target();
        if (target <= 0) return;
        int percent = (int) ((progress * 100) / target);
        for (int milestone : new int[] {25, 50, 75}) {
            if (percent >= milestone && lastMilestoneAnnounced < milestone) {
                lastMilestoneAnnounced = milestone;
                Bukkit.broadcastMessage(Msg.color("&a&lCOMMUNITY GOAL: &f" + milestone + "%! &7Keep mining - almost there!"));
            }
        }
    }

    private void complete() {
        double bonus = plugin.getConfig().getDouble("community-goal.reward-bonus", 0.5);
        int hours = plugin.getConfig().getInt("community-goal.reward-duration-hours", 6);
        plugin.getEventManager().startDoubleSell(hours * 3_600_000L, bonus);

        Bukkit.broadcastMessage(Msg.color("&a&l\u2605 COMMUNITY GOAL COMPLETE! \u2605 &7The whole server just unlocked a +"
                + (int) Math.round(bonus * 100) + "% sell bonus for " + hours + " hours!"));
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.playSound(online.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        }

        progress = 0;
        lastMilestoneAnnounced = -1;
        updateBar();
        save();
    }

    private void updateBar() {
        long target = target();
        if (target <= 0) return;
        double fraction = Math.min(1.0, (double) progress / target);
        bar.setProgress(fraction);
        bar.setTitle(Msg.color("&aCommunity Goal: &f" + String.format("%,d", progress) + " / " + String.format("%,d", target) + " blocks"));
    }

    private boolean isEnabled() {
        return plugin.getConfig().getBoolean("community-goal.enabled", true);
    }

    private long target() {
        return plugin.getConfig().getLong("community-goal.target", 1_000_000);
    }

    public void save() {
        YamlConfiguration yml = new YamlConfiguration();
        yml.set("progress", progress);
        try {
            yml.save(storageFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to save community-goal.yml", e);
        }
    }

    private void load() {
        if (!storageFile.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(storageFile);
        progress = yml.getLong("progress", 0);
    }
}
