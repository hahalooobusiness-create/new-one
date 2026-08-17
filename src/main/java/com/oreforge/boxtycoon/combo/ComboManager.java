package com.oreforge.boxtycoon.combo;

import com.oreforge.boxtycoon.OreForgePlugin;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Mining combo: chain block breaks close together in time to build a
 * temporary bonus that resets if you pause too long. Deliberately kept
 * in-memory only (not saved to disk) - it's meant to be a fast, moment-to-
 * moment feel mechanic, not a persistent stat, so there's no reason to
 * burden the save file with a number that resets within seconds anyway.
 */
public class ComboManager {

    private final OreForgePlugin plugin;
    private final Map<UUID, Integer> comboCount = new HashMap<>();
    private final Map<UUID, Long> lastMineAt = new HashMap<>();

    public ComboManager(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    /** Registers a mine event and returns the additive sell-bonus fraction from the current combo. */
    public double onMine(Player player) {
        UUID id = player.getUniqueId();
        long now = System.currentTimeMillis();
        long windowMillis = plugin.getConfig().getLong("combo.window-seconds", 3) * 1000L;

        Long last = lastMineAt.get(id);
        int combo = comboCount.getOrDefault(id, 0);
        combo = (last != null && (now - last) <= windowMillis) ? combo + 1 : 1;

        comboCount.put(id, combo);
        lastMineAt.put(id, now);

        int maxStacks = plugin.getConfig().getInt("combo.max-stacks", 20);
        double perStack = plugin.getConfig().getDouble("combo.bonus-per-stack", 0.02);
        int effective = Math.min(combo, maxStacks);

        int milestoneEvery = plugin.getConfig().getInt("combo.milestone-every", 5);
        if (combo > 0 && combo % milestoneEvery == 0) {
            com.oreforge.boxtycoon.util.Msg.send(player, "&6&lCOMBO x" + combo + "! &e+" + Math.round(effective * perStack * 100) + "% sell bonus");
            player.playSound(player.getLocation(), org.bukkit.Sound.UI_BUTTON_CLICK, 0.6f, 1f + (combo * 0.02f));
        }

        return effective * perStack;
    }

    public int getCombo(Player player) {
        return comboCount.getOrDefault(player.getUniqueId(), 0);
    }

    /** Same leak-prevention reasoning as TutorialManager.handleQuit(). */
    public void handleQuit(Player player) {
        comboCount.remove(player.getUniqueId());
        lastMineAt.remove(player.getUniqueId());
    }
}
