package com.example.spincraft.model;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;

import java.io.File;
import java.util.*;

public class CrateDefinition {
    private final String id;
    private final File file;
    private String displayName;
    private NamedTextColor themeColor;
    private Material iconMaterial;

    private boolean hologramEnabled = true;
    private Material hologramItem = Material.CHEST;
    private int hologramCustomModelData = 0;
    private double nearMissChance = 0.45;

    private Material keyMaterial;
    private String keyName;
    private NamedTextColor keyColor;
    private boolean keyGlow;
    private List<String> keyLore;

    private final List<CrateItem> items = new ArrayList<>();
    private final Set<String> boundLocations = new LinkedHashSet<>();

    public CrateDefinition(String id, File file) {
        this.id = id.toLowerCase(Locale.ROOT);
        this.file = file;
        this.displayName = "Chest " + id;
        this.themeColor = NamedTextColor.GOLD;
        this.iconMaterial = Material.CHEST;
        this.keyMaterial = Material.TRIPWIRE_HOOK;
        this.keyName = "Key " + id;
        this.keyColor = NamedTextColor.YELLOW;
        this.keyGlow = true;
        this.keyLore = new ArrayList<>();
    }

    public String getId() { return id; }
    public File getFile() { return file; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public NamedTextColor getThemeColor() { return themeColor; }
    public void setThemeColor(NamedTextColor themeColor) { this.themeColor = themeColor; }

    public Material getIconMaterial() { return iconMaterial; }
    public void setIconMaterial(Material iconMaterial) { this.iconMaterial = iconMaterial; }

    public boolean isHologramEnabled() { return hologramEnabled; }
    public void setHologramEnabled(boolean hologramEnabled) { this.hologramEnabled = hologramEnabled; }

    public Material getHologramItem() { return hologramItem; }
    public void setHologramItem(Material hologramItem) { this.hologramItem = hologramItem; }

    public int getHologramCustomModelData() { return hologramCustomModelData; }
    public void setHologramCustomModelData(int hologramCustomModelData) { this.hologramCustomModelData = hologramCustomModelData; }

    public double getNearMissChance() { return nearMissChance; }
    public void setNearMissChance(double nearMissChance) {
        this.nearMissChance = Math.max(0.0, Math.min(1.0, nearMissChance));
    }

    public Material getKeyMaterial() { return keyMaterial; }
    public void setKeyMaterial(Material keyMaterial) { this.keyMaterial = keyMaterial; }

    public String getKeyName() { return keyName; }
    public void setKeyName(String keyName) { this.keyName = keyName; }

    public NamedTextColor getKeyColor() { return keyColor; }
    public void setKeyColor(NamedTextColor keyColor) { this.keyColor = keyColor; }

    public boolean isKeyGlow() { return keyGlow; }
    public void setKeyGlow(boolean keyGlow) { this.keyGlow = keyGlow; }

    public List<String> getKeyLore() { return keyLore; }
    public void setKeyLore(List<String> keyLore) { this.keyLore = keyLore; }

    public List<CrateItem> getItems() { return items; }
    public Set<String> getBoundLocations() { return boundLocations; }
}
