package com.oreforge.boxtycoon.cosmetic;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.data.PlayerData;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.LinkedHashMap;
import java.util.Map;

public class CosmeticManager {

    public record TrailOption(String id, Particle particle, double gemCost, String requiredPermission) {}
    public record TagOption(String id, String display, double gemCost, String requiredPermission, double requiredPlaytimeHours) {}
    public record ThemeOption(String id, Material border, double gemCost, String requiredPermission) {}
    public record PickaxeSkinOption(String id, Material material, double gemCost, String requiredPermission) {}

    private final OreForgePlugin plugin;
    private final Map<String, TrailOption> trails = new LinkedHashMap<>();
    private final Map<String, TagOption> tags = new LinkedHashMap<>();
    private final Map<String, ThemeOption> themes = new LinkedHashMap<>();
    private final Map<String, PickaxeSkinOption> pickaxeSkins = new LinkedHashMap<>();

    public CosmeticManager(OreForgePlugin plugin) {
        this.plugin = plugin;
        loadTrails();
        loadTags();
        loadThemes();
        loadPickaxeSkins();
    }

    /** Re-reads trails/tags/themes/pickaxe skins from config so /oreforge reload actually applies to cosmetics. */
    public void reload() {
        trails.clear();
        tags.clear();
        themes.clear();
        pickaxeSkins.clear();
        loadTrails();
        loadTags();
        loadThemes();
        loadPickaxeSkins();
    }

    private void loadTrails() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("cosmetics.trails");
        if (section == null) return;
        for (String id : section.getKeys(false)) {
            Particle particle;
            try {
                particle = Particle.valueOf(section.getString(id + ".particle", "FLAME"));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Unknown particle for trail '" + id + "', skipping.");
                continue;
            }
            double cost = section.getDouble(id + ".gem-cost", 0);
            String permission = section.getString(id + ".permission", null);
            trails.put(id, new TrailOption(id, particle, cost, permission));
        }
    }

    private void loadTags() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("cosmetics.tags");
        if (section == null) return;
        for (String id : section.getKeys(false)) {
            String display = section.getString(id + ".display", "");
            double cost = section.getDouble(id + ".gem-cost", 0);
            String permission = section.getString(id + ".permission", null);
            double playtimeHours = section.getDouble(id + ".playtime-hours", 0);
            tags.put(id, new TagOption(id, display, cost, permission, playtimeHours));
        }
    }

    private void loadThemes() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("cosmetics.themes");
        if (section == null) return;
        for (String id : section.getKeys(false)) {
            String borderName = section.getString(id + ".border", "NONE");
            Material border = "NONE".equalsIgnoreCase(borderName) ? null : Material.matchMaterial(borderName);
            double cost = section.getDouble(id + ".gem-cost", 0);
            String permission = section.getString(id + ".permission", null);
            themes.put(id, new ThemeOption(id, border, cost, permission));
        }
    }

    private void loadPickaxeSkins() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("cosmetics.pickaxe-skins");
        if (section == null) return;
        for (String id : section.getKeys(false)) {
            Material material = Material.matchMaterial(section.getString(id + ".material", "DIAMOND_PICKAXE"));
            if (material == null) {
                plugin.getLogger().warning("Unknown material for pickaxe skin '" + id + "', skipping.");
                continue;
            }
            double cost = section.getDouble(id + ".gem-cost", 0);
            String permission = section.getString(id + ".permission", null);
            pickaxeSkins.put(id, new PickaxeSkinOption(id, material, cost, permission));
        }
    }

    public Map<String, TrailOption> getTrails() { return trails; }
    public Map<String, TagOption> getTags() { return tags; }
    public Map<String, ThemeOption> getThemes() { return themes; }
    public Map<String, PickaxeSkinOption> getPickaxeSkins() { return pickaxeSkins; }

    public boolean hasTrailAccess(Player player, PlayerData data, String id) {
        if ("none".equalsIgnoreCase(id)) return true;
        TrailOption option = trails.get(id);
        if (option == null) return false;
        if (option.requiredPermission() != null && player.hasPermission(option.requiredPermission())) return true;
        return data.getUnlockedTrails().contains(id);
    }

    public boolean hasTagAccess(Player player, PlayerData data, String id) {
        if ("none".equalsIgnoreCase(id)) return true;
        TagOption option = tags.get(id);
        if (option == null) return false;
        if (option.requiredPermission() != null && player.hasPermission(option.requiredPermission())) return true;
        if (option.requiredPlaytimeHours() > 0 && data.getTotalPlaytimeSeconds() >= option.requiredPlaytimeHours() * 3600) return true;
        return data.getUnlockedTags().contains(id);
    }

    public boolean hasThemeAccess(Player player, PlayerData data, String id) {
        if ("classic".equalsIgnoreCase(id)) return true;
        ThemeOption option = themes.get(id);
        if (option == null) return false;
        if (option.requiredPermission() != null && player.hasPermission(option.requiredPermission())) return true;
        return data.getUnlockedThemes().contains(id);
    }

    public boolean hasPickaxeSkinAccess(Player player, PlayerData data, String id) {
        if ("none".equalsIgnoreCase(id)) return true;
        PickaxeSkinOption option = pickaxeSkins.get(id);
        if (option == null) return false;
        if (option.requiredPermission() != null && player.hasPermission(option.requiredPermission())) return true;
        return data.getUnlockedPickaxeSkins().contains(id);
    }

    /** Null return means "no skin override" (default level-tier material). */
    public Material getPickaxeSkinMaterial(String id) {
        PickaxeSkinOption option = pickaxeSkins.get(id);
        return option != null ? option.material() : null;
    }

    /** Null return means "no border" (the classic theme, or an unrecognized id). */
    public Material getThemeBorderMaterial(String id) {
        ThemeOption option = themes.get(id);
        return option != null ? option.border() : null;
    }

    public String getActiveTagDisplay(Player player) {
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        String id = data.getActiveTag();
        if ("none".equalsIgnoreCase(id)) return "";
        TagOption option = tags.get(id);
        return option != null ? option.display() : "";
    }
}
