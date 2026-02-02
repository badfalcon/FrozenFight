package com.gmail.badfalcon610.frozenfight.listener;

import com.gmail.badfalcon610.frozenfight.FrozenFight;
import com.gmail.badfalcon610.frozenfight.game.FFRunnableFinish;
import com.gmail.badfalcon610.frozenfight.player.FFLobby;
import com.gmail.badfalcon610.frozenfight.player.FFPlayer;
import com.gmail.badfalcon610.frozenfight.player.FFSpectator;
import com.gmail.badfalcon610.frozenfight.scoreboard.FFScoreboard;
import com.gmail.badfalcon610.frozenfight.team.FFTeam;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.*;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

public class FFListener implements Listener {

    private final FrozenFight plugin;
    private final FFSpectator spec;
    private final World world;
    private FileConfiguration config;

    public FFListener(FrozenFight plugin) {
        this.plugin = plugin;
        this.spec = new FFSpectator(plugin);
        this.world = Bukkit.getWorlds().get(0);
    }

    @EventHandler
    public void onPluginEnable(PluginEnableEvent event) {
        if (!event.getPlugin().equals(plugin)) return;

        config = plugin.getConfig();
        List<String> missing = new ArrayList<>();

        if (world.hasMetadata("ingame")) {
            new FFRunnableFinish(plugin).run();
        }

        int teams = config.getStringList("Team.Names").size();
        if (teams < 2) {
            missing.add((2 - teams) + " more team(s)");
        }

        if (config.contains("lobby")) {
            Vector lobby = config.getVector("lobby");
            float lobbyYaw = config.getFloatList("lobbyyaw").get(0);
            new FFLobby(plugin).setLobby(lobby, lobbyYaw);
        } else {
            missing.add("lobby location");
        }

        List<String> teamNames = config.getStringList("Team.Names");
        for (String teamName : teamNames) {
            if (config.getString("Mode", "random").equals("premade")) {
                if (!config.contains(teamName + ".Members")) {
                    config.set(teamName + ".Members", List.of());
                }
            }

            if (config.contains(teamName + ".Respawn")) {
                Vector respawn = config.getVector(teamName + ".Respawn");
                float yaw = config.getFloatList(teamName + ".RespawnYaw").get(0);
                world.setMetadata(teamName + "Resx", new FixedMetadataValue(plugin, respawn.getX()));
                world.setMetadata(teamName + "Resy", new FixedMetadataValue(plugin, respawn.getY()));
                world.setMetadata(teamName + "Resz", new FixedMetadataValue(plugin, respawn.getZ()));
                world.setMetadata(teamName + "Resyaw", new FixedMetadataValue(plugin, yaw));
                world.setMetadata(teamName + "Set", new FixedMetadataValue(plugin, true));
            } else {
                missing.add(teamName + " spawn point");
            }
        }

        if (!missing.isEmpty()) {
            plugin.getLogger().info("To start game, please set: " + String.join(", ", missing));
        } else {
            plugin.getLogger().info("Game is ready to start!");
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.setScoreboard(plugin.getBoard());
        }
    }

    @EventHandler
    public void onAsyncPlayerPreLogin(AsyncPlayerPreLoginEvent e) {
        if (world.hasMetadata("ready")) {
            e.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    Component.text("Please wait for game to start...").color(NamedTextColor.RED));
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        if (world.hasMetadata("ingame")) {
            if (world.hasMetadata("gameStart")) {
                long gameStartTime = world.getMetadata("gameStart").get(0).asLong();
                if (player.getLastPlayed() < gameStartTime) {
                    if (config.getString("Mode", "random").equals("premade")) {
                        player.removeMetadata("TeamName", plugin);
                        player.sendMessage(FrozenFight.prefixedMessage("Please wait for current game to end"));
                        player.setScoreboard(plugin.getBoard());
                        spec.setSpectate(player);
                        for (Player other : Bukkit.getOnlinePlayers()) {
                            if (!FFSpectator.isSpectating(other)) {
                                other.hidePlayer(plugin, player);
                            }
                        }
                    } else {
                        new FFTeam(plugin).joinRandomTeam(player);
                        player.getInventory().setArmorContents(
                                FFTeam.getArmors().get(player.getMetadata("TeamName").get(0).asString()));
                        FFPlayer.respawn(plugin, player, config);
                    }
                } else {
                    FFPlayer.respawn(plugin, player, config);
                }
            }
        } else {
            if (FFSpectator.isSpectating(player)) {
                new FFSpectator(plugin).removeSpectate(player);
            }

            player.removeMetadata("TeamName", plugin);
            new FFLobby(plugin).warpLobby(player);
        }
    }

