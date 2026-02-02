package com.gmail.badfalcon610.frozenfight.item;

import com.gmail.badfalcon610.frozenfight.FrozenFight;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

public class FFSpawnItems extends BukkitRunnable {

    private final FrozenFight plugin;
    private static List<BukkitTask> spawnItems = new ArrayList<>();

    public FFSpawnItems(FrozenFight plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        World world = plugin.getServer().getWorlds().get(0);
        FileConfiguration config = plugin.getConfig();

        FFItem[] itemTypes = FFItem.values();
        spawnItems = new ArrayList<>();

        for (FFItem item : itemTypes) {
            String itemName = item.name();
            boolean itemActive = config.getBoolean("Item." + itemName + ".Active");

            if (itemActive) {
                int itemNum = config.getInt("Item." + itemName + ".Numbers");

                for (int i = 1; i <= itemNum; i++) {
                    ItemStack itemStack = config.getItemStack("Item." + itemName + ".Item");
                    if (itemStack == null) continue;

                    ItemMeta itemMeta = itemStack.getItemMeta();
                    if (itemMeta != null) {
                        itemMeta.displayName(Component.text(itemName));
                        itemStack.setItemMeta(itemMeta);
                    }

                    Vector locationVector = config.getVector("Item." + itemName + ".num" + i + ".Spawn");
                    if (locationVector == null) continue;

                    Location itemLocation = new Location(world,
                            locationVector.getX(), locationVector.getY(), locationVector.getZ());
                    int itemAppearTime = config.getInt("Item." + itemName + ".num" + i + ".SpawnTime");

                    spawnItems.add(new SpawnItem(world, itemLocation, itemStack)
                            .runTaskLater(plugin, 20L * 60 * itemAppearTime));
                }
            }
        }
    }

    @Override
    public void cancel() {
        for (BukkitTask task : spawnItems) {
            Bukkit.getScheduler().cancelTask(task.getTaskId());
        }
        super.cancel();
    }
}
