package com.gmail.badfalcon610.frozenfight.item;

import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.Random;

public class SpawnItem extends BukkitRunnable {

    private static final FireworkEffect.Type[] TYPES = {
            FireworkEffect.Type.BALL,
            FireworkEffect.Type.BALL_LARGE,
            FireworkEffect.Type.BURST,
            FireworkEffect.Type.CREEPER,
            FireworkEffect.Type.STAR
    };

    private static final Random RANDOM = new Random();

    private final World world;
    private final Location location;
    private final ItemStack itemStack;

    public SpawnItem(World world, Location location, ItemStack itemStack) {
        this.world = world;
        this.location = location;
        this.itemStack = itemStack;
    }

    @Override
    public void run() {
        Item item = world.dropItem(location, itemStack);

        // Create firework
        Firework firework = location.getWorld().spawn(location, Firework.class);
        FireworkMeta meta = firework.getFireworkMeta();
        FireworkEffect.Builder effect = FireworkEffect.builder();

        // Random shape
        effect.with(TYPES[RANDOM.nextInt(TYPES.length)]);

        // Random colors
        effect.withColor(getRandomColors(1 + RANDOM.nextInt(5)));
        effect.withFade(getRandomColors(1 + RANDOM.nextInt(3)));

        // Random effects
        effect.flicker(RANDOM.nextBoolean());
        effect.trail(RANDOM.nextBoolean());

        // Random power
        meta.setPower(1 + RANDOM.nextInt(4));
        meta.addEffect(effect.build());
        firework.setFireworkMeta(meta);

        item.setVelocity(new Vector(0, 0, 0));
    }

    private Color[] getRandomColors(int length) {
        Color[] colors = new Color[length];
        for (int i = 0; i < length; i++) {
            colors[i] = Color.fromBGR(RANDOM.nextInt(1 << 24));
        }
        return colors;
    }
}
