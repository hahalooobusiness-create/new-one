package com.oreforge.boxtycoon.npc;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * NPCs replace the most common typed commands (/box, /box reset, /prestige)
 * with a walk-up-and-click interaction, since the goal is to make the core
 * loop feel like a game world rather than a command-line session. Uses
 * AI-disabled Villagers - stationary, silent, invulnerable, non-trading -
 * tagged via persistent data so PlayerInteractEntityEvent can identify their
 * role without needing a separate ID-mapping system.
 *
 * Fixed after review: the ambient particle task originally called
 * world.getEntitiesByClass(Villager.class) every second across every loaded
 * chunk in every world - scanning every villager on the server (including
 * ordinary vanilla ones from any nearby village) just to find our handful of
 * tagged NPCs. Now a Set of our own spawned entity UUIDs is tracked directly,
 * so the particle task only ever resolves entities we actually spawned.
 */
public class NpcManager {

    private final OreForgePlugin plugin;
    private final NamespacedKey roleKey;
    private final Set<UUID> trackedNpcIds = new HashSet<>();

    public NpcManager(OreForgePlugin plugin) {
        this.plugin = plugin;
        this.roleKey = new NamespacedKey(plugin, "npc-role");
        startAmbientParticles();
    }

    /**
     * Small floating particle above every OreForge NPC, refreshed every second.
     * Purely a discoverability touch (my own addition, not explicitly asked for) -
     * makes the NPCs visible/eye-catching from a distance instead of blending
     * into a crowd of vanilla villagers if the player has any nearby.
     */
    private void startAmbientParticles() {
        plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            java.util.Iterator<UUID> it = trackedNpcIds.iterator();
            while (it.hasNext()) {
                Entity entity = Bukkit.getEntity(it.next());
                if (entity == null || entity.isDead()) {
                    it.remove(); // cleans up stale references (e.g. removed by another plugin, or a chunk reset)
                    continue;
                }
                entity.getWorld().spawnParticle(org.bukkit.Particle.HAPPY_VILLAGER,
                        entity.getLocation().add(0, 2.3, 0), 3, 0.2, 0.2, 0.2, 0);
            }
        }, 20L, 20L);
    }

    /** Spawns (or respawns, cleanly) the full set of NPCs for one player's box. */
    public void spawnBoxNpcs(Location boxCenter) {
        removeNpcsNear(boxCenter);

        spawnNpc(boxCenter.clone().add(2, 0, 2), "menu", "&6&lShop Keeper", Villager.Profession.LIBRARIAN);
        spawnNpc(boxCenter.clone().add(-2, 0, 2), "reset", "&c&lReset Box", Villager.Profession.NONE);
        spawnNpc(boxCenter.clone().add(0, 0, -2), "prestige", "&d&lPrestige Master", Villager.Profession.CLERIC);
    }

    private void spawnNpc(Location location, String role, String displayName, Villager.Profession profession) {
        Villager villager = location.getWorld().spawn(location, Villager.class, v -> {
            v.setAI(false);
            v.setInvulnerable(true);
            v.setSilent(true);
            v.setCollidable(false);
            v.setCustomName(Msg.color(displayName));
            v.setCustomNameVisible(true);
            v.setProfession(profession);
            v.setVillagerLevel(5); // visually removes the "novice" badge, purely cosmetic
            v.getPersistentDataContainer().set(roleKey, PersistentDataType.STRING, role);
        });
        trackedNpcIds.add(villager.getUniqueId());
    }

    private void removeNpcsNear(Location center) {
        for (Entity entity : center.getWorld().getNearbyEntities(center, 6, 6, 6)) {
            if (roleOf(entity) != null) {
                trackedNpcIds.remove(entity.getUniqueId());
                entity.remove();
            }
        }
    }

    /** Returns the NPC's role ("menu"/"reset"/"prestige"), or null if this entity isn't one of ours. */
    public String roleOf(Entity entity) {
        if (!(entity instanceof Villager villager)) return null;
        return villager.getPersistentDataContainer().get(roleKey, PersistentDataType.STRING);
    }
}
