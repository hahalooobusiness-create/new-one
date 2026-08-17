package com.oreforge.boxtycoon.tutorial;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.data.PlayerData;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Sound;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A simple linear tutorial: mine -> open menu -> upgrade -> place a generator.
 * Each step only advances when the player is currently ON that step, so
 * calling the "on X happened" hooks from elsewhere in the plugin is always
 * safe even for players who finished the tutorial long ago (no-op).
 *
 * The current objective is shown two ways at once: a chat line when the step
 * changes (so it's logged in their chat history) AND a persistent BossBar at
 * the top of the screen that stays visible the whole time they're on that
 * step - not just a message that scrolls away, an always-on-screen reminder.
 */
public class TutorialManager {

    public static final int STEP_MINE = 1;
    public static final int STEP_OPEN_MENU = 2;
    public static final int STEP_UPGRADE = 3;
    public static final int STEP_GENERATOR = 4;
    public static final int STEP_COMPLETE = 5;

    private final OreForgePlugin plugin;
    private final Map<UUID, BossBar> bossBars = new HashMap<>();

    public TutorialManager(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    public void startIfNew(Player player) {
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        if (data.getTutorialStep() != 0) return; // already started or completed
        data.setTutorialStep(STEP_MINE);
        showStepText(player, "&e&l[Tutorial] &eMine some ore in your box to sell it!");
        showBossBar(player, "&e\u26cf Mine " + mineTarget() + " blocks", 0f);
    }

    public void onBlockMined(Player player) {
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        if (data.getTutorialStep() != STEP_MINE) return;

        data.incrementTutorialBlocksMined();
        int target = mineTarget();
        int progress = data.getTutorialBlocksMined();

        if (progress >= target) {
            advance(player, data, STEP_OPEN_MENU);
        } else {
            updateBossBar(player, "&e\u26cf Mine " + target + " blocks (" + progress + "/" + target + ")", (float) progress / target);
        }
    }

    public void onMenuOpened(Player player) {
        advanceIfCurrent(player, STEP_OPEN_MENU, STEP_UPGRADE);
    }

    public void onUpgradePurchased(Player player) {
        advanceIfCurrent(player, STEP_UPGRADE, STEP_GENERATOR);
    }

    public void onGeneratorPlaced(Player player) {
        advanceIfCurrent(player, STEP_GENERATOR, STEP_COMPLETE);
    }

    private void advanceIfCurrent(Player player, int requiredCurrentStep, int nextStep) {
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        if (data.getTutorialStep() != requiredCurrentStep) return;
        advance(player, data, nextStep);
    }

    private void advance(Player player, PlayerData data, int nextStep) {
        data.setTutorialStep(nextStep);
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.2f);
        showStepText(player, "&a\u2714 Step complete!");

        switch (nextStep) {
            case STEP_OPEN_MENU -> {
                showStepText(player, "&e&l[Tutorial] &eTalk to the &6Shop Keeper &evillager (or type /box) to open your menu.");
                showBossBar(player, "&e\u2192 Open your menu", 0f);
            }
            case STEP_UPGRADE -> {
                showStepText(player, "&e&l[Tutorial] &eBuy a pickaxe upgrade from the menu.");
                showBossBar(player, "&e\u26cf Upgrade your pickaxe", 0.33f);
            }
            case STEP_GENERATOR -> {
                showStepText(player, "&e&l[Tutorial] &eBuy a generator from the Generator Shop and place it in your box.");
                showBossBar(player, "&e\u2699 Place a generator", 0.66f);
            }
            case STEP_COMPLETE -> complete(player, data);
            default -> {}
        }
    }

    private void complete(Player player, PlayerData data) {
        double coinReward = plugin.getConfig().getDouble("tutorial.reward-coins", 500);
        double gemReward = plugin.getConfig().getDouble("tutorial.reward-gems", 20);

        if (coinReward > 0) plugin.getEconomyManager().deposit(player.getUniqueId(), coinReward);
        if (gemReward > 0) plugin.getEconomyManager().depositGems(player.getUniqueId(), gemReward);

        showStepText(player, "&a&lTUTORIAL COMPLETE! &aYou earned &f$" + String.format("%,.0f", coinReward)
                + " &aand &d" + String.format("%,.0f", gemReward) + " Gems&a. You're all set!");
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        removeBossBar(player);
    }

    private void showStepText(Player player, String text) {
        Msg.send(player, text);
    }

    private void showBossBar(Player player, String title, float progress) {
        removeBossBar(player);
        BossBar bar = plugin.getServer().createBossBar(Msg.color(title), BarColor.YELLOW, BarStyle.SOLID);
        bar.setProgress(Math.max(0f, Math.min(1f, progress)));
        bar.addPlayer(player);
        bossBars.put(player.getUniqueId(), bar);
    }

    private void updateBossBar(Player player, String title, float progress) {
        BossBar bar = bossBars.get(player.getUniqueId());
        if (bar == null) {
            showBossBar(player, title, progress);
            return;
        }
        bar.setTitle(Msg.color(title));
        bar.setProgress(Math.max(0f, Math.min(1f, progress)));
    }

    private void removeBossBar(Player player) {
        BossBar bar = bossBars.remove(player.getUniqueId());
        if (bar != null) bar.removeAll();
    }

    /**
     * Cleans up the in-memory BossBar reference on quit. Progress itself is
     * safe either way (persisted in PlayerData), but without this the bossBars
     * map would hold an entry per player who ever partially did the tutorial,
     * forever, for the life of the server process - a slow memory leak on a
     * long-running server with many players cycling through.
     */
    public void handleQuit(Player player) {
        removeBossBar(player);
    }

    private int mineTarget() {
        return plugin.getConfig().getInt("tutorial.mine-target", 5);
    }
}
