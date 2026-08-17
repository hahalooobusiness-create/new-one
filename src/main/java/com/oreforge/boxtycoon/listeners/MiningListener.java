package com.oreforge.boxtycoon.listeners;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.data.PlayerData;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

import java.util.UUID;

public class MiningListener implements Listener {

    private final OreForgePlugin plugin;

    public MiningListener(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Material type = event.getBlock().getType();

        // Generator blocks are handled by GeneratorListener; skip here.
        if (plugin.getGeneratorManager().get(event.getBlock().getLocation()) != null) {
            return;
        }

        // Crystal Ore (premium, gem-purchased) has its own one-time-sell payout.
        UUID crystalOwner = plugin.getCrystalManager().ownerAt(event.getBlock().getLocation());
        if (crystalOwner != null) {
            handleCrystalBreak(event, player, crystalOwner);
            return;
        }

        UUID ownerId = plugin.getBoxManager().getOwnerAt(event.getBlock().getLocation());
        if (ownerId == null) return; // not inside any box, vanilla behaviour applies

        if (!ownerId.equals(player.getUniqueId()) && !player.hasPermission("oreforge.admin")) {
            event.setCancelled(true);
            Msg.send(player, "&cThis box belongs to someone else.");
            return;
        }

        if (!plugin.getBoxManager().getOreTable().isSellable(type)) {
            return; // e.g. bedrock floor, let it break/not as normal
        }

        // Cancel natural drop, sell the block, leave the slot air until refill task runs.
        event.setDropItems(false);
        event.setExpToDrop(0);

        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        int baseValue = plugin.getBoxManager().getOreTable().valueOf(type);

        double progressionMult = data.getProgressionMultiplier(
                plugin.getConfig().getDouble("pickaxe-upgrade.base-multiplier", 1.0),
                plugin.getConfig().getDouble("pickaxe-upgrade.increment-per-level", 0.15),
                plugin.getConfig().getDouble("prestige.bonus-per-prestige", 0.25)
        );

        double rankBonus = plugin.getRankManager().getSellBonus(player);

        double newPlayerBonus = 0;
        long boostWindowMillis = plugin.getConfig().getLong("new-player-boost.duration-hours", 2) * 3_600_000L;
        if (data.isNewPlayerBoostActive(boostWindowMillis)) {
            newPlayerBonus = plugin.getConfig().getDouble("new-player-boost.bonus", 0.5);
        }

        double boosterBonus = data.isBoosterActive() ? plugin.getBoosterManager().getBonus() : 0;
        double eventBonus = plugin.getEventManager().getSellBonus();
        double comboBonus = plugin.getComboManager().onMine(player);
        double ascensionBonus = data.getAscensionLevel() * plugin.getConfig().getDouble("ascension.bonus-per-ascension", 0.50);
        double subscriptionBonus = data.isSubscriptionActive() ? plugin.getConfig().getDouble("subscription.sell-bonus", 0.25) : 0;

        double finalMult = progressionMult * (1.0 + rankBonus + newPlayerBonus + boosterBonus + eventBonus + comboBonus + ascensionBonus + subscriptionBonus);

        double earned = baseValue * finalMult;
        plugin.getEconomyManager().deposit(player.getUniqueId(), earned);
        plugin.getTutorialManager().onBlockMined(player);
        plugin.getQuestManager().onBlockMined(player);
        plugin.getQuestManager().onOreSaleEarned(player, earned);

        data.incrementLifetimeBlocksMined();
        plugin.getCommunityGoalManager().onBlockMined();
        data.addLifetimeCoinsEarned(earned);

        // Quiet "cha-ching" on every sale, with slight pitch variance so it doesn't
        // get grating on repeat - this fires on every single block break.
        float pitch = 0.8f + (float) (Math.random() * 0.6f);
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.4f, pitch);

        sendActionBar(player, String.format("&a+$%,.2f", earned));

        maybeTriggerLuckyBlock(player, earned);
    }

    /** Small chance on every mine for a bonus payout, so every block has a spark of excitement. */
    private void maybeTriggerLuckyBlock(Player player, double baseEarned) {
        double chance = plugin.getConfig().getDouble("lucky-block.chance", 0.03);
        if (Math.random() >= chance) return;

        double bonusMultiplier = plugin.getConfig().getDouble("lucky-block.bonus-multiplier", 3.0);
        double bonus = baseEarned * bonusMultiplier;
        plugin.getEconomyManager().deposit(player.getUniqueId(), bonus);

        player.sendTitle(Msg.color("&e&lLUCKY!"), Msg.color("&a+$" + String.format("%,.2f", bonus)), 5, 30, 10);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.6f);
        player.getWorld().spawnParticle(Particle.FIREWORK, player.getLocation().add(0, 1, 0), 20, 0.4, 0.4, 0.4, 0.05);
    }

    private void handleCrystalBreak(BlockBreakEvent event, Player player, UUID crystalOwner) {
        if (!crystalOwner.equals(player.getUniqueId()) && !player.hasPermission("oreforge.admin")) {
            event.setCancelled(true);
            Msg.send(player, "&cThat Crystal Ore belongs to someone else.");
            return;
        }

        event.setDropItems(false);
        event.setExpToDrop(0);

        double value = plugin.getConfig().getDouble("crystal.sell-value", 2000);
        plugin.getEconomyManager().deposit(player.getUniqueId(), value);
        plugin.getCrystalManager().unregister(event.getBlock().getLocation());

        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        data.incrementLifetimeCrystalsSold();
        plugin.getCommunityGoalManager().onBlockMined();
        data.addLifetimeCoinsEarned(value);

        Msg.send(player, "&d&lCRYSTAL SOLD! &d+$" + String.format("%,.2f", value));
        sendActionBar(player, "&d&l+$" + String.format("%,.2f", value) + " CRYSTAL");

        // A crystal sale is rare and high-value, so it gets the big celebratory
        // treatment: a bigger sound plus a particle burst, unlike the quiet
        // per-block pling above.
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 25, 0.5, 0.5, 0.5, 0.1);
    }

    private void sendActionBar(Player player, String text) {
        player.spigot().sendMessage(
                net.md_5.bungee.api.ChatMessageType.ACTION_BAR,
                net.md_5.bungee.api.chat.TextComponent.fromLegacyText(Msg.color(text))
        );
    }
}
