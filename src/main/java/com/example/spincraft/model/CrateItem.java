package com.example.spincraft.model;

import org.bukkit.inventory.ItemStack;

public class CrateItem {
    private final String id;
    private ItemStack item;
    private double dropRate;

    public CrateItem(String id, ItemStack item, double dropRate) {
        this.id = id;
        this.item = item.clone();
        this.dropRate = clampRate(dropRate);
    }

    private double clampRate(double rate) {
        return Math.round(Math.max(0.1, Math.min(100.0, rate)) * 10.0) / 10.0;
    }

    public String getId() { return id; }
    public ItemStack getItem() { return item.clone(); }
    public void setItem(ItemStack item) { this.item = item.clone(); }
    public double getDropRate() { return dropRate; }
    public void setDropRate(double dropRate) { this.dropRate = clampRate(dropRate); }

    public Rarity getRarity() {
        return Rarity.fromDropRate(this.dropRate);
    }
}
