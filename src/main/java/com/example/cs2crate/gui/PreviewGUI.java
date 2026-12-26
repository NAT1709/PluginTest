package com.example.cs2crate.gui;

import com.example.cs2crate.model.CrateDefinition;
import com.example.cs2crate.model.CrateItem;
import com.example.cs2crate.model.Rarity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class PreviewGUI implements Listener {

    public void open(Player player, CrateDefinition crate) {
        PreviewHolder holder = new PreviewHolder();
        Inventory inv = Bukkit.createInventory(holder, 36,
                Component.text("รายการรางวัล: " + crate.getDisplayName(), crate.getThemeColor(), TextDecoration.BOLD));
        holder.setInventory(inv);

        List<CrateItem> items = crate.getItems();
        for (int i = 0; i < Math.min(items.size(), 27); i++) {
            CrateItem entry = items.get(i);
            Rarity rarity = entry.getRarity();

            ItemStack display = entry.getItem();
            ItemMeta meta = display.getItemMeta();
            List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
            lore.add(Component.empty());
            lore.add(Component.text("ระดับความหายาก: ", NamedTextColor.GRAY)
                    .append(Component.text(rarity.getDisplayName(), rarity.getColor(), TextDecoration.BOLD))
                    .decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("โอกาสตก: " + entry.getDropRate() + "%", NamedTextColor.YELLOW)
                    .decoration(TextDecoration.ITALIC, false));
            meta.lore(lore);
            display.setItemMeta(meta);
            inv.setItem(i, display);
        }

        // แถวล่างแสดงข้อมูลกุญแจที่ต้องใช้
        ItemStack glass = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta gm = glass.getItemMeta();
        gm.displayName(Component.text(" "));
        glass.setItemMeta(gm);
        for (int s = 27; s < 36; s++) inv.setItem(s, glass);

        ItemStack info = new ItemStack(crate.getKeyMaterial());
        ItemMeta im = info.getItemMeta();
        im.displayName(Component.text("ต้องใช้กุญแจ: " + crate.getKeyName(), crate.getKeyColor(), TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));
        im.setEnchantmentGlintOverride(true);
        info.setItemMeta(im);
        inv.setItem(31, info);

        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (event.getInventory().getHolder() instanceof PreviewHolder) {
            event.setCancelled(true);
        }
    }

    public static class PreviewHolder implements InventoryHolder {
        private Inventory inventory;
        public void setInventory(Inventory inventory) { this.inventory = inventory; }
        @Override public Inventory getInventory() { return inventory; }
    }
}
