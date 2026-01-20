package com.gmail.badfalcon610.frozenfight.team;

import com.gmail.badfalcon610.frozenfight.FrozenFight;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.*;

public class FFTeam {

    private final FrozenFight plugin;
    private static HashMap<String, ItemStack[]> armors = new HashMap<>();

    public FFTeam(FrozenFight plugin) {
        this.plugin = plugin;
    }

    public static HashMap<String, ItemStack[]> getArmors() {
        return armors;
    }

    public static void setArmors(HashMap<String, ItemStack[]> newArmors) {
        armors = newArmors;
    }

    public void joinTeam(Player player, String teamName) {
        Scoreboard board = plugin.getBoard();
        player.setScoreboard(board);

        Team team = board.getTeam(teamName);
        if (team == null) return;

        team.addEntry(player.getName());
        player.setMetadata("TeamName", new FixedMetadataValue(plugin, teamName));

        player.sendMessage(FrozenFight.prefixedMessage("You joined team " + teamName));

        var pScore = board.getObjective("Pscore");
        if (pScore != null) {
            pScore.getScore(player.getName()).setScore(0);
        }
    }

    public void joinRandomTeam(Player player) {
        List<String> spectatorList = plugin.getConfig().getStringList("Spectator.List");
        Scoreboard board = plugin.getBoard();
        player.setScoreboard(board);

        if (spectatorList.contains(player.getName())) {
            player.sendMessage(FrozenFight.prefixedMessage("You are a spectator"));
            return;
        }

        List<String> teamNames = plugin.getConfig().getStringList("Team.Names");
        List<Integer> teamSizes = new ArrayList<>();

        for (String name : teamNames) {
            Team team = board.getTeam(name);
            teamSizes.add(team != null ? team.getSize() : 0);
        }

        int minSize = Collections.min(teamSizes);

        List<String> smallestTeams = new ArrayList<>();
        for (int i = 0; i < teamNames.size(); i++) {
            if (teamSizes.get(i) == minSize) {
                smallestTeams.add(teamNames.get(i));
            }
        }

        String selectedTeam = smallestTeams.get(new Random().nextInt(smallestTeams.size()));
        Team team = board.getTeam(selectedTeam);

        if (team != null) {
            team.addEntry(player.getName());
            player.setMetadata("TeamName", new FixedMetadataValue(plugin, selectedTeam));
            player.sendMessage(FrozenFight.prefixedMessage("You joined team " + selectedTeam));

            var pScore = board.getObjective("Pscore");
            if (pScore != null) {
                pScore.getScore(player.getName()).setScore(0);
            }

            World world = Bukkit.getWorlds().get(0);
            double spawnX = world.getMetadata(selectedTeam + "Resx").get(0).asDouble();
            double spawnY = world.getMetadata(selectedTeam + "Resy").get(0).asDouble();
            double spawnZ = world.getMetadata(selectedTeam + "Resz").get(0).asDouble();
            float spawnYaw = world.getMetadata(selectedTeam + "Resyaw").get(0).asFloat();
            Location respawn = new Location(world, spawnX, spawnY + 1, spawnZ, spawnYaw, 0);
            player.setMetadata("res", new FixedMetadataValue(plugin, respawn));
        }
    }

    public static void warpToTeamSpawn(Player player) {
        if (!player.hasMetadata("TeamName")) return;

        World world = player.getWorld();
        String teamName = player.getMetadata("TeamName").get(0).asString();

        if (!world.hasMetadata(teamName + "Resx")) return;

        double spawnX = world.getMetadata(teamName + "Resx").get(0).asDouble();
        double spawnY = world.getMetadata(teamName + "Resy").get(0).asDouble();
        double spawnZ = world.getMetadata(teamName + "Resz").get(0).asDouble();
        float spawnYaw = world.getMetadata(teamName + "Resyaw").get(0).asFloat();

        Location respawn = new Location(world, spawnX, spawnY + 1, spawnZ, spawnYaw, 0);
        player.teleport(respawn);
    }
}
