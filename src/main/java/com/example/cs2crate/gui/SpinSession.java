package com.example.cs2crate.gui;

import com.example.cs2crate.CS2CratePlugin;
import com.example.cs2crate.model.CrateDefinition;
import com.example.cs2crate.model.CrateItem;
import com.example.cs2crate.model.Rarity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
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

import java.util.*;

public class SpinSession implements Listener {
    private final CS2CratePlugin plugin;
    private final Map<UUID, ActiveSpin> activeSpins = new HashMap<>();

    // จังหวะชะลอความเร็วแบบ CS2 (หน่วยเป็น tick)
    private static final int[] SPIN_DELAYS = {
            1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 3, 3, 3, 4, 4, 5, 6, 8, 11, 15
    };

    private record ActiveSpin(CrateDefinition crate, CrateItem winner, Location effectCenter) {}

    public SpinSession(CS2CratePlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isSpinning(Player player) {
        return activeSpins.containsKey(player.getUniqueId());
    }

    public void startSpin(Player player, CrateDefinition crate, Location effectCenter) {
        if (activeSpins.containsKey(player.getUniqueId())) {
            player.sendMessage(Component.text("คุณกำลังสุ่มกล่องอยู่แล้ว!", NamedTextColor.RED));
            return;
        }
        if (crate.getItems().isEmpty()) {
            player.sendMessage(Component.text("ยังไม่มีไอเทมในกล่อง " + crate.getDisplayName() + "!", NamedTextColor.RED));
            return;
        }

        int totalSteps = SPIN_DELAYS.length;
        int winningReelIndex = totalSteps + 4; // ช่องกลาง (slot 13) คือ offset + 4
        List<CrateItem> reel = new ArrayList<>();
        for (int i = 0; i < winningReelIndex + 10; i++) {
            reel.add(plugin.getCrateManager().pickRandomItem(crate));
        }

        CrateItem winner = reel.get(winningReelIndex);
        activeSpins.put(player.getUniqueId(), new ActiveSpin(crate, winner, effectCenter));

        SpinHolder holder = new SpinHolder();
        Inventory inv = Bukkit.createInventory(holder, 27,
                Component.text(crate.getDisplayName() + " - Roulette", crate.getThemeColor(), TextDecoration.BOLD));
        holder.setInventory(inv);

        inv.setItem(4, createPane(Material.HOPPER, "▼ ช่องรับรางวัล ▼", NamedTextColor.YELLOW));
        inv.setItem(22, createPane(Material.GOLDEN_CARROT, "▲ ช่องรับรางวัล ▲", NamedTextColor.YELLOW));

        player.openInventory(inv);
        scheduleNextStep(player, inv, reel, 0);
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
            }.runTaskLater(plugin, 20L);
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
        if (spin == null || !player.isOnline()) return;

        if (player.getOpenInventory().getTopInventory().getHolder() instanceof SpinHolder) {
            player.closeInventory();
        }

        HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(spin.winner().getItem());
        leftover.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
        plugin.getEffectManager().playRewardEffect(player, spin.crate(), spin.winner(), spin.effectCenter());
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
