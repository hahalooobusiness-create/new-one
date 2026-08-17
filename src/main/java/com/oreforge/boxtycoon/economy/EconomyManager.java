package com.oreforge.boxtycoon.economy;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.data.PlayerData;

import java.util.UUID;

/**
 * Self-contained economy so the plugin works out of the box on a
 * free Minehut plan with zero extra plugin dependencies.
 * If you already run EssentialsX/Vault economy, you can swap the
 * internals here for a VaultEconomyProvider later without touching
 * any other class.
 */
public class EconomyManager {

    private final OreForgePlugin plugin;

    public EconomyManager(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    public double getBalance(UUID uuid) {
        return plugin.getDataManager().get(uuid).getBalance();
    }

    public void deposit(UUID uuid, double amount) {
        if (amount <= 0) return;
        PlayerData data = plugin.getDataManager().get(uuid);
        data.addBalance(amount);
    }

    public boolean withdraw(UUID uuid, double amount) {
        PlayerData data = plugin.getDataManager().get(uuid);
        return data.removeBalance(amount);
    }

    public boolean has(UUID uuid, double amount) {
        return getBalance(uuid) >= amount;
    }

    // ---------- gems (premium currency) ----------

    public double getGems(UUID uuid) {
        return plugin.getDataManager().get(uuid).getGems();
    }

    public void depositGems(UUID uuid, double amount) {
        if (amount <= 0) return;
        plugin.getDataManager().get(uuid).addGems(amount);
    }

    public boolean withdrawGems(UUID uuid, double amount) {
        return plugin.getDataManager().get(uuid).removeGems(amount);
    }

    public boolean hasGems(UUID uuid, double amount) {
        return getGems(uuid) >= amount;
    }
}
