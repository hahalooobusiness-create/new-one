package com.oreforge.boxtycoon.generator;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.ItemBuilder;
import com.oreforge.boxtycoon.util.Keys;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public class GeneratorManager {

    public enum Currency { COINS, GEMS }

    public record TierInfo(int tier, double cost, double payoutPerTick, String displayName, Currency currency) {}

    private final OreForgePlugin plugin;
    private final Map<String, Generator> generators = new HashMap<>();
    private final Map<Integer, TierInfo> tiers = new HashMap<>();
    private final File storageFile;
    private final double storageCapMultiplier;
    private final int tickIntervalSeconds;

    public GeneratorManager(OreForgePlugin plugin) {
        this.plugin = plugin;
        this.storageFile = new File(plugin.getDataFolder(), "generators.yml");
        this.storageCapMultiplier = plugin.getConfig().getDouble("generators.storage-cap-multiplier", 60);
        this.tickIntervalSeconds = plugin.getConfig().getInt("generators.tick-interval-seconds", 60);
        loadTiers();
        load();
        startTickTask();
    }

    /**
     * Re-reads generator tier definitions (cost/payout/name/currency) so
     * /oreforge reload actually takes effect for them instead of requiring a
     * restart. storage-cap-multiplier and tick-interval-seconds are NOT
     * re-read here on purpose - tick-interval-seconds already has a running
     * BukkitRunnable scheduled at the old interval, and Bukkit doesn't support
     * changing a runTaskTimer's interval after the fact without canceling and
     * restarting the task (which would risk a double-tick or a skipped tick
     * for a value that's rarely tuned) - those two still need a real restart.
     */
    public void reload() {
        tiers.clear();
        loadTiers();
    }

    private void loadTiers() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("generators.tiers");
        if (section == null) return;
        for (String key : section.getKeys(false)) {
            try {
                int tier = Integer.parseInt(key);
                double cost = section.getDouble(key + ".cost");
                double payout = section.getDouble(key + ".payout-per-tick");
                String name = section.getString(key + ".display-name", "Generator " + tier);
                Currency currency = "GEMS".equalsIgnoreCase(section.getString(key + ".currency", "COINS"))
                        ? Currency.GEMS : Currency.COINS;
                tiers.put(tier, new TierInfo(tier, cost, payout, name, currency));
            } catch (NumberFormatException e) {
                plugin.getLogger().warning("Skipping generator tier '" + key + "' in config.yml - tier keys must be whole numbers.");
            }
        }
    }

    public Map<Integer, TierInfo> getTiers() { return tiers; }
    public TierInfo getTier(int tier) { return tiers.get(tier); }
    public int getMaxTier() { return tiers.keySet().stream().mapToInt(i -> i).max().orElse(1); }

    /** How many generators this player currently has placed, for slot-cap enforcement. */
    public long countOwned(UUID owner) {
        return generators.values().stream().filter(g -> g.getOwner().equals(owner)).count();
    }

    /**
     * Total purchase-cost value of everything this player has placed, used for
     * net-worth leaderboards. Gem-tier generators are converted to a coin-equivalent
     * using gems.coin-value so Coin and Gem spend can be compared on one scale -
     * this is a relative "power score" for ranking, not a literal currency total.
     */
    public double netWorthOf(UUID owner) {
        double gemsCoinValue = plugin.getConfig().getDouble("gems.coin-value", 50);
        double total = 0;
        for (Generator gen : generators.values()) {
            if (!gen.getOwner().equals(owner)) continue;
            TierInfo info = tiers.get(gen.getTier());
            if (info == null) continue;
            total += info.currency() == Currency.GEMS ? info.cost() * gemsCoinValue : info.cost();
        }
        return total;
    }

    /** Builds the physical item a player receives when purchasing a generator. */
    public ItemStack createGeneratorItem(int tier) {
        TierInfo info = tiers.get(tier);
        Material mat = materialForTier(tier);
        return new ItemBuilder(mat)
                .name(info.displayName() + " &7(Generator)")
                .lore(
                        "&7Passive income block.",
                        "&7Payout: &a$" + String.format("%,.0f", info.payoutPerTick()) + " &7/ tick",
                        "&7Place it in your box area.",
                        "&eRight-click to collect earnings."
                )
                .tag(Keys.GENERATOR_TIER, String.valueOf(tier))
                .build();
    }

    public static Material materialForTier(int tier) {
        return switch (tier) {
            case 1 -> Material.IRON_BLOCK;
            case 2 -> Material.GOLD_BLOCK;
            case 3 -> Material.DIAMOND_BLOCK;
            case 4 -> Material.EMERALD_BLOCK;
            default -> Material.NETHERITE_BLOCK;
        };
    }

    public Integer tierFromItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        String value = item.getItemMeta().getPersistentDataContainer().get(Keys.GENERATOR_TIER, PersistentDataType.STRING);
        if (value == null) return null;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ---------- placement / removal ----------

    public void place(Location loc, UUID owner, int tier) {
        Generator gen = new Generator(loc.getBlock().getLocation(), owner, tier);
        generators.put(Generator.key(loc), gen);
        // Not saving synchronously here on purpose - see collect()'s comment.
    }

    public Generator get(Location loc) {
        return generators.get(Generator.key(loc));
    }

    public void remove(Location loc) {
        generators.remove(Generator.key(loc));
        // Not saving synchronously here on purpose - see collect()'s comment.
    }

    // ---------- income ticking ----------

    private void startTickTask() {
        long ticks = tickIntervalSeconds * 20L;
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Generator gen : generators.values()) {
                    TierInfo info = tiers.get(gen.getTier());
                    if (info == null) continue;

                    // Auto-Collector owners skip the storage-cap/manual-collection step
                    // entirely - payout deposits straight into their Coin balance every
                    // tick. Uses the non-caching raw check first (getAutoCollectorRaw)
                    // since this runs for EVERY generator every cycle - if it used the
                    // normal caching get() just to check the flag, every offline
                    // generator owner (the common case) would get permanently cached
                    // with nothing to ever evict them, since they never trigger a quit
                    // event this session. Only the smaller subset who actually bought
                    // Auto-Collector go through the normal (caching) deposit path.
                    if (plugin.getDataManager().getAutoCollectorRaw(gen.getOwner())) {
                        plugin.getEconomyManager().deposit(gen.getOwner(), info.payoutPerTick());
                        continue;
                    }

                    double cap = info.payoutPerTick() * storageCapMultiplier;
                    if (gen.getStoredBalance() < cap) {
                        gen.addStored(Math.min(info.payoutPerTick(), cap - gen.getStoredBalance()));
                    }
                }
            }
        }.runTaskTimer(plugin, ticks, ticks);
    }

    public double collect(Generator gen) {
        double amount = gen.getStoredBalance();
        gen.collect();
        // Deliberately NOT calling save() on every collect: right-clicking a
        // generator to collect is a frequent, high-volume action across many
        // players, and a synchronous file write on the main thread for every
        // single collection would risk real lag spikes on a busy server.
        // Persistence instead relies on the periodic autosave task (every 5
        // min) and the onDisable save - the same tradeoff already accepted
        // for player balances. Worst case on a crash: a few minutes of
        // collected-but-uncounted generator income is lost, not corrupted.
        return amount;
    }

    // ---------- persistence ----------

    private void load() {
        if (!storageFile.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(storageFile);
        if (!yml.isConfigurationSection("generators")) return;

        for (String key : yml.getConfigurationSection("generators").getKeys(false)) {
            try {
                String path = "generators." + key + ".";
                String worldName = yml.getString(path + "world");
                World world = Bukkit.getWorld(worldName);
                if (world == null) continue;
                int x = yml.getInt(path + "x");
                int y = yml.getInt(path + "y");
                int z = yml.getInt(path + "z");
                UUID owner = UUID.fromString(yml.getString(path + "owner"));
                int tier = yml.getInt(path + "tier");
                double stored = yml.getDouble(path + "stored");

                Location loc = new Location(world, x, y, z);
                Generator gen = new Generator(loc, owner, tier);
                gen.addStored(stored);
                generators.put(Generator.key(loc), gen);
            } catch (Exception e) {
                // One corrupted entry (e.g. a bad UUID from manual editing or a
                // crash mid-write) should never prevent the whole plugin from
                // starting - skip it and keep loading the rest.
                plugin.getLogger().warning("Skipping a corrupted entry in generators.yml (key: " + key + "): " + e.getMessage());
            }
        }
    }

    public void save() {
        YamlConfiguration yml = new YamlConfiguration();
        int i = 0;
        for (Generator gen : generators.values()) {
            String path = "generators." + i + ".";
            Location loc = gen.getLocation();
            yml.set(path + "world", loc.getWorld().getName());
            yml.set(path + "x", loc.getBlockX());
            yml.set(path + "y", loc.getBlockY());
            yml.set(path + "z", loc.getBlockZ());
            yml.set(path + "owner", gen.getOwner().toString());
            yml.set(path + "tier", gen.getTier());
            yml.set(path + "stored", gen.getStoredBalance());
            i++;
        }
        try {
            yml.save(storageFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to save generators.yml", e);
        }
    }
}
