package com.oreforge.boxtycoon.box;

import com.oreforge.boxtycoon.OreForgePlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Lays every player's personal box out in a single deterministic row so
 * ownership of any given block can be computed with simple math instead
 * of scanning a region list on every block break (cheap + reliable).
 */
public class BoxManager {

    private final OreForgePlugin plugin;
    private final OreTable oreTable;

    private final Map<UUID, Integer> ownerToIndex = new HashMap<>();
    private final Map<Integer, UUID> indexToOwner = new HashMap<>();
    private int nextIndex = 0;

    private static final int GENERATOR_HEADROOM = 4; // blocks of buildable air above the walking surface

    private final int size, height, gap, originX, originZ, originY;
    private final File storageFile;

    public BoxManager(OreForgePlugin plugin) {
        this.plugin = plugin;
        this.oreTable = new OreTable(
                plugin.getConfig().getConfigurationSection("ore-values"),
                plugin.getConfig().getConfigurationSection("ore-weights")
        );

        this.size = plugin.getConfig().getInt("box.size", 11);
        this.height = plugin.getConfig().getInt("box.height", 6);
        this.gap = plugin.getConfig().getInt("box.gap", 20);
        this.originX = plugin.getConfig().getInt("box.origin-x", 5000);
        this.originZ = plugin.getConfig().getInt("box.origin-z", 5000);
        this.originY = plugin.getConfig().getInt("box.origin-y", 100);

        this.storageFile = new File(plugin.getDataFolder(), "boxes.yml");
        load();
        startRefillTask();
    }

    /**
     * Re-reads ore-values/ore-weights so /oreforge reload actually applies to
     * them. Deliberately does NOT touch size/height/gap/origin - those define
     * the grid every existing box's ownership math depends on, and changing
     * them live would desync already-built boxes from where indexAt() expects
     * them to be. That's what the existing reload warning message already
     * covers ("box size/origin changes only affect newly-built boxes").
     */
    public void reload() {
        oreTable.reload(
                plugin.getConfig().getConfigurationSection("ore-values"),
                plugin.getConfig().getConfigurationSection("ore-weights")
        );
    }

    private void startRefillTask() {
        long intervalTicks = plugin.getConfig().getInt("box.refill-interval-seconds", 300) * 20L;
        new org.bukkit.scheduler.BukkitRunnable() {
            @Override
            public void run() {
                // Only refill boxes belonging to currently-online players. This used
                // to iterate EVERY box ever created regardless of owner online status -
                // meaning the cost of this task grew with all-time player count, not
                // online count, and did real block-scanning work across potentially
                // hundreds of boxes nobody has looked at in months. A returning
                // player's box is instead refreshed once, immediately, on join (see
                // PlayerJoinQuitListener) - targeted work exactly when it matters,
                // instead of constant background work for nobody.
                for (Integer index : allBoxIndexes()) {
                    UUID owner = indexToOwner.get(index);
                    if (owner != null && Bukkit.getPlayer(owner) != null) {
                        refillEmptySlots(index);
                    }
                }
            }
        }.runTaskTimer(plugin, intervalTicks, intervalTicks);
    }

    public OreTable getOreTable() { return oreTable; }

    // ---------- persistence ----------

    private void load() {
        if (!storageFile.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(storageFile);
        nextIndex = yml.getInt("next-index", 0);
        if (yml.isConfigurationSection("owners")) {
            for (String key : yml.getConfigurationSection("owners").getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(key);
                    int index = yml.getInt("owners." + key);
                    ownerToIndex.put(uuid, index);
                    indexToOwner.put(index, uuid);
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Skipping a corrupted entry in boxes.yml (key: " + key + "): " + e.getMessage());
                }
            }
        }
    }

