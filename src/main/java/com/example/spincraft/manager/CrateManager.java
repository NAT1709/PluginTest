package com.example.spincraft.manager;

import com.example.spincraft.SpinCraftPlugin;
import com.example.spincraft.model.CrateDefinition;
import com.example.spincraft.model.CrateItem;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class CrateManager {
    private final SpinCraftPlugin plugin;
    private final File cratesFolder;
    private final NamespacedKey keyCrateIdTag;
    private final Map<String, CrateDefinition> crates = new LinkedHashMap<>();
    private final Map<String, String> locationToCrateId = new HashMap<>();
    private final Random random = new Random();

    public CrateManager(SpinCraftPlugin plugin) {
        this.plugin = plugin;
        this.cratesFolder = new File(plugin.getDataFolder(), "crates");
        this.keyCrateIdTag = new NamespacedKey(plugin, "crate_key_id");
        loadAllCrates();
    }

    public Collection<CrateDefinition> getAllCrates() { return crates.values(); }
    public Set<String> getCrateIds() { return crates.keySet(); }

    public CrateDefinition getCrate(String id) {
        if (id == null) return null;
        return crates.get(id.toLowerCase(Locale.ROOT));
    }

    public CrateDefinition getCrateAtLocation(Location loc) {
        String key = serializeLocation(loc);
        String crateId = locationToCrateId.get(key);
        return crateId != null ? crates.get(crateId) : null;
    }

    public void loadAllCrates() {
        crates.clear();
        locationToCrateId.clear();

        if (!cratesFolder.exists()) {
            cratesFolder.mkdirs();
        }

        File[] existing = cratesFolder.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".yml"));
        if (existing == null || existing.length == 0) {
            plugin.saveResource("crates/gold.yml", false);
            plugin.saveResource("crates/diamond.yml", false);
        }

        File[] files = cratesFolder.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".yml"));
        if (files == null) return;

        Arrays.sort(files, Comparator.comparing(File::getName));
        for (File file : files) {
            loadCrateFile(file);
        }

        plugin.getLogger().info("Loaded " + crates.size() + " crate(s) from plugins/SpinCraft/crates/");
    }

    private void loadCrateFile(File file) {
        String id = file.getName().substring(0, file.getName().length() - 4).toLowerCase(Locale.ROOT);
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);

        CrateDefinition def = new CrateDefinition(id, file);
        def.setDisplayName(cfg.getString("display-name", "Chest " + id));
        def.setThemeColor(parseColor(cfg.getString("theme-color", "GOLD"), NamedTextColor.GOLD));
        def.setIconMaterial(parseMaterial(cfg.getString("icon", "CHEST"), Material.CHEST));

        def.setHologramEnabled(cfg.getBoolean("hologram.enabled", true));
        def.setHologramItem(parseMaterial(cfg.getString("hologram.floating-item", def.getIconMaterial().name()), def.getIconMaterial()));
        def.setHologramCustomModelData(cfg.getInt("hologram.custom-model-data", 0));
        def.setNearMissChance(cfg.getDouble("near-miss-chance", 0.45));

        def.setKeyMaterial(parseMaterial(cfg.getString("key.material", "TRIPWIRE_HOOK"), Material.TRIPWIRE_HOOK));
        def.setKeyName(cfg.getString("key.name", "Key " + id));
        def.setKeyColor(parseColor(cfg.getString("key.color", "YELLOW"), NamedTextColor.YELLOW));
        def.setKeyGlow(cfg.getBoolean("key.glow", true));
        def.setKeyLore(cfg.getStringList("key.lore"));

        for (String locStr : cfg.getStringList("locations")) {
            def.getBoundLocations().add(locStr);
            locationToCrateId.put(locStr, id);
        }

        ConfigurationSection itemsSection = cfg.getConfigurationSection("items");
        if (itemsSection != null) {
            for (String itemKey : itemsSection.getKeys(false)) {
                ConfigurationSection entry = itemsSection.getConfigurationSection(itemKey);
                if (entry == null) continue;

                double rate = entry.getDouble("drop-rate", 10.0);
                ItemStack stack = entry.getItemStack("item");

                if (stack == null && entry.isConfigurationSection("preset")) {
                    stack = parsePresetItem(entry.getConfigurationSection("preset"));
                }

                if (stack != null && !stack.getType().isAir()) {
                    def.getItems().add(new CrateItem(itemKey, stack, rate));
                }
            }
        }

        crates.put(id, def);
    }

    private ItemStack parsePresetItem(ConfigurationSection preset) {
        Material mat = parseMaterial(preset.getString("material", "STONE"), Material.STONE);
        int amount = Math.max(1, preset.getInt("amount", 1));
        ItemStack stack = new ItemStack(mat, amount);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            String name = preset.getString("name");
            NamedTextColor color = parseColor(preset.getString("color", "WHITE"), NamedTextColor.WHITE);
            if (name != null && !name.isEmpty()) {
                meta.displayName(Component.text(name, color, TextDecoration.BOLD)
                        .decoration(TextDecoration.ITALIC, false));
            }
            if (preset.getBoolean("unbreakable", false)) {
                meta.setUnbreakable(true);
            }
            ConfigurationSection enchSection = preset.getConfigurationSection("enchants");
            if (enchSection != null) {
                for (String enchKey : enchSection.getKeys(false)) {
                    Enchantment ench = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(enchKey.toLowerCase(Locale.ROOT)));
                    if (ench != null) {
                        meta.addEnchant(ench, enchSection.getInt(enchKey, 1), true);
                    }
                }
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public void saveCrate(CrateDefinition def) {
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("display-name", def.getDisplayName());
        cfg.set("theme-color", def.getThemeColor().toString().toUpperCase(Locale.ROOT));
        cfg.set("icon", def.getIconMaterial().name());

        cfg.set("hologram.enabled", def.isHologramEnabled());
        cfg.set("hologram.floating-item", def.getHologramItem().name());
        cfg.set("hologram.custom-model-data", def.getHologramCustomModelData());
        cfg.set("near-miss-chance", def.getNearMissChance());

        cfg.set("key.material", def.getKeyMaterial().name());
        cfg.set("key.name", def.getKeyName());
        cfg.set("key.color", def.getKeyColor().toString().toUpperCase(Locale.ROOT));
        cfg.set("key.glow", def.isKeyGlow());
        cfg.set("key.lore", def.getKeyLore());

        cfg.set("locations", new ArrayList<>(def.getBoundLocations()));

        for (CrateItem crateItem : def.getItems()) {
            String path = "items." + crateItem.getId();
            cfg.set(path + ".drop-rate", crateItem.getDropRate());
            cfg.set(path + ".item", crateItem.getItem());
        }

        try {
            cfg.save(def.getFile());
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save crate file " + def.getFile().getName() + ": " + e.getMessage());
        }
    }

    public CrateDefinition createNewCrate(String rawId) {
        String id = rawId.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "");
        if (id.isEmpty() || crates.containsKey(id)) return null;

        File file = new File(cratesFolder, id + ".yml");
        String cap = id.substring(0, 1).toUpperCase(Locale.ROOT) + id.substring(1);

        CrateDefinition def = new CrateDefinition(id, file);
        def.setDisplayName("Chest " + cap);
        def.setThemeColor(NamedTextColor.LIGHT_PURPLE);
        def.setIconMaterial(Material.CHEST);
        def.setHologramEnabled(true);
        def.setHologramItem(Material.EMERALD_BLOCK);
        def.setNearMissChance(0.45);
        def.setKeyMaterial(Material.TRIPWIRE_HOOK);
        def.setKeyName("Key " + cap);
        def.setKeyColor(NamedTextColor.LIGHT_PURPLE);
        def.setKeyGlow(true);
        def.setKeyLore(List.of(
                "กุญแจสำหรับเปิด Chest " + cap + " เท่านั้น",
                "คลิกขวาที่กล่องเพื่อสุ่มของรางวัล"
        ));

        def.getItems().add(new CrateItem("starter_item", new ItemStack(Material.EMERALD, 4), 50.0));

        crates.put(id, def);
        saveCrate(def);
        return def;
    }

    public ItemStack createKeyItem(CrateDefinition def, int amount) {
        ItemStack key = new ItemStack(def.getKeyMaterial(), Math.max(1, amount));
        ItemMeta meta = key.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(def.getKeyName(), def.getKeyColor(), TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false));

            List<Component> lore = new ArrayList<>();
            for (String line : def.getKeyLore()) {
                lore.add(Component.text(line, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
            }
            lore.add(Component.empty());
            lore.add(Component.text("ผูกเฉพาะกล่อง: ", NamedTextColor.DARK_GRAY)
                    .append(Component.text(def.getDisplayName(), def.getThemeColor()))
                    .decoration(TextDecoration.ITALIC, false));
            meta.lore(lore);

            if (def.isKeyGlow()) {
                meta.setEnchantmentGlintOverride(true);
            }

            meta.getPersistentDataContainer().set(keyCrateIdTag, PersistentDataType.STRING, def.getId());
            key.setItemMeta(meta);
        }
        return key;
    }

    public String getKeyCrateId(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(keyCrateIdTag, PersistentDataType.STRING);
    }

    public void bindLocation(CrateDefinition def, Location loc) {
        String locStr = serializeLocation(loc);
        String oldCrateId = locationToCrateId.remove(locStr);
        if (oldCrateId != null && crates.containsKey(oldCrateId)) {
            CrateDefinition oldDef = crates.get(oldCrateId);
            oldDef.getBoundLocations().remove(locStr);
            saveCrate(oldDef);
        }

        def.getBoundLocations().add(locStr);
        locationToCrateId.put(locStr, def.getId());
        saveCrate(def);

        if (plugin.getHologramManager() != null) {
            plugin.getHologramManager().spawnHologram(def, loc, locStr);
        }
    }

    public boolean unbindLocation(Location loc) {
        String locStr = serializeLocation(loc);
        String oldCrateId = locationToCrateId.remove(locStr);
        if (oldCrateId == null) return false;

        CrateDefinition oldDef = crates.get(oldCrateId);
        if (oldDef != null) {
            oldDef.getBoundLocations().remove(locStr);
            saveCrate(oldDef);
        }

        if (plugin.getHologramManager() != null) {
            plugin.getHologramManager().removeHologramAt(locStr);
        }
        return true;
    }

    public void addItem(CrateDefinition def, ItemStack itemStack, double dropRate) {
        String id = "item_" + UUID.randomUUID().toString().substring(0, 8);
        def.getItems().add(new CrateItem(id, itemStack, dropRate));
        saveCrate(def);
    }

    public void removeItem(CrateDefinition def, int index) {
        if (index >= 0 && index < def.getItems().size()) {
            def.getItems().remove(index);
            saveCrate(def);
        }
    }

    public CrateItem pickRandomItem(CrateDefinition def) {
        List<CrateItem> items = def.getItems();
        if (items.isEmpty()) return null;

        double totalWeight = items.stream().mapToDouble(CrateItem::getDropRate).sum();
        double roll = random.nextDouble() * totalWeight;
        double current = 0.0;

        for (CrateItem item : items) {
            current += item.getDropRate();
            if (roll <= current) {
                return item;
            }
        }
        return items.getLast();
    }

    public static String serializeLocation(Location loc) {
        return loc.getWorld().getName() + "," + loc.getBlockX() + "," + loc.getBlockY() + "," + loc.getBlockZ();
    }

    public static Location deserializeLocation(String str) {
        if (str == null) return null;
        String[] parts = str.split(",");
        if (parts.length != 4) return null;
        World world = Bukkit.getWorld(parts[0]);
        if (world == null) return null;
        try {
            return new Location(world, Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private NamedTextColor parseColor(String name, NamedTextColor fallback) {
        if (name == null) return fallback;
        NamedTextColor parsed = NamedTextColor.NAMES.value(name.toLowerCase(Locale.ROOT));
        return parsed != null ? parsed : fallback;
    }

    private Material parseMaterial(String name, Material fallback) {
        if (name == null) return fallback;
        Material mat = Material.matchMaterial(name.toUpperCase(Locale.ROOT));
        return mat != null ? mat : fallback;
    }
}
