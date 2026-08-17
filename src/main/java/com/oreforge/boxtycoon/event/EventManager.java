package com.oreforge.boxtycoon.event;

import com.oreforge.boxtycoon.OreForgePlugin;

/**
 * Holds in-memory server-wide event state. Deliberately NOT persisted to
 * disk - these are meant to be short admin-triggered windows (a weekend, a
 * few hours), and a restart naturally clearing them is the safer default
 * (no risk of a "Double Sell Weekend" silently running for a month because
 * the server rebooted mid-event and forgot to expire it).
 */
public class EventManager {

    private final OreForgePlugin plugin;

    private String activeEventName = null;
    private long expiresAt = 0;
    private double bonusMultiplier = 0;

    public EventManager(OreForgePlugin plugin) {
        this.plugin = plugin;
    }

    public void startDoubleSell(long durationMillis, double bonus) {
        this.activeEventName = "Double Sell";
        this.expiresAt = System.currentTimeMillis() + durationMillis;
        this.bonusMultiplier = bonus;
    }

    public void stop() {
        this.activeEventName = null;
        this.expiresAt = 0;
        this.bonusMultiplier = 0;
    }

    public boolean isActive() {
        return activeEventName != null && System.currentTimeMillis() < expiresAt;
    }

    /** Additive sell-bonus contributed by the active event, 0 if none. */
    public double getSellBonus() {
        return isActive() ? bonusMultiplier : 0;
    }

    public String getActiveEventName() {
        return isActive() ? activeEventName : null;
    }

    public long getRemainingMillis() {
        return isActive() ? (expiresAt - System.currentTimeMillis()) : 0;
    }

    public String getStatusMessage() {
        if (!isActive()) return "No event currently active.";
        long minutesLeft = getRemainingMillis() / 60000;
        long hours = minutesLeft / 60;
        long minutes = minutesLeft % 60;
        return activeEventName + " active - " + hours + "h " + minutes + "m remaining (+"
                + (int) Math.round(bonusMultiplier * 100) + "% sell bonus).";
    }
}
