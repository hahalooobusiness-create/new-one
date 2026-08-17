package com.oreforge.boxtycoon;

import com.oreforge.boxtycoon.box.BoxManager;
import com.oreforge.boxtycoon.booster.BoosterManager;
import com.oreforge.boxtycoon.commands.BalanceCommand;
import com.oreforge.boxtycoon.commands.BaltopCommand;
import com.oreforge.boxtycoon.commands.BoxCommand;
import com.oreforge.boxtycoon.commands.GemsCommand;
import com.oreforge.boxtycoon.commands.GemtopCommand;
import com.oreforge.boxtycoon.commands.OreForgeAdminCommand;
import com.oreforge.boxtycoon.commands.OreForgeTabCompleter;
import com.oreforge.boxtycoon.commands.PrestigeCommand;
import com.oreforge.boxtycoon.commands.TopCommand;
import com.oreforge.boxtycoon.commands.CosmeticsCommand;
import com.oreforge.boxtycoon.commands.CrownCommand;
import com.oreforge.boxtycoon.commands.RanksCommand;
import com.oreforge.boxtycoon.commands.QuestsCommand;
import com.oreforge.boxtycoon.commands.ReferralCommand;
import com.oreforge.boxtycoon.commands.VisitCommand;
import com.oreforge.boxtycoon.commands.StatsCommand;
import com.oreforge.boxtycoon.commands.BattlePassCommand;
import com.oreforge.boxtycoon.commands.CalendarCommand;
import com.oreforge.boxtycoon.commands.SponsorCommand;
import com.oreforge.boxtycoon.commands.FusionCommand;
import com.oreforge.boxtycoon.commands.AuctionCommand;
import com.oreforge.boxtycoon.auction.AuctionManager;
import com.oreforge.boxtycoon.goal.CommunityGoalManager;
import com.oreforge.boxtycoon.battlepass.BattlePassManager;
import com.oreforge.boxtycoon.combo.ComboManager;
import com.oreforge.boxtycoon.podium.PodiumManager;
import com.oreforge.boxtycoon.cosmetic.CosmeticManager;
import com.oreforge.boxtycoon.cosmetic.TrailTask;
import com.oreforge.boxtycoon.crate.CrateManager;
import com.oreforge.boxtycoon.crate.WeeklyCrateManager;
import com.oreforge.boxtycoon.crown.CrownManager;
import com.oreforge.boxtycoon.crystal.CrystalManager;
import com.oreforge.boxtycoon.dashboard.DashboardManager;
import com.oreforge.boxtycoon.data.DataManager;
import com.oreforge.boxtycoon.data.PlayerData;
import com.oreforge.boxtycoon.economy.EconomyManager;
import com.oreforge.boxtycoon.event.EventManager;
import com.oreforge.boxtycoon.generator.GeneratorManager;
import com.oreforge.boxtycoon.gui.GUIListener;
import com.oreforge.boxtycoon.listeners.BoosterListener;
import com.oreforge.boxtycoon.listeners.BoxProtectionListener;
import com.oreforge.boxtycoon.listeners.ChatTagListener;
import com.oreforge.boxtycoon.listeners.CrateListener;
import com.oreforge.boxtycoon.listeners.CrystalListener;
import com.oreforge.boxtycoon.listeners.GeneratorListener;
import com.oreforge.boxtycoon.listeners.MiningListener;
import com.oreforge.boxtycoon.listeners.NpcInteractListener;
import com.oreforge.boxtycoon.listeners.PlayerJoinQuitListener;
import com.oreforge.boxtycoon.listeners.ProgressionBoostListener;
import com.oreforge.boxtycoon.npc.NpcManager;
import com.oreforge.boxtycoon.pickaxe.PickaxeManager;
import com.oreforge.boxtycoon.progression.ProgressionBoostManager;
import com.oreforge.boxtycoon.quest.QuestManager;
import com.oreforge.boxtycoon.rank.RankManager;
import com.oreforge.boxtycoon.tutorial.TutorialManager;
import com.oreforge.boxtycoon.util.Keys;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.UUID;

public class OreForgePlugin extends JavaPlugin {