    @EventHandler
    public void onAsyncChat(AsyncChatEvent event) {
        if (world.hasMetadata("ingame") || world.hasMetadata("ready")) {
            Player p = event.getPlayer();
            if (!p.hasMetadata("TeamName")) return;

            Component originalMessage = event.originalMessage();
            event.setCancelled(true);

            String teamName = p.getMetadata("TeamName").get(0).asString();
            Team team = plugin.getBoard().getTeam(teamName);
            if (team == null) return;

            TextColor teamColor = team.color();

            Component chatMessage = Component.text("[Team] ")
                    .color(NamedTextColor.GRAY)
                    .append(Component.text("<" + p.getName() + "> ").color(teamColor != null ? teamColor : NamedTextColor.WHITE))
                    .append(originalMessage.color(NamedTextColor.WHITE));

            for (String entry : team.getEntries()) {
                Player teammate = Bukkit.getPlayer(entry);
                if (teammate != null && teammate.isOnline()) {
                    teammate.sendMessage(chatMessage);
                }
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        // Handle player quit if needed
    }

    @EventHandler
    void onCreatureSpawn(CreatureSpawnEvent e) {
        if (e.getSpawnReason() != SpawnReason.CUSTOM) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onHangingBreakByEntity(HangingBreakByEntityEvent event) {
        event.setCancelled(true);
    }

    @EventHandler
    void onEntityCombust(EntityCombustEvent e) {
        e.setCancelled(true);
    }

    @EventHandler
    public void onPlayerGameModeChange(PlayerGameModeChangeEvent event) {
        if (world.hasMetadata("ingame")) {
            Player player = event.getPlayer();
            if (!FFSpectator.isSpectating(player)) {
                event.setCancelled(true);
                player.sendMessage(FrozenFight.prefixedMessage("Cannot change gamemode during game", NamedTextColor.RED));
            }
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();

        if (world.hasMetadata("ready")) {
            event.setCancelled(true);
        } else if (world.hasMetadata("ingame")) {
            if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                if (event.getMaterial() == Material.SNOWBALL) {
                    if (player.hasMetadata("TripleShot")) {
                        tripleShot(player);
                    }
                } else if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                    Material m = event.getClickedBlock() != null ? event.getClickedBlock().getType() : Material.AIR;
                    if (m != Material.OAK_BUTTON && m != Material.STONE_BUTTON &&
                            m != Material.BIRCH_BUTTON && m != Material.SPRUCE_BUTTON &&
                            m != Material.JUNGLE_BUTTON && m != Material.ACACIA_BUTTON &&
                            m != Material.DARK_OAK_BUTTON && m != Material.CRIMSON_BUTTON &&
                            m != Material.WARPED_BUTTON && m != Material.MANGROVE_BUTTON &&
                            m != Material.CHERRY_BUTTON && m != Material.BAMBOO_BUTTON) {
                        event.setCancelled(true);
                    }
                }
            } else if (event.getAction() == Action.PHYSICAL) {
                Material m = event.getClickedBlock() != null ? event.getClickedBlock().getType() : Material.AIR;
                if (m != Material.STONE_PRESSURE_PLATE && m != Material.OAK_PRESSURE_PLATE &&
                        m != Material.BIRCH_PRESSURE_PLATE && m != Material.SPRUCE_PRESSURE_PLATE &&
                        m != Material.JUNGLE_PRESSURE_PLATE && m != Material.ACACIA_PRESSURE_PLATE &&
                        m != Material.DARK_OAK_PRESSURE_PLATE && m != Material.CRIMSON_PRESSURE_PLATE &&
                        m != Material.WARPED_PRESSURE_PLATE && m != Material.MANGROVE_PRESSURE_PLATE &&
                        m != Material.CHERRY_PRESSURE_PLATE && m != Material.BAMBOO_PRESSURE_PLATE &&
                        m != Material.LIGHT_WEIGHTED_PRESSURE_PLATE && m != Material.HEAVY_WEIGHTED_PRESSURE_PLATE) {
                    event.setCancelled(true);
                }
            } else {
                event.setCancelled(true);
            }
        } else {
            if (player.isOp()) {
                if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                    Material locationItem = Material.getMaterial(
                            plugin.getConfig().getString("LocationItem", "WOODEN_SHOVEL"));
                    if (locationItem != null &&
                            player.getInventory().getItemInMainHand().getType() == locationItem) {
                        Location loc = event.getClickedBlock().getLocation();
                        if (loc != null) {
                            player.setMetadata("Locx", new FixedMetadataValue(plugin, loc.getBlockX() + 0.5));
                            player.setMetadata("Locy", new FixedMetadataValue(plugin, loc.getBlockY()));
                            player.setMetadata("Locz", new FixedMetadataValue(plugin, loc.getBlockZ() + 0.5));
                            player.setMetadata("Locyaw", new FixedMetadataValue(plugin, convertYaw(player.getLocation().getYaw())));
                            player.setMetadata("Location", new FixedMetadataValue(plugin, true));
                            player.sendMessage(FrozenFight.prefixedMessage("Recorded: " +
                                    (loc.getBlockX() + 0.5) + ", " + loc.getBlockY() + ", " + (loc.getBlockZ() + 0.5)));
                        }
                    }
                }
            } else {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    void onInventoryClick(InventoryClickEvent e) {
        if (world.hasMetadata("ingame")) {
            if (e.getRawSlot() >= 5 && e.getRawSlot() <= 8) {
                e.setCancelled(true);
            }

            if (e.getCurrentItem() != null) {
                ItemStack item = e.getCurrentItem();
                if (item.getType() != Material.SNOWBALL && item.getType() != Material.AIR) {
                    e.setCancelled(true);
                }
            }
        }
    }

    @EventHandler
    public void onEntityPickupItem(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!world.hasMetadata("ingame")) return;

        Item item = event.getItem();

        if (item.getItemStack().hasItemMeta() && item.getItemStack().getItemMeta().hasDisplayName()) {
            Component displayNameComponent = item.getItemStack().getItemMeta().displayName();
            String displayName = displayNameComponent != null
                    ? PlainTextComponentSerializer.plainText().serialize(displayNameComponent) : "";

            switch (displayName) {
                case "TripleShot" -> {
                    item.remove();
                    event.setCancelled(true);
                    player.setMetadata("TripleShot", new FixedMetadataValue(plugin, true));
                    Bukkit.broadcast(FrozenFight.prefixedMessage(player.getName() + " got Triple Shot!"));
                    int dur = plugin.getConfig().getInt("Item.TripleShot.Duration");
                    new DeleteBuff("TripleShot", player).runTaskLater(plugin, 20L * dur);
                }
                case "Invisible" -> {
                    item.remove();
                    event.setCancelled(true);
                    ItemStack[] armor = player.getInventory().getArmorContents();
                    player.getInventory().setArmorContents(new ItemStack[4]);
                    player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 200, 1));
                    player.setMetadata("Invisible", new FixedMetadataValue(plugin, true));
                    Bukkit.broadcast(FrozenFight.prefixedMessage(player.getName() + " became invisible!"));
                    int dur = plugin.getConfig().getInt("Item.Invisible.Duration");
                    new DeleteBuff("Invisible", player).runTaskLater(plugin, 20L * dur);
                    new SetArmor(player, armor).runTaskLater(plugin, 20L * dur);
                }
                case "SpeedUp" -> {
                    item.remove();
                    event.setCancelled(true);
                    player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 200, 1));
                    player.setMetadata("SpeedUp", new FixedMetadataValue(plugin, true));
                    Bukkit.broadcast(FrozenFight.prefixedMessage(player.getName() + " got speed boost!"));
                    int dur = plugin.getConfig().getInt("Item.SpeedUp.Duration");
                    new DeleteBuff("SpeedUp", player).runTaskLater(plugin, 20L * dur);
                }
                case "SpawnCannon" -> {
                    item.remove();
                    event.setCancelled(true);
                    int dur = plugin.getConfig().getInt("Item.SpawnCannon.Duration");
                    new SpawnCannon(player, dur / 2).runTaskTimer(plugin, 0, 40);
                    Bukkit.broadcast(FrozenFight.prefixedMessage(player.getName() + " spawned a cannon!"));
                }
                default -> event.setCancelled(true);
            }
        } else {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onEntityTargetLivingEntity(EntityTargetLivingEntityEvent event) {
        event.setCancelled(true);
    }

    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        if (world.hasMetadata("ingame")) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onWeatherChange(WeatherChangeEvent event) {
        event.setCancelled(true);
    }

    @EventHandler
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        event.setFoodLevel(18);
    }

