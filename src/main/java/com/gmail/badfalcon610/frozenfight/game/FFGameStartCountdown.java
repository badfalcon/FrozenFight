package com.gmail.badfalcon610.frozenfight.game;

import com.gmail.badfalcon610.frozenfight.FrozenFight;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Collection;

public class FFGameStartCountdown extends BukkitRunnable {

    private final FrozenFight plugin;
    private int countdown;

    public FFGameStartCountdown(FrozenFight plugin, int count) {
        this.plugin = plugin;
        this.countdown = count;
    }

    @Override
    public void run() {
        Collection<? extends Player> players = Bukkit.getOnlinePlayers();

        if (countdown < 10) {
            if (countdown <= 3) {
                for (Player player : players) {
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, 1);
                }
            }
            for (Player player : players) {
                player.sendMessage(FrozenFight.prefixedMessage("Game starts in " + countdown + "..."));
            }
        } else {
            Bukkit.broadcast(FrozenFight.prefixedMessage("Game starts in " + countdown + "..."));
        }

        if (countdown > 1) {
            countdown--;
        } else {
            cancel();
        }
    }
}
