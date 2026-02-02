package com.gmail.badfalcon610.frozenfight.command;

import com.gmail.badfalcon610.frozenfight.FrozenFight;
import com.gmail.badfalcon610.frozenfight.game.FFGameCountdown;
import com.gmail.badfalcon610.frozenfight.game.FFGameStartCountdown;
import com.gmail.badfalcon610.frozenfight.game.FFRunnableFinish;
import com.gmail.badfalcon610.frozenfight.game.FFRunnableStart;
import com.gmail.badfalcon610.frozenfight.item.FFItem;
import com.gmail.badfalcon610.frozenfight.item.FFSpawnItems;
import com.gmail.badfalcon610.frozenfight.player.FFLobby;
import com.gmail.badfalcon610.frozenfight.player.FFRespawn;
import com.gmail.badfalcon610.frozenfight.player.FFSpectator;
import com.gmail.badfalcon610.frozenfight.scoreboard.FFScoreboard;
import com.gmail.badfalcon610.frozenfight.team.FFTeam;
import com.gmail.badfalcon610.frozenfight.util.FFFireworks;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedList;
import java.util.List;

public class FFCommandExecutor implements CommandExecutor {

    private final FrozenFight plugin;
    private BukkitTask gameStart;
    private BukkitTask gameTimeCount;
    private BukkitTask spawnItem;
    private BukkitTask gameEnd;
    private final int count = 10;

    private final World world;

    public FFCommandExecutor(FrozenFight plugin) {
        this.plugin = plugin;
        this.world = Bukkit.getWorlds().get(0);
    }

