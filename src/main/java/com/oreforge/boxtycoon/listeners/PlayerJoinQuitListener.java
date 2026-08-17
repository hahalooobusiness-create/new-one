package com.oreforge.boxtycoon.listeners;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.data.PlayerData;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class PlayerJoinQuitListener implements Listener {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final OreForgePlugin plugin;

    public PlayerJoinQuitListener(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        // Triggers PlayerData load-from-disk on first access.
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        plugin.getDataManager().startSession(player.getUniqueId());

        handleLoginStreak(player, data);
        plugin.checkReferralMilestone(player);
        handleSubscriptionWeeklyGems(player, data);

        plugin.getDashboardManager().showFor(player);
        plugin.getCommunityGoalManager().addViewer(player);
        plugin.getPickaxeManager().giveStarterIfNeeded(player);

        if (!plugin.getBoxManager().hasBox(player.getUniqueId())) {
            plugin.getBoxManager().assignAndBuild(player);
            // Slight delay so the player has fully finished loading in before we move them.
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline()) {
                    plugin.getBoxManager().teleport(player);
                    Msg.send(player, "&aWelcome! Your personal box is ready. Talk to the &6Shop Keeper &avillager to shop, or start mining!");
                    plugin.getTutorialManager().startIfNew(player);
                }
            }, 20L);
        } else {
            // Returning player: refill their box once immediately instead of
            // waiting up to box.refill-interval-seconds for the next cycle - the
            // periodic task now only refills boxes for currently-online owners
            // (see BoxManager.startRefillTask), so this is what makes sure a
            // returning player doesn't come back to a stale, partially-mined box.
            plugin.getBoxManager().refillEmptySlots(data.getBoxIndex());
        }
    }

    private void handleLoginStreak(Player player, PlayerData data) {
        String today = LocalDate.now(ZoneId.systemDefault()).format(DATE_FORMAT);
        String lastLogin = data.getLastLoginDate();

        if (today.equals(lastLogin)) {
            return; // already logged in today, no streak change or duplicate reward
        }

        String yesterday = LocalDate.now(ZoneId.systemDefault()).minusDays(1).format(DATE_FORMAT);
        int newStreak = yesterday.equals(lastLogin) ? data.getLoginStreak() + 1 : 1;

        data.setLoginStreak(newStreak);
        data.setLastLoginDate(today);

        int maxConfiguredDay = plugin.getConfig().getConfigurationSection("login-streak.rewards") == null
                ? newStreak
                : plugin.getConfig().getConfigurationSection("login-streak.rewards").getKeys(false).stream()
                        .mapToInt(Integer::parseInt).max().orElse(newStreak);
        int cappedDay = Math.min(newStreak, maxConfiguredDay);

        double coinReward = plugin.getConfig().getDouble("login-streak.rewards." + cappedDay + ".coins", 0);
        double gemReward = plugin.getConfig().getDouble("login-streak.rewards." + cappedDay + ".gems", 0);

        if (coinReward > 0) plugin.getEconomyManager().deposit(player.getUniqueId(), coinReward);
        if (gemReward > 0) plugin.getEconomyManager().depositGems(player.getUniqueId(), gemReward);

        if (coinReward > 0 || gemReward > 0) {
            StringBuilder reward = new StringBuilder();
            if (coinReward > 0) reward.append("&a$").append(String.format("%,.0f", coinReward));
            if (gemReward > 0) {
                if (reward.length() > 0) reward.append(" &7+ ");
                reward.append("&d").append(String.format("%,.0f", gemReward)).append(" Gems");
            }
            Msg.send(player, "&6&lDay " + newStreak + " login streak! &e+" + reward);
            player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.3f);
            plugin.getBattlePassManager().addXp(player, "streak-claim");
        } else {
            Msg.send(player, "&6&lDay " + newStreak + " login streak!");
        }
    }

    /**
     * Checked on login rather than a global scheduled task - avoids needing
     * every subscriber to be online at some exact server-wide moment each
     * week, and doesn't require a periodic task scanning every subscriber
     * (active or lapsed) the way a timer-based approach would.
     */
    private void handleSubscriptionWeeklyGems(Player player, PlayerData data) {
        if (!data.isSubscriptionActive()) return;

        long weekMillis = 7L * 86_400_000L;
        long now = System.currentTimeMillis();
        if (now - data.getLastSubscriptionGemsAt() < weekMillis) return;

        double weeklyGems = plugin.getConfig().getDouble("subscription.weekly-gems", 50);
        if (weeklyGems > 0) {
            plugin.getEconomyManager().depositGems(player.getUniqueId(), weeklyGems);
            Msg.send(player, "&b&lOreForge+ weekly bonus! &7+" + String.format("%,.0f", weeklyGems) + " Gems");
            player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.4f);
        }
        data.setLastSubscriptionGemsAt(now);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getDashboardManager().remove(event.getPlayer());
        plugin.getCommunityGoalManager().removeViewer(event.getPlayer());
        plugin.getTutorialManager().handleQuit(event.getPlayer());
        plugin.getComboManager().handleQuit(event.getPlayer());
        plugin.getDataManager().unload(event.getPlayer().getUniqueId());
    }
}