    private DataManager dataManager;
    private EconomyManager economyManager;
    private BoxManager boxManager;
    private GeneratorManager generatorManager;
    private RankManager rankManager;
    private CrystalManager crystalManager;
    private CrateManager crateManager;
    private BoosterManager boosterManager;
    private TutorialManager tutorialManager;
    private EventManager eventManager;
    private CosmeticManager cosmeticManager;
    private QuestManager questManager;
    private CrownManager crownManager;
    private DashboardManager dashboardManager;
    private NpcManager npcManager;
    private PickaxeManager pickaxeManager;
    private ComboManager comboManager;
    private PodiumManager podiumManager;
    private BattlePassManager battlePassManager;
    private ProgressionBoostManager progressionBoostManager;
    private WeeklyCrateManager weeklyCrateManager;
    private CommunityGoalManager communityGoalManager;
    private AuctionManager auctionManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Keys.init(this);

        this.dataManager = new DataManager(this);
        this.economyManager = new EconomyManager(this);
        this.boxManager = new BoxManager(this);           // starts its own refill task
        this.generatorManager = new GeneratorManager(this); // starts its own tick task
        this.rankManager = new RankManager(this);
        this.crystalManager = new CrystalManager(this);
        this.crateManager = new CrateManager(this);
        this.boosterManager = new BoosterManager(this);
        this.tutorialManager = new TutorialManager(this);
        this.eventManager = new EventManager(this);
        this.cosmeticManager = new CosmeticManager(this);
        this.questManager = new QuestManager(this);
        this.crownManager = new CrownManager();
        this.dashboardManager = new DashboardManager(this);
        this.npcManager = new NpcManager(this);
        this.pickaxeManager = new PickaxeManager(this);
        this.comboManager = new ComboManager(this);
        this.podiumManager = new PodiumManager(this);
        this.battlePassManager = new BattlePassManager(this);
        this.progressionBoostManager = new ProgressionBoostManager(this);
        this.weeklyCrateManager = new WeeklyCrateManager(this);
        this.communityGoalManager = new CommunityGoalManager(this);
        this.auctionManager = new AuctionManager(this);

        getServer().getPluginManager().registerEvents(new PlayerJoinQuitListener(this), this);
        getServer().getPluginManager().registerEvents(new BoxProtectionListener(this), this);
        getServer().getPluginManager().registerEvents(new MiningListener(this), this);
        getServer().getPluginManager().registerEvents(new GeneratorListener(this), this);
        getServer().getPluginManager().registerEvents(new CrystalListener(this), this);
        getServer().getPluginManager().registerEvents(new CrateListener(this), this);
        getServer().getPluginManager().registerEvents(new BoosterListener(this), this);
        getServer().getPluginManager().registerEvents(new ChatTagListener(this), this);
        getServer().getPluginManager().registerEvents(new GUIListener(this), this);
        getServer().getPluginManager().registerEvents(new NpcInteractListener(this), this);
        getServer().getPluginManager().registerEvents(new ProgressionBoostListener(this), this);

        // Ambient particle trail rendering, every 10 ticks (~0.5s).
        new TrailTask(this).runTaskTimer(this, 10L, 10L);

        // Live dashboard refresh, every 20 ticks (~1s).
        getServer().getScheduler().runTaskTimer(this, () -> dashboardManager.updateAllOnline(), 20L, 20L);

        // Richest Player crown + Hall of Fame podium: computed ONCE per cycle and
        // shared between both consumers (was two independent full player scans
        // on the same schedule before this fix).
        long crownIntervalTicks = getConfig().getLong("crown.check-interval-minutes", 10) * 20L * 60L;
        getServer().getScheduler().runTaskTimer(this, () -> {
            var topNetWorth = computeTopNetWorth(3);
            crownManager.checkAndUpdate(topNetWorth);
            podiumManager.refresh(topNetWorth);
        }, crownIntervalTicks, crownIntervalTicks);

        OreForgeTabCompleter tabCompleter = new OreForgeTabCompleter(this);

        getCommand("box").setExecutor(new BoxCommand(this));
        getCommand("box").setTabCompleter(tabCompleter);

        getCommand("balance").setExecutor(new BalanceCommand(this));
        getCommand("prestige").setExecutor(new PrestigeCommand(this));
        getCommand("baltop").setExecutor(new BaltopCommand(this));
        getCommand("gems").setExecutor(new GemsCommand(this));
        getCommand("gemtop").setExecutor(new GemtopCommand(this));
        getCommand("top").setExecutor(new TopCommand(this));
        getCommand("top").setTabCompleter(tabCompleter);
        getCommand("cosmetics").setExecutor(new CosmeticsCommand(this));
        getCommand("quests").setExecutor(new QuestsCommand(this));
        getCommand("crown").setExecutor(new CrownCommand(this));
        getCommand("ranks").setExecutor(new RanksCommand(this));
        getCommand("referral").setExecutor(new ReferralCommand(this));
        getCommand("visit").setExecutor(new VisitCommand(this));
        getCommand("stats").setExecutor(new StatsCommand(this));
        getCommand("battlepass").setExecutor(new BattlePassCommand(this));
        getCommand("calendar").setExecutor(new CalendarCommand(this));
        getCommand("sponsor").setExecutor(new SponsorCommand(this));
        getCommand("fuse").setExecutor(new FusionCommand(this));
        getCommand("ah").setExecutor(new AuctionCommand(this));

