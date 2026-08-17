package com.oreforge.boxtycoon.quest;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.data.PlayerData;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.entity.Player;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * A simple fixed 3-slot daily quest system (mine / collect / earn) rather than
 * a fully generic quest-type engine - keeps the mental model and the code both
 * easy to reason about. "Earn" tracks income from ore sales specifically, not
 * every possible income source (e.g. generator collection has its own "collect"
 * quest instead) - documented here so the distinction is deliberate, not a bug.
 */
public class QuestManager {

    private final OreForgePlugin plugin;

    public QuestManager(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    private String today() {
        return LocalDate.now(ZoneId.systemDefault()).toString();
    }

    /** Resets progress if this is the player's first activity on a new calendar day. */
    private void ensureFreshDay(PlayerData data) {
        String today = today();
        if (!today.equals(data.getQuestResetDate())) {
            data.resetDailyQuestProgress();
            data.setQuestResetDate(today);
        }
    }

    public void onBlockMined(Player player) {
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        ensureFreshDay(data);
        data.incrementQuestMine();
    }

    public void onGeneratorCollected(Player player) {
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        ensureFreshDay(data);
        data.incrementQuestCollect();
    }

    public void onOreSaleEarned(Player player, double amount) {
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        ensureFreshDay(data);
        data.addQuestEarnProgress(amount);
    }

    private int mineTarget() { return plugin.getConfig().getInt("quests.mine-target", 300); }
    private int collectTarget() { return plugin.getConfig().getInt("quests.collect-target", 3); }
    private double earnTarget() { return plugin.getConfig().getDouble("quests.earn-target", 5000); }

    public boolean isMineComplete(PlayerData data) { return data.getQuestMineProgress() >= mineTarget(); }
    public boolean isCollectComplete(PlayerData data) { return data.getQuestCollectProgress() >= collectTarget(); }
    public boolean isEarnComplete(PlayerData data) { return data.getQuestEarnProgress() >= earnTarget(); }

    /** Attempts to claim a quest by key ("mine"/"collect"/"earn"). Returns a result message. */
    public String claim(Player player, String questKey) {
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        ensureFreshDay(data);

        if (data.getQuestsClaimedToday().contains(questKey)) {
            return "&cYou already claimed that quest today.";
        }

        boolean complete;
        double coinReward = 0;
        double gemReward = 0;

        switch (questKey) {
            case "mine" -> {
                complete = isMineComplete(data);
                coinReward = plugin.getConfig().getDouble("quests.mine-reward-coins", 800);
            }
            case "collect" -> {
                complete = isCollectComplete(data);
                coinReward = plugin.getConfig().getDouble("quests.collect-reward-coins", 600);
            }
            case "earn" -> {
                complete = isEarnComplete(data);
                gemReward = plugin.getConfig().getDouble("quests.earn-reward-gems", 15);
            }
            default -> {
                return "&cUnknown quest. Use /quests to see today's quests.";
            }
        }

        if (!complete) {
            return "&cThat quest isn't complete yet.";
        }

        if (coinReward > 0) plugin.getEconomyManager().deposit(player.getUniqueId(), coinReward);
        if (gemReward > 0) plugin.getEconomyManager().depositGems(player.getUniqueId(), gemReward);
        data.getQuestsClaimedToday().add(questKey);
        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.4f);
        plugin.getBattlePassManager().addXp(player, "quest-claim");

        StringBuilder reward = new StringBuilder();
        if (coinReward > 0) reward.append("&a$").append(String.format("%,.0f", coinReward));
        if (gemReward > 0) reward.append("&d").append(String.format("%,.0f", gemReward)).append(" Gems");
        return "&6&lQUEST COMPLETE! &e+" + reward;
    }

    /** Human-readable status lines for the /quests display. */
    public String[] getStatusLines(Player player) {
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        ensureFreshDay(data);

        return new String[] {
                statusLine("mine", "Mine " + mineTarget() + " blocks", data.getQuestMineProgress(), mineTarget(),
                        isMineComplete(data), data.getQuestsClaimedToday().contains("mine")),
                statusLine("collect", "Collect from generators " + collectTarget() + " times", data.getQuestCollectProgress(), collectTarget(),
                        isCollectComplete(data), data.getQuestsClaimedToday().contains("collect")),
                statusLine("earn", "Earn $" + String.format("%,.0f", earnTarget()) + " from mining",
                        (int) data.getQuestEarnProgress(), (int) earnTarget(),
                        isEarnComplete(data), data.getQuestsClaimedToday().contains("earn"))
        };
    }

    private String statusLine(String key, String description, int progress, int target, boolean complete, boolean claimed) {
        String status = claimed ? "&a[CLAIMED]" : complete ? "&e[READY - /quests claim " + key + "]" : "&7[" + progress + "/" + target + "]";
        return Msg.color("&f" + description + " " + status);
    }
}
