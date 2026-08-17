package com.oreforge.boxtycoon.data;

import java.util.UUID;

/**
 * In-memory representation of a player's OreForge progress.
 * Persisted to disk by DataManager.
 */
public class PlayerData {

    private final UUID uuid;
    private double balance;
    private double gems;
    private int pickaxeLevel;
    private int prestige;
    private int boxIndex = -1; // -1 = no box assigned yet
    private int boxHeightTier = 0; // Box Expansion tier - 0 = base depth

    // Referral: who referred this player (null = no one), and whether the
    // milestone reward has already been paid out (prevents double-claiming).
    private UUID referredBy = null;
    private boolean referralRewarded = false;

    // New-player boost: window measured from this timestamp.
    private long firstJoinAt;

    // Booster: active while current time < this timestamp. 0 = none active.
    private long boosterExpiresAt = 0;

    // Playtime tracking (accumulated across sessions; live session time is
    // tracked separately in DataManager and flushed in here periodically).
    private long totalPlaytimeSeconds = 0;

    // Login streak
    private String lastLoginDate = ""; // "yyyy-MM-dd"
    private int loginStreak = 0;

    // Tutorial progress: 0 = not started, see TutorialManager for step constants.
    private int tutorialStep = 0;
    private int tutorialBlocksMined = 0;

    // Cosmetics: which trail/tag/theme is currently active, and which purchased ones are owned.
    private String activeTrail = "none";
    private String activeTag = "none";
    private String activeTheme = "classic";
    private String activePickaxeSkin = "none";
    private final java.util.Set<String> unlockedTrails = new java.util.HashSet<>();
    private final java.util.Set<String> unlockedTags = new java.util.HashSet<>();
    private final java.util.Set<String> unlockedThemes = new java.util.HashSet<>();
    private final java.util.Set<String> unlockedPickaxeSkins = new java.util.HashSet<>();

    // Daily quests: 3 fixed slots (mine / collect / earn), reset once per real day.
    private String questResetDate = "";
    private int questMineProgress = 0;
    private int questCollectProgress = 0;
    private double questEarnProgress = 0;
    private final java.util.Set<String> questsClaimedToday = new java.util.HashSet<>();

    // Lifetime stats (never reset, for /stats bragging rights).
    private long lifetimeBlocksMined = 0;
    private double lifetimeCoinsEarned = 0;
    private int lifetimeCrystalsSold = 0;

    // Battle Pass
    private int battlePassXp = 0;
    private boolean battlePassPremium = false;
    private final java.util.Set<String> battlePassClaimedTiers = new java.util.HashSet<>();

    // Ascension (Prestige II) - unlocked only after hitting max Prestige.
    private int ascensionLevel = 0;

    // Auto-Collector: one-time Gem purchase, generators deposit directly instead of needing manual collection.
    private boolean autoCollector = false;

    // Custom chat tag: one-time Gem purchase unlocks the ability, empty string = not set / using a fixed cosmetic tag instead.
    private boolean customTagUnlocked = false;
    private String customTagText = "";

    // OreForge+ subscription (Tebex recurring billing). 0 = never subscribed / lapsed.
    private long subscriptionExpiresAt = 0;
    private long lastSubscriptionGemsAt = 0;

    public PlayerData(UUID uuid, double startingBalance) {
        this.uuid = uuid;
        this.balance = startingBalance;
        this.gems = 0;
        this.pickaxeLevel = 1;
        this.prestige = 0;
        this.firstJoinAt = System.currentTimeMillis(); // overwritten by DataManager if loaded from disk
    }

