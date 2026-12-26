package com.example.spincraft.model;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;

public enum Rarity {
    COMMON("ธรรมดา", NamedTextColor.GRAY, Material.LIGHT_GRAY_STAINED_GLASS_PANE),
    RARE("หายาก", NamedTextColor.AQUA, Material.LIGHT_BLUE_STAINED_GLASS_PANE),
    LEGENDARY("ตำนาน", NamedTextColor.GOLD, Material.YELLOW_STAINED_GLASS_PANE);

    private final String displayName;
    private final NamedTextColor color;
    private final Material glassPane;

    Rarity(String displayName, NamedTextColor color, Material glassPane) {
        this.displayName = displayName;
        this.color = color;
        this.glassPane = glassPane;
    }

    public String getDisplayName() { return displayName; }
    public NamedTextColor getColor() { return color; }
    public Material getGlassPane() { return glassPane; }

    public static Rarity fromDropRate(double dropRate) {
        if (dropRate <= 5.0) {
            return LEGENDARY;
        } else if (dropRate <= 30.0) {
            return RARE;
        }
        return COMMON;
    }
}
