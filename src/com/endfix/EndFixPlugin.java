package com.orbitalstrike;

import org.bukkit.*;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;

public class OrbitalStrikePlugin extends JavaPlugin implements Listener {

    private final Map<Player, String> strikeChoice = new HashMap<>();

    @Override
    public void onEnable() {
        getLogger().info("OrbitalStrike enabled!");
        Bukkit.getPluginManager().registerEvents(this, this);

        this.getCommand("givef").setExecutor((sender, command, label, args) -> {
            if (args.length != 2) {
                sender.sendMessage("Usage: /givef <player> <stab|nuke>");
                return true;
            }

            Player target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage("Player not found!");
                return true;
            }

            String type = args[1].toLowerCase();
            if (!type.equals("stab") && !type.equals("nuke")) {
                sender.sendMessage("Invalid type! Choose 'stab' or 'nuke'.");
                return true;
            }

            giveOrbitalRod(target, type);
            sender.sendMessage(target.getName() + " received an orbital strike rod!");
            return true;
        });
    }

    private void giveOrbitalRod(Player player, String type) {
        ItemStack rod = new ItemStack(Material.FISHING_ROD, 1);
        ItemMeta meta = rod.getItemMeta();
        meta.setDisplayName(ChatColor.RED + "Orbital Strike Rod");
        rod.setItemMeta(meta);
        rod.setDurability((short) 0); // 1 durability
        player.getInventory().addItem(rod);

        strikeChoice.put(player, type);
    }

    @EventHandler
    public void onFish(PlayerFishEvent event) {
        Player player = event.getPlayer();
        ItemStack rod = event.getItem();

        if (rod == null || rod.getType() != Material.FISHING_ROD) return;
        if (!strikeChoice.containsKey(player)) return;

        if (rod.getDurability() >= rod.getType().getMaxDurability() - 1) {
            String type = strikeChoice.remove(player);
            Location target = player.getTargetBlock(null, 100).getLocation();

            if (type.equals("stab")) {
                launchStab(target);
            } else if (type.equals("nuke")) {
                launchNuke(target);
            }

            rod.setAmount(0); // remove rod
            player.sendMessage(ChatColor.GREEN + type.toUpperCase() + " strike triggered!");
        }
    }

    private void launchStab(Location loc) {
        new BukkitRunnable() {
            int y = loc.getBlockY() + 50;

            @Override
            public void run() {
                if (y < 1) {
                    cancel();
                    return;
                }
                Location strikeLoc = new Location(loc.getWorld(), loc.getX(), y, loc.getZ());
                strikeLoc.getWorld().spawnFallingBlock(strikeLoc, Material.TNT, (byte) 0);
                strikeLoc.getWorld().createExplosion(strikeLoc, 4F, false);
                y--;
            }
        }.runTaskTimer(this, 0, 2);
    }

    private void launchNuke(Location loc) {
        for (int ring = 1; ring <= 10; ring++) {
            final int r = ring;
            new BukkitRunnable() {
                @Override
                public void run() {
                    int tntCount = r * 8;
                    for (int i = 0; i < tntCount; i++) {
                        double angle = 2 * Math.PI * i / tntCount;
                        double x = loc.getX() + Math.cos(angle) * r;
                        double z = loc.getZ() + Math.sin(angle) * r;
                        Location strikeLoc = new Location(loc.getWorld(), x, loc.getY() + 30, z);
                        strikeLoc.getWorld().spawnFallingBlock(strikeLoc, Material.TNT, (byte) 0);
                        strikeLoc.getWorld().createExplosion(strikeLoc, 6F, false);
                    }
                }
            }.runTaskLater(this, ring * 10L);
        }
    }
}
