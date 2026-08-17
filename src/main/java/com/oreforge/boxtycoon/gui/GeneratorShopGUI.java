package com.oreforge.boxtycoon.gui;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.generator.GeneratorManager;
import com.oreforge.boxtycoon.util.ItemBuilder;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.Map;

public class GeneratorShopGUI implements InventoryHolder {

    private final Inventory inventory;
    private final Map<Integer, Integer> slotToTier = new HashMap<>();

    public GeneratorShopGUI(OreForgePlugin plugin, Player player) {
        this.inventory = plugin.getServer().createInventory(this, 36, "OreForge - Generator Shop");
        build(plugin);
    }

    private void build(OreForgePlugin plugin) {
        GeneratorManager gm = plugin.getGeneratorManager();

        // Row 1 (slots 10-14): Coin-tier generators, earned through normal play.
        int coinSlot = 10;
        // Row 2 (slots 19-23): Gem-only generators, real-money exclusive.
        int gemSlot = 19;

        for (int tier = 1; tier <= gm.getMaxTier(); tier++) {
            GeneratorManager.TierInfo info = gm.getTier(tier);
            if (info == null) continue;

            boolean isGem = info.currency() == GeneratorManager.Currency.GEMS;
            String costLabel = isGem
                    ? "&d" + String.format("%,.0f", info.cost()) + " Gems"
                    : "&f$" + String.format("%,.0f", info.cost());

            int slot = isGem ? gemSlot : coinSlot;

            inventory.setItem(slot, new ItemBuilder(GeneratorManager.materialForTier(tier))
                    .name(info.displayName() + " &7- " + costLabel)
                    .lore(
                            "&7Payout: &a$" + String.format("%,.0f", info.payoutPerTick()) + " &7/ tick",
                            isGem ? "&d&lGEM-EXCLUSIVE" : "&7Earned with in-game coins.",
                            "&7Click to purchase one."
                    )
                    .build());
            slotToTier.put(slot, tier);

            if (isGem) gemSlot++; else coinSlot++;
        }
    }

    public Integer tierAt(int slot) { return slotToTier.get(slot); }

    @Override
    public Inventory getInventory() { return inventory; }
}
