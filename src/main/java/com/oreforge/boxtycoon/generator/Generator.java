package com.oreforge.boxtycoon.generator;

import org.bukkit.Location;

import java.util.UUID;

public class Generator {

    private final Location location;
    private final UUID owner;
    private int tier;
    private double storedBalance;

    public Generator(Location location, UUID owner, int tier) {
        this.location = location;
        this.owner = owner;
        this.tier = tier;
        this.storedBalance = 0;
    }

    public Location getLocation() { return location; }
    public UUID getOwner() { return owner; }

    public int getTier() { return tier; }
    public void setTier(int tier) { this.tier = tier; }

    public double getStoredBalance() { return storedBalance; }
    public void addStored(double amount) { this.storedBalance += amount; }
    public void collect() { this.storedBalance = 0; }

    public static String key(Location loc) {
        return loc.getWorld().getName() + ":" + loc.getBlockX() + ":" + loc.getBlockY() + ":" + loc.getBlockZ();
    }
}