        getCommand("oreforge").setExecutor(new OreForgeAdminCommand(this));
        getCommand("oreforge").setTabCompleter(tabCompleter);

        // Periodic autosave so a crash doesn't wipe recent progress.
        getServer().getScheduler().runTaskTimer(this, () -> {
            dataManager.flushAllSessions(); // roll live playtime into the persisted total first
            dataManager.saveAll();
            boxManager.save();
            generatorManager.save();
            crystalManager.save();
            communityGoalManager.save();
        }, 20L * 60 * 5, 20L * 60 * 5); // every 5 minutes

        getLogger().info("OreForge Box Tycoon enabled.");
    }

    @Override
    public void onDisable() {
        if (dataManager != null) {
            dataManager.flushAllSessions();
            dataManager.saveAll();
        }
        if (boxManager != null) boxManager.save();
        if (generatorManager != null) generatorManager.save();
        if (crystalManager != null) crystalManager.save();
        if (communityGoalManager != null) communityGoalManager.save();
        getLogger().info("OreForge Box Tycoon disabled, data saved.");
    }

    /** Shared prestige logic used by both /prestige and the GUI button. */
    public void attemptPrestige(Player player) {
        PlayerData data = dataManager.get(player.getUniqueId());
        int required = getConfig().getInt("prestige.min-level-required", 25);
        int maxPrestige = getConfig().getInt("prestige.max-prestige", 20);

        if (data.getPrestige() >= maxPrestige) {
            // At the Prestige ceiling - route straight into Ascension instead of a
            // dead-end "you're already at max" message. This is the actual fix for
            // the endgame having nothing left to grind or buy toward once someone
            // hits max Prestige: the SAME /prestige command and Prestige Master NPC
            // now seamlessly become the Ascension entry point, no new command needed.
            attemptAscension(player);
            return;
        }
        if (data.getPickaxeLevel() < required) {
            Msg.send(player, "&cYou need pickaxe level &f" + required + " &cto prestige (you're at " + data.getPickaxeLevel() + ").");
            return;
        }

        data.setPrestige(data.getPrestige() + 1);
        data.setPickaxeLevel(1);
        Msg.send(player, "&d&lPRESTIGE! &dYou are now prestige &f" + data.getPrestige() + "&d. Your sell multiplier just went up permanently.");
        pickaxeManager.refresh(player);
        player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        player.sendTitle(Msg.color("&d&lPRESTIGE " + data.getPrestige() + "!"), Msg.color("&7Permanent multiplier increased"), 10, 60, 15);
        battlePassManager.addXp(player, "prestige");
        checkReferralMilestone(player);
    }

    /**
     * Ascension (Prestige II) - the layer above max Prestige. Resets both
     * Prestige and pickaxe level back to the start, but grants a large,
     * permanent Ascension bonus and its own escalating cap, so your most
     * invested (and highest-spending) players always have something left to
     * grind and buy toward instead of hitting a hard progression wall.
     */
    public void attemptAscension(Player player) {
        PlayerData data = dataManager.get(player.getUniqueId());
        int maxPrestige = getConfig().getInt("prestige.max-prestige", 20);
        int maxAscension = getConfig().getInt("ascension.max-ascension", 10);

        if (data.getPrestige() < maxPrestige) {
            Msg.send(player, "&cYou need to reach max Prestige (&f" + maxPrestige + "&c) before you can Ascend.");
            return;
        }
        if (data.getAscensionLevel() >= maxAscension) {
            Msg.send(player, "&dYou've reached the maximum Ascension level. You are the best of the best.");
            return;
        }

        data.setAscensionLevel(data.getAscensionLevel() + 1);
        data.setPrestige(0);
        data.setPickaxeLevel(1);
        pickaxeManager.refresh(player);

        Msg.send(player, "&5&l\u2726 ASCENDED! \u2726 &dYou are now Ascension &f" + data.getAscensionLevel()
                + "&d. Prestige and pickaxe level reset, but your Ascension bonus is permanent and stacks forever.");
        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_ENDER_DRAGON_GROWL, 0.6f, 1.3f);
        player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.8f);
        player.sendTitle(Msg.color("&5&l\u2726 ASCENSION " + data.getAscensionLevel() + " \u2726"), Msg.color("&7A new tier of power"), 10, 70, 20);
        player.getWorld().spawnParticle(org.bukkit.Particle.DRAGON_BREATH, player.getLocation().add(0, 1, 0), 40, 0.6, 0.8, 0.6, 0.05);

        Bukkit.broadcastMessage(Msg.color("&5&l* &d" + player.getName() + " &5has ASCENDED to level &d" + data.getAscensionLevel() + "&5! &5&l*"));
        battlePassManager.addXp(player, "ascension");
    }

    /**
     * Checks whether a referred player has hit the referral milestone (first
     * prestige, or enough playtime) and pays out both sides once, ever.
     * Called from both join (in case the milestone was already met from a
     * prior session) and from attemptPrestige (the more common trigger).
     */
    public void checkReferralMilestone(Player referredPlayer) {
        PlayerData data = dataManager.get(referredPlayer.getUniqueId());
        if (data.getReferredBy() == null || data.isReferralRewarded()) return;

        long playtimeThreshold = getConfig().getLong("referral.playtime-threshold-seconds", 3600);
        boolean milestoneMet = data.getPrestige() >= 1 || data.getTotalPlaytimeSeconds() >= playtimeThreshold;
        if (!milestoneMet) return;

        double reward = getConfig().getDouble("referral.reward-gems", 50);
        economyManager.depositGems(referredPlayer.getUniqueId(), reward);
        economyManager.depositGems(data.getReferredBy(), reward);
        data.setReferralRewarded(true);

        Msg.send(referredPlayer, "&d&lREFERRAL BONUS! &dYou earned &f" + String.format("%,.0f", reward) + " Gems&d for hitting the milestone.");
        referredPlayer.playSound(referredPlayer.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.5f);

        Player referrer = getServer().getPlayer(data.getReferredBy());
        if (referrer != null) {
            Msg.send(referrer, "&d&lREFERRAL BONUS! &d" + referredPlayer.getName() + " hit their milestone - you earned &f"
                    + String.format("%,.0f", reward) + " Gems&d!");
            referrer.playSound(referrer.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.5f);
        }
    }

    /**
     * Single source of truth for the "net worth" ranking (balance + generator
     * value) used by /top networth, the Crown, and the Hall of Fame podium.
     * Previously CrownManager and PodiumManager each ran their own full scan
     * over every known player on the same periodic schedule - redundant work
     * doubling the cost of an already O(players) operation. Now computed once
     * per cycle and shared.
     */
    public java.util.List<java.util.Map.Entry<UUID, Double>> computeTopNetWorth(int limit) {
        return dataManager.getAllKnownUuids().stream()
                .map(uuid -> java.util.Map.entry(uuid, dataManager.getBalanceRaw(uuid) + generatorManager.netWorthOf(uuid)))
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(limit)
                .collect(java.util.stream.Collectors.toList());
    }

    public DataManager getDataManager() { return dataManager; }
    public EconomyManager getEconomyManager() { return economyManager; }
    public BoxManager getBoxManager() { return boxManager; }
    public GeneratorManager getGeneratorManager() { return generatorManager; }
    public RankManager getRankManager() { return rankManager; }
    public CrystalManager getCrystalManager() { return crystalManager; }
    public CrateManager getCrateManager() { return crateManager; }
    public BoosterManager getBoosterManager() { return boosterManager; }
    public TutorialManager getTutorialManager() { return tutorialManager; }
    public EventManager getEventManager() { return eventManager; }
    public CosmeticManager getCosmeticManager() { return cosmeticManager; }
    public QuestManager getQuestManager() { return questManager; }
    public CrownManager getCrownManager() { return crownManager; }
    public DashboardManager getDashboardManager() { return dashboardManager; }
    public NpcManager getNpcManager() { return npcManager; }
    public PickaxeManager getPickaxeManager() { return pickaxeManager; }
    public ComboManager getComboManager() { return comboManager; }
    public PodiumManager getPodiumManager() { return podiumManager; }
    public BattlePassManager getBattlePassManager() { return battlePassManager; }
    public ProgressionBoostManager getProgressionBoostManager() { return progressionBoostManager; }
    public WeeklyCrateManager getWeeklyCrateManager() { return weeklyCrateManager; }
    public CommunityGoalManager getCommunityGoalManager() { return communityGoalManager; }
    public AuctionManager getAuctionManager() { return auctionManager; }
}
