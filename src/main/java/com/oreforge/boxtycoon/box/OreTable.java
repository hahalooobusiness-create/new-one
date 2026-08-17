package com.oreforge.boxtycoon.box;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Reads ore-values and ore-weights from config.yml and provides
 * weighted-random block selection for box refills, plus sell value lookup.
 */
public class OreTable {

    private final Map<Material, Integer> values = new HashMap<>();
    private final Map<Material, Integer> weights = new HashMap<>();
    private final Random random = new Random();
    private int totalWeight = 0;

    public OreTable(ConfigurationSection valuesSection, ConfigurationSection weightsSection) {
        reload(valuesSection, weightsSection);
    }

    /** Re-reads ore-values/ore-weights so /oreforge reload actually applies to them. */
    public void reload(ConfigurationSection valuesSection, ConfigurationSection weightsSection) {
        values.clear();
        weights.clear();
        totalWeight = 0;

        if (valuesSection != null) {
            for (String key : valuesSection.getKeys(false)) {
                Material mat = Material.matchMaterial(key);
                if (mat != null) values.put(mat, valuesSection.getInt(key));
            }
        }
        if (weightsSection != null) {
            for (String key : weightsSection.getKeys(false)) {
                Material mat = Material.matchMaterial(key);
                if (mat != null) {
                    int w = weightsSection.getInt(key);
                    weights.put(mat, w);
                    totalWeight += w;
                }
            }
        }
    }

    public int valueOf(Material material) {
        return values.getOrDefault(material, 0);
    }

    public boolean isSellable(Material material) {
        return values.containsKey(material);
    }

    /** Picks a random block type for a fresh box slot, weighted by rarity. */
    public Material rollBlock() {
        if (weights.isEmpty() || totalWeight <= 0) return Material.STONE;
        int roll = random.nextInt(totalWeight);
        int cursor = 0;
        for (Map.Entry<Material, Integer> entry : weights.entrySet()) {
            cursor += entry.getValue();
            if (roll < cursor) return entry.getKey();
        }
        List<Material> keys = new ArrayList<>(weights.keySet());
        return keys.get(keys.size() - 1);
    }
}
