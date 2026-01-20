package com.gmail.badfalcon610.frozenfight.player;

import com.gmail.badfalcon610.frozenfight.FrozenFight;
import com.gmail.badfalcon610.frozenfight.team.FFTeam;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

import java.util.Collection;

public class FFPlayer {

    public static void respawn(FrozenFight plugin, Player player, FileConfiguration config) {
        // Set invincibility
        player.setNoDamageTicks(config.getInt("Game.InvincibleTime", 20));

        // Teleport to team spawn
        FFTeam.warpToTeamSpawn(player);

        // Reset inventory
        ItemStack[] inventory = new ItemStack[36];
        int stacks = config.getInt("Game.SnowBallStacks", 2);
        for (int i = 0; i < stacks && i < 36; i++) {
            inventory[i] = new ItemStack(Material.SNOWBALL, 16);
        }
        player.getInventory().clear();
        player.getInventory().setContents(inventory);

        // Clear potion effects
        Collection<PotionEffect> potions = player.getActivePotionEffects();
        for (PotionEffect effect : potions) {
            player.removePotionEffect(effect.getType());
        }

        // Reset experience bar
        player.setExp(1.0f);
    }
}
