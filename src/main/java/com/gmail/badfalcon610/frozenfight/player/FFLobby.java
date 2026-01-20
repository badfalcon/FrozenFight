package com.gmail.badfalcon610.frozenfight.player;

import com.gmail.badfalcon610.frozenfight.FrozenFight;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.util.Vector;

public class FFLobby {

    private final FrozenFight plugin;
    private final World world;

    public FFLobby(FrozenFight plugin) {
        this.plugin = plugin;
        this.world = Bukkit.getWorlds().get(0);
    }

    public void warpLobby(Player player) {
        if (world.hasMetadata("lobbyset")) {
            double lobbyX = world.getMetadata("lobbyresx").get(0).asDouble();
            double lobbyY = world.getMetadata("lobbyresy").get(0).asDouble();
            double lobbyZ = world.getMetadata("lobbyresz").get(0).asDouble();
            float lobbyYaw = world.getMetadata("lobbyyaw").get(0).asFloat();

            Location lobby = new Location(world, lobbyX, lobbyY + 1, lobbyZ, lobbyYaw, 0);
            player.teleport(lobby);
            player.sendMessage(FrozenFight.prefixedMessage("Teleported to lobby"));
        } else {
            plugin.getLogger().warning("Lobby not set!");
            player.sendMessage(FrozenFight.prefixedMessage("Lobby not configured", NamedTextColor.RED));
        }
    }

    public void setLobby(Vector place, float yaw) {
        world.setMetadata("lobbyresx", new FixedMetadataValue(plugin, place.getX()));
        world.setMetadata("lobbyresy", new FixedMetadataValue(plugin, place.getY()));
        world.setMetadata("lobbyresz", new FixedMetadataValue(plugin, place.getZ()));
        world.setMetadata("lobbyyaw", new FixedMetadataValue(plugin, yaw));
        world.setMetadata("lobbyset", new FixedMetadataValue(plugin, true));
    }
}
