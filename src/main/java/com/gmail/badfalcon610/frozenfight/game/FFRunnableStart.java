package com.gmail.badfalcon610.frozenfight.game;

import com.gmail.badfalcon610.frozenfight.FrozenFight;
import com.gmail.badfalcon610.frozenfight.player.FFSpectator;
import com.gmail.badfalcon610.frozenfight.team.FFTeam;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

public class FFRunnableStart extends BukkitRunnable {

    private final FrozenFight plugin;
    private final FFSpectator spec;
    private final Collection<? extends Player> players;

    public FFRunnableStart(FrozenFight plugin) {
        this.plugin = plugin;
        this.spec = new FFSpectator(plugin);
        this.players = Bukkit.getOnlinePlayers();
    }

    @Override
    public void run() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, 4);
        }
        Bukkit.broadcast(FrozenFight.prefixedMessage("Game started!"));

        List<String> teamNames = plugin.getConfig().getStringList("Team.Names");
        HashMap<String, ItemStack[]> armors = new HashMap<>();

        for (String teamName : teamNames) {
            String configArmorType = plugin.getConfig().getString(teamName + ".Armor", "IRON");

            // Handle old config format (GOLD -> GOLDEN)
            if (configArmorType.equals("GOLD")) {
                configArmorType = "GOLDEN";
            }

            ItemStack[] armor = new ItemStack[4];
            armor[0] = new ItemStack(Material.valueOf(configArmorType + "_BOOTS"));
            armor[1] = new ItemStack(Material.valueOf(configArmorType + "_LEGGINGS"));
            armor[2] = new ItemStack(Material.valueOf(configArmorType + "_CHESTPLATE"));
            armor[3] = new ItemStack(Material.valueOf(configArmorType + "_HELMET"));
            armors.put(teamName, armor);
        }

        FFTeam.setArmors(armors);

        ItemStack[] inventory = new ItemStack[36];
        int snowballStacks = plugin.getConfig().getInt("Game.SnowBallStacks", 2);
        for (int i = 0; i < snowballStacks && i < 36; i++) {
            inventory[i] = new ItemStack(Material.SNOWBALL, 16);
        }

        Bukkit.getWorlds().get(0).removeMetadata("ready", plugin);

        double specHeight = plugin.getConfig().getDouble("Spectator.Height", 20);

        for (Player player : players) {
            if (!FFSpectator.isSpectating(player)) {
                player.setLevel(0);
                String teamName = player.getMetadata("TeamName").get(0).asString();
                player.getInventory().clear();
                player.getInventory().setArmorContents(armors.get(teamName));
                player.getInventory().setContents(inventory.clone());
                player.setWalkSpeed(0.2F);
            } else {
                Location loc = player.getLocation();
                if (loc.getY() < specHeight) {
                    loc.setY(specHeight);
                    player.teleport(loc);
                }
            }
        }

        for (Player player : players) {
            if (!spec.isSpectator(player.getName())) {
                for (Player player2 : players) {
                    if (!FFSpectator.isSpectating(player2)) {
                        player.showPlayer(plugin, player2);
                    }
                }
            }
        }

        Bukkit.getWorlds().get(0).setMetadata("ingame", new FixedMetadataValue(plugin, true));
        long startTime = new Date().getTime();
        Bukkit.getWorlds().get(0).setMetadata("gameStart", new FixedMetadataValue(plugin, startTime));
    }
}
