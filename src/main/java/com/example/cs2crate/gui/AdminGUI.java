package com.example.cs2crate.gui;

import com.example.cs2crate.CS2CratePlugin;
import com.example.cs2crate.model.CrateDefinition;
import com.example.cs2crate.model.CrateItem;
import com.example.cs2crate.model.Rarity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class AdminGUI implements Listener {
    private final CS2CratePlugin plugin;

    public AdminGUI(CS2CratePlugin plugin) {
        this.plugin = plugin;
    }

    // หน้าเลือกกล่องสุ่มทั้งหมดจากโฟลเดอร์ crates/
    public void openCrateSelector(Player admin) {
        List<CrateDefinition> all = new ArrayList<>(plugin.getCrateManager().getAllCrates());
        SelectorHolder holder = new SelectorHolder(all);
        Inventory inv = Bukkit.createInventory(holder, 36,
                Component.text("CS2Crate Admin - เลือกกล่องสุ่ม", NamedTextColor.DARK_RED, TextDecoration.BOLD));
        holder.setInventory(inv);

        for (int i = 0; i < Math.min(all.size(), 27); i++) {
            CrateDefinition def = all.get(i);
            ItemStack icon = new ItemStack(def.getIconMaterial());
            ItemMeta meta = icon.getItemMeta();
            meta.displayName(Component.text(def.getDisplayName() + " (" + def.getId() + ")",
                    def.getThemeColor(), TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
            List<Component> lore = List.of(
                    Component.text("ไฟล์: crates/" + def.getId() + ".yml", NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, false),
                    Component.text("กุญแจที่ใช้: " + def.getKeyName(), def.getKeyColor()).decoration(TextDecoration.ITALIC, false),
                    Component.text("จำนวนไอเทม: " + def.getItems().size() + " ชิ้น", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                    Component.text("กล่องที่ผูกในแมพ: " + def.getBoundLocations().size() + " จุด", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                    Component.empty(),
                    Component.text("คลิกซ้าย: แก้ไขของและ Drop Rate", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false),
                    Component.text("คลิกขวา: เสกกุญแจ " + def.getKeyName() + " x1", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false)
            );
            meta.lore(lore);
            icon.setItemMeta(meta);
            inv.setItem(i, icon);
        }

        ItemStack filler = createButton(Material.BLACK_STAINED_GLASS_PANE, " ", NamedTextColor.DARK_GRAY);
        for (int s = 27; s < 36; s++) inv.setItem(s, filler);
        inv.setItem(31, createButton(Material.BOOK, "วิธีเพิ่มกล่องใหม่: /crate create <ชื่อ> หรือวางไฟล์ใน crates/", NamedTextColor.AQUA));

        admin.openInventory(inv);
    }

    // หน้าแก้ไขไอเทมและ Drop Rate ของกล่องที่เลือก
    public void openCrateEditor(Player admin, CrateDefinition crate) {
        EditorHolder holder = new EditorHolder(crate.getId());
        Inventory inv = Bukkit.createInventory(holder, 54,
                Component.text("แก้ไข: " + crate.getDisplayName(), crate.getThemeColor(), TextDecoration.BOLD));
        holder.setInventory(inv);
        refreshEditor(inv, crate);
        admin.openInventory(inv);
    }

    private void refreshEditor(Inventory inv, CrateDefinition crate) {
        inv.clear();
        List<CrateItem> items = crate.getItems();

        for (int i = 0; i < Math.min(items.size(), 45); i++) {
            CrateItem crateItem = items.get(i);
            Rarity rarity = crateItem.getRarity();

            ItemStack display = crateItem.getItem();
            ItemMeta meta = display.getItemMeta();
            List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
            lore.add(Component.empty());
            lore.add(Component.text("ระดับปัจจุบัน: ", NamedTextColor.GRAY)
                    .append(Component.text(rarity.getDisplayName(), rarity.getColor(), TextDecoration.BOLD))
                    .decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("Drop Rate: " + crateItem.getDropRate() + "%", NamedTextColor.YELLOW)
                    .decoration(TextDecoration.ITALIC, false));
            lore.add(Component.empty());
            lore.add(Component.text("คลิกซ้าย: +1% | Shift+ซ้าย: +5%", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("คลิกขวา: -1% | Shift+ขวา: -5%", NamedTextColor.RED).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("กด Q (Drop): แทนที่ด้วยไอเทมในมือ", NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("คลิกกลาง / Ctrl+Q: ลบไอเทมนี้", NamedTextColor.DARK_RED).decoration(TextDecoration.ITALIC, false));
            meta.lore(lore);
            display.setItemMeta(meta);

            inv.setItem(i, display);
        }

        ItemStack filler = createButton(Material.BLACK_STAINED_GLASS_PANE, " ", NamedTextColor.DARK_GRAY);
        for (int s = 45; s < 54; s++) inv.setItem(s, filler);

        inv.setItem(45, createButton(Material.ARROW, "← กลับไปเลือกกล่อง", NamedTextColor.GRAY));
        inv.setItem(48, createButton(crate.getKeyMaterial(), "เสก " + crate.getKeyName() + " x1", crate.getKeyColor()));
        inv.setItem(49, createButton(Material.EMERALD, "+ เพิ่มไอเทมที่ถืออยู่ในมือ", NamedTextColor.GREEN));
        inv.setItem(50, createButton(Material.NETHER_STAR, "ทดลองหมุน Spin ฟรี", NamedTextColor.LIGHT_PURPLE));
        inv.setItem(53, createButton(Material.WRITABLE_BOOK, "บันทึกไฟล์ crates/" + crate.getId() + ".yml", NamedTextColor.GOLD));
    }

    private ItemStack createButton(Material mat, String title, NamedTextColor color) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(title, color, TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof SelectorHolder) && !(holder instanceof EditorHolder)) return;

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player admin)) return;
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= event.getInventory().getSize()) return;

        // 1. หน้าเลือกกล่องสุ่ม
        if (holder instanceof SelectorHolder selector) {
            if (slot < selector.crates().size()) {
                CrateDefinition chosen = selector.crates().get(slot);
                if (event.getClick().isRightClick()) {
                    admin.getInventory().addItem(plugin.getCrateManager().createKeyItem(chosen, 1));
                    admin.playSound(admin.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.2f);
                    admin.sendMessage(Component.text("ได้รับ " + chosen.getKeyName() + " x1", chosen.getKeyColor()));
                } else {
                    admin.playSound(admin.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
                    openCrateEditor(admin, chosen);
                }
            }
            return;
        }

        // 2. หน้าแก้ไขกล่องสุ่ม
        if (holder instanceof EditorHolder editor) {
            CrateDefinition crate = plugin.getCrateManager().getCrate(editor.crateId());
            if (crate == null) {
                admin.closeInventory();
                return;
            }

            if (slot == 45) {
                openCrateSelector(admin);
                return;
            }
            if (slot == 48) {
                admin.getInventory().addItem(plugin.getCrateManager().createKeyItem(crate, 1));
                admin.playSound(admin.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.2f);
                admin.sendMessage(Component.text("ได้รับ " + crate.getKeyName() + " x1", crate.getKeyColor()));
                return;
            }
            if (slot == 49) {
                ItemStack hand = admin.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) {
                    admin.sendMessage(Component.text("กรุณาถือไอเทมที่ต้องการเพิ่มไว้ในมือหลักก่อน!", NamedTextColor.RED));
                    return;
                }
                plugin.getCrateManager().addItem(crate, hand, 10.0);
                admin.playSound(admin.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.2f);
                refreshEditor(event.getInventory(), crate);
                return;
            }
            if (slot == 50) {
                admin.closeInventory();
                plugin.getSpinSession().startSpin(admin, crate, admin.getLocation());
                return;
            }
            if (slot == 53) {
                plugin.getCrateManager().saveCrate(crate);
                admin.playSound(admin.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
                admin.sendMessage(Component.text("บันทึกข้อมูลกล่อง " + crate.getDisplayName() + " เรียบร้อยแล้ว!", NamedTextColor.GREEN));
                admin.closeInventory();
                return;
            }

            List<CrateItem> items = crate.getItems();
            if (slot < items.size()) {
                CrateItem target = items.get(slot);
                ClickType click = event.getClick();
                switch (click) {
                    case LEFT -> target.setDropRate(target.getDropRate() + 1.0);
                    case SHIFT_LEFT -> target.setDropRate(target.getDropRate() + 5.0);
                    case RIGHT -> target.setDropRate(target.getDropRate() - 1.0);
                    case SHIFT_RIGHT -> target.setDropRate(target.getDropRate() - 5.0);
                    case DROP -> {
                        ItemStack hand = admin.getInventory().getItemInMainHand();
                        if (!hand.getType().isAir()) {
                            target.setItem(hand);
                            admin.sendMessage(Component.text("เปลี่ยนไอเทมเรียบร้อยแล้ว!", NamedTextColor.AQUA));
                        }
                    }
                    case MIDDLE, CONTROL_DROP -> plugin.getCrateManager().removeItem(crate, slot);
                    default -> { return; }
                }

                plugin.getCrateManager().saveCrate(crate);
                admin.playSound(admin.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.3f);
                refreshEditor(event.getInventory(), crate);
            }
        }
    }

    public static class SelectorHolder implements InventoryHolder {
        private final List<CrateDefinition> crates;
        private Inventory inventory;
        public SelectorHolder(List<CrateDefinition> crates) { this.crates = crates; }
        public List<CrateDefinition> crates() { return crates; }
        public void setInventory(Inventory inventory) { this.inventory = inventory; }
        @Override public Inventory getInventory() { return inventory; }
    }

    public static class EditorHolder implements InventoryHolder {
        private final String crateId;
        private Inventory inventory;
        public EditorHolder(String crateId) { this.crateId = crateId; }
        public String crateId() { return crateId; }
        public void setInventory(Inventory inventory) { this.inventory = inventory; }
        @Override public Inventory getInventory() { return inventory; }
    }
}