    public UUID getUuid() { return uuid; }

    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = Math.max(0, balance); }
    public void addBalance(double amount) { this.balance += amount; }
    public boolean removeBalance(double amount) {
        if (balance < amount) return false;
        balance -= amount;
        return true;
    }

    public double getGems() { return gems; }
    public void setGems(double gems) { this.gems = Math.max(0, gems); }
    public void addGems(double amount) { this.gems += amount; }
    public boolean removeGems(double amount) {
        if (gems < amount) return false;
        gems -= amount;
        return true;
    }

    public int getPickaxeLevel() { return pickaxeLevel; }
    public void setPickaxeLevel(int level) { this.pickaxeLevel = level; }

    public int getPrestige() { return prestige; }
    public void setPrestige(int prestige) { this.prestige = prestige; }

    public int getBoxIndex() { return boxIndex; }
    public void setBoxIndex(int boxIndex) { this.boxIndex = boxIndex; }

    public int getBoxHeightTier() { return boxHeightTier; }
    public void setBoxHeightTier(int boxHeightTier) { this.boxHeightTier = boxHeightTier; }

    public UUID getReferredBy() { return referredBy; }
    public void setReferredBy(UUID referredBy) { this.referredBy = referredBy; }

    public boolean isReferralRewarded() { return referralRewarded; }
    public void setReferralRewarded(boolean referralRewarded) { this.referralRewarded = referralRewarded; }

    public long getFirstJoinAt() { return firstJoinAt; }
    public void setFirstJoinAt(long firstJoinAt) { this.firstJoinAt = firstJoinAt; }

    public boolean isNewPlayerBoostActive(long windowMillis) {
        if (firstJoinAt <= 0) return false;
        return (System.currentTimeMillis() - firstJoinAt) < windowMillis;
    }

    public long getBoosterExpiresAt() { return boosterExpiresAt; }
    public void setBoosterExpiresAt(long boosterExpiresAt) { this.boosterExpiresAt = boosterExpiresAt; }
    public boolean isBoosterActive() { return System.currentTimeMillis() < boosterExpiresAt; }

    public long getTotalPlaytimeSeconds() { return totalPlaytimeSeconds; }
    public void setTotalPlaytimeSeconds(long seconds) { this.totalPlaytimeSeconds = seconds; }
    public void addPlaytimeSeconds(long seconds) { this.totalPlaytimeSeconds += seconds; }

    public String getLastLoginDate() { return lastLoginDate; }
    public void setLastLoginDate(String date) { this.lastLoginDate = date; }

    public int getLoginStreak() { return loginStreak; }
    public void setLoginStreak(int loginStreak) { this.loginStreak = loginStreak; }

    public int getTutorialStep() { return tutorialStep; }
    public void setTutorialStep(int tutorialStep) { this.tutorialStep = tutorialStep; }

    public int getTutorialBlocksMined() { return tutorialBlocksMined; }
    public void setTutorialBlocksMined(int count) { this.tutorialBlocksMined = count; }
    public void incrementTutorialBlocksMined() { this.tutorialBlocksMined++; }

    public String getActiveTrail() { return activeTrail; }
    public void setActiveTrail(String activeTrail) { this.activeTrail = activeTrail; }

    public String getActiveTag() { return activeTag; }
    public void setActiveTag(String activeTag) { this.activeTag = activeTag; }

    public java.util.Set<String> getUnlockedTrails() { return unlockedTrails; }
    public java.util.Set<String> getUnlockedTags() { return unlockedTags; }
    public java.util.Set<String> getUnlockedThemes() { return unlockedThemes; }
    public java.util.Set<String> getUnlockedPickaxeSkins() { return unlockedPickaxeSkins; }

    public String getActiveTheme() { return activeTheme; }
    public void setActiveTheme(String activeTheme) { this.activeTheme = activeTheme; }

    public String getActivePickaxeSkin() { return activePickaxeSkin; }
    public void setActivePickaxeSkin(String skin) { this.activePickaxeSkin = skin; }

    // ---------- daily quests ----------

    public String getQuestResetDate() { return questResetDate; }
    public void setQuestResetDate(String date) { this.questResetDate = date; }

    public int getQuestMineProgress() { return questMineProgress; }
    public void incrementQuestMine() { this.questMineProgress++; }
    public void setQuestMineProgress(int value) { this.questMineProgress = value; }

    public int getQuestCollectProgress() { return questCollectProgress; }
    public void incrementQuestCollect() { this.questCollectProgress++; }
    public void setQuestCollectProgress(int value) { this.questCollectProgress = value; }

    public double getQuestEarnProgress() { return questEarnProgress; }
    public void addQuestEarnProgress(double amount) { this.questEarnProgress += amount; }
    public void setQuestEarnProgress(double value) { this.questEarnProgress = value; }

    public java.util.Set<String> getQuestsClaimedToday() { return questsClaimedToday; }

    public void resetDailyQuestProgress() {
        questMineProgress = 0;
        questCollectProgress = 0;
        questEarnProgress = 0;
        questsClaimedToday.clear();
    }

    // ---------- lifetime stats ----------

    public long getLifetimeBlocksMined() { return lifetimeBlocksMined; }
    public void incrementLifetimeBlocksMined() { this.lifetimeBlocksMined++; }
    public void setLifetimeBlocksMined(long value) { this.lifetimeBlocksMined = value; }

    public double getLifetimeCoinsEarned() { return lifetimeCoinsEarned; }
    public void addLifetimeCoinsEarned(double amount) { this.lifetimeCoinsEarned += amount; }
    public void setLifetimeCoinsEarned(double value) { this.lifetimeCoinsEarned = value; }

    public int getLifetimeCrystalsSold() { return lifetimeCrystalsSold; }
    public void incrementLifetimeCrystalsSold() { this.lifetimeCrystalsSold++; }
    public void setLifetimeCrystalsSold(int value) { this.lifetimeCrystalsSold = value; }

    // ---------- battle pass ----------

    public int getBattlePassXp() { return battlePassXp; }
    public void addBattlePassXp(int amount) { this.battlePassXp += amount; }
    public void setBattlePassXp(int value) { this.battlePassXp = value; }

    public boolean hasBattlePassPremium() { return battlePassPremium; }
    public void setBattlePassPremium(boolean value) { this.battlePassPremium = value; }

    public java.util.Set<String> getBattlePassClaimedTiers() { return battlePassClaimedTiers; }

    // ---------- ascension ----------

    public int getAscensionLevel() { return ascensionLevel; }
    public void setAscensionLevel(int level) { this.ascensionLevel = level; }

    // ---------- auto-collector ----------

    public boolean hasAutoCollector() { return autoCollector; }
    public void setAutoCollector(boolean value) { this.autoCollector = value; }

    // ---------- custom chat tag ----------

    public boolean isCustomTagUnlocked() { return customTagUnlocked; }
    public void setCustomTagUnlocked(boolean value) { this.customTagUnlocked = value; }

    public String getCustomTagText() { return customTagText; }
    public void setCustomTagText(String text) { this.customTagText = text == null ? "" : text; }

    // ---------- subscription ----------

    public long getSubscriptionExpiresAt() { return subscriptionExpiresAt; }
    public void setSubscriptionExpiresAt(long value) { this.subscriptionExpiresAt = value; }
    public boolean isSubscriptionActive() { return System.currentTimeMillis() < subscriptionExpiresAt; }

    public long getLastSubscriptionGemsAt() { return lastSubscriptionGemsAt; }
    public void setLastSubscriptionGemsAt(long value) { this.lastSubscriptionGemsAt = value; }

    /** Pickaxe + prestige multiplier only. Rank bonus is applied separately
     *  by the caller since it requires a live Player object for permission checks. */
    public double getProgressionMultiplier(double baseMult, double perLevel, double prestigeBonus) {
        double pickaxePart = baseMult + (pickaxeLevel - 1) * perLevel;
        double prestigePart = 1.0 + (prestige * prestigeBonus);
        return pickaxePart * prestigePart;
    }
}
