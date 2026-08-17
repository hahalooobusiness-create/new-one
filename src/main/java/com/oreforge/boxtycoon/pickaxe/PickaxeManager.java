package com.oreforge.boxtycoon.pickaxe;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.data.PlayerData;
import com.oreforge.boxtycoon.util.Keys;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The pickaxe you literally hold is a visual mirror of the numeric progression
 * already tracked in PlayerData (pickaxe-upgrade.* / prestige.*). Nothing about
 * the sell-multiplier math changes here - this purely makes that progress
 * *visible and satisfying* by swapping the tool's material and glow as you
 * level, instead of the level only existing as a number in a menu.
 */
public class PickaxeManager {

    private final OreForgePlugin plugin;
    private final TreeMap<Integer, Material> tiers = new TreeMap<>();

    public PickaxeManager(OreForgePlugin plugin) {
        this.plugin = plugin;
        loadTiers();
    }

    private void loadTiers() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("pickaxe-appearance.tiers");
        if (section == null) return;
        for (String key : section.getKeys(false)) {
            try {
                int level = Integer.parseInt(key);
                Material material = Material.matchMaterial(section.getString(key, "WOODEN_PICKAXE"));
                if (material != null) tiers.put(level, material);
            } catch (NumberFormatException e) {
                plugin.getLogger().warning("Skipping pickaxe-appearance tier '" + key + "' - keys must be whole numbers.");
            }
        }
        if (tiers.isEmpty()) tiers.put(1, Material.WOODEN_PICKAXE);
    }

    private Material materialForLevel(int level) {
        Map.Entry<Integer, Material> entry = tiers.floorEntry(level);
        return entry != null ? entry.getValue() : Material.WOODEN_PICKAXE;
    }

    /** Gives the starter pickaxe on first join, but only if the player doesn't already have one. */
    public void giveStarterIfNeeded(Player player) {
        if (findPickaxeSlot(player.getInventory()) != -1) return;
        giveOrDrop(player, buildPickaxe(1, 0, 0, player));
    }

    /** Called after a pickaxe upgrade or prestige to refresh the held item's tier/lore. */
    public void refresh(Player player) {
        PlayerInventory inv = player.getInventory();
        int slot = findPickaxeSlot(inv);
        ItemStack updated = buildPickaxe(player);
        if (slot == -1) {
            giveOrDrop(player, updated);
        } else {
            inv.setItem(slot, updated);
        }
    }

    /**
     * Adds an item or drops it at the player's feet if there's no room -
     * same overflow-safety pattern used for every purchase in GUIListener,
     * applied here too since this hands out a free item, not a paid one,
     * but losing it silently would be just as bad from the player's side.
     */
    private void giveOrDrop(Player player, ItemStack item) {
        java.util.Map<Integer, ItemStack> overflow = player.getInventory().addItem(item);
        if (!overflow.isEmpty()) {
            overflow.values().forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));
        }
    }

    private ItemStack buildPickaxe(Player player) {
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        return buildPickaxe(data.getPickaxeLevel(), data.getPrestige(), data.getAscensionLevel(), player);
    }

    private ItemStack buildPickaxe(int level, int prestige, int ascension, Player player) {
        Material material = materialForLevel(level);

        // Cosmetic skin override - only applies if unlocked, purely visual,
        // never touches the underlying level/multiplier math below.
        String skinId = plugin.getDataManager().get(player.getUniqueId()).getActivePickaxeSkin();
        if (!"none".equalsIgnoreCase(skinId) && plugin.getCosmeticManager().hasPickaxeSkinAccess(player, plugin.getDataManager().get(player.getUniqueId()), skinId)) {
            Material skinMaterial = plugin.getCosmeticManager().getPickaxeSkinMaterial(skinId);
            if (skinMaterial != null) material = skinMaterial;
        }

        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();

        String ascensionStars = ascension > 0 ? "&5" + "\u2726".repeat(Math.min(ascension, 5)) + " " : "";
        String name = ascensionStars + "&b&lOreForge Pickaxe &7[Lv." + level + "]";
        meta.setDisplayName(Msg.color(name));

        double baseMult = plugin.getConfig().getDouble("pickaxe-upgrade.base-multiplier", 1.0);
        double perLevel = plugin.getConfig().getDouble("pickaxe-upgrade.increment-per-level", 0.15);
        double prestigeBonus = plugin.getConfig().getDouble("prestige.bonus-per-prestige", 0.25);
        double ascensionBonusPer = plugin.getConfig().getDouble("ascension.bonus-per-ascension", 0.50);
        double multiplier = (baseMult + (level - 1) * perLevel) * (1.0 + prestige * prestigeBonus) * (1.0 + ascension * ascensionBonusPer);

        List<String> lore = new java.util.ArrayList<>(List.of(
                Msg.color("&7Level: &f" + level),
                Msg.color("&7Prestige: &f" + prestige)
        ));
        if (ascension > 0) {
            lore.add(Msg.color("&5Ascension: &d" + ascension));
        }
        lore.add(Msg.color("&7Sell multiplier: &ax" + String.format("%.2f", multiplier)));
        lore.add(Msg.color("&8Upgrade at the Shop Keeper or /box menu"));
        meta.setLore(lore);

        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS);

        // Cosmetic glow from level 10+ onward - a hidden Efficiency point that does nothing
        // mechanically (the real bonus comes from the multiplier system), it just shimmers.
        if (level >= 10 || ascension > 0) {
            meta.addEnchant(Enchantment.EFFICIENCY, 1, true);
        }

        stack.setItemMeta(meta);
        stack = tagPickaxe(stack);
        return stack;
    }

    private ItemStack tagPickaxe(ItemStack stack) {
        ItemMeta meta = stack.getItemMeta();
        meta.getPersistentDataContainer().set(Keys.PICKAXE_ITEM, PersistentDataType.STRING, "true");
        stack.setItemMeta(meta);
        return stack;
    }

    public boolean isOreForgePickaxe(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return false;
        String value = stack.getItemMeta().getPersistentDataContainer().get(Keys.PICKAXE_ITEM, PersistentDataType.STRING);
        return "true".equals(value);
    }

    private int findPickaxeSlot(PlayerInventory inventory) {
        ItemStack[] contents = inventory.getContents();
        for (int i = 0; i < contents.length; i++) {
            if (isOreForgePickaxe(contents[i])) return i;
        }
        return -1;
    }
}
