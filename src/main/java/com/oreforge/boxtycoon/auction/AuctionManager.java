package com.oreforge.boxtycoon.auction;

import com.oreforge.boxtycoon.OreForgePlugin;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.stream.Collectors;

/**
 * Auction House - the one system in this plugin where players trade items
 * directly with each other, which is exactly the kind of surface where the
 * duplication exploit caught earlier in this project tends to hide. Design
 * choices made specifically to close that off:
 *
 * 1. Command-driven, not a GUI with drag-and-drop - no inventory-click edge
 *    cases (shift-click, number-key swap, double-click stacking) to reason
 *    about at all, since there's no inventory click handling here.
 * 2. The item is removed from the seller's hand the INSTANT a listing is
 *    created, before the listing object even exists - there's no window
 *    where the item exists both in their inventory and in a listing.
 * 3. Buying is a single synchronous command execution on Bukkit's main
 *    thread: withdraw currency -> deposit to seller -> give item to buyer
 *    -> remove listing, in that exact order, with no async gap anywhere in
 *    between. If withdrawal fails, nothing else happens. Because Bukkit
 *    command execution is single-threaded, two rapid "/ah buy 5" calls are
 *    still fully sequential - the second one simply finds the listing
 *    already gone and is rejected, never able to double-purchase.
 * 4. Every currency operation reuses EconomyManager's already-audited
 *    deposit/withdraw methods directly - no new currency-handling code
 *    written for this feature at all.
 * 5. The OreForge Pickaxe is explicitly blocked from being listed (enforced
 *    in AuctionCommand, not here) - it's a per-player, auto-refreshed,
 *    unique progression item, and trading it opens a confusing category of
 *    bug (two OreForge-tagged pickaxes in one inventory) that's simplest to
 *    just not allow in the first place.
 * 6. Generators and Crystal Ore are safe to trade with zero extra code:
 *    their ownership is assigned at PLACEMENT time (whoever right-clicks the
 *    block down), not baked into the item itself, so a traded generator or
 *    crystal correctly becomes the buyer's the moment they place it - the
 *    existing GeneratorListener/CrystalListener code needed no changes.
 * 7. Relies on Bukkit's built-in ItemStack YAML serialization (yml.set/
 *    getItemStack) to round-trip PersistentDataContainer tags correctly -
 *    this is what every tagged item (Crystal Ore, crate keys, generators,
 *    boosters) depends on to still be recognized after being bought back
 *    from a listing. Standard, well-established Bukkit API behavior on
 *    modern Paper versions, not something built from scratch here.
 */
public class AuctionManager {

    public record Listing(int id, UUID seller, ItemStack item, double price, String currency, long listedAt) {}

    private final OreForgePlugin plugin;
    private final File storageFile;
    private final Map<Integer, Listing> listings = new LinkedHashMap<>();
    private int nextId = 1;

    public AuctionManager(OreForgePlugin plugin) {
        this.plugin = plugin;
        this.storageFile = new File(plugin.getDataFolder(), "auctions.yml");
        load();
    }

    public int createListing(UUID seller, ItemStack item, double price, String currency) {
        int id = nextId++;
        listings.put(id, new Listing(id, seller, item, price, currency, System.currentTimeMillis()));
        save();
        return id;
    }

    public Listing getListing(int id) {
        return listings.get(id);
    }

    public void removeListing(int id) {
        listings.remove(id);
        save();
    }

    public List<Listing> getAllListings() {
        return listings.values().stream()
                .sorted((a, b) -> Long.compare(b.listedAt(), a.listedAt())) // newest first
                .collect(Collectors.toList());
    }

    public List<Listing> getListingsBySeller(UUID seller) {
        return listings.values().stream()
                .filter(l -> l.seller().equals(seller))
                .collect(Collectors.toList());
    }

    public int countListingsBySeller(UUID seller) {
        return (int) listings.values().stream().filter(l -> l.seller().equals(seller)).count();
    }

    private void load() {
        if (!storageFile.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(storageFile);
        nextId = yml.getInt("next-id", 1);
        if (!yml.isConfigurationSection("listings")) return;

        for (String key : yml.getConfigurationSection("listings").getKeys(false)) {
            try {
                String path = "listings." + key + ".";
                int id = Integer.parseInt(key);
                UUID seller = UUID.fromString(yml.getString(path + "seller"));
                ItemStack item = yml.getItemStack(path + "item");
                double price = yml.getDouble(path + "price");
                String currency = yml.getString(path + "currency", "coins");
                long listedAt = yml.getLong(path + "listed-at");
                if (item == null) continue; // corrupted/unreadable item, skip rather than crash startup
                listings.put(id, new Listing(id, seller, item, price, currency, listedAt));
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Skipping a corrupted entry in auctions.yml (key: " + key + ")", e);
            }
        }
    }

    public void save() {
        YamlConfiguration yml = new YamlConfiguration();
        yml.set("next-id", nextId);
        for (Listing listing : listings.values()) {
            String path = "listings." + listing.id() + ".";
            yml.set(path + "seller", listing.seller().toString());
            yml.set(path + "item", listing.item());
            yml.set(path + "price", listing.price());
            yml.set(path + "currency", listing.currency());
            yml.set(path + "listed-at", listing.listedAt());
        }
        try {
            yml.save(storageFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to save auctions.yml", e);
        }
    }
}