    private boolean isInteger(String str) {
        try {
            Integer.parseInt(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private void sendToLobby(Player player) {
        new FFLobby(plugin).warpLobby(player);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd,
                             @NotNull String label, @NotNull String[] args) {
        FFSpectator spec = new FFSpectator(plugin);

        // /l - Lobby command
        if (cmd.getName().equalsIgnoreCase("l")) {
            if (sender instanceof Player player) {
                if (world.hasMetadata("ingame") || world.hasMetadata("ready")) {
                    player.sendMessage(FrozenFight.prefixedMessage("Game in progress - command unavailable", NamedTextColor.RED));
                    return true;
                }
                sendToLobby(player);
                return true;
            }
            sender.sendMessage(FrozenFight.prefixedMessage("Player not found", NamedTextColor.RED));
            return true;
        }

        // /r - Respawn command
        if (cmd.getName().equalsIgnoreCase("r")) {
            if (!(world.hasMetadata("ingame") || world.hasMetadata("ready"))) {
                sender.sendMessage(FrozenFight.prefixedMessage("Command unavailable outside of game", NamedTextColor.RED));
                return true;
            }
            if (sender instanceof Player player) {
                FileConfiguration config = plugin.getConfig();
                int delay = 5;
                player.sendMessage(FrozenFight.prefixedMessage("Respawning in " + delay + " seconds..."));
                new FFRespawn(plugin, player, config).runTaskLater(plugin, 20L * delay);
                return true;
            }
            sender.sendMessage(FrozenFight.prefixedMessage("Player not found", NamedTextColor.RED));
            return true;
        }

        // /all - All chat command
        if (cmd.getName().equalsIgnoreCase("all")) {
            if (sender instanceof Player player) {
                if (!(world.hasMetadata("ingame") || world.hasMetadata("ready"))) {
                    player.sendMessage(FrozenFight.prefixedMessage("Command unavailable outside of game", NamedTextColor.RED));
                    return true;
                }
                if (args.length == 0) {
                    player.sendMessage(FrozenFight.prefixedMessage("No message provided", NamedTextColor.RED));
                    return true;
                }

                StringBuilder message = new StringBuilder();
                for (String arg : args) {
                    message.append(arg).append(" ");
                }

                String teamName = player.getMetadata("TeamName").get(0).asString();
                Team team = plugin.getBoard().getTeam(teamName);
                TextColor teamColor = team != null ? team.color() : NamedTextColor.WHITE;

                Component chatMessage = Component.text("[All Chat] ")
                        .color(NamedTextColor.GRAY)
                        .append(Component.text("<" + player.getName() + "> ").color(teamColor))
                        .append(Component.text(message.toString().trim()).color(NamedTextColor.WHITE));

                for (Player online : Bukkit.getOnlinePlayers()) {
                    online.sendMessage(chatMessage);
                }
                return true;
            }
            sender.sendMessage(FrozenFight.prefixedMessage("Player not found", NamedTextColor.RED));
            return true;
        }

        // /ff commands
        if (cmd.getName().equalsIgnoreCase("ff")) {
            FileConfiguration config = plugin.getConfig();

            if (args.length == 0) {
                sender.sendMessage(FrozenFight.prefixedMessage("Missing parameters", NamedTextColor.RED));
                return true;
            }

            Collection<? extends Player> players = Bukkit.getOnlinePlayers();

            // help
            if (args[0].equals("help")) {
                sendHelp(sender);
                return true;
            }

            // item commands
            if (args[0].equals("item")) {
                return handleItemCommand(sender, args, config);
            }

            // ready
            if (args[0].equals("ready")) {
                return handleReadyCommand(sender, config, players, spec);
            }

            // result
            if (args[0].equals("result")) {
                return handleResultCommand(sender, players);
            }

            // set
            if (args[0].equals("set")) {
                return handleSetCommand(sender, args, config);
            }

            // spect
            if (args[0].equals("spect")) {
                return handleSpectCommand(sender, args, config, spec);
            }

            // stop
            if (args[0].equals("stop")) {
                return handleStopCommand();
            }

            // teams
            if (args[0].equals("teams")) {
                return handleTeamsCommand(sender, args, config);
            }

            // update
            if (args[0].equals("update")) {
                if (world.hasMetadata("ingame") || world.hasMetadata("ready")) {
                    sender.sendMessage(FrozenFight.prefixedMessage("Command unavailable during game", NamedTextColor.RED));
                    return false;
                }
                plugin.reloadConfig();
                sender.sendMessage(FrozenFight.prefixedMessage("Config reloaded"));
                return true;
            }

            sender.sendMessage(FrozenFight.prefixedMessage("Unknown command", NamedTextColor.RED));
            return false;
        }

        return false;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(FrozenFight.prefixedMessage("FrozenFight Help"));
        sender.sendMessage(Component.text("/l - Teleport to lobby").color(NamedTextColor.GRAY));
        sender.sendMessage(Component.text("/r - Respawn (in-game)").color(NamedTextColor.GRAY));
        sender.sendMessage(Component.text("/all <message> - All chat").color(NamedTextColor.GRAY));
        sender.sendMessage(Component.text("/ff item list - List items").color(NamedTextColor.GRAY));
        sender.sendMessage(Component.text("/ff item toggle <item> - Toggle item").color(NamedTextColor.GRAY));
        sender.sendMessage(Component.text("/ff ready - Start game").color(NamedTextColor.GRAY));
        sender.sendMessage(Component.text("/ff result - Show results").color(NamedTextColor.GRAY));
        sender.sendMessage(Component.text("/ff set lobby - Set lobby").color(NamedTextColor.GRAY));
        sender.sendMessage(Component.text("/ff set spawn <team> - Set team spawn").color(NamedTextColor.GRAY));
        sender.sendMessage(Component.text("/ff teams add/remove/list - Manage teams").color(NamedTextColor.GRAY));
        sender.sendMessage(Component.text("/ff stop - Stop game").color(NamedTextColor.GRAY));
        sender.sendMessage(Component.text("/ff update - Reload config").color(NamedTextColor.GRAY));
    }

    private boolean handleItemCommand(CommandSender sender, String[] args, FileConfiguration config) {
        if (world.hasMetadata("ingame") || world.hasMetadata("ready")) {
            sender.sendMessage(FrozenFight.prefixedMessage("Command unavailable during game", NamedTextColor.RED));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(FrozenFight.prefixedMessage("Parameter error", NamedTextColor.RED));
            return false;
        }

        if (args[1].equals("toggle") && args.length == 3) {
            try {
                FFItem.valueOf(args[2]);
            } catch (IllegalArgumentException e) {
                sender.sendMessage(FrozenFight.prefixedMessage("Item not found", NamedTextColor.RED));
                return true;
            }
            boolean newValue = !config.getBoolean("Item." + args[2] + ".Active");
            config.set("Item." + args[2] + ".Active", newValue);
            sender.sendMessage(FrozenFight.prefixedMessage(args[2] + " toggled to " + newValue));
            plugin.saveConfig();
            return true;
        }

        if (args[1].equals("list")) {
            FFItem[] items = FFItem.values();
            for (FFItem item : items) {
                String itemName = item.name();
                boolean active = config.getBoolean("Item." + itemName + ".Active");
                sender.sendMessage(FrozenFight.prefixedMessage(itemName + " - active: " + active));
                int itemNum = config.getInt("Item." + itemName + ".Numbers");
                for (int j = 1; j <= itemNum; j++) {
                    Vector vector = config.getVector("Item." + itemName + ".num" + j + ".Spawn");
                    int spawnTime = config.getInt("Item." + itemName + ".num" + j + ".SpawnTime");
                    if (vector != null) {
                        sender.sendMessage(Component.text("  " + j + " - X:" + vector.getX() +
                                " Y:" + vector.getY() + " Z:" + vector.getZ() +
                                " spawns at " + spawnTime + "min").color(NamedTextColor.GRAY));
                    }
                }
            }
            return true;
        }

        if (args[1].equals("add") && args.length == 4) {
            return handleItemAdd(sender, args, config);
        }

        if (args[1].equals("dur") && args.length == 4) {
            return handleItemDuration(sender, args, config);
        }

        if (args[1].equals("type") && args.length == 3) {
            return handleItemType(sender, args, config);
        }

        if (args[1].equals("rem") && args.length == 3) {
            return handleItemRemove(sender, args, config);
        }

        return false;
    }

    private boolean handleItemAdd(CommandSender sender, String[] args, FileConfiguration config) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(FrozenFight.prefixedMessage("Player not found", NamedTextColor.RED));
            return true;
        }

        if (!player.hasMetadata("Location")) {
            player.sendMessage(FrozenFight.prefixedMessage("No location recorded", NamedTextColor.RED));
            return true;
        }

        try {
            FFItem.valueOf(args[2]);
        } catch (IllegalArgumentException e) {
            player.sendMessage(FrozenFight.prefixedMessage("Item not found", NamedTextColor.RED));
            return true;
        }

        String itemName = args[2];
        int spawnTime;
        try {
            int gameTime = config.getInt("Game.GameTime");
            spawnTime = Integer.parseInt(args[3]);
            if (gameTime < spawnTime) {
                sender.sendMessage(FrozenFight.prefixedMessage(spawnTime + " must be less than " + gameTime, NamedTextColor.RED));
                return true;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(FrozenFight.prefixedMessage(args[3] + " must be an integer", NamedTextColor.RED));
            return true;
        }

        double locX = player.getMetadata("Locx").get(0).asDouble();
        double locY = player.getMetadata("Locy").get(0).asDouble();
        double locZ = player.getMetadata("Locz").get(0).asDouble();
        double itemLocY = locY + 2;

        world.setMetadata(itemName + "Set", new FixedMetadataValue(plugin, true));
        int itemNum = config.getInt("Item." + itemName + ".Numbers") + 1;
        config.set("Item." + itemName + ".Numbers", itemNum);
        config.set("Item." + itemName + ".num" + itemNum + ".SpawnTime", spawnTime);
        config.set("Item." + itemName + ".num" + itemNum + ".Spawn", new Vector(locX, itemLocY, locZ));
        plugin.saveConfig();

        player.sendMessage(FrozenFight.prefixedMessage("Added spawn point for " + itemName));
        player.sendMessage(Component.text("  Time: " + spawnTime).color(NamedTextColor.GRAY));
        player.sendMessage(Component.text("  Location: X:" + locX + " Y:" + itemLocY + " Z:" + locZ).color(NamedTextColor.GRAY));
        return true;
    }

    private boolean handleItemDuration(CommandSender sender, String[] args, FileConfiguration config) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(FrozenFight.prefixedMessage("Player not found", NamedTextColor.RED));
            return true;
        }

        try {
            FFItem.valueOf(args[2]);
        } catch (IllegalArgumentException e) {
            player.sendMessage(FrozenFight.prefixedMessage("Item not found", NamedTextColor.RED));
            return true;
        }

        String itemName = args[2];
        int duration;
        try {
            duration = Integer.parseInt(args[3]);
        } catch (NumberFormatException e) {
            sender.sendMessage(FrozenFight.prefixedMessage(args[3] + " must be an integer", NamedTextColor.RED));
            return true;
        }

        config.set("Item." + itemName + ".Duration", duration);
        plugin.saveConfig();
        player.sendMessage(FrozenFight.prefixedMessage("Set " + itemName + " duration to " + duration));
        return true;
    }