    public void save() {
        YamlConfiguration yml = new YamlConfiguration();
        yml.set("next-index", nextIndex);
        for (Map.Entry<UUID, Integer> entry : ownerToIndex.entrySet()) {
            yml.set("owners." + entry.getKey(), entry.getValue());
        }
        try {
            yml.save(storageFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to save boxes.yml", e);
        }
    }

    // ---------- box lifecycle ----------

    public boolean hasBox(UUID uuid) {
        return ownerToIndex.containsKey(uuid);
    }

    /** Assigns (if needed) and physically builds a player's box, then saves state. */
    public int assignAndBuild(Player player) {
        int index = ownerToIndex.computeIfAbsent(player.getUniqueId(), u -> nextIndex++);
        indexToOwner.put(index, player.getUniqueId());
        plugin.getDataManager().get(player.getUniqueId()).setBoxIndex(index);
        fillBox(index, true);

        // Reapply the player's cosmetic box theme border (no-op for the default "classic" theme).
        String themeId = plugin.getDataManager().get(player.getUniqueId()).getActiveTheme();
        applyBorder(index, plugin.getCosmeticManager().getThemeBorderMaterial(themeId));

        // Respawn the interactive NPCs (Shop/Reset/Prestige) at this box's center.
        plugin.getNpcManager().spawnBoxNpcs(getBoxCenterLocation(index));

        save();
        return index;
    }

    public void teleport(Player player) {
        int index = ownerToIndex.computeIfAbsent(player.getUniqueId(), u -> nextIndex++);
        player.teleport(getBoxCenterLocation(index));
    }

    /** Feet-level standing point at the center of a box - shared by teleport() and NPC placement. */
    private Location getBoxCenterLocation(int index) {
        Location[] bounds = boundsOf(index);
        World world = getWorld();
        double centerX = (bounds[0].getBlockX() + bounds[1].getBlockX()) / 2.0;
        double centerZ = (bounds[0].getBlockZ() + bounds[1].getBlockZ()) / 2.0;
        // Ore fill tops out at originY-1, so feet belong at originY (standing on the top layer).
        return new Location(world, centerX + 0.5, originY, centerZ + 0.5);
    }

    /** Public lookup for /visit - returns null if the owner has no box yet. */
    public Location getBoxCenterFor(UUID owner) {
        Integer index = ownerToIndex.get(owner);
        if (index == null) return null;
        return getBoxCenterLocation(index);
    }

    public void resetBox(Player player) {
        Integer index = ownerToIndex.get(player.getUniqueId());
        if (index == null) {
            index = assignAndBuild(player);
            return;
        }
        fillBox(index, true);
    }

    /** Called on a repeating task: refills only the empty (mined-out) slots. */
    public void refillEmptySlots(int index) {
        fillBox(index, false);
    }

    /** Applies (or reapplies) a player's selected cosmetic box theme border. */
    public void applyThemeForOwner(UUID owner, Material borderMaterial) {
        Integer index = ownerToIndex.get(owner);
        if (index == null) return;
        applyBorder(index, borderMaterial);
    }

    /**
     * Places a one-block-thick border of the given material around the box's
     * perimeter at the walking layer (y = originY). Purely cosmetic - a null
     * material (the "classic" theme) is a no-op, leaving whatever was there.
     * The border sits just inside the box footprint, so it never touches the
     * grid-spacing/ownership math in indexAt()/boundsOf().
     */
    private void applyBorder(int index, Material borderMaterial) {
        if (borderMaterial == null) return;
        Location[] bounds = boundsOf(index);
        World world = getWorld();
        int minX = bounds[0].getBlockX(), maxX = bounds[1].getBlockX();
        int minZ = bounds[0].getBlockZ(), maxZ = bounds[1].getBlockZ();

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (x == minX || x == maxX || z == minZ || z == maxZ) {
                    Location cell = new Location(world, x, originY, z);
                    // Never overwrite a player-placed generator or Crystal Ore
                    // that happens to sit on the border ring - this runs on
                    // every box rebuild (expansion, theme changes, /box
                    // create), and generators/crystals are REQUIRED to live
                    // at this exact y-level (see isInsideBuildableArea). A
                    // blind overwrite here would silently destroy the block
                    // while leaving its registry entry behind - the same
                    // duplication exploit class that placement restriction
                    // was meant to close, just via a different code path.
                    if (plugin.getGeneratorManager().get(cell) != null) continue;
                    if (plugin.getCrystalManager().ownerAt(cell) != null) continue;
                    world.getBlockAt(x, originY, z).setType(borderMaterial);
                }
            }
        }
    }

    /**
     * Ore Rain event: overwrites a handful of random existing ore slots in
     * EVERY assigned box with a bonus material (e.g. Emerald Ore), first-come
     * first-mined. Only touches currently-solid mineable slots, never air, so
     * it doesn't interfere with a box mid-refill.
     */
    public void seedBonusOre(Material bonusMaterial, int countPerBox) {
        World world = getWorld();
        java.util.Random random = new java.util.Random();

        for (Integer index : allBoxIndexes()) {
            Location[] bounds = boundsOf(index);
            int minX = bounds[0].getBlockX(), maxX = bounds[1].getBlockX();
            int minZ = bounds[0].getBlockZ(), maxZ = bounds[1].getBlockZ();
            int topY = originY;
            int boxHeight = Math.max(1, getHeightForIndex(index)); // guards Random.nextInt against a misconfigured height <= 0
            int bottomY = topY - boxHeight;

            int placed = 0;
            int attempts = 0;
            // Bounded attempt loop - if a box happens to be fully mined out (all air),
            // this just gives up after a reasonable number of tries rather than looping forever.
            while (placed < countPerBox && attempts < countPerBox * 20) {
                attempts++;
                int x = minX + random.nextInt(maxX - minX + 1);
                int z = minZ + random.nextInt(maxZ - minZ + 1);
                int y = bottomY + random.nextInt(topY - bottomY);

                Material current = world.getBlockAt(x, y, z).getType();
                if (current != Material.AIR && current != Material.CAVE_AIR && current != Material.BEDROCK) {
                    world.getBlockAt(x, y, z).setType(bonusMaterial);
                    placed++;
                }
            }
        }
    }

    private void fillBox(int index, boolean forceAll) {
        Location[] bounds = boundsOf(index);
        World world = getWorld();
        int minX = bounds[0].getBlockX(), maxX = bounds[1].getBlockX();
        int minZ = bounds[0].getBlockZ(), maxZ = bounds[1].getBlockZ();
        int boxHeight = Math.max(1, getHeightForIndex(index));
        int topY = originY;
        int bottomY = topY - boxHeight;

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int y = bottomY; y < topY; y++) {
                    Material current = world.getBlockAt(x, y, z).getType();
                    if (forceAll || current == Material.AIR || current == Material.CAVE_AIR) {
                        world.getBlockAt(x, y, z).setType(oreTable.rollBlock());
                    }
                }
                // floor
                world.getBlockAt(x, bottomY - 1, z).setType(Material.BEDROCK);
            }
        }
    }

    public UUID getOwnerAt(Location location) {
        Integer index = indexAt(location);
        if (index == null) return null;
        return indexToOwner.get(index);
    }

    public boolean isInsideAnyBox(Location location) {
        return indexAt(location) != null;
    }

    /**
     * Stricter than isInsideAnyBox(): only true at/above the walking surface
     * (the headroom zone), never inside the underground mineable layers.
     *
     * This matters because a forceAll box reset (/box reset, box expansion,
     * /oreforge rebuildbox) unconditionally overwrites every block in the
     * mineable zone - including a generator or Crystal Ore if one were
     * sitting there, silently destroying the physical block while leaving
     * its GeneratorManager/CrystalManager registry entry behind. That
     * orphaned entry would then let a player mine the now-plain-ore spot
     * and receive a full generator income collection *and* a freshly
     * dropped duplicate generator item, or a full Crystal Ore payout for an
     * ordinary block - a real duplication exploit. Restricting placement to
     * the surface layer (which resets never touch) closes it at the root
     * instead of trying to patch every reset path individually.
     */
    public boolean isInsideBuildableArea(Location location) {
        if (!location.getWorld().equals(getWorld())) return false;
        int x = location.getBlockX(), y = location.getBlockY(), z = location.getBlockZ();

        if (z < originZ || z > originZ + size - 1) return false;
        if (x < originX) return false;

        int stride = size + gap;
        int offset = x - originX;
        int withinStride = offset % stride;
        if (withinStride >= size) return false; // in the gap between boxes

        return y >= originY && y <= originY + GENERATOR_HEADROOM;
    }

    /**
     * Height in ore layers for a given box. Depends on the OWNER's purchased
     * Box Expansion tier, not a global constant - this is what makes expansion
     * per-player without touching the shared X/Z grid math at all. Falls back
     * to the base config height for an unbuilt/unowned index.
     */
    private int getHeightForIndex(int index) {
        UUID owner = indexToOwner.get(index);
        if (owner == null) return height;
        int tier = plugin.getDataManager().get(owner).getBoxHeightTier();
        return getHeightForTier(tier);
    }

    public int getHeightForTier(int tier) {
        if (tier <= 0) return Math.max(1, height);
        return Math.max(1, plugin.getConfig().getInt("box-expansion.tiers." + tier + ".height", height));
    }

    /** Reverse-computes which box (if any) a location falls inside via the grid formula. */
    private Integer indexAt(Location loc) {
        if (!loc.getWorld().equals(getWorld())) return null;
        int x = loc.getBlockX(), y = loc.getBlockY(), z = loc.getBlockZ();

        if (z < originZ || z > originZ + size - 1) return null;
        if (x < originX) return null;

        int stride = size + gap;
        int offset = x - originX;
        int index = offset / stride;
        int withinStride = offset % stride;
        if (withinStride >= size) return null; // in the gap between boxes

        // Y-bounds depend on THIS box's specific height (owner-dependent, since
        // Box Expansion means depth varies per player), so this must come after
        // we've resolved which index we're even in via X/Z.
        int boxHeight = getHeightForIndex(index);
        int bottom = originY - boxHeight - 1;
        int top = originY + GENERATOR_HEADROOM;
        if (y < bottom || y > top) return null;

        return index;
    }

    private Location[] boundsOf(int index) {
        World world = getWorld();
        int minX = originX + index * (size + gap);
        int maxX = minX + size - 1;
        int minZ = originZ;
        int maxZ = originZ + size - 1;
        return new Location[] {
                new Location(world, minX, originY - getHeightForIndex(index), minZ),
                new Location(world, maxX, originY, maxZ)
        };
    }

    private World getWorld() {
        World world = Bukkit.getWorlds().get(0);
        return world;
    }

    public java.util.Set<Integer> allBoxIndexes() {
        return indexToOwner.keySet();
    }
}
