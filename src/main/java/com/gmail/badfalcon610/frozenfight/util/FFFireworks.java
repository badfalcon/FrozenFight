package com.gmail.badfalcon610.frozenfight.util;

import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Random;

public class FFFireworks extends BukkitRunnable {

    private static final FireworkEffect.Type[] TYPES = {
            FireworkEffect.Type.BALL,
            FireworkEffect.Type.BALL_LARGE,
            FireworkEffect.Type.BURST,
            FireworkEffect.Type.CREEPER,
            FireworkEffect.Type.STAR
    };

    private static final Random RANDOM = new Random();

    private final Player player;
    private int times;

    public FFFireworks(Player player, int times) {
        this.player = player;
        this.times = times;
    }

    @Override
    public void run() {
        if (!player.isOnline()) {
            cancel();
            return;
        }

        Location loc = player.getLocation();
        Firework firework = loc.getWorld().spawn(loc, Firework.class);
        FireworkMeta meta = firework.getFireworkMeta();
        FireworkEffect.Builder effect = FireworkEffect.builder();

        effect.with(TYPES[RANDOM.nextInt(TYPES.length)]);
        effect.withColor(getRandomColors(1 + RANDOM.nextInt(5)));
        effect.withFade(getRandomColors(1 + RANDOM.nextInt(3)));
        effect.flicker(RANDOM.nextBoolean());
        effect.trail(RANDOM.nextBoolean());

        meta.setPower(1 + RANDOM.nextInt(4));
        meta.addEffect(effect.build());
        firework.setFireworkMeta(meta);

        times--;
        if (times <= 0) {
            cancel();
        }
    }

    private Color[] getRandomColors(int length) {
        Color[] colors = new Color[length];
        for (int i = 0; i < length; i++) {
            colors[i] = Color.fromBGR(RANDOM.nextInt(1 << 24));
        }
        return colors;
    }
}
