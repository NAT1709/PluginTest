package com.example.cs2crate.manager;

import com.example.cs2crate.CS2CratePlugin;
import com.example.cs2crate.model.CrateDefinition;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.*;

public class HologramManager {
    private final CS2CratePlugin plugin;
    private final NamespacedKey hologramTag;
    private final Map<String, List<Entity>> activeDisplays = new HashMap<>();
    private final List<ItemDisplay> spinningItems = new ArrayList<>();
    private BukkitTask spinTask;
    private float currentAngle = 0f;

    public HologramManager(CS2CratePlugin plugin) {
        this.plugin = plugin;
        this.hologramTag = new NamespacedKey(plugin, "crate_hologram");
    }

    public void reloadAllHolograms() {
        removeAllHolograms();
        cleanupOrphanedDisplays();

        for (CrateDefinition crate : plugin.getCrateManager().getAllCrates()) {
            if (!crate.isHologramEnabled()) continue;
            for (String locStr : crate.getBoundLocations()) {
                Location loc = CrateManager.deserializeLocation(locStr);
                if (loc != null && loc.getWorld() != null) {
                    spawnHologram(crate, loc, locStr);
                }
            }
        }
        startSpinTask();
    }

    public void spawnHologram(CrateDefinition crate, Location blockLoc, String locKey) {
        removeHologramAt(locKey);
        if (!crate.isHologramEnabled() || blockLoc.getWorld() == null) return;

        World world = blockLoc.getWorld();
        List<Entity> spawned = new ArrayList<>();

        // 1. ข้อความ Hologram 3D (TextDisplay) ลอยอยู่ด้านบนสุด
        Location textLoc = blockLoc.clone().add(0.5, 2.05, 0.5);
        TextDisplay textDisplay = world.spawn(textLoc, TextDisplay.class, entity -> {
            Component text = Component.text("✦ " + crate.getDisplayName() + " ✦", crate.getThemeColor(), TextDecoration.BOLD)
                    .append(Component.newline())
                    .append(Component.text("ใช้กุญแจ: ", NamedTextColor.GRAY).decoration(TextDecoration.BOLD, false))
                    .append(Component.text(crate.getKeyName(), crate.getKeyColor(), TextDecoration.BOLD))
                    .append(Component.newline())
                    .append(Component.text("คลิกขวาเพื่อสุ่ม | คลิกซ้ายดูรางวัล", NamedTextColor.YELLOW).decoration(TextDecoration.BOLD, false));

            entity.text(text);
            entity.setBillboard(Display.Billboard.CENTER);
            entity.setAlignment(TextDisplay.TextAlignment.CENTER);
            entity.setShadowed(true);
            entity.setBackgroundColor(Color.fromARGB(130, 15, 15, 20));
            entity.setViewRange(0.6f);
            entity.setPersistent(false);
            entity.getPersistentDataContainer().set(hologramTag, PersistentDataType.STRING, locKey);
        });
        spawned.add(textDisplay);

        // 2. ไอเทม/บล็อก 3D ลอยหมุนอยู่เหนือกล่อง (ItemDisplay)
        Location itemLoc = blockLoc.clone().add(0.5, 1.38, 0.5);
        ItemStack icon = new ItemStack(crate.getHologramItem());
        if (crate.getHologramCustomModelData() > 0) {
            ItemMeta meta = icon.getItemMeta();
            if (meta != null) {
                meta.setCustomModelData(crate.getHologramCustomModelData());
                icon.setItemMeta(meta);
            }
        }

        ItemDisplay itemDisplay = world.spawn(itemLoc, ItemDisplay.class, entity -> {
            entity.setItemStack(icon);
            entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GROUND);
            entity.setBillboard(Display.Billboard.FIXED);
            entity.setGlowing(true);
            entity.setViewRange(0.6f);
            entity.setInterpolationDuration(3);
            entity.setPersistent(false);
            entity.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0f),
                    new AxisAngle4f(0f, 0f, 1f, 0f),
                    new Vector3f(0.85f, 0.85f, 0.85f),
                    new AxisAngle4f(0f, 0f, 1f, 0f)
            ));
            entity.getPersistentDataContainer().set(hologramTag, PersistentDataType.STRING, locKey);
        });
        spawned.add(itemDisplay);
        spinningItems.add(itemDisplay);

        activeDisplays.put(locKey, spawned);
    }

    public void removeHologramAt(String locKey) {
        List<Entity> list = activeDisplays.remove(locKey);
        if (list != null) {
            for (Entity entity : list) {
                if (entity instanceof ItemDisplay id) {
                    spinningItems.remove(id);
                }
                if (entity != null && !entity.isDead()) {
                    entity.remove();
                }
            }
        }
    }

    public void removeAllHolograms() {
        if (spinTask != null) {
            spinTask.cancel();
            spinTask = null;
        }
        for (List<Entity> list : activeDisplays.values()) {
            for (Entity entity : list) {
                if (entity != null && !entity.isDead()) {
                    entity.remove();
                }
            }
        }
        activeDisplays.clear();
        spinningItems.clear();
    }

    private void cleanupOrphanedDisplays() {
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntitiesByClasses(TextDisplay.class, ItemDisplay.class)) {
                if (entity.getPersistentDataContainer().has(hologramTag, PersistentDataType.STRING)) {
                    entity.remove();
                }
            }
        }
    }

    private void startSpinTask() {
        if (spinTask != null) spinTask.cancel();
        if (spinningItems.isEmpty()) return;

        spinTask = new BukkitRunnable() {
            @Override
            public void run() {
                currentAngle = (currentAngle + 0.14f) % ((float) (Math.PI * 2));
                float bobY = (float) Math.sin(currentAngle * 2.0f) * 0.08f;

                Iterator<ItemDisplay> it = spinningItems.iterator();
                while (it.hasNext()) {
                    ItemDisplay display = it.next();
                    if (display == null || display.isDead() || !display.isValid()) {
                        it.remove();
                        continue;
                    }
                    display.setInterpolationDelay(0);
                    display.setInterpolationDuration(3);
                    display.setTransformation(new Transformation(
                            new Vector3f(0f, bobY, 0f),
                            new AxisAngle4f(currentAngle, 0f, 1f, 0f),
                            new Vector3f(0.85f, 0.85f, 0.85f),
                            new AxisAngle4f(0f, 0f, 1f, 0f)
                    ));
                }
            }
        }.runTaskTimer(plugin, 0L, 3L);
    }
}
