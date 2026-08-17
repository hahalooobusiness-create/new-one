package com.oreforge.boxtycoon.crystal;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.ItemBuilder;
import com.oreforge.boxtycoon.util.Keys;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Crystal Ore is a premium, gem-purchased placeable block worth far more than
 * anything mineable for free. It is intentionally tracked separately from the
 * normal OreTable: only blocks placed from a tagged, purchased item register
 * here, so a player can't mine an ordinary Amethyst Block elsewhere, bring it
 * into their box, and sell it for the premium price.
 */
public class CrystalManager {

    public static final Material CRYSTAL_MATERIAL = Material.AMETHYST_BLOCK;

    private final OreForgePlugin plugin;
    private final Map<String, UUID> registry = new HashMap<>();
    private final File storageFile;

    public CrystalManager(OreForgePlugin plugin) {
        this.plugin = plugin;
        this.storageFile = new File(plugin.getDataFolder(), "crystals.yml");
        load();
    }

    public ItemStack createCrystalItem(int amount) {
        return new ItemBuilder(CRYSTAL_MATERIAL)
                .name("&d&lCrystal Ore")
                .lore(
                        "&7A premium ore, purchased with Gems.",
                        "&7Place it inside your box, then mine it",
                        "&7for a massive one-time payout.",
                        "&7Sell value: &a$" + String.format("%,.0f", plugin.getConfig().getDouble("crystal.sell-value", 2000))
                )
                .amount(amount)
                .tag(Keys.CRYSTAL_ITEM, "true")
                .build();
    }

    public boolean isCrystalItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        String value = item.getItemMeta().getPersistentDataContainer().get(Keys.CRYSTAL_ITEM, PersistentDataType.STRING);
        return "true".equals(value);
    }

    /** Total Crystal Ore item count across a player's whole inventory (not placed ones). */
    public int countCrystalItems(org.bukkit.entity.Player player) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (isCrystalItem(item)) count += item.getAmount();
        }
        return count;
    }

    /**
     * Removes exactly amountToRemove Crystal Ore items from across a
     * player's inventory (possibly split over multiple stacks), or does
     * nothing and returns false if they don't have enough - checked BEFORE
     * touching anything, so this is all-or-nothing, never a partial removal.
     * Used by Ore Fusion.
     */
    public boolean removeCrystalItems(org.bukkit.entity.Player player, int amountToRemove) {
        if (countCrystalItems(player) < amountToRemove) return false;

        int remaining = amountToRemove;
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length && remaining > 0; i++) {
            ItemStack item = contents[i];
            if (!isCrystalItem(item)) continue;

            int take = Math.min(remaining, item.getAmount());
            item.setAmount(item.getAmount() - take);
            remaining -= take;
            if (item.getAmount() <= 0) player.getInventory().setItem(i, null);
        }
        return true;
    }

    public void register(Location loc, UUID owner) {
        registry.put(key(loc), owner);
        // Not saving synchronously here - same reasoning as GeneratorManager.collect().
    }

    public UUID ownerAt(Location loc) {
        return registry.get(key(loc));
    }

    public void unregister(Location loc) {
        registry.remove(key(loc));
        // Not saving synchronously here - same reasoning as GeneratorManager.collect().
    }

    private String key(Location loc) {
        return loc.getWorld().getName() + ":" + loc.getBlockX() + ":" + loc.getBlockY() + ":" + loc.getBlockZ();
    }

    private void load() {
        if (!storageFile.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(storageFile);
        if (!yml.isConfigurationSection("crystals")) return;
        for (String key : yml.getConfigurationSection("crystals").getKeys(false)) {
            try {
                String owner = yml.getString("crystals." + key);
                if (owner != null) registry.put(key.replace(",", ":"), UUID.fromString(owner));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Skipping a corrupted entry in crystals.yml (key: " + key + "): " + e.getMessage());
            }
        }
    }

    public void save() {
        YamlConfiguration yml = new YamlConfiguration();
        for (Map.Entry<String, UUID> entry : registry.entrySet()) {
            yml.set("crystals." + entry.getKey().replace(":", ","), entry.getValue().toString());
        }
        try {
            yml.save(storageFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to save crystals.yml", e);
        }
    }
}
