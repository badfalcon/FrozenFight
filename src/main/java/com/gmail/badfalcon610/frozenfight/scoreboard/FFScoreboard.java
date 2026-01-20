package com.gmail.badfalcon610.frozenfight.scoreboard;

import com.gmail.badfalcon610.frozenfight.FrozenFight;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scoreboard.*;
import org.bukkit.util.Vector;

import java.util.List;

public class FFScoreboard {

    private final FrozenFight plugin;
    private final Scoreboard board;
    private final World world;

    public FFScoreboard(FrozenFight plugin) {
        this.plugin = plugin;
        this.board = plugin.getBoard();
        this.world = Bukkit.getWorlds().get(0);
    }

    public void setScoreboard() {
        List<String> teamNames = plugin.getConfig().getStringList("Team.Names");

        Objective tScore = board.registerNewObjective("Tscore", Criteria.DUMMY,
                Component.text("Team Score").color(NamedTextColor.GOLD));
        Objective pScore = board.registerNewObjective("Pscore", Criteria.DUMMY,
                Component.text("Points").color(NamedTextColor.AQUA));

        int maxTime = plugin.getConfig().getInt("Game.GameTime") * 60;
        int gameMin = maxTime / 60;
        int gameSec = maxTime % 60;

        String gameSecString = gameSec < 10 ? "0" + gameSec : String.valueOf(gameSec);
        tScore.displayName(Component.text("Time " + gameMin + ":" + gameSecString));
        pScore.displayName(Component.text("Points"));

        for (String teamName : teamNames) {
            Team team = board.registerNewTeam(teamName);
            NamedTextColor teamColor = getNamedTextColor(
                    plugin.getConfig().getString(teamName + ".Color", "WHITE"));

            team.color(teamColor);
            team.prefix(Component.text("").color(teamColor));
            team.suffix(Component.text("").color(NamedTextColor.WHITE));
            team.setAllowFriendlyFire(false);

            String teamEntry = teamColor.toString() + teamName;
            team.addEntry(teamEntry);
            tScore.getScore(teamEntry).setScore(0);

            if (plugin.getConfig().contains(teamName + ".Respawn")) {
                Vector res = plugin.getConfig().getVector(teamName + ".Respawn");
                if (res != null) {
                    float resYaw = plugin.getConfig().getFloatList(teamName + ".RespawnYaw").get(0);
                    world.setMetadata(teamName + "Resx", new FixedMetadataValue(plugin, res.getX()));
                    world.setMetadata(teamName + "Resy", new FixedMetadataValue(plugin, res.getY()));
                    world.setMetadata(teamName + "Resz", new FixedMetadataValue(plugin, res.getZ()));
                    world.setMetadata(teamName + "Resyaw", new FixedMetadataValue(plugin, resYaw));
                    world.setMetadata(teamName + "Set", new FixedMetadataValue(plugin, true));
                }
            }
        }
    }

    private NamedTextColor getNamedTextColor(String colorName) {
        return switch (colorName.toUpperCase()) {
            case "BLACK" -> NamedTextColor.BLACK;
            case "DARK_BLUE" -> NamedTextColor.DARK_BLUE;
            case "DARK_GREEN" -> NamedTextColor.DARK_GREEN;
            case "DARK_AQUA" -> NamedTextColor.DARK_AQUA;
            case "DARK_RED" -> NamedTextColor.DARK_RED;
            case "DARK_PURPLE" -> NamedTextColor.DARK_PURPLE;
            case "GOLD" -> NamedTextColor.GOLD;
            case "GRAY" -> NamedTextColor.GRAY;
            case "DARK_GRAY" -> NamedTextColor.DARK_GRAY;
            case "BLUE" -> NamedTextColor.BLUE;
            case "GREEN" -> NamedTextColor.GREEN;
            case "AQUA" -> NamedTextColor.AQUA;
            case "RED" -> NamedTextColor.RED;
            case "LIGHT_PURPLE" -> NamedTextColor.LIGHT_PURPLE;
            case "YELLOW" -> NamedTextColor.YELLOW;
            default -> NamedTextColor.WHITE;
        };
    }

    public void resetScore() {
        Objective pScores = board.getObjective("Pscore");
        if (pScores != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                pScores.getScore(player.getName()).setScore(0);
            }
        }

        Objective tScores = board.getObjective("Tscore");
        List<String> teamNames = plugin.getConfig().getStringList("Team.Names");
        for (String teamName : teamNames) {
            Team team = board.getTeam(teamName);
            if (team != null && tScores != null) {
                TextColor color = team.color();
                String entry = (color != null ? color.toString() : "") + teamName;
                tScores.getScore(entry).setScore(0);
            }
        }
    }

    public static void showScore(Scoreboard board) {
        Objective pScore = board.getObjective("Pscore");
        Objective tScore = board.getObjective("Tscore");
        if (pScore != null) {
            pScore.setDisplaySlot(DisplaySlot.BELOW_NAME);
            pScore.setDisplaySlot(DisplaySlot.PLAYER_LIST);
        }
        if (tScore != null) {
            tScore.setDisplaySlot(DisplaySlot.SIDEBAR);
        }
    }

    public static void hideScore(Scoreboard board) {
        board.clearSlot(DisplaySlot.BELOW_NAME);
        board.clearSlot(DisplaySlot.PLAYER_LIST);
        board.clearSlot(DisplaySlot.SIDEBAR);
    }

    public static void hideScore(Scoreboard board, DisplaySlot slot) {
        board.clearSlot(slot);
    }

    public void removePlayers() {
        for (Team team : board.getTeams()) {
            for (String entry : team.getEntries()) {
                team.removeEntry(entry);
            }
        }
    }
}
