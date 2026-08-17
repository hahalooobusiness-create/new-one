package com.oreforge.boxtycoon.data;

import com.oreforge.boxtycoon.OreForgePlugin;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.ToDoubleFunction;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class DataManager {

    private final OreForgePlugin plugin;
    private final File dataFolder;
    private final Map<UUID, PlayerData> cache = new HashMap<>();

    // Live session start times for online players, used to accumulate playtime.
    private final Map<UUID, Long> sessionStart = new HashMap<>();

    public DataManager(OreForgePlugin plugin) {
        this.plugin = plugin;
        this.dataFolder = new File(plugin.getDataFolder(), "playerdata");
        if (!dataFolder.exists()) dataFolder.mkdirs();
    }

    public PlayerData get(UUID uuid) {
        return cache.computeIfAbsent(uuid, this::load);
    }

    public boolean isLoaded(UUID uuid) {
        return cache.containsKey(uuid);
    }

    private PlayerData load(UUID uuid) {
        File file = new File(dataFolder, uuid.toString() + ".yml");
        double startingBalance = plugin.getConfig().getDouble("starting-balance", 100);

        if (!file.exists()) {
            // Brand new player - PlayerData's constructor already stamps firstJoinAt = now.
            return new PlayerData(uuid, startingBalance);
        }

        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        PlayerData data = new PlayerData(uuid, startingBalance);
        data.setBalance(yml.getDouble("balance", startingBalance));
        data.setGems(yml.getDouble("gems", 0));
        data.setPickaxeLevel(yml.getInt("pickaxe-level", 1));
        data.setPrestige(yml.getInt("prestige", 0));
        data.setBoxIndex(yml.getInt("box-index", -1));
        data.setBoxHeightTier(yml.getInt("box-height-tier", 0));
        String referredByStr = yml.getString("referred-by", null);
        if (referredByStr != null && !referredByStr.isEmpty()) {
            try {
                data.setReferredBy(UUID.fromString(referredByStr));
            } catch (IllegalArgumentException ignored) {
                // corrupt/legacy value, treat as no referrer
            }
        }
        data.setReferralRewarded(yml.getBoolean("referral-rewarded", false));
        // 0 = "already expired" for legacy saves that predate this field, so
        // existing players don't get an unintended free new-player-boost window.
        data.setFirstJoinAt(yml.getLong("first-join-at", 0));
        data.setBoosterExpiresAt(yml.getLong("booster-expires-at", 0));
        data.setTotalPlaytimeSeconds(yml.getLong("playtime-seconds", 0));
        data.setLastLoginDate(yml.getString("last-login-date", ""));
        data.setLoginStreak(yml.getInt("login-streak", 0));
        data.setTutorialStep(yml.getInt("tutorial-step", 0));
        data.setTutorialBlocksMined(yml.getInt("tutorial-blocks-mined", 0));
        data.setActiveTrail(yml.getString("active-trail", "none"));
        data.setActiveTag(yml.getString("active-tag", "none"));
        data.setActiveTheme(yml.getString("active-theme", "classic"));
        data.getUnlockedTrails().addAll(yml.getStringList("unlocked-trails"));
        data.getUnlockedTags().addAll(yml.getStringList("unlocked-tags"));
        data.getUnlockedThemes().addAll(yml.getStringList("unlocked-themes"));
        data.setActivePickaxeSkin(yml.getString("active-pickaxe-skin", "none"));
        data.getUnlockedPickaxeSkins().addAll(yml.getStringList("unlocked-pickaxe-skins"));
        data.setQuestResetDate(yml.getString("quest-reset-date", ""));
        data.getQuestsClaimedToday().addAll(yml.getStringList("quests-claimed-today"));
        data.setQuestMineProgress(yml.getInt("quest-mine-progress", 0));
        data.setQuestCollectProgress(yml.getInt("quest-collect-progress", 0));
        data.setQuestEarnProgress(yml.getDouble("quest-earn-progress", 0));
        data.setLifetimeBlocksMined(yml.getLong("lifetime-blocks-mined", 0));
        data.setLifetimeCoinsEarned(yml.getDouble("lifetime-coins-earned", 0));
        data.setLifetimeCrystalsSold(yml.getInt("lifetime-crystals-sold", 0));
        data.setBattlePassXp(yml.getInt("battlepass-xp", 0));
        data.setBattlePassPremium(yml.getBoolean("battlepass-premium", false));
        data.getBattlePassClaimedTiers().addAll(yml.getStringList("battlepass-claimed-tiers"));
        data.setAscensionLevel(yml.getInt("ascension-level", 0));
        data.setAutoCollector(yml.getBoolean("auto-collector", false));
        data.setCustomTagUnlocked(yml.getBoolean("custom-tag-unlocked", false));
        data.setCustomTagText(yml.getString("custom-tag-text", ""));
        data.setSubscriptionExpiresAt(yml.getLong("subscription-expires-at", 0));
        data.setLastSubscriptionGemsAt(yml.getLong("last-subscription-gems-at", 0));
        return data;
    }

    public void save(PlayerData data) {
        File file = new File(dataFolder, data.getUuid().toString() + ".yml");
        YamlConfiguration yml = new YamlConfiguration();
        yml.set("balance", data.getBalance());
        yml.set("gems", data.getGems());
        yml.set("pickaxe-level", data.getPickaxeLevel());
        yml.set("prestige", data.getPrestige());
        yml.set("box-index", data.getBoxIndex());
        yml.set("box-height-tier", data.getBoxHeightTier());
        yml.set("referred-by", data.getReferredBy() != null ? data.getReferredBy().toString() : "");
        yml.set("referral-rewarded", data.isReferralRewarded());
        yml.set("first-join-at", data.getFirstJoinAt());
        yml.set("booster-expires-at", data.getBoosterExpiresAt());
        yml.set("playtime-seconds", data.getTotalPlaytimeSeconds());
        yml.set("last-login-date", data.getLastLoginDate());
        yml.set("login-streak", data.getLoginStreak());
        yml.set("tutorial-step", data.getTutorialStep());
        yml.set("tutorial-blocks-mined", data.getTutorialBlocksMined());
        yml.set("active-trail", data.getActiveTrail());
        yml.set("active-tag", data.getActiveTag());
        yml.set("active-theme", data.getActiveTheme());
        yml.set("unlocked-trails", new java.util.ArrayList<>(data.getUnlockedTrails()));
        yml.set("unlocked-tags", new java.util.ArrayList<>(data.getUnlockedTags()));
        yml.set("unlocked-themes", new java.util.ArrayList<>(data.getUnlockedThemes()));
        yml.set("active-pickaxe-skin", data.getActivePickaxeSkin());
        yml.set("unlocked-pickaxe-skins", new java.util.ArrayList<>(data.getUnlockedPickaxeSkins()));
        yml.set("quest-reset-date", data.getQuestResetDate());
        yml.set("quests-claimed-today", new java.util.ArrayList<>(data.getQuestsClaimedToday()));
        yml.set("quest-mine-progress", data.getQuestMineProgress());
        yml.set("quest-collect-progress", data.getQuestCollectProgress());
        yml.set("quest-earn-progress", data.getQuestEarnProgress());
        yml.set("lifetime-blocks-mined", data.getLifetimeBlocksMined());
        yml.set("lifetime-coins-earned", data.getLifetimeCoinsEarned());
        yml.set("lifetime-crystals-sold", data.getLifetimeCrystalsSold());
        yml.set("battlepass-xp", data.getBattlePassXp());
        yml.set("battlepass-premium", data.hasBattlePassPremium());
        yml.set("battlepass-claimed-tiers", new java.util.ArrayList<>(data.getBattlePassClaimedTiers()));
        yml.set("ascension-level", data.getAscensionLevel());
        yml.set("auto-collector", data.hasAutoCollector());
        yml.set("custom-tag-unlocked", data.isCustomTagUnlocked());
        yml.set("custom-tag-text", data.getCustomTagText());
        yml.set("subscription-expires-at", data.getSubscriptionExpiresAt());
        yml.set("last-subscription-gems-at", data.getLastSubscriptionGemsAt());
        try {
            yml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to save data for " + data.getUuid(), e);
        }
    }

    public void saveAll() {
        cache.values().forEach(this::save);
    }

    public void unload(UUID uuid) {
        endSession(uuid);
        PlayerData data = cache.remove(uuid);
        if (data != null) save(data);
    }

    // ---------- playtime session tracking ----------

    public void startSession(UUID uuid) {
        sessionStart.put(uuid, System.currentTimeMillis());
    }

    /** Adds elapsed time since the last flush/start to the persisted total, then resets the clock. */
    public void flushSession(UUID uuid) {
        Long start = sessionStart.get(uuid);
        if (start == null) return;
        long elapsedSeconds = (System.currentTimeMillis() - start) / 1000L;
        if (elapsedSeconds > 0) {
            get(uuid).addPlaytimeSeconds(elapsedSeconds);
        }
        sessionStart.put(uuid, System.currentTimeMillis());
    }

    public void endSession(UUID uuid) {
        flushSession(uuid);
        sessionStart.remove(uuid);
    }

    /** Called from the periodic autosave task so long play sessions don't lose time on a crash. */
    public void flushAllSessions() {
        new HashSet<>(sessionStart.keySet()).forEach(this::flushSession);
    }

    // ---------- leaderboards ----------

    /** Reads every known player (cache + on-disk) and ranks them by the given field. */
    private List<Map.Entry<UUID, Double>> topBy(String ymlKey, ToDoubleFunction<PlayerData> cacheExtractor, int limit) {
        Map<UUID, Double> values = new HashMap<>();
        cache.forEach((uuid, data) -> values.put(uuid, cacheExtractor.applyAsDouble(data)));

        File[] files = dataFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                UUID uuid;
                try {
                    uuid = UUID.fromString(file.getName().replace(".yml", ""));
                } catch (IllegalArgumentException e) {
                    continue;
                }
                if (values.containsKey(uuid)) continue; // cache already has the freshest value
                YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
                values.put(uuid, yml.getDouble(ymlKey, 0));
            }
        }

        return values.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    public List<Map.Entry<UUID, Double>> getTopBalances(int limit) {
        return topBy("balance", PlayerData::getBalance, limit);
    }

    public List<Map.Entry<UUID, Double>> getTopGems(int limit) {
        return topBy("gems", PlayerData::getGems, limit);
    }

    public List<Map.Entry<UUID, Double>> getTopPrestige(int limit) {
        return topBy("prestige", d -> d.getPrestige(), limit);
    }

    public List<Map.Entry<UUID, Double>> getTopPlaytime(int limit) {
        return topBy("playtime-seconds", d -> (double) d.getTotalPlaytimeSeconds(), limit);
    }

    // ---------- helpers for cross-system leaderboards (e.g. net worth) ----------

    /** Every UUID we have any record of, online or not. */
    public Set<UUID> getAllKnownUuids() {
        Set<UUID> ids = new HashSet<>(cache.keySet());
        File[] files = dataFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                try {
                    ids.add(UUID.fromString(file.getName().replace(".yml", "")));
                } catch (IllegalArgumentException ignored) {
                    // not a player data file, skip
                }
            }
        }
        return ids;
    }

    /** Balance without forcing a full PlayerData load into the cache - cheap for leaderboard scans. */
    public double getBalanceRaw(UUID uuid) {
        if (cache.containsKey(uuid)) return cache.get(uuid).getBalance();
        File file = new File(dataFolder, uuid.toString() + ".yml");
        if (!file.exists()) return 0;
        return YamlConfiguration.loadConfiguration(file).getDouble("balance", 0);
    }

    /**
     * Same reasoning as getBalanceRaw() - reads a single field without
     * caching a full PlayerData object for players who aren't actually
     * online. Used by GeneratorManager's tick task, which needs to check
     * every generator owner's Auto-Collector flag every cycle - if that used
     * the normal caching get(), every offline generator owner would get
     * permanently cached with no PlayerQuitEvent ever firing to clean them
     * up, since they never actually join this session. Same leak shape as
     * the Tutorial/Combo trackers fixed earlier, caught before it shipped.
     */
    public boolean getAutoCollectorRaw(UUID uuid) {
        if (cache.containsKey(uuid)) return cache.get(uuid).hasAutoCollector();
        File file = new File(dataFolder, uuid.toString() + ".yml");
        if (!file.exists()) return false;
        return YamlConfiguration.loadConfiguration(file).getBoolean("auto-collector", false);
    }
}