    @EventHandler
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player &&
                event.getCause() != EntityDamageEvent.DamageCause.PROJECTILE) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();

        if (world.hasMetadata("ready")) {
            if (!FFSpectator.isSpectating(player) && player.hasMetadata("TeamName")) {
                String teamName = player.getMetadata("TeamName").get(0).asString();
                double spawnX = world.getMetadata(teamName + "Resx").get(0).asDouble();
                double spawnY = world.getMetadata(teamName + "Resy").get(0).asDouble();
                double spawnZ = world.getMetadata(teamName + "Resz").get(0).asDouble();
                float spawnYaw = world.getMetadata(teamName + "Resyaw").get(0).asFloat();
                Location respawn = new Location(world, spawnX, spawnY + 1, spawnZ, spawnYaw, 0);

                if (event.getTo() != null && event.getTo().getY() != respawn.getY()) {
                    player.teleport(respawn);
                }
            }
        } else if (FFSpectator.isSpectating(player)) {
            int specHeight = plugin.getConfig().getInt("Spectator.Height");
            if (event.getTo() != null && event.getTo().getY() < specHeight) {
                Location loc = player.getLocation();
                loc.setY(specHeight + 5);
                player.teleport(loc);
                player.setFlying(true);
                player.sendMessage(FrozenFight.prefixedMessage("Cannot go below spectator height", NamedTextColor.RED));
            }
        }
    }

    @EventHandler
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        // Keep projectile velocity as is
    }

    @EventHandler
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK) {
            event.setCancelled(true);
        } else if (event.getDamager().getType() == EntityType.SNOWBALL) {
            if (world.hasMetadata("ingame") && event.getEntity().getType() == EntityType.PLAYER) {
                Projectile projectile = (Projectile) event.getDamager();
                if (projectile.getShooter() == null) return;

                Player shooter = null;
                if (projectile.getShooter() instanceof Skeleton skeleton) {
                    if (skeleton.hasMetadata("owner")) {
                        shooter = Bukkit.getPlayer(skeleton.getMetadata("owner").get(0).asString());
                    }
                } else if (projectile.getShooter() instanceof Player) {
                    shooter = (Player) projectile.getShooter();
                }

                if (shooter == null) return;

                Player hitPlayer = (Player) event.getEntity();

                if (!FFSpectator.isSpectating(hitPlayer) && hitPlayer.getNoDamageTicks() == 0) {
                    if (!hitPlayer.hasMetadata("TeamName") || !shooter.hasMetadata("TeamName")) return;

                    String hitTeamName = hitPlayer.getMetadata("TeamName").get(0).asString();
                    String shooterTeamName = shooter.getMetadata("TeamName").get(0).asString();

                    if (!shooterTeamName.equals(hitTeamName)) {
                        event.setCancelled(true);

                        // Snow particle effect
                        world.spawnParticle(Particle.BLOCK, hitPlayer.getEyeLocation(), 30,
                                0.3, 0.3, 0.3, 0.1, Material.SNOW_BLOCK.createBlockData());

                        FFPlayer.respawn(plugin, hitPlayer, config);

                        Scoreboard board = plugin.getBoard();
                        Team shooterTeam = board.getTeam(shooterTeamName);
                        Team hitTeam = board.getTeam(hitTeamName);

                        Objective pScore = board.getObjective("Pscore");
                        Objective tScore = board.getObjective("Tscore");

                        if (pScore != null) {
                            Score personalScore = pScore.getScore(shooter.getName());
                            personalScore.setScore(personalScore.getScore() + 1);
                        }

                        if (tScore != null && shooterTeam != null) {
                            TextColor color = shooterTeam.color();
                            String entry = (color != null ? color.toString() : "") + shooterTeamName;
                            Score teamScore = tScore.getScore(entry);
                            teamScore.setScore(teamScore.getScore() + 1);
                        }

                        shooter.playSound(shooter.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
                        hitPlayer.playSound(hitPlayer.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1, 1);

                        shooter.giveExpLevels(1);

                        TextColor shooterColor = shooterTeam != null ? shooterTeam.color() : NamedTextColor.WHITE;
                        TextColor hitColor = hitTeam != null ? hitTeam.color() : NamedTextColor.WHITE;

                        Component hitMessage = FrozenFight.prefix()
                                .append(Component.text(shooterTeamName + " +1pt! ").color(shooterColor))
                                .append(Component.text("(").color(NamedTextColor.GRAY))
                                .append(Component.text(shooter.getName()).color(shooterColor))
                                .append(Component.text(" -> ").color(NamedTextColor.GRAY))
                                .append(Component.text(hitPlayer.getName()).color(hitColor))
                                .append(Component.text(")").color(NamedTextColor.GRAY));

                        hitPlayer.sendMessage(hitMessage);
                        shooter.sendMessage(hitMessage);
                    } else {
                        event.setCancelled(true);
                    }
                } else {
                    event.setCancelled(true);
                }
            } else {
                event.setCancelled(true);
            }
        }
    }

    private void tripleShot(Player p) {
        spawnSnowball(p, Math.PI / 12, 1.5);
        spawnSnowball(p, -Math.PI / 12, 1.5);
    }

    private void spawnSnowball(Player p, double angle, double speed) {
        Vector v = p.getEyeLocation().getDirection();
        Location l = p.getEyeLocation();

        v = rotate(v, angle);
        Snowball ball = l.getWorld().spawn(l, Snowball.class);
        ball.setShooter(p);
        ball.setVelocity(v.multiply(speed));
    }

    private Vector rotate(Vector v, double rotate) {
        double x = v.getX();
        double y = v.getY();
        double z = v.getZ();

        double sin = Math.sin(rotate);
        double cos = Math.cos(rotate);

        Vector vnew = new Vector(x * cos - z * sin, y, x * sin + z * cos);
        vnew.normalize();
        return vnew;
    }

    private float convertYaw(float yaw) {
        if (-135 < yaw && yaw <= -45) return -90;
        else if (-45 < yaw && yaw <= 45) return 0;
        else if (45 < yaw && yaw <= 135) return 90;
        else return 180;
    }

    private class SetArmor extends BukkitRunnable {
        private final Player player;
        private final ItemStack[] armor;

        public SetArmor(Player p, ItemStack[] a) {
            player = p;
            armor = a;
        }

        @Override
        public void run() {
            if (player.isOnline()) {
                player.getInventory().setArmorContents(armor);
            }
        }
    }

    private class DeleteBuff extends BukkitRunnable {
        private final Player player;
        private final String name;

        public DeleteBuff(String name, Player p) {
            this.name = name;
            player = p;
        }

        @Override
        public void run() {
            if (player.isOnline()) {
                player.removeMetadata(name, plugin);
            }
        }
    }

    private class SpawnCannon extends BukkitRunnable {
        private int health;
        private final Location loc;
        private final Skeleton cannon;
        private final Player shooter;

        public SpawnCannon(Player p, int health) {
            loc = p.getLocation();
            shooter = p;
            cannon = (Skeleton) loc.getWorld().spawnEntity(loc, EntityType.SKELETON);
            cannon.setMetadata("owner", new FixedMetadataValue(plugin, shooter.getName()));
            cannon.setRemoveWhenFarAway(false);
            cannon.setCustomNameVisible(true);
            cannon.customName(Component.text("Turret").color(NamedTextColor.GOLD));
            cannon.setNoDamageTicks(Integer.MAX_VALUE);
            cannon.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, Integer.MAX_VALUE, 100), true);
            this.health = health;
        }

        @Override
        public void run() {
            List<Entity> entities = cannon.getNearbyEntities(16, 16, 16);
            String ownerTeamName = shooter.getMetadata("TeamName").get(0).asString();

            Player nearestEnemy = null;
            double nearestDistance = Double.MAX_VALUE;

            for (Entity entity : entities) {
                if (entity.getType() == EntityType.PLAYER) {
                    Player p = (Player) entity;
                    if (!p.hasMetadata("TeamName")) continue;
                    String targetTeamName = p.getMetadata("TeamName").get(0).asString();
                    double d = cannon.getLocation().distance(entity.getLocation());
                    if (d < nearestDistance && !ownerTeamName.equals(targetTeamName)) {
                        nearestEnemy = p;
                        nearestDistance = d;
                    }
                }
            }

            if (nearestEnemy != null) {
                Location locA = cannon.getEyeLocation();
                Location locB = nearestEnemy.getEyeLocation();

                Vector direction = locB.toVector().subtract(locA.toVector()).normalize();

                Snowball ball = world.spawn(locA, Snowball.class);
                ball.setShooter(cannon);
                ball.setVelocity(direction.multiply(1.5));
            }

            health--;
            if (health <= 0) {
                cannon.remove();
                cancel();
            }
        }
    }
}
