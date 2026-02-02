package com.gmail.badfalcon610.frozenfight.game;

import com.gmail.badfalcon610.frozenfight.FrozenFight;
import com.gmail.badfalcon610.frozenfight.player.FFLobby;
import com.gmail.badfalcon610.frozenfight.player.FFSpectator;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Collection;

public class FFRunnableFinish extends BukkitRunnable {

    private final FrozenFight plugin;
    private final FFSpectator spec;

    public FFRunnableFinish(FrozenFight plugin) {
        this.plugin = plugin;
        this.spec = new FFSpectator(plugin);
    }

    @Override
    public void run() {
        Collection<? extends Player> players = Bukkit.getOnlinePlayers();
        ItemStack[] clear = {
                new ItemStack(Material.AIR),
                new ItemStack(Material.AIR),
                new ItemStack(Material.AIR),
                new ItemStack(Material.AIR)
        };

        Bukkit.broadcast(FrozenFight.prefixedMessage("Game finished!"));

        for (Player player : players) {
            player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 1, 1);

            if (!FFSpectator.isSpectating(player)) {
                plugin.getGameTimer().name(Component.text("Game Finished"));
            }

            for (Player other : players) {
                if (!player.canSee(other)) {
                    player.showPlayer(plugin, other);
                }
            }

            player.getInventory().setArmorContents(clear);
            player.getInventory().clear();
            player.setLevel(0);
            player.setExp(0);
            player.sendMessage(FrozenFight.prefixedMessage("Teleporting to lobby..."));
        }

        World world = Bukkit.getWorlds().get(0);
        world.removeMetadata("ingame", plugin);
        world.setMetadata("result", new FixedMetadataValue(plugin, true));

        new SendToLobby().runTaskLater(plugin, 60);
    }

    private class SendToLobby extends BukkitRunnable {
        @Override
        public void run() {
            Collection<? extends Player> players = Bukkit.getOnlinePlayers();
            for (Player player : players) {
                player.hideBossBar(plugin.getGameTimer());

                if (FFSpectator.isSpectating(player)) {
                    spec.removeSpectate(player);
                }
                if (spec.isSpectator(player.getName())) {
                    spec.removeSpectate(player);
                }

                new FFLobby(plugin).warpLobby(player);
            }
        }
    }
}
