package com.example.spincraft.listener;

import com.example.spincraft.SpinCraftPlugin;
import com.example.spincraft.gui.PreviewGUI;
import com.example.spincraft.model.CrateDefinition;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

public class CrateInteractListener implements Listener {
    private final SpinCraftPlugin plugin;
    private final PreviewGUI previewGUI;

    public CrateInteractListener(SpinCraftPlugin plugin, PreviewGUI previewGUI) {
        this.plugin = plugin;
        this.previewGUI = previewGUI;
    }

    @EventHandler
    public void onCrateInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Block block = event.getClickedBlock();
        if (block == null) return;

        CrateDefinition crate = plugin.getCrateManager().getCrateAtLocation(block.getLocation());
        if (crate == null) return;

        event.setCancelled(true);
        Player player = event.getPlayer();

        plugin.getHologramManager().ensureHologramForLocation(block.getLocation());

        if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
            if (player.isSneaking() && player.hasPermission("spincraft.admin")) {
                return;
            }
            previewGUI.open(player, crate);
            return;
        }

        if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            if (plugin.getSpinSession().isSpinning(player)) {
                player.sendMessage(Component.text("คุณกำลังสุ่มกล่องอยู่แล้ว!", NamedTextColor.RED));
                return;
            }

            ItemStack hand = player.getInventory().getItemInMainHand();
            String heldKeyCrateId = plugin.getCrateManager().getKeyCrateId(hand);

            if (heldKeyCrateId == null) {
                denyAccess(player, block.getLocation(),
                        Component.text("คุณต้องถือ ", NamedTextColor.RED)
                                .append(Component.text(crate.getKeyName(), crate.getKeyColor(), TextDecoration.BOLD))
                                .append(Component.text(" เพื่อเปิด ", NamedTextColor.RED))
                                .append(Component.text(crate.getDisplayName(), crate.getThemeColor(), TextDecoration.BOLD))
                                .append(Component.text(" (คลิกซ้ายเพื่อดูรายการของ)", NamedTextColor.GRAY)));
                return;
            }

            if (!heldKeyCrateId.equalsIgnoreCase(crate.getId())) {
                CrateDefinition heldCrate = plugin.getCrateManager().getCrate(heldKeyCrateId);
                String wrongKeyLabel = heldCrate != null ? heldCrate.getKeyName() : heldKeyCrateId;
                denyAccess(player, block.getLocation(),
                        Component.text("กุญแจ ", NamedTextColor.RED)
                                .append(Component.text(wrongKeyLabel, NamedTextColor.YELLOW, TextDecoration.BOLD))
                                .append(Component.text(" ใช้กับกล่องนี้ไม่ได้! ต้องใช้ ", NamedTextColor.RED))
                                .append(Component.text(crate.getKeyName(), crate.getKeyColor(), TextDecoration.BOLD))
                                .append(Component.text(" เท่านั้น", NamedTextColor.RED)));
                return;
            }

            hand.setAmount(hand.getAmount() - 1);
            plugin.getSpinSession().startSpin(player, crate, block.getLocation());
        }
    }

    private void denyAccess(Player player, Location blockLoc, Component message) {
        player.sendMessage(message);
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1.0f, 1.0f);
        Vector push = player.getLocation().toVector().subtract(blockLoc.clone().add(0.5, 0, 0.5).toVector());
        if (push.lengthSquared() > 0.001) {
            push.normalize().multiply(0.45).setY(0.2);
            player.setVelocity(push);
        }
    }

    @EventHandler
    public void onKeyPlace(BlockPlaceEvent event) {
        if (plugin.getCrateManager().getKeyCrateId(event.getItemInHand()) != null) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(Component.text("ไม่สามารถวางกุญแจกล่องสุ่มลงพื้นได้!", NamedTextColor.RED));
        }
    }

    @EventHandler
    public void onCrateBreak(BlockBreakEvent event) {
        CrateDefinition crate = plugin.getCrateManager().getCrateAtLocation(event.getBlock().getLocation());
        if (crate == null) return;

        Player player = event.getPlayer();
        if (player.hasPermission("spincraft.admin") && player.isSneaking()) {
            plugin.getCrateManager().unbindLocation(event.getBlock().getLocation());
            player.sendMessage(Component.text("ยกเลิกการผูกกล่อง " + crate.getDisplayName() + " เรียบร้อยแล้ว", NamedTextColor.YELLOW));
        } else {
            event.setCancelled(true);
            player.sendMessage(Component.text("ไม่สามารถทุบกล่องสุ่มได้ (แอดมินกด Shift+ทุบ เพื่อถอดกล่อง)", NamedTextColor.RED));
        }
    }
}
