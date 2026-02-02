package com.gmail.badfalcon610.frozenfight;

import com.gmail.badfalcon610.frozenfight.command.FFCommandExecutor;
import com.gmail.badfalcon610.frozenfight.command.FFTabCompleter;
import com.gmail.badfalcon610.frozenfight.listener.FFListener;
import com.gmail.badfalcon610.frozenfight.scoreboard.FFScoreboard;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;

public class FrozenFight extends JavaPlugin {

    public static final String MESSAGE_PREFIX = "[FF] ";

    private static FrozenFight instance;
    private FFCommandExecutor commandExecutor;
    private Scoreboard board;
    private BossBar gameTimer;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        ScoreboardManager manager = Bukkit.getScoreboardManager();
        board = manager.getNewScoreboard();

        gameTimer = BossBar.bossBar(
                Component.text(""),
                1.0f,
                BossBar.Color.BLUE,
                BossBar.Overlay.PROGRESS
        );

        new FFScoreboard(this).setScoreboard();

        commandExecutor = new FFCommandExecutor(this);
        FFTabCompleter tabCompleter = new FFTabCompleter(this);

        var ffCommand = getCommand("ff");
        var lCommand = getCommand("l");
        var rCommand = getCommand("r");
        var allCommand = getCommand("all");

        if (ffCommand != null) {
            ffCommand.setExecutor(commandExecutor);
            ffCommand.setTabCompleter(tabCompleter);
        }
        if (lCommand != null) lCommand.setExecutor(commandExecutor);
        if (rCommand != null) rCommand.setExecutor(commandExecutor);
        if (allCommand != null) allCommand.setExecutor(commandExecutor);

        getServer().getPluginManager().registerEvents(new FFListener(this), this);

        getLogger().info("FrozenFight has been enabled!");
    }

    @Override
    public void onDisable() {
        if (gameTimer != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.hideBossBar(gameTimer);
            }
        }
        getLogger().info("FrozenFight has been disabled!");
    }

    public static FrozenFight getInstance() {
        return instance;
    }

    public Scoreboard getBoard() {
        return board;
    }

    public BossBar getGameTimer() {
        return gameTimer;
    }

    public FFCommandExecutor getCommandExecutor() {
        return commandExecutor;
    }

    public static Component prefix() {
        return Component.text(MESSAGE_PREFIX).color(NamedTextColor.GOLD);
    }

    public static Component prefixedMessage(String message) {
        return prefix().append(Component.text(message).color(NamedTextColor.WHITE));
    }

    public static Component prefixedMessage(String message, NamedTextColor color) {
        return prefix().append(Component.text(message).color(color));
    }
}
