package com.example.cs2crate.manager;

import com.example.cs2crate.CS2CratePlugin;
import com.example.cs2crate.model.CrateDefinition;
import com.example.cs2crate.model.CrateItem;
import com.example.cs2crate.model.Rarity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;

import java.time.Duration;

public class EffectManager implements Listener {
    private final CS2CratePlugin plugin;
    private final NamespacedKey visualFireworkKey;

    public EffectManager(CS2CratePlugin plugin) {
        this.plugin = plugin;
        this.visualFireworkKey = new NamespacedKey(plugin, "visual_firework");
    }

    public void playRewardEffect(Player player, CrateDefinition crate, CrateItem reward, Location effectCenter) {
        Rarity rarity = reward.getRarity();
        Component itemName = reward.getItem().hasItemMeta() && reward.getItem().getItemMeta().hasDisplayName()
                ? reward.getItem().getItemMeta().displayName()
                : Component.translatable(reward.getItem().translationKey());

        player.sendMessage(Component.text("[" + crate.getDisplayName() + "] ", crate.getThemeColor(), TextDecoration.BOLD)
                .append(Component.text("คุณสุ่มได้รับ ", NamedTextColor.WHITE).decoration(TextDecoration.BOLD, false))
                .append(itemName.colorIfAbsent(rarity.getColor()))
                .append(Component.text(" [" + rarity.getDisplayName() + "]", rarity.getColor())));

        Location origin = effectCenter != null ? effectCenter.clone() : player.getLocation();

        switch (rarity) {
            case COMMON -> player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1.0f, 1.0f);
            case RARE -> {
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);
                origin.getWorld().spawnParticle(Particle.HAPPY_VILLAGER,
                        origin.clone().add(0, 1.2, 0), 25, 0.7, 0.7, 0.7);
            }
            case LEGENDARY -> playLegendaryEffect(player, crate, itemName, origin);
        }
    }

    private void playLegendaryEffect(Player player, CrateDefinition crate, Component itemName, Location origin) {
        World world = origin.getWorld();

        // 1. Title กลางจอ
        Title title = Title.title(
                Component.text("★ LEGENDARY! ★", NamedTextColor.GOLD, TextDecoration.BOLD),
                itemName.colorIfAbsent(NamedTextColor.YELLOW),
                Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(800))
        );
        player.showTitle(title);

        // 2. เสียงอลังการ + ฟ้าผ่าแบบไม่มีดาเมจ
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        player.playSound(player.getLocation(), Sound.ITEM_TOTEM_USE, 0.7f, 1.1f);
        world.strikeLightningEffect(origin);

        // 3. ประกาศทั้งเซิร์ฟเวอร์
        Bukkit.broadcast(Component.text("✦ ", NamedTextColor.YELLOW)
                .append(Component.text(player.getName(), NamedTextColor.WHITE, TextDecoration.BOLD))
                .append(Component.text(" เปิด ", NamedTextColor.GRAY))
                .append(Component.text(crate.getDisplayName(), crate.getThemeColor(), TextDecoration.BOLD))
                .append(Component.text(" ได้ของระดับ ", NamedTextColor.GRAY))
                .append(Component.text("ตำนาน ", NamedTextColor.GOLD, TextDecoration.BOLD))
                .append(itemName.colorIfAbsent(NamedTextColor.GOLD))
                .append(Component.text(" ✦", NamedTextColor.YELLOW)));

        // 4. จุดพลุสีทอง 3 นัดรอบกล่อง/ผู้เล่น (ไม่ทำดาเมจ)
        spawnSafeFirework(origin.clone().add(1.5, 0.8, 0));
        spawnSafeFirework(origin.clone().add(-1.5, 0.8, 1.0));
        spawnSafeFirework(origin.clone().add(0, 0.8, -1.5));

        // 5. เกลียวแสงสีทองพุ่งขึ้นฟ้า
        Particle.DustOptions goldDust = new Particle.DustOptions(Color.fromRGB(255, 215, 0), 1.6f);
        new BukkitRunnable() {
            double y = 0;
            double angle = 0;

            @Override
            public void run() {
                if (y > 3.8 || !player.isOnline()) {
                    cancel();
                    return;
                }
                for (int i = 0; i < 2; i++) {
                    double currentAngle = angle + (i * Math.PI);
                    double x = Math.cos(currentAngle) * 1.4;
                    double z = Math.sin(currentAngle) * 1.4;
                    Location pLoc = origin.clone().add(x, y, z);

                    world.spawnParticle(Particle.DUST, pLoc, 2, 0.05, 0.05, 0.05, goldDust);
                    world.spawnParticle(Particle.END_ROD, pLoc, 1, 0, 0, 0, 0.02);
                    world.spawnParticle(Particle.ENCHANT, origin.clone().add(0, y, 0), 3, 0.6, 0.2, 0.6, 0.1);
                }
                y += 0.12;
                angle += 0.45;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    private void spawnSafeFirework(Location loc) {
        loc.getWorld().spawn(loc, Firework.class, entity -> {
            FireworkMeta meta = entity.getFireworkMeta();
            meta.addEffect(FireworkEffect.builder()
                    .with(FireworkEffect.Type.STAR)
                    .withColor(Color.YELLOW, Color.ORANGE)
                    .withFade(Color.WHITE)
                    .withFlicker()
                    .withTrail()
                    .build());
            meta.setPower(1);
            entity.setFireworkMeta(meta);
            entity.getPersistentDataContainer().set(visualFireworkKey, PersistentDataType.BYTE, (byte) 1);
        });
    }

    @EventHandler
    public void onFireworkDamage(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Firework fw &&
                fw.getPersistentDataContainer().has(visualFireworkKey, PersistentDataType.BYTE)) {
            event.setCancelled(true);
        }
    }
}
