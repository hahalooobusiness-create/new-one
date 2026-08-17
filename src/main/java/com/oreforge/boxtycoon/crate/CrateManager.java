package com.oreforge.boxtycoon.crate;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.ItemBuilder;
import com.oreforge.boxtycoon.util.Keys;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Supports multiple named crate types (common/rare/legendary/vote/...), each
 * with its own weighted reward table. Each reward entry can grant any
 * combination of Coins/Gems/Crystal Ore at once, and can be explicitly
 * flagged as a "jackpot" entry for the server-wide hype broadcast, rather
 * than inferring rarity from reward magnitude.
 */
public class CrateManager {

    public record RewardEntry(double coins, double gems, int crystals, double weight, boolean jackpot) {}
    public record CrateType(String id, String displayName, Material keyMaterial, double gemCost, List<RewardEntry> rewards, double totalWeight) {}

    private final OreForgePlugin plugin;
    private final Random random = new Random();
    private final Map<String, CrateType> crateTypes = new LinkedHashMap<>();

    public CrateManager(OreForgePlugin plugin) {
        this.plugin = plugin;
        loadCrateTypes();
    }

    /**
     * Re-reads crate types from the "crates" config section so /oreforge
     * reload actually applies to them. IMPORTANT: this clears the "weekly"
     * entry too, since it lives in the same map even though it's not part
     * of the "crates" config section - WeeklyCrateManager owns that entry
     * dynamically. The reload command handler MUST call
     * WeeklyCrateManager's re-apply method immediately after this, or the
     * weekly crate silently disappears from the Gem Shop until the next
     * hourly rotation check happens to run.
     */
    public void reload() {
        crateTypes.clear();
        loadCrateTypes();
    }

    private void loadCrateTypes() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("crates");
        if (section == null) return;

        for (String id : section.getKeys(false)) {
            String displayName = section.getString(id + ".display-name", "&7Crate");
            Material keyMaterial = matchMaterialOrDefault(section.getString(id + ".key-material", "TRIAL_KEY"), id);
            double gemCost = section.getDouble(id + ".gem-cost", 0);
            List<RewardEntry> rewards = parseRewardList(section.getList(id + ".rewards"));
            double totalWeight = rewards.stream().mapToDouble(RewardEntry::weight).sum();

            crateTypes.put(id, new CrateType(id, displayName, keyMaterial, gemCost, rewards, totalWeight));
        }
    }

    private Material matchMaterialOrDefault(String materialName, String contextId) {
        Material material = Material.matchMaterial(materialName);
        if (material == null) {
            plugin.getLogger().warning("Unknown key-material '" + materialName + "' for crate '" + contextId + "', defaulting to TRIAL_KEY.");
            return Material.TRIAL_KEY;
        }
        return material;
    }

    private List<RewardEntry> parseRewardList(List<?> rawList) {
        List<RewardEntry> rewards = new ArrayList<>();
        if (rawList == null) return rewards;
        for (Object obj : rawList) {
            if (!(obj instanceof Map<?, ?> map)) continue;
            double coins = numberOrZero(map.get("coins"));
            double gems = numberOrZero(map.get("gems"));
            int crystals = (int) numberOrZero(map.get("crystals"));
            double weight = numberOrZero(map.get("weight"));
            boolean jackpot = Boolean.TRUE.equals(map.get("jackpot"));
            if (weight <= 0) continue; // a zero/missing weight entry can never be rolled, skip it
            rewards.add(new RewardEntry(coins, gems, crystals, weight, jackpot));
        }
        return rewards;
    }

    /**
     * Registers or overwrites a crate type at runtime - used by WeeklyCrateManager
     * to swap the "weekly" crate's contents/name/material based on the calendar
     * week, without needing any changes to the Gem Shop, CrateListener, or tab
     * completion, since they all just look the type up by id.
     */
    public void registerDynamicCrateType(String id, String displayName, Material keyMaterial, double gemCost, List<?> rawRewardList) {
        List<RewardEntry> rewards = parseRewardList(rawRewardList);
        double totalWeight = rewards.stream().mapToDouble(RewardEntry::weight).sum();
        crateTypes.put(id, new CrateType(id, displayName, keyMaterial, gemCost, rewards, totalWeight));
    }

    public Material matchMaterialOrDefault(String materialName) {
        return matchMaterialOrDefault(materialName, "dynamic");
    }

    private double numberOrZero(Object value) {
        return value instanceof Number number ? number.doubleValue() : 0;
    }

    public Map<String, CrateType> getCrateTypes() { return crateTypes; }
    public CrateType getCrateType(String id) { return crateTypes.get(id); }

    /** Weighted-random reward roll for the given crate type. Null if the crate type or its reward table is empty/misconfigured. */
    public RewardEntry rollReward(String crateId) {
        CrateType crate = crateTypes.get(crateId);
        if (crate == null || crate.rewards().isEmpty() || crate.totalWeight() <= 0) return null;

        double roll = random.nextDouble() * crate.totalWeight();
        double cursor = 0;
        for (RewardEntry entry : crate.rewards()) {
            cursor += entry.weight();
            if (roll < cursor) return entry;
        }
        return crate.rewards().get(crate.rewards().size() - 1);
    }

    public ItemStack createCrateKeyItem(String crateId, int amount) {
        CrateType crate = crateTypes.get(crateId);
        Material material = crate != null ? crate.keyMaterial() : Material.TRIAL_KEY;
        String name = crate != null ? crate.displayName() : "&7Crate";

        return new ItemBuilder(material)
                .name(name + " &7Key")
                .lore(
                        "&7Right-click to open.",
                        "&7Rewards: Coins, Gems, and/or Crystal Ore.",
                        "",
                        "&eRight-click to open."
                )
                .amount(amount)
                .tag(Keys.CRATE_KEY_ITEM, crateId)
                .build();
    }

    /** Returns the crate type id this item opens, or null if it isn't a crate key at all. */
    public String crateIdOf(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(Keys.CRATE_KEY_ITEM, PersistentDataType.STRING);
    }
}
