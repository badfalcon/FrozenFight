package com.gmail.badfalcon610.frozenfight.util;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.scheduler.BukkitRunnable;

public class FFHitParticle extends BukkitRunnable {

    private final Location location;
    private final World world;
    private int times;

    public FFHitParticle(Location location, int times) {
        this.location = location;
        this.world = location.getWorld();
        this.times = times;
    }

    @Override
    public void run() {
        // Spawn snow block particles
        world.spawnParticle(Particle.BLOCK, location, 30,
                0.3, 0.3, 0.3, 0.1, Material.SNOW_BLOCK.createBlockData());

        // Small explosion effect (no damage)
        world.createExplosion(location, 0, false, false);

        times--;
        if (times <= 0) {
            cancel();
        }
    }
}
