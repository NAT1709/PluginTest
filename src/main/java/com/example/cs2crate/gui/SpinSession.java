package com.example.cs2crate.gui;

import com.example.cs2crate.CS2CratePlugin;
import com.example.cs2crate.model.CrateDefinition;
import com.example.cs2crate.model.CrateItem;
import com.example.cs2crate.model.Rarity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Lidded;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class SpinSession implements Listener {
    private final CS2CratePlugin plugin;
    private final Map<UUID, ActiveSpin> activeSpins = new HashMap<>();
    private final Map<String, Integer> openChestCounters = new HashMap<>();
    private final Random random = new Random();

    // จังหวะชะลอความเร็วแบบ CS2 (หน่วยเป็น tick)
    private static final int[] SPIN_DELAYS = {
            1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 3, 3, 3, 4, 4, 5, 6, 8, 11, 15
    };

    private static class ActiveSpin {
        final CrateDefinition crate;
        final CrateItem winner;
        final Location chestBlockLoc;
        final Location effectCenter;
        BukkitTask particleTask;

        ActiveSpin(CrateDefinition crate, CrateItem winner, Location chestBlockLoc, Location effectCenter) {
            this.crate = crate;
            this.winner = winner;
            this.chestBlockLoc = chestBlockLoc;
            this.effectCenter = effectCenter;
        }
    }

    public SpinSession(CS2CratePlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isSpinning(Player player) {
        return activeSpins.containsKey(player.getUniqueId());
    }

    public void startSpin(Player player, CrateDefinition crate, Location chestBlockLoc) {
        if (activeSpins.containsKey(player.getUniqueId())) {
            player.sendMessage(Component.text("คุณกำลังสุ่มกล่องอยู่แล้ว!", NamedTextColor.RED));
            return;
        }
        if (crate.getItems().isEmpty()) {
            player.sendMessage(Component.text("ยังไม่มีไอเทมในกล่อง " + crate.getDisplayName() + "!", NamedTextColor.RED));
            return;
        }

        // 1. สุ่มผู้ชนะจริงตาม Drop Rate 100% (ไม่มีการโกงเรท)
        int totalSteps = SPIN_DELAYS.length;
        int winningReelIndex = totalSteps + 4; // ช่องกลาง (slot 13) คือ offset + 4
        List<CrateItem> reel = new ArrayList<>();
        for (int i = 0; i < winningReelIndex + 10; i++) {
            reel.add(plugin.getCrateManager().pickRandomItem(crate));
        }
        CrateItem winner = reel.get(winningReelIndex);

        // 2. ระบบลุ้นเฉียด (Near-Miss Suspense):
        //    หากผู้ชนะไม่ใช่ระดับตำนาน มีโอกาสวางของระดับตำนานไว้ติดช่องหยุด (ซ้ายหรือขวา 1 ช่อง) เพื่อเพิ่มความลุ้นแบบ CS2
        if (winner.getRarity() != Rarity.LEGENDARY && random.nextDouble() < crate.getNearMissChance()) {
            List<CrateItem> legendaries = crate.getItems().stream()
                    .filter(item -> item.getRarity() == Rarity.LEGENDARY)
                    .toList();
            if (!legendaries.isEmpty()) {
                CrateItem decoy = legendaries.get(random.nextInt(legendaries.size()));
                int nearSlot = random.nextBoolean() ? winningReelIndex - 1 : winningReelIndex + 1;
                reel.set(nearSlot, decoy);
            }
        }

        Location effectCenter = chestBlockLoc != null
                ? chestBlockLoc.clone().add(0.5, 0.6, 0.5)
                : player.getLocation();

        ActiveSpin spin = new ActiveSpin(crate, winner, chestBlockLoc, effectCenter);
        activeSpins.put(player.getUniqueId(), spin);

        // 3. อนิเมชันฝากล่องเปิดจริง + พาร์ติเคิลพุ่งขึ้นรอบกล่องระหว่างหมุน
        if (chestBlockLoc != null) {
            openPhysicalChest(chestBlockLoc);
            spin.particleTask = startChestSpinParticles(chestBlockLoc, crate);
        }

        SpinHolder holder = new SpinHolder();
        Inventory inv = Bukkit.createInventory(holder, 27,
                Component.text(crate.getDisplayName() + " - Roulette", crate.getThemeColor(), TextDecoration.BOLD));
        holder.setInventory(inv);

        inv.setItem(4, createPane(Material.HOPPER, "▼ ช่องรับรางวัล ▼", NamedTextColor.YELLOW));
        inv.setItem(22, createPane(Material.GOLDEN_CARROT, "▲ ช่องรับรางวัล ▲", NamedTextColor.YELLOW));

        player.openInventory(inv);
        scheduleNextStep(player, inv, reel, 0);
    }

    private void openPhysicalChest(Location blockLoc) {
        String key = blockLoc.getWorld().getName() + "," + blockLoc.getBlockX() + "," + blockLoc.getBlockY() + "," + blockLoc.getBlockZ();
        int count = openChestCounters.getOrDefault(key, 0) + 1;
        openChestCounters.put(key, count);

        if (count == 1) {
            Block block = blockLoc.getBlock();
            if (block.getState() instanceof Lidded lidded) {
                lidded.open();
            }
            blockLoc.getWorld().playSound(blockLoc, Sound.BLOCK_CHEST_OPEN, 0.9f, 1.1f);
        }
    }

    private void closePhysicalChest(Location blockLoc) {
        if (blockLoc == null || blockLoc.getWorld() == null) return;
        String key = blockLoc.getWorld().getName() + "," + blockLoc.getBlockX() + "," + blockLoc.getBlockY() + "," + blockLoc.getBlockZ();
        int count = openChestCounters.getOrDefault(key, 1) - 1;
        if (count <= 0) {
            openChestCounters.remove(key);
            Block block = blockLoc.getBlock();
            if (block.getState() instanceof Lidded lidded) {
                lidded.close();
            }
            blockLoc.getWorld().playSound(blockLoc, Sound.BLOCK_CHEST_CLOSE, 0.8f, 1.0f);
        } else {
            openChestCounters.put(key, count);
        }
    }

    private BukkitTask startChestSpinParticles(Location blockLoc, CrateDefinition crate) {
        Color dustColor = mapThemeColor(crate.getThemeColor());
        Particle.DustOptions dust = new Particle.DustOptions(dustColor, 1.2f);
        Location center = blockLoc.clone().add(0.5, 0.7, 0.5);

        return new BukkitRunnable() {
            double angle = 0;

            @Override
            public void run() {
                World world = center.getWorld();
                if (world == null) {
                    cancel();
                    return;
                }
                for (int i = 0; i < 2; i++) {
                    double a = angle + (i * Math.PI);
                    double x = Math.cos(a) * 0.75;
                    double z = Math.sin(a) * 0.75;
                    double y = (angle % 1.2) * 0.7;
                    world.spawnParticle(Particle.DUST, center.clone().add(x, y, z), 1, 0.02, 0.02, 0.02, dust);
                }
                world.spawnParticle(Particle.END_ROD, center.clone().add(0, 0.3, 0), 1, 0.25, 0.25, 0.25, 0.03);
                angle += 0.35;
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    private Color mapThemeColor(NamedTextColor color) {
        if (color == NamedTextColor.AQUA || color == NamedTextColor.BLUE) return Color.fromRGB(0, 220, 255);
        if (color == NamedTextColor.GREEN) return Color.fromRGB(85, 255, 85);
        if (color == NamedTextColor.LIGHT_PURPLE || color == NamedTextColor.DARK_PURPLE) return Color.fromRGB(220, 85, 255);
        if (color == NamedTextColor.RED) return Color.fromRGB(255, 70, 70);
        return Color.fromRGB(255, 215, 0);
    }

    private void scheduleNextStep(Player player, Inventory inv, List<CrateItem> reel, int step) {
        renderFrame(inv, reel, step);

        float pitch = Math.max(0.7f, 1.6f - (step * 0.04f));
        if (player.isOnline()) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.8f, pitch);
        }

        if (step >= SPIN_DELAYS.length) {
            new BukkitRunnable() {
                @Override
                public void run() {
                    finishSpin(player);
                }
            }.runTaskLater(plugin, 22L);
            return;
        }

        new BukkitRunnable() {
            @Override
            public void run() {
                if (!activeSpins.containsKey(player.getUniqueId())) return;
                scheduleNextStep(player, inv, reel, step + 1);
            }
        }.runTaskLater(plugin, SPIN_DELAYS[step]);
    }

    private void renderFrame(Inventory inv, List<CrateItem> reel, int offset) {
        for (int col = 0; col < 9; col++) {
            CrateItem entry = reel.get(offset + col);
            Rarity rarity = entry.getRarity();

            ItemStack display = entry.getItem();
            ItemMeta meta = display.getItemMeta();
            List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
            lore.add(Component.empty());
            lore.add(Component.text("ระดับ: ", NamedTextColor.GRAY)
                    .append(Component.text(rarity.getDisplayName(), rarity.getColor(), TextDecoration.BOLD))
                    .decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("โอกาสตก: " + entry.getDropRate() + "%", NamedTextColor.YELLOW)
                    .decoration(TextDecoration.ITALIC, false));
            meta.lore(lore);
            display.setItemMeta(meta);
            inv.setItem(9 + col, display);

            if (col != 4) {
                ItemStack colorPane = createPane(rarity.getGlassPane(), rarity.getDisplayName(), rarity.getColor());
                inv.setItem(col, colorPane);
                inv.setItem(18 + col, colorPane);
            }
        }
    }

    private void finishSpin(Player player) {
        ActiveSpin spin = activeSpins.remove(player.getUniqueId());
        if (spin == null) return;

        if (spin.particleTask != null) {
            spin.particleTask.cancel();
        }
        if (spin.chestBlockLoc != null) {
            closePhysicalChest(spin.chestBlockLoc);
        }

        if (!player.isOnline()) return;

        if (player.getOpenInventory().getTopInventory().getHolder() instanceof SpinHolder) {
            player.closeInventory();
        }

        HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(spin.winner.getItem());
        leftover.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
        plugin.getEffectManager().playRewardEffect(player, spin.crate, spin.winner, spin.effectCenter);
    }

    private ItemStack createPane(Material mat, String name, NamedTextColor color) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name, color, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (event.getInventory().getHolder() instanceof SpinHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof SpinHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof SpinHolder && event.getPlayer() instanceof Player player) {
            if (activeSpins.containsKey(player.getUniqueId())) {
                finishSpin(player);
            }
        }
    }

    public static class SpinHolder implements InventoryHolder {
        private Inventory inventory;
        public void setInventory(Inventory inventory) { this.inventory = inventory; }
        @Override public Inventory getInventory() { return inventory; }
    }
}