    private boolean handleItemType(CommandSender sender, String[] args, FileConfiguration config) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(FrozenFight.prefixedMessage("Player not found", NamedTextColor.RED));
            return true;
        }

        try {
            FFItem.valueOf(args[2]);
        } catch (IllegalArgumentException e) {
            player.sendMessage(FrozenFight.prefixedMessage("Item not found", NamedTextColor.RED));
            return true;
        }

        Material itemInHand = player.getInventory().getItemInMainHand().getType();
        if (itemInHand == Material.AIR) {
            player.sendMessage(FrozenFight.prefixedMessage("No item in hand", NamedTextColor.RED));
            return true;
        }

        config.set("Item." + args[2] + ".Item", new ItemStack(itemInHand));
        plugin.saveConfig();
        player.sendMessage(FrozenFight.prefixedMessage("Set " + args[2] + " item type to " + itemInHand));
        return true;
    }

    private boolean handleItemRemove(CommandSender sender, String[] args, FileConfiguration config) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(FrozenFight.prefixedMessage("Player not found", NamedTextColor.RED));
            return true;
        }

        try {
            FFItem.valueOf(args[2]);
        } catch (IllegalArgumentException e) {
            player.sendMessage(FrozenFight.prefixedMessage("Item not found", NamedTextColor.RED));
            return true;
        }

        String itemName = args[2];
        int itemNum = config.getInt("Item." + itemName + ".Numbers");

        if (itemNum <= 0) {
            player.sendMessage(FrozenFight.prefixedMessage("No locations registered", NamedTextColor.RED));
            return true;
        }

        Location playerLocation = player.getLocation();
        List<Location> itemLocations = new LinkedList<>();
        List<Integer> itemSpawnTimes = new LinkedList<>();

        double nearestDistance = Double.MAX_VALUE;
        Location nearest = null;

        for (int i = 1; i <= itemNum; i++) {
            int spawnTime = config.getInt("Item." + itemName + ".num" + i + ".SpawnTime");
            itemSpawnTimes.add(spawnTime);
            Vector vector = config.getVector("Item." + itemName + ".num" + i + ".Spawn");
            if (vector != null) {
                Location location = new Location(world, vector.getX(), vector.getY(), vector.getZ());
                itemLocations.add(location);
                double distance = playerLocation.distance(location);
                if (distance < nearestDistance) {
                    nearest = location;
                    nearestDistance = distance;
                }
            }
        }

        if (nearest != null) {
            for (int i = 0; i < itemLocations.size(); i++) {
                Location loc = itemLocations.get(i);
                if (loc.equals(nearest)) {
                    itemLocations.remove(i);
                    itemSpawnTimes.remove(i);
                    break;
                }
            }

            for (int i = 1; i <= itemNum; i++) {
                config.set("Item." + itemName + ".num" + i, null);
            }

            for (int i = 0; i < itemLocations.size(); i++) {
                Location loc = itemLocations.get(i);
                int time = itemSpawnTimes.get(i);
                config.set("Item." + itemName + ".num" + (i + 1) + ".SpawnTime", time);
                config.set("Item." + itemName + ".num" + (i + 1) + ".Spawn",
                        new Vector(loc.getX(), loc.getY(), loc.getZ()));
            }

            config.set("Item." + itemName + ".Numbers", itemNum - 1);
            plugin.saveConfig();

            player.sendMessage(FrozenFight.prefixedMessage("Removed " + itemName + " at X:" +
                    nearest.getX() + " Y:" + nearest.getY() + " Z:" + nearest.getZ()));
        }
        return true;
    }

    private boolean handleReadyCommand(CommandSender sender, FileConfiguration config,
                                       Collection<? extends Player> players, FFSpectator spec) {
        if (config.getString("Mode", "random").equals("premade")) {
            if (teamsWithoutPlayers(config)) {
                sender.sendMessage(FrozenFight.prefixedMessage("Teams need members!", NamedTextColor.RED));
                return false;
            }
            if (missingMembers(config)) {
                sender.sendMessage(FrozenFight.prefixedMessage("Missing members or wrong names!", NamedTextColor.RED));
                return false;
            }
        }

        if (world.hasMetadata("ingame") || world.hasMetadata("ready")) {
            sender.sendMessage(FrozenFight.prefixedMessage("Game already in progress", NamedTextColor.RED));
            return false;
        }

        if (config.getStringList("Team.Names").size() < 2) {
            sender.sendMessage(FrozenFight.prefixedMessage("Not enough teams", NamedTextColor.RED));
            return false;
        }

        if (!world.hasMetadata("lobbyset")) {
            sender.sendMessage(FrozenFight.prefixedMessage("Lobby not set", NamedTextColor.RED));
            return false;
        }

        for (String teamName : config.getStringList("Team.Names")) {
            if (!world.hasMetadata(teamName + "Set")) {
                sender.sendMessage(FrozenFight.prefixedMessage("Spawn not set for team: " + teamName, NamedTextColor.RED));
                return false;
            }
        }

        FFScoreboard scoreboard = new FFScoreboard(plugin);
        scoreboard.resetScore();
        scoreboard.removePlayers();

        FFTeam teamManager = new FFTeam(plugin);
        if (config.getString("Mode", "random").equals("premade")) {
            for (String teamName : config.getStringList("Team.Names")) {
                for (String memberName : config.getStringList(teamName + ".Members")) {
                    Player member = Bukkit.getPlayer(memberName);
                    if (member != null) {
                        teamManager.joinTeam(member, teamName);
                    }
                }
            }
            for (Player player : players) {
                if (!player.hasMetadata("TeamName")) {
                    spec.setSpectate(player);
                }
            }
        } else {
            for (Player player : players) {
                teamManager.joinRandomTeam(player);
                if (!spec.isSpectator(player.getName())) {
                    if (player.getGameMode() == GameMode.CREATIVE) {
                        player.setGameMode(GameMode.SURVIVAL);
                    }
                    FFTeam.warpToTeamSpawn(player);
                    player.setWalkSpeed(0.001F);
                    player.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 200, -100, false, false));
                    for (Player other : players) {
                        player.hidePlayer(plugin, other);
                    }
                } else {
                    spec.setSpectate(player);
                }
            }
        }

        world.setMetadata("ready", new FixedMetadataValue(plugin, true));

        int maxTime = config.getInt("Game.GameTime") * 60;
        int gameMin = maxTime / 60;
        int gameSec = maxTime % 60;
        String gameSecString = gameSec < 10 ? "0" + gameSec : String.valueOf(gameSec);

        Scoreboard board = plugin.getBoard();
        Objective tScore = board.getObjective("Tscore");
        if (tScore != null) {
            tScore.displayName(Component.text("Team Score").color(NamedTextColor.GOLD));
        }
        FFScoreboard.showScore(board);

        plugin.getLogger().info("Game start command executed");
        Bukkit.broadcast(FrozenFight.prefixedMessage("Game starting soon..."));

        plugin.getGameTimer().name(Component.text("Time: " + gameMin + ":" + gameSecString));
        plugin.getGameTimer().progress(1.0f);
        for (Player player : players) {
            player.showBossBar(plugin.getGameTimer());
        }

        new FFGameStartCountdown(plugin, count).runTaskTimer(plugin, 0, 20);
        gameStart = new FFRunnableStart(plugin).runTaskLater(plugin, 20L * count);
        spawnItem = new FFSpawnItems(plugin).runTaskLater(plugin, 20L * count);
        gameTimeCount = new FFGameCountdown(plugin).runTaskTimer(plugin, 20L * count, 20);
        gameEnd = new FFRunnableFinish(plugin).runTaskLater(plugin,
                20L * (count + 60L * config.getInt("Game.GameTime")));

        return true;
    }

    private boolean handleResultCommand(CommandSender sender, Collection<? extends Player> players) {
        if (!world.hasMetadata("result")) {
            sender.sendMessage(FrozenFight.prefixedMessage("No results available", NamedTextColor.RED));
            return false;
        }

        Scoreboard board = plugin.getBoard();
        FFScoreboard.showScore(board);

        List<String> winnerTeams = new ArrayList<>();
        List<String> teamNames = plugin.getConfig().getStringList("Team.Names");
        int winnerScore = 0;

        Objective tScore = board.getObjective("Tscore");
        for (String teamName : teamNames) {
            Team team = board.getTeam(teamName);
            if (team != null && tScore != null) {
                TextColor color = team.color();
                String entry = (color != null ? color.toString() : "") + teamName;
                Score score = tScore.getScore(entry);
                if (score.getScore() > winnerScore) {
                    winnerTeams.clear();
                    winnerTeams.add(teamName);
                    winnerScore = score.getScore();
                } else if (score.getScore() == winnerScore) {
                    winnerTeams.add(teamName);
                }
            }
        }

        List<Player> mvpPlayers = new ArrayList<>();
        int mvpScore = 0;
        Objective pScore = board.getObjective("Pscore");
        for (Player player : players) {
            if (!FFSpectator.isSpectating(player) && pScore != null) {
                Score score = pScore.getScore(player.getName());
                if (score.getScore() > mvpScore) {
                    mvpPlayers.clear();
                    mvpPlayers.add(player);
                    mvpScore = score.getScore();
                } else if (score.getScore() == mvpScore) {
                    mvpPlayers.add(player);
                }
            }
        }

        String winnerNames = String.join(", ", winnerTeams);
        if (winnerTeams.size() == 1) {
            Bukkit.broadcast(FrozenFight.prefixedMessage("Team " + winnerNames + " wins! Score: " + winnerScore + "pt"));
        } else {
            Bukkit.broadcast(FrozenFight.prefixedMessage("Draw between " + winnerNames + "! Score: " + winnerScore + "pt"));
        }

        StringBuilder mvpNames = new StringBuilder();
        for (int i = 0; i < mvpPlayers.size(); i++) {
            mvpNames.append(mvpPlayers.get(i).getName());
            if (i < mvpPlayers.size() - 1) mvpNames.append(", ");
        }
        Bukkit.broadcast(FrozenFight.prefixedMessage("MVP: " + mvpNames + " Score: " + mvpScore + "pt"));

        for (Player mvp : mvpPlayers) {
            new FFFireworks(mvp, 20).runTaskTimer(plugin, 0, 10);
        }

        for (Player player : players) {
            if (!FFSpectator.isSpectating(player) && pScore != null) {
                Score personal = pScore.getScore(player.getName());
                Team team = board.getTeam(player.getMetadata("TeamName").get(0).asString());
                if (team != null) {
                    team.removeEntry(player.getName());
                }
                player.sendMessage(FrozenFight.prefixedMessage("Your score: " + personal.getScore() + "pt"));
                player.removeMetadata("TeamName", plugin);
            }
        }

        world.removeMetadata("result", plugin);
        return true;
    }

    private boolean handleSetCommand(CommandSender sender, String[] args, FileConfiguration config) {
        if (world.hasMetadata("ingame") || world.hasMetadata("ready")) {
            sender.sendMessage(FrozenFight.prefixedMessage("Command unavailable during game", NamedTextColor.RED));
            return false;
        }

        if (!(sender instanceof Player player) || args.length < 2) {
            sender.sendMessage(FrozenFight.prefixedMessage("Parameter error", NamedTextColor.RED));
            return false;
        }

        if (!player.hasMetadata("Location")) {
            player.sendMessage(FrozenFight.prefixedMessage("No location recorded", NamedTextColor.RED));
            return false;
        }

        double locX = player.getMetadata("Locx").get(0).asDouble();
        double locY = player.getMetadata("Locy").get(0).asDouble();
        double locZ = player.getMetadata("Locz").get(0).asDouble();
        float locYaw = player.getMetadata("Locyaw").get(0).asFloat();

        List<Float> yawList = new ArrayList<>();
        yawList.add(locYaw);

        if (args[1].equals("lobby")) {
            world.setMetadata("lobbyresx", new FixedMetadataValue(plugin, locX));
            world.setMetadata("lobbyresy", new FixedMetadataValue(plugin, locY));
            world.setMetadata("lobbyresz", new FixedMetadataValue(plugin, locZ));
            world.setMetadata("lobbyyaw", new FixedMetadataValue(plugin, locYaw));
            world.setMetadata("lobbyset", new FixedMetadataValue(plugin, true));
            config.set("lobby", new Vector(locX, locY, locZ));
            config.set("lobbyyaw", yawList);
            plugin.saveConfig();
            player.sendMessage(FrozenFight.prefixedMessage("Lobby set at X:" + locX + " Y:" + locY + " Z:" + locZ));
            return true;
        }

        if (args[1].equals("spawn") && args.length == 3) {
            if (!config.getStringList("Team.Names").contains(args[2])) {
                player.sendMessage(FrozenFight.prefixedMessage("Team not found", NamedTextColor.RED));
                return false;
            }
            world.setMetadata(args[2] + "Resx", new FixedMetadataValue(plugin, locX));
            world.setMetadata(args[2] + "Resy", new FixedMetadataValue(plugin, locY));
            world.setMetadata(args[2] + "Resz", new FixedMetadataValue(plugin, locZ));
            world.setMetadata(args[2] + "Resyaw", new FixedMetadataValue(plugin, locYaw));
            world.setMetadata(args[2] + "Set", new FixedMetadataValue(plugin, true));
            config.set(args[2] + ".Respawn", new Vector(locX, locY, locZ));
            config.set(args[2] + ".RespawnYaw", yawList);
            plugin.saveConfig();
            player.sendMessage(FrozenFight.prefixedMessage("Spawn set for " + args[2] + " at X:" + locX + " Y:" + locY + " Z:" + locZ));
            return true;
        }

        return false;
    }

    private boolean handleSpectCommand(CommandSender sender, String[] args, FileConfiguration config, FFSpectator spec) {
        if (world.hasMetadata("ingame") || world.hasMetadata("ready")) {
            sender.sendMessage(FrozenFight.prefixedMessage("Command unavailable during game", NamedTextColor.RED));
            return false;
        }

        if (args.length < 2) {
            sender.sendMessage(FrozenFight.prefixedMessage("Parameter error", NamedTextColor.RED));
            return false;
        }

        if (args[1].equals("add") && args.length == 3) {
            Player target = Bukkit.getPlayer(args[2]);
            if (target == null) {
                sender.sendMessage(FrozenFight.prefixedMessage("Player not found", NamedTextColor.RED));
                return false;
            }
            if (spec.addSpectator(args[2])) {
                sender.sendMessage(FrozenFight.prefixedMessage("Added " + args[2] + " as spectator"));
                return true;
            }
            sender.sendMessage(FrozenFight.prefixedMessage(args[2] + " is already a spectator", NamedTextColor.RED));
            return false;
        }

        if (args[1].equals("remove") && args.length == 3) {
            if (spec.removeSpectator(args[2])) {
                sender.sendMessage(FrozenFight.prefixedMessage("Removed " + args[2] + " from spectators"));
                return true;
            }
            sender.sendMessage(FrozenFight.prefixedMessage("Could not remove spectator", NamedTextColor.RED));
            return false;
        }

        if (args[1].equals("height") && args.length == 3) {
            if (!isInteger(args[2])) {
                sender.sendMessage(FrozenFight.prefixedMessage(args[2] + " must be an integer", NamedTextColor.RED));
                return false;
            }
            config.set("Spectator.Height", Integer.parseInt(args[2]));
            plugin.saveConfig();
            sender.sendMessage(FrozenFight.prefixedMessage("Spectator height set to " + args[2]));
            return true;
        }

        return false;
    }

    private boolean handleStopCommand() {
        if (world.hasMetadata("ingame") && gameEnd != null) {
            Bukkit.getScheduler().cancelTask(gameEnd.getTaskId());
            Bukkit.getScheduler().cancelTask(gameTimeCount.getTaskId());
            if (spawnItem != null) {
                spawnItem.cancel();
            }

            for (Player player : Bukkit.getOnlinePlayers()) {
                player.setExp(0);
            }
            gameEnd = new FFRunnableFinish(plugin).runTask(plugin);
            return true;
        }
        return false;
    }

    private boolean handleTeamsCommand(CommandSender sender, String[] args, FileConfiguration config) {
        if (world.hasMetadata("ingame") || world.hasMetadata("ready")) {
            sender.sendMessage(FrozenFight.prefixedMessage("Command unavailable during game", NamedTextColor.RED));
            return false;
        }

        if (args.length < 2) {
            sender.sendMessage(FrozenFight.prefixedMessage("Parameter error", NamedTextColor.RED));
            return false;
        }

        if (args[1].equals("list")) {
            Scoreboard board = plugin.getBoard();
            for (Team team : board.getTeams()) {
                TextColor color = team.color();
                sender.sendMessage(Component.text(team.getName()).color(color != null ? color : NamedTextColor.WHITE));
            }
            return true;
        }

        if (args[1].equals("add") && args.length == 5) {
            if (config.getStringList("Team.Names").contains(args[2])) {
                sender.sendMessage(FrozenFight.prefixedMessage("Team already exists", NamedTextColor.RED));
                return false;
            }

            List<String> teamNames = config.getStringList("Team.Names");

            for (String teamName : teamNames) {
                if (config.getString(teamName + ".Color", "").equalsIgnoreCase(args[3])) {
                    sender.sendMessage(FrozenFight.prefixedMessage("Color already in use", NamedTextColor.RED));
                    return false;
                }
                if (config.getString(teamName + ".Armor", "").equalsIgnoreCase(args[4])) {
                    sender.sendMessage(FrozenFight.prefixedMessage("Armor already in use", NamedTextColor.RED));
                    return false;
                }
            }

            NamedTextColor teamColor = getColor(args[3]);
            if (teamColor == null) {
                sender.sendMessage(FrozenFight.prefixedMessage("Invalid color", NamedTextColor.RED));
                return false;
            }

            String armor = getArmor(args[4]);
            if (armor == null) {
                sender.sendMessage(FrozenFight.prefixedMessage("Invalid armor type", NamedTextColor.RED));
                return false;
            }

            Scoreboard board = plugin.getBoard();
            Team team = board.registerNewTeam(args[2]);
            team.color(teamColor);
            team.prefix(Component.text("").color(teamColor));
            team.suffix(Component.text("").color(NamedTextColor.WHITE));
            team.setAllowFriendlyFire(false);

            String teamEntry = teamColor.toString() + args[2];
            team.addEntry(teamEntry);
            Objective tScore = board.getObjective("Tscore");
            if (tScore != null) {
                tScore.getScore(teamEntry).setScore(0);
            }

            teamNames.add(args[2]);
            config.set("Team.Names", teamNames);
            config.set(args[2] + ".Color", args[3].toUpperCase());
            config.set(args[2] + ".Armor", armor);
            plugin.saveConfig();

            sender.sendMessage(FrozenFight.prefixedMessage("Created team: ")
                    .append(Component.text(args[2]).color(teamColor)));
            sender.sendMessage(FrozenFight.prefixedMessage("Please set spawn point next"));
            return true;
        }

        if (args[1].equals("remove") && args.length == 3) {
            Scoreboard board = plugin.getBoard();
            Team team = board.getTeam(args[2]);
            if (team != null) {
                team.unregister();
                List<String> teamNames = config.getStringList("Team.Names");
                teamNames.remove(args[2]);
                config.set("Team.Names", teamNames);
                config.set(args[2], null);
                plugin.saveConfig();
                sender.sendMessage(FrozenFight.prefixedMessage("Removed team: " + args[2]));
                return true;
            }
            sender.sendMessage(FrozenFight.prefixedMessage("Team not found", NamedTextColor.RED));
            return false;
        }

        return false;
    }

    private boolean missingMembers(FileConfiguration config) {
        List<String> teams = config.getStringList("Team.Names");
        for (String team : teams) {
            List<String> members = config.getStringList(team + ".Members");
            for (String memberName : members) {
                Player member = Bukkit.getPlayer(memberName);
                if (member == null || !member.isOnline()) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean teamsWithoutPlayers(FileConfiguration config) {
        List<String> teams = config.getStringList("Team.Names");
        for (String team : teams) {
            List<String> members = config.getStringList(team + ".Members");
            if (members.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private String getArmor(String str) {
        return switch (str.toLowerCase()) {
            case "leather" -> "LEATHER";
            case "chainmail" -> "CHAINMAIL";
            case "iron" -> "IRON";
            case "gold", "golden" -> "GOLDEN";
            case "diamond" -> "DIAMOND";
            case "netherite" -> "NETHERITE";
            default -> null;
        };
    }

    private NamedTextColor getColor(String str) {
        return switch (str.toLowerCase()) {
            case "black" -> NamedTextColor.BLACK;
            case "dark_blue" -> NamedTextColor.DARK_BLUE;
            case "dark_green" -> NamedTextColor.DARK_GREEN;
            case "dark_aqua" -> NamedTextColor.DARK_AQUA;
            case "dark_red" -> NamedTextColor.DARK_RED;
            case "dark_purple" -> NamedTextColor.DARK_PURPLE;
            case "gold" -> NamedTextColor.GOLD;
            case "gray" -> NamedTextColor.GRAY;
            case "dark_gray" -> NamedTextColor.DARK_GRAY;
            case "blue" -> NamedTextColor.BLUE;
            case "green" -> NamedTextColor.GREEN;
            case "aqua" -> NamedTextColor.AQUA;
            case "red" -> NamedTextColor.RED;
            case "light_purple" -> NamedTextColor.LIGHT_PURPLE;
            case "yellow" -> NamedTextColor.YELLOW;
            case "white" -> NamedTextColor.WHITE;
            default -> null;
        };
    }
}
