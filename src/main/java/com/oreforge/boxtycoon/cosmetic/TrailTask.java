package com.oreforge.boxtycoon.cosmetic;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.data.PlayerData;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

public class TrailTask extends BukkitRunnable {

    private final OreForgePlugin plugin;

    public TrailTask(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            PlayerData data = plugin.getDataManager().get(player.getUniqueId());
            String trailId = data.getActiveTrail();
            if ("none".equalsIgnoreCase(trailId)) continue;

            CosmeticManager.TrailOption option = plugin.getCosmeticManager().getTrails().get(trailId);
            if (option == null) continue;

            Location loc = player.getLocation();
            player.getWorld().spawnParticle(option.particle(), loc, 1, 0.2, 0.1, 0.2, 0);
        }
    }
}
