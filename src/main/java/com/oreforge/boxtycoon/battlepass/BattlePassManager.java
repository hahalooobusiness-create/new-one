package com.oreforge.boxtycoon.battlepass;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.data.PlayerData;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A season-long progression track, separate from Prestige. XP is granted from
 * existing trigger points (quest claims, login streaks, prestige) rather than
 * new tracking hooks scattered everywhere - keeps this additive instead of
 * needing its own mining-event wiring. Rewards are Coins/Gems only for this
 * version (no item rewards yet, to avoid inventory-space edge cases here too).
 */
public class BattlePassManager {

    public record TierReward(double freeCoins, double freeGems, double premiumCoins, double premiumGems) {}

    private final OreForgePlugin plugin;
    private final Map<Integer, TierReward> tiers = new LinkedHashMap<>();

    public BattlePassManager(OreForgePlugin plugin) {
        this.plugin = plugin;
        loadTiers();
    }

    /** Re-reads tier rewards from config so /oreforge reload actually applies to the Battle Pass. */
    public void reload() {
        tiers.clear();
        loadTiers();
    }

    private void loadTiers() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("battle-pass.tiers");
        if (section == null) return;
        for (String key : section.getKeys(false)) {
            try {
                int tier = Integer.parseInt(key);
                double freeCoins = section.getDouble(key + ".free-coins", 0);
                double freeGems = section.getDouble(key + ".free-gems", 0);
                double premiumCoins = section.getDouble(key + ".premium-coins", 0);
                double premiumGems = section.getDouble(key + ".premium-gems", 0);
                tiers.put(tier, new TierReward(freeCoins, freeGems, premiumCoins, premiumGems));
            } catch (NumberFormatException e) {
                plugin.getLogger().warning("Skipping battle-pass tier '" + key + "' - keys must be whole numbers.");
            }
        }
    }

    private int xpPerTier() { return plugin.getConfig().getInt("battle-pass.xp-per-tier", 200); }
    public int maxTier() { return plugin.getConfig().getInt("battle-pass.max-tier", 20); }
    public double premiumCostGems() { return plugin.getConfig().getDouble("battle-pass.premium-cost-gems", 500); }

    public int currentTier(PlayerData data) {
        return Math.min(maxTier(), data.getBattlePassXp() / xpPerTier());
    }

    public int xpIntoCurrentTier(PlayerData data) {
        return data.getBattlePassXp() % xpPerTier();
    }

    public void addXp(Player player, String sourceKey) {
        int amount = plugin.getConfig().getInt("battle-pass.xp-rewards." + sourceKey, 0);
        addXpAmount(player, amount);
    }

    /** Direct XP grant, bypassing the config-key lookup - used by the XP Surge consumable item. */
    public void addXpAmount(Player player, int amount) {
        if (amount <= 0) return;

        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        int before = currentTier(data);
        data.addBattlePassXp(amount);
        int after = currentTier(data);

        if (after > before) {
            Msg.send(player, "&b&lBATTLE PASS TIER " + after + "! &7Run &f/battlepass &7to claim your reward.");
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.1f);
        }
    }

    public boolean buyPremium(Player player) {
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        if (data.hasBattlePassPremium()) return false;
        if (!plugin.getEconomyManager().withdrawGems(player.getUniqueId(), premiumCostGems())) return false;
        data.setBattlePassPremium(true);
        return true;
    }

    /** Attempts to claim one tier's reward on one track ("free" or "premium"). Returns a result message. */
    public String claim(Player player, int tier, String track) {
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());

        if (tier > currentTier(data)) return "&cYou haven't reached tier " + tier + " yet.";
        TierReward reward = tiers.get(tier);
        if (reward == null) return "&cThat tier has no configured reward.";

        boolean premium = "premium".equalsIgnoreCase(track);
        if (premium && !data.hasBattlePassPremium()) return "&cYou need the Premium Pass to claim that track.";

        String claimKey = tier + "-" + (premium ? "premium" : "free");
        if (data.getBattlePassClaimedTiers().contains(claimKey)) return "&cAlready claimed.";

        double coins = premium ? reward.premiumCoins() : reward.freeCoins();
        double gems = premium ? reward.premiumGems() : reward.freeGems();

        if (coins > 0) plugin.getEconomyManager().deposit(player.getUniqueId(), coins);
        if (gems > 0) plugin.getEconomyManager().depositGems(player.getUniqueId(), gems);
        data.getBattlePassClaimedTiers().add(claimKey);

        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.2f);

        StringBuilder result = new StringBuilder("&aClaimed tier " + tier + " (" + track + "): ");
        if (coins > 0) result.append("&f$").append(String.format("%,.0f", coins)).append(" ");
        if (gems > 0) result.append("&d").append(String.format("%,.0f", gems)).append(" Gems");
        return result.toString();
    }

    public TierReward getReward(int tier) { return tiers.get(tier); }

    /**
     * Wipes every known player's Battle Pass progress for a new season - both
     * online and offline players (offline data is loaded, reset, and saved
     * back immediately rather than waiting for them to next log in). Whether
     * Premium Pass status carries over is configurable: most live-service
     * Battle Passes require re-purchase each season (the more common, more
     * monetization-friendly convention), which is why that's the default here -
     * but it's a real choice, not an obvious one, so it's exposed in config
     * rather than hardcoded.
     *
     * This is an admin-triggered, rare (roughly monthly) operation, so a
     * synchronous loop over every known player is an acceptable one-time cost -
     * unlike the periodic scheduled tasks elsewhere in this plugin, this
     * doesn't run automatically on a timer.
     */
    public int resetSeason() {
        boolean resetPremium = plugin.getConfig().getBoolean("battle-pass.reset-premium-on-season", true);
        int count = 0;
        for (java.util.UUID uuid : plugin.getDataManager().getAllKnownUuids()) {
            PlayerData data = plugin.getDataManager().get(uuid);
            data.setBattlePassXp(0);
            data.getBattlePassClaimedTiers().clear();
            if (resetPremium) data.setBattlePassPremium(false);
            plugin.getDataManager().save(data); // persist offline players' resets immediately
            count++;
        }
        return count;
    }
}
