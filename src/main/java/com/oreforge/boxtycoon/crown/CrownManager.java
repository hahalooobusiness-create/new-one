package com.oreforge.boxtycoon.crown;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Re-evaluates the single richest player (balance + generator net worth,
 * same metric as /top networth) on a timer and broadcasts when the crown
 * changes hands. Takes the already-computed top list from
 * OreForgePlugin.computeTopNetWorth() rather than scanning independently -
 * see that method's javadoc for why (this used to duplicate the same scan
 * PodiumManager was also running on the same schedule).
 */
public class CrownManager {

    private UUID currentHolder = null;

    public void checkAndUpdate(List<Map.Entry<UUID, Double>> topNetWorth) {
        if (topNetWorth.isEmpty()) return;
        UUID richest = topNetWorth.get(0).getKey();

        if (richest.equals(currentHolder)) return;

        String name = nameOf(richest);
        if (currentHolder != null) {
            Bukkit.broadcastMessage(Msg.color("&6&l\u265B " + name + " has taken the Richest Player crown! \u265B"));
        } else {
            Bukkit.broadcastMessage(Msg.color("&6&l\u265B " + name + " is the first Richest Player! \u265B"));
        }
        currentHolder = richest;
    }

    public UUID getCurrentHolder() {
        return currentHolder;
    }

    public String getCurrentHolderName() {
        return currentHolder != null ? nameOf(currentHolder) : null;
    }

    private String nameOf(UUID uuid) {
        OfflinePlayer player = Bukkit.getOfflinePlayer(uuid);
        return player.getName() != null ? player.getName() : "Unknown";
    }
}
