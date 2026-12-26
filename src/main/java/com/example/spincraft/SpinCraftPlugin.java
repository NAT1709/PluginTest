package com.example.spincraft;

import com.example.spincraft.gui.AdminGUI;
import com.example.spincraft.gui.PreviewGUI;
import com.example.spincraft.gui.SpinSession;
import com.example.spincraft.listener.CrateInteractListener;
import com.example.spincraft.manager.CrateManager;
import com.example.spincraft.manager.EffectManager;
import com.example.spincraft.manager.HologramManager;
import com.example.spincraft.model.CrateDefinition;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SpinCraftPlugin extends JavaPlugin {
    private CrateManager crateManager;
    private HologramManager hologramManager;
    private EffectManager effectManager;
    private SpinSession spinSession;
    private PreviewGUI previewGUI;
    private AdminGUI adminGUI;

    @Override
    public void onEnable() {
        this.crateManager = new CrateManager(this);
        this.hologramManager = new HologramManager(this);
        this.effectManager = new EffectManager(this);
        this.spinSession = new SpinSession(this);
        this.previewGUI = new PreviewGUI();
        this.adminGUI = new AdminGUI(this);

        var pm = getServer().getPluginManager();
        pm.registerEvents(hologramManager, this);
        pm.registerEvents(effectManager, this);
        pm.registerEvents(spinSession, this);
        pm.registerEvents(previewGUI, this);
        pm.registerEvents(adminGUI, this);
        pm.registerEvents(new CrateInteractListener(this, previewGUI), this);

        // สร้างและเปิดระบบดูแล Hologram 3D อัตโนมัติหลังเซิร์ฟเวอร์โหลดโลกครบแล้ว
        Bukkit.getScheduler().runTaskLater(this, () -> hologramManager.reloadAllHolograms(), 1L);

        getLogger().info("SpinCraft v2.1.2 enabled for Minecraft Paper 26.2!");
    }

    @Override
    public void onDisable() {
        if (hologramManager != null) {
            hologramManager.removeAllHolograms();
        }
    }

    public CrateManager getCrateManager() { return crateManager; }
    public HologramManager getHologramManager() { return hologramManager; }
    public EffectManager getEffectManager() { return effectManager; }
    public SpinSession getSpinSession() { return spinSession; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("crate")) return false;

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "givekey" -> {
                if (!sender.hasPermission("spincraft.admin")) {
                    sender.sendMessage(Component.text("คุณไม่มีสิทธิ์ใช้คำสั่งนี้", NamedTextColor.RED));
                    return true;
                }
                if (args.length < 3) {
                    sender.sendMessage(Component.text("วิธีใช้: /crate givekey <ผู้เล่น> <ชื่อกล่อง> [จำนวน]", NamedTextColor.YELLOW));
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    sender.sendMessage(Component.text("ไม่พบผู้เล่นออนไลน์ชื่อ " + args[1], NamedTextColor.RED));
                    return true;
                }
                CrateDefinition crate = crateManager.getCrate(args[2]);
                if (crate == null) {
                    sender.sendMessage(Component.text("ไม่พบกล่องสุ่มชื่อ " + args[2], NamedTextColor.RED));
                    return true;
                }
                int amount = 1;
                if (args.length >= 4) {
                    try { amount = Math.max(1, Integer.parseInt(args[3])); } catch (NumberFormatException ignored) {}
                }
                ItemStack keyItem = crateManager.createKeyItem(crate, amount);
                target.getInventory().addItem(keyItem).values()
                        .forEach(left -> target.getWorld().dropItemNaturally(target.getLocation(), left));

                sender.sendMessage(Component.text("มอบ " + crate.getKeyName() + " x" + amount + " ให้ " + target.getName() + " แล้ว", NamedTextColor.GREEN));
                target.sendMessage(Component.text("คุณได้รับ ", NamedTextColor.GRAY)
                        .append(Component.text(crate.getKeyName() + " x" + amount, crate.getKeyColor(), TextDecoration.BOLD)));
                return true;
            }
            case "reload" -> {
                if (!sender.hasPermission("spincraft.admin")) return true;
                crateManager.loadAllCrates();
                hologramManager.reloadAllHolograms();
                sender.sendMessage(Component.text("[SpinCraft] โหลดกล่องสุ่มและ Hologram 3D เรียบร้อย (" + crateManager.getAllCrates().size() + " ชุด)", NamedTextColor.GREEN));
                return true;
            }
            case "list" -> {
                sender.sendMessage(Component.text("=== รายชื่อกล่องสุ่มทั้งหมด (crates/) ===", NamedTextColor.GOLD, TextDecoration.BOLD));
                for (CrateDefinition def : crateManager.getAllCrates()) {
                    sender.sendMessage(Component.text(" - " + def.getId() + " : ", NamedTextColor.YELLOW)
                            .append(Component.text(def.getDisplayName(), def.getThemeColor()))
                            .append(Component.text(" (ต้องใช้ " + def.getKeyName() + ")", NamedTextColor.GRAY)));
                }
                return true;
            }
            case "create" -> {
                if (!sender.hasPermission("spincraft.admin")) return true;
                if (args.length < 2) {
                    sender.sendMessage(Component.text("วิธีใช้: /crate create <ชื่อกล่องภาษาอังกฤษ>", NamedTextColor.YELLOW));
                    return true;
                }
                CrateDefinition created = crateManager.createNewCrate(args[1]);
                if (created == null) {
                    sender.sendMessage(Component.text("ชื่อกล่องซ้ำหรือไม่ถูกต้อง!", NamedTextColor.RED));
                    return true;
                }
                sender.sendMessage(Component.text("สร้างไฟล์ crates/" + created.getId() + ".yml และกุญแจ " + created.getKeyName() + " เรียบร้อย!", NamedTextColor.GREEN));
                return true;
            }
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("คำสั่งนี้ใช้ได้เฉพาะผู้เล่นในเกมเท่านั้น");
            return true;
        }

        switch (sub) {
            case "admin" -> {
                if (!player.hasPermission("spincraft.admin")) {
                    player.sendMessage(Component.text("คำสั่งนี้สำหรับแอดมินเท่านั้น", NamedTextColor.RED));
                    return true;
                }
                if (args.length >= 2) {
                    CrateDefinition crate = crateManager.getCrate(args[1]);
                    if (crate != null) {
                        adminGUI.openCrateEditor(player, crate);
                        return true;
                    }
                }
                adminGUI.openCrateSelector(player);
            }
            case "setchest" -> {
                if (!player.hasPermission("spincraft.admin")) return true;
                if (args.length < 2) {
                    player.sendMessage(Component.text("กรุณามองที่กล่อง (Chest) แล้วพิมพ์: /crate setchest <gold|diamond|...>", NamedTextColor.YELLOW));
                    return true;
                }
                CrateDefinition crate = crateManager.getCrate(args[1]);
                if (crate == null) {
                    player.sendMessage(Component.text("ไม่พบกล่องสุ่มชื่อ " + args[1], NamedTextColor.RED));
                    return true;
                }
                Block targetBlock = player.getTargetBlockExact(5);
                if (targetBlock == null || targetBlock.getType().isAir()) {
                    player.sendMessage(Component.text("กรุณาเล็งเป้าไปที่บล็อกกล่อง (ระยะไม่เกิน 5 บล็อก)", NamedTextColor.RED));
                    return true;
                }
                crateManager.bindLocation(crate, targetBlock.getLocation());
                player.sendMessage(Component.text("ผูกบล็อกนี้ให้เป็น ", NamedTextColor.GREEN)
                        .append(Component.text(crate.getDisplayName(), crate.getThemeColor(), TextDecoration.BOLD))
                        .append(Component.text(" พร้อม Hologram 3D เรียบร้อย!", NamedTextColor.GRAY)));
            }
            case "removechest" -> {
                if (!player.hasPermission("spincraft.admin")) return true;
                Block targetBlock = player.getTargetBlockExact(5);
                if (targetBlock == null || !crateManager.unbindLocation(targetBlock.getLocation())) {
                    player.sendMessage(Component.text("บล็อกที่มองอยู่ไม่ได้ถูกผูกเป็นกล่องสุ่ม", NamedTextColor.RED));
                    return true;
                }
                player.sendMessage(Component.text("ยกเลิกการผูกกล่องสุ่มและลบ Hologram เรียบร้อยแล้ว", NamedTextColor.YELLOW));
            }
            case "open" -> {
                if (!player.hasPermission("spincraft.use")) return true;
                if (args.length < 2) {
                    player.sendMessage(Component.text("วิธีใช้: /crate open <gold|diamond|...>", NamedTextColor.YELLOW));
                    return true;
                }
                CrateDefinition crate = crateManager.getCrate(args[1]);
                if (crate == null) {
                    player.sendMessage(Component.text("ไม่พบกล่องสุ่มชื่อ " + args[1], NamedTextColor.RED));
                    return true;
                }
                ItemStack hand = player.getInventory().getItemInMainHand();
                String keyId = crateManager.getKeyCrateId(hand);
                if (!crate.getId().equalsIgnoreCase(keyId)) {
                    player.sendMessage(Component.text("คุณต้องถือ ", NamedTextColor.RED)
                            .append(Component.text(crate.getKeyName(), crate.getKeyColor(), TextDecoration.BOLD))
                            .append(Component.text(" ไว้ในมือก่อนเปิดกล่องนี้!", NamedTextColor.RED)));
                    return true;
                }
                hand.setAmount(hand.getAmount() - 1);
                spinSession.startSpin(player, crate, null);
            }
            case "test" -> {
                if (!player.hasPermission("spincraft.admin")) return true;
                if (args.length < 2) {
                    player.sendMessage(Component.text("วิธีใช้: /crate test <gold|diamond|...>", NamedTextColor.YELLOW));
                    return true;
                }
                CrateDefinition crate = crateManager.getCrate(args[1]);
                if (crate == null) {
                    player.sendMessage(Component.text("ไม่พบกล่องสุ่มชื่อ " + args[1], NamedTextColor.RED));
                    return true;
                }
                spinSession.startSpin(player, crate, null);
            }
            default -> sendHelp(sender);
        }

        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("=== คำสั่ง SpinCraft v2.1.2 ===", NamedTextColor.GOLD, TextDecoration.BOLD));
        sender.sendMessage(Component.text("/crate admin [id]", NamedTextColor.YELLOW).append(Component.text(" - เปิดหน้า UI แก้ไขของและ Drop Rate", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/crate setchest <id>", NamedTextColor.YELLOW).append(Component.text(" - ผูกบล็อกเป็นกล่องสุ่มพร้อม Hologram 3D", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/crate removechest", NamedTextColor.YELLOW).append(Component.text(" - ยกเลิกการผูกกล่องและลบ Hologram", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/crate givekey <player> <id> [จำนวน]", NamedTextColor.YELLOW).append(Component.text(" - เสกกุญแจให้ผู้เล่น", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/crate create <id>", NamedTextColor.YELLOW).append(Component.text(" - สร้างชุดกล่องและกุญแจใหม่ในโฟลเดอร์ crates/", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/crate test <id>", NamedTextColor.YELLOW).append(Component.text(" - ทดลองสุ่มฟรี (สำหรับแอดมิน)", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("/crate list | reload", NamedTextColor.YELLOW).append(Component.text(" - ดูรายการกล่อง / โหลดไฟล์และ Hologram ใหม่", NamedTextColor.GRAY)));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("admin", "givekey", "setchest", "removechest", "create", "list", "open", "test", "reload")
                    .stream().filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            if (sub.equals("givekey")) {
                return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
            }
            if (List.of("admin", "setchest", "open", "test").contains(sub)) {
                return new ArrayList<>(crateManager.getCrateIds());
            }
        }
        if (args.length == 3 && sub.equals("givekey")) {
            return new ArrayList<>(crateManager.getCrateIds());
        }
        return List.of();
    }
}
