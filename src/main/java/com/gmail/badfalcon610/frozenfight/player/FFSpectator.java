package com.gmail.badfalcon610.frozenfight.player;

import com.gmail.badfalcon610.frozenfight.FrozenFight;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;

import java.util.List;

public class FFSpectator {

    private final FrozenFight plugin;

    public FFSpectator(FrozenFight plugin) {
        this.plugin = plugin;
    }

    public void setSpectate(Player player) {
        player.setAllowFlight(true);
        player.setFlying(true);
        player.getInventory().clear();
        player.setCanPickupItems(false);
        player.setFlySpeed(0.7F);

        if (plugin.getConfig().contains("Spectator.Height")) {
            Location location = player.getLocation();
            location.setY(plugin.getConfig().getInt("Spectator.Height"));
            player.teleport(location);
        }

        player.setMetadata("spectating", new FixedMetadataValue(plugin, true));
    }

    public void removeSpectate(Player player) {
        player.setFlySpeed(0.2F);
        player.setAllowFlight(false);
        player.setFlying(false);
        player.setCanPickupItems(true);
        player.removeMetadata("spectating", plugin);
    }

    public boolean addSpectator(String playerName) {
        FileConfiguration config = plugin.getConfig();
        List<String> spectators = config.getStringList("Spectator.List");

        if (!isSpectator(playerName)) {
            spectators.add(playerName);
            config.set("Spectator.List", spectators);
            plugin.saveConfig();
            return true;
        }
        return false;
    }

    public boolean removeSpectator(String playerName) {
        FileConfiguration config = plugin.getConfig();
        List<String> spectators = config.getStringList("Spectator.List");

        if (isSpectator(playerName)) {
            spectators.remove(playerName);
            config.set("Spectator.List", spectators);
            plugin.saveConfig();
            return true;
        }
        return false;
    }

    public boolean isSpectator(String playerName) {
        FileConfiguration config = plugin.getConfig();
        List<String> spectators = config.getStringList("Spectator.List");
        return spectators.contains(playerName);
    }

    public static boolean isSpectating(Player player) {
        return player.hasMetadata("spectating");
    }
}
