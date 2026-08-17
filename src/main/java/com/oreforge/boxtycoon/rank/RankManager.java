package com.oreforge.boxtycoon.rank;

import com.oreforge.boxtycoon.OreForgePlugin;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * OreForge does NOT talk to LuckPerms directly - instead it checks
 * permission nodes (oreforge.rank.vip, .mvp, .legend, ...), and you
 * grant those nodes to your LuckPerms groups. This is the standard,
 * most compatible way to hook a plugin's economy into any permissions
 * plugin without a hard dependency: LuckPerms group -> permission ->
 * OreForge reads the permission. No API version-locking, no extra jar.
 *
 * Example LuckPerms setup:
 *   /lp creategroup vip
 *   /lp group vip permission set oreforge.rank.vip true
 *   /lp group vip parent set default
 */
public class RankManager {

    public record RankTier(String permission, String displayName, double sellBonus, int slotBonus, String price) {}

    private final OreForgePlugin plugin;
    private final List<RankTier> tiers = new ArrayList<>();

    public RankManager(OreForgePlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    /** Re-reads the ranks list from config - called by RankManager's constructor and by /oreforge reload. */
    public void reload() {
        tiers.clear();
        List<?> rawList = plugin.getConfig().getList("ranks");
        if (rawList == null) return;

        for (Object obj : rawList) {
            if (!(obj instanceof java.util.Map<?, ?> map)) continue;
            String permission = String.valueOf(map.get("permission"));
            String displayName = String.valueOf(map.get("display-name"));
            double sellBonus = map.get("sell-bonus") instanceof Number n ? n.doubleValue() : 0;
            int slotBonus = map.get("generator-slot-bonus") instanceof Number n ? n.intValue() : 0;
            String price = map.get("price") != null ? String.valueOf(map.get("price")) : "";
            tiers.add(new RankTier(permission, displayName, sellBonus, slotBonus, price));
        }
        // Highest-priority rank should be listed first in config.yml so the
        // first permission match wins (a LEGEND shouldn't get stuck on VIP's bonus).
    }

    private RankTier resolve(Player player) {
        for (RankTier tier : tiers) {
            if (player.hasPermission(tier.permission())) {
                return tier;
            }
        }
        return null;
    }

    public double getSellBonus(Player player) {
        RankTier tier = resolve(player);
        return tier != null ? tier.sellBonus() : 0;
    }

    public int getSlotBonus(Player player) {
        RankTier tier = resolve(player);
        return tier != null ? tier.slotBonus() : 0;
    }

    public String getDisplayName(Player player) {
        RankTier tier = resolve(player);
        return tier != null ? tier.displayName() : "&7Free";
    }

    /** Full ladder, highest rank first (matches config order) - used by /ranks. */
    public List<RankTier> getAllTiersHighestFirst() {
        return Collections.unmodifiableList(tiers);
    }

    /**
     * The next rank a player could buy up into - the lowest-tier rank they
     * DON'T already have, since the list is ordered highest-first. Null if
     * they already have the top rank. Used for the "you could have X" upsell
     * teaser in the main menu.
     */
    public RankTier getNextRankUp(Player player) {
        RankTier next = null;
        for (RankTier tier : tiers) {
            if (player.hasPermission(tier.permission())) break;
            next = tier;
        }
        return next;
    }
}
