package com.gmail.badfalcon610.frozenfight.player;

import com.gmail.badfalcon610.frozenfight.FrozenFight;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

public class FFRespawn extends BukkitRunnable {

    private final FrozenFight plugin;
    private final Player player;
    private final FileConfiguration config;

    public FFRespawn(FrozenFight plugin, Player player, FileConfiguration config) {
        this.plugin = plugin;
        this.player = player;
        this.config = config;
    }

    @Override
    public void run() {
        if (player.isOnline()) {
            FFPlayer.respawn(plugin, player, config);
        }
    }
}
