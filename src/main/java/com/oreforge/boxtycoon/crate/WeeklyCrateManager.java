package com.oreforge.boxtycoon.crate;

import com.oreforge.boxtycoon.OreForgePlugin;
import com.oreforge.boxtycoon.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.Material;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.WeekFields;
import java.util.List;

/**
 * FOMO mechanic: the "weekly" crate id always exists in CrateManager, but
 * WHICH variant it currently points to (name, key material, rewards) rotates
 * automatically based on the ISO week number - no admin action needed to keep
 * it fresh. Checked hourly (cheap) so a long-running server without restarts
 * still catches the rollover promptly, and announces the change server-wide
 * so it actually functions as urgency/FOMO rather than a silent config swap.
 */
public class WeeklyCrateManager {

    private static final String CRATE_ID = "weekly";

    private final OreForgePlugin plugin;
    private int lastAppliedVariantIndex = -1;

    public WeeklyCrateManager(OreForgePlugin plugin) {
        this.plugin = plugin;
        applyCurrentWeekVariant(false); // silent on startup - don't broadcast just because the server restarted
        plugin.getServer().getScheduler().runTaskTimer(plugin, () -> applyCurrentWeekVariant(true), 20L * 60 * 60, 20L * 60 * 60);
    }

    private void applyCurrentWeekVariant(boolean announceIfChanged) {
        if (!plugin.getConfig().getBoolean("weekly-crate.enabled", true)) return;

        List<?> variants = plugin.getConfig().getList("weekly-crate.variants");
        if (variants == null || variants.isEmpty()) return;

        int weekNumber = LocalDate.now(ZoneId.systemDefault()).get(WeekFields.ISO.weekOfWeekBasedYear());
        int index = weekNumber % variants.size();

        if (!(variants.get(index) instanceof java.util.Map<?, ?> variant)) return;

        String displayName = String.valueOf(variant.get("name"));
        Object rewardsObj = variant.get("rewards");
        List<?> rewardsList = rewardsObj instanceof List<?> list ? list : List.of();

        double gemCost = plugin.getConfig().getDouble("weekly-crate.gem-cost", 200);
        Material keyMaterial = plugin.getCrateManager().matchMaterialOrDefault(
                plugin.getConfig().getString("weekly-crate.key-material", "BEACON"));

        plugin.getCrateManager().registerDynamicCrateType(CRATE_ID, displayName, keyMaterial, gemCost, rewardsList);

        if (announceIfChanged && index != lastAppliedVariantIndex && lastAppliedVariantIndex != -1) {
            Bukkit.broadcastMessage(Msg.color("&b&l* NEW WEEKLY CRATE! &f" + displayName
                    + " &bis now available in the Gem Shop - limited time only! &b&l*"));
        }
        lastAppliedVariantIndex = index;
    }

    /** Rough time remaining until the next rotation (next Monday), for the Gem Shop countdown lore. */
    public String getTimeRemainingText() {
        LocalDate now = LocalDate.now(ZoneId.systemDefault());
        LocalDate nextMonday = now.plusDays((8 - now.getDayOfWeek().getValue()) % 7);
        if (nextMonday.equals(now)) nextMonday = now.plusDays(7);
        long daysLeft = java.time.temporal.ChronoUnit.DAYS.between(now, nextMonday);
        return daysLeft <= 0 ? "less than a day" : daysLeft + "d";
    }

    /**
     * Public, silent re-apply - must be called immediately after
     * CrateManager.reload(), since that clears the "weekly" entry along with
     * everything else (they share one map). Without this, the weekly crate
     * would vanish from the Gem Shop after every /oreforge reload until the
     * next hourly rotation check happened to run.
     */
    public void reapplyAfterCrateManagerReload() {
        applyCurrentWeekVariant(false);
    }
}
