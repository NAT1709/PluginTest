package com.example.spincraft.manager;

import com.example.spincraft.SpinCraftPlugin;
import com.example.spincraft.model.CrateDefinition;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.*;

public class HologramManager implements Listener {
    private final SpinCraftPlugin plugin;
    private final NamespacedKey hologramTag;
    private final Map<String, List<Entity>> activeDisplays = new HashMap<>();
    private final List<ItemDisplay> spinningItems = new ArrayList<>();
    private BukkitTask spinTask;
    private BukkitTask healTask;
    private float currentAngle = 0f;

    public HologramManager(SpinCraftPlugin plugin) {
        this.plugin = plugin;
        this.hologramTag = new NamespacedKey(plugin, "crate_hologram");
    }

    public void startSelfHealTask() {
        if (healTask != null) healTask.cancel();
        // ตรวจสอบทุก 5 วินาทีว่ากล่องใน Chunk ที่โหลดอยู่มี Hologram + 3D Model ครบหรือไม่
        healTask = new BukkitRunnable() {
            @Override
            public void run() {
                ensureAllLoadedHolograms();
            }
        }.runTaskTimer(plugin, 40L, 100L);
    }

    public void reloadAllHolograms() {
        removeAllHolograms();
        cleanupOrphanedDisplays();
        ensureAllLoadedHolograms();
        startSpinTask();
        startSelfHealTask();
    }

    public void ensureAllLoadedHolograms() {
        for (CrateDefinition crate : plugin.getCrateManager().getAllCrates()) {
            if (!crate.isHologramEnabled()) continue;
            for (String locStr : crate.getBoundLocations()) {
                Location loc = CrateManager.deserializeLocation(locStr);
                if (loc != null && loc.getWorld() != null && loc.getWorld().isChunkLoaded(loc.getBlockX() >> 4, loc.getBlockZ() >> 4)) {
                    ensureHologramForLocation(loc);
                }
            }
        }
    }

    public void ensureHologramForLocation(Location blockLoc) {
        if (blockLoc == null || blockLoc.getWorld() == null) return;
        if (!blockLoc.getWorld().isChunkLoaded(blockLoc.getBlockX() >> 4, blockLoc.getBlockZ() >> 4)) return;

        CrateDefinition crate = plugin.getCrateManager().getCrateAtLocation(blockLoc);
        if (crate == null || !crate.isHologramEnabled()) return;

        String locKey = CrateManager.serializeLocation(blockLoc);
        List<Entity> existing = activeDisplays.get(locKey);
        boolean allValid = existing != null && existing.size() == 2
                && existing.stream().allMatch(e -> e != null && e.isValid() && !e.isDead());

        if (!allValid) {
            cleanupDisplaysInChunk(blockLoc.getChunk(), locKey);
            spawnHologram(crate, blockLoc, locKey);
            startSpinTask();
        }
    }

    public void spawnHologram(CrateDefinition crate, Location blockLoc, String locKey) {
        removeHologramAt(locKey);
        if (!crate.isHologramEnabled() || blockLoc.getWorld() == null) return;

        World world = blockLoc.getWorld();
        List<Entity> spawned = new ArrayList<>();

        // 1. ข้อความ Hologram 3D (TextDisplay)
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

        // 2. Model / ไอเทม 3D ลอยหมุนเหนือกล่อง (ItemDisplay)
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
        startSpinTask();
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
        if (healTask != null) {
            healTask.cancel();
            healTask = null;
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

    private void cleanupDisplaysInChunk(Chunk chunk, String locKey) {
        for (Entity entity : chunk.getEntities()) {
            if ((entity instanceof TextDisplay || entity instanceof ItemDisplay)
                    && locKey.equals(entity.getPersistentDataContainer().get(hologramTag, PersistentDataType.STRING))) {
                entity.remove();
            }
        }
    }

    private void startSpinTask() {
        if (spinTask != null) return;
        if (spinningItems.isEmpty()) return;

        spinTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (spinningItems.isEmpty()) {
                    cancel();
                    spinTask = null;
                    return;
                }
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

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        Bukkit.getScheduler().runTaskLater(plugin, this::ensureAllLoadedHolograms, 5L);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTaskLater(plugin, this::ensureAllLoadedHolograms, 10L);
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        Chunk chunk = event.getChunk();
        String worldName = event.getWorld().getName();

        for (CrateDefinition crate : plugin.getCrateManager().getAllCrates()) {
            if (!crate.isHologramEnabled()) continue;
            for (String locStr : crate.getBoundLocations()) {
                String[] parts = locStr.split(",");
                if (parts.length != 4 || !parts[0].equals(worldName)) continue;
                try {
                    int x = Integer.parseInt(parts[1]);
                    int y = Integer.parseInt(parts[2]);
                    int z = Integer.parseInt(parts[3]);
                    if ((x >> 4) == chunk.getX() && (z >> 4) == chunk.getZ()) {
                        Location loc = new Location(event.getWorld(), x, y, z);
                        Bukkit.getScheduler().runTaskLater(plugin, () -> ensureHologramForLocation(loc), 2L);
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
    }
}
