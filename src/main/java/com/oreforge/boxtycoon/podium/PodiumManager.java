package com.oreforge.boxtycoon.podium;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.Msg;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.block.Skull;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A physical "Hall of Fame" near spawn: three player-head skulls showing the
 * current top 3 richest players (same net-worth metric as /top networth),
 * with a floating name/amount label above each using a TextDisplay entity
 * (clean built-in "hologram" - no ArmorStand hacks needed on 1.19.4+).
 *
 * Takes the already-computed top list from OreForgePlugin.computeTopNetWorth()
 * rather than scanning independently - see that method's javadoc.
 */
public class PodiumManager {

    private final OreForgePlugin plugin;

    public PodiumManager(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    public void refresh(List<Map.Entry<UUID, Double>> top) {
        if (!plugin.getConfig().getBoolean("hall-of-fame.enabled", true)) return;

        World world = Bukkit.getWorlds().get(0);
        int baseX = plugin.getConfig().getInt("hall-of-fame.x", 5000);
        int baseY = plugin.getConfig().getInt("hall-of-fame.y", 101);
        int baseZ = plugin.getConfig().getInt("hall-of-fame.z", 4980);

        int[][] offsets = { {0, 0}, {-3, 1}, {3, 1} }; // 1st center, 2nd/3rd flanking and slightly back

        for (int i = 0; i < offsets.length; i++) {
            Location skullLoc = new Location(world, baseX + offsets[i][0], baseY, baseZ + offsets[i][1]);
            clearOldLabel(skullLoc);

            if (i >= top.size()) {
                skullLoc.getBlock().setType(Material.AIR);
                continue;
            }

            UUID uuid = top.get(i).getKey();
            double netWorth = top.get(i).getValue();
            OfflinePlayer player = Bukkit.getOfflinePlayer(uuid);
            String name = player.getName() != null ? player.getName() : "Unknown";

            skullLoc.getBlock().setType(Material.PLAYER_HEAD);
            if (skullLoc.getBlock().getState() instanceof Skull skull) {
                skull.setOwningPlayer(player);
                skull.update();
            }

            spawnLabel(skullLoc.clone().add(0.5, 1.6, 0.5),
                    "&6&l#" + (i + 1) + " &f" + name + "\n&a$" + String.format("%,.0f", netWorth));
        }
    }

    private void spawnLabel(Location location, String text) {
        location.getWorld().spawn(location, TextDisplay.class, display -> {
            display.text(LegacyComponentSerializer.legacySection().deserialize(Msg.color(text)));
            display.setBillboard(Display.Billboard.CENTER);
            display.setPersistent(true);
            display.setShadowed(true);
        });
    }

    private void clearOldLabel(Location skullLocation) {
        for (Entity entity : skullLocation.getWorld().getNearbyEntities(skullLocation.clone().add(0.5, 1.6, 0.5), 1, 1, 1)) {
            if (entity instanceof TextDisplay) entity.remove();
        }
    }
}
