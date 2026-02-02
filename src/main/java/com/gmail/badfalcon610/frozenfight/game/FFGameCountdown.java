package com.gmail.badfalcon610.frozenfight.game;

import com.gmail.badfalcon610.frozenfight.FrozenFight;
import com.gmail.badfalcon610.frozenfight.player.FFSpectator;
import com.gmail.badfalcon610.frozenfight.scoreboard.FFScoreboard;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.DisplaySlot;

import java.util.Collection;

public class FFGameCountdown extends BukkitRunnable {

    private final FrozenFight plugin;
    private final int maxTime;
    private int gameTime;
    private final int maxFillTime;
    private final int giveSnowNum;
    private final float decreaseExp;

    public FFGameCountdown(FrozenFight plugin) {
        this.plugin = plugin;
        this.maxTime = plugin.getConfig().getInt("Game.GameTime") * 60;
        this.gameTime = maxTime;
        this.maxFillTime = plugin.getConfig().getInt("Game.GiveSnowBallTime");
        this.giveSnowNum = plugin.getConfig().getInt("Game.GiveSnowBallNum");
        this.decreaseExp = 1.0f / maxFillTime;
    }

    @Override
    public void run() {
        int gameMin = gameTime / 60;
        int gameSec = gameTime % 60;
        String gameSecString = gameSec < 10 ? "0" + gameSec : String.valueOf(gameSec);

        if (gameTime == 60) {
            Bukkit.broadcast(FrozenFight.prefixedMessage("---- 1 minute remaining ----"));
            FFScoreboard.hideScore(plugin.getBoard(), DisplaySlot.SIDEBAR);
        }

        Collection<? extends Player> onlinePlayers = Bukkit.getOnlinePlayers();
        if (onlinePlayers.isEmpty()) return;

        float currentExp = onlinePlayers.iterator().next().getExp();

        for (Player player : onlinePlayers) {
            // Update boss bar
            plugin.getGameTimer().name(Component.text("Time: " + gameMin + ":" + gameSecString));
            plugin.getGameTimer().progress((float) gameTime / maxTime);

            if (gameTime <= 10) {
                player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1, 1);
            }
            if (gameTime == 60) {
                player.playSound(player.getLocation(), Sound.ENTITY_ARROW_HIT_PLAYER, 1, 1);
            }

            if (currentExp - decreaseExp <= 0.0f) {
                if (gameTime != maxTime && gameTime != 0) {
                    if (!FFSpectator.isSpectating(player)) {
                        PlayerInventory inventory = player.getInventory();
                        inventory.addItem(new ItemStack(Material.SNOWBALL, giveSnowNum));
                        player.playSound(player.getLocation(), Sound.ENTITY_CHICKEN_EGG, 1, 1);
                    }
                }
                player.setExp(1.0f);
            } else {
                player.setExp(currentExp - decreaseExp);
            }
        }

        if (gameTime > 0) {
            gameTime--;
        } else {
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.hideBossBar(plugin.getGameTimer());
            }
            cancel();
        }
    }
}
